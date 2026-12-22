package com.samiy.financemanager.auth

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.core.GoogleDriveSyncClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

/**
 * Pure Credential Manager + Play Services Identity AuthorizationClient auth manager.
 *
 * Uses Credential Manager (`androidx.credentials` + `googleid`) when `GOOGLE_WEB_CLIENT_ID`
 * is configured in `local.properties`, and falls back to Android's built-in system
 * `AccountManager.newChooseAccountIntent` picker when no Web Client ID is provided.
 * Zero dependency on the removed legacy `GoogleSignIn` API (`play-services-auth:22.0.0`).
 */
class GoogleAuthManager private constructor(context: Context) {

    fun interface AuthListener {
        fun onAuthStateChanged(email: String?)
    }

    private val appContext: Context = context.applicationContext
    private val credentialManager: CredentialManager by lazy { CredentialManager.create(appContext) }
    private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var credentialEmail: String? = null

    @Volatile
    private var credentialDisplayName: String? = null

    private val listeners = CopyOnWriteArrayList<AuthListener>()

    init {
        val prefs = appContext.getSharedPreferences(PREF_CREDENTIAL_AUTH, Context.MODE_PRIVATE)
        credentialEmail = prefs.getString(KEY_CRED_EMAIL, null)?.takeIf { it.isNotBlank() }
        credentialDisplayName = prefs.getString(KEY_CRED_NAME, null)?.takeIf { it.isNotBlank() }
    }

    fun addListener(listener: AuthListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
        listener.onAuthStateChanged(currentEmail)
    }

    fun removeListener(listener: AuthListener) {
        listeners.remove(listener)
    }

    val currentEmail: String?
        get() = credentialEmail

    val currentDisplayName: String?
        get() = credentialDisplayName

    val isSignedIn: Boolean
        get() = !currentEmail.isNullOrBlank()

    /**
     * Google Sheet sync is enabled ONLY for `AUTHORIZED_EMAIL` (samiyasti@gmail.com).
     * All other signed-in emails use full local + optional Google Drive / LAN P2P features.
     */
    val isSheetAuthorized: Boolean
        get() = isAuthorizedEmail(currentEmail)

    val isAuthorized: Boolean
        get() = isSheetAuthorized

    class DriveAuthorizationNeededException(val consentIntent: Intent) :
        Exception("Google Drive permission consent required")

    @Throws(Exception::class)
    fun fetchDriveAccessTokenBlocking(): String {
        val email = currentEmail?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Sign in with a Google account first")
        val account = Account(email, "com.google")
        // Prefer modern Play Services Identity AuthorizationClient for Drive OAuth tokens.
        val authReq = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleDriveSyncClient.DRIVE_APPDATA_SCOPE)))
            .setAccount(account)
            .build()
        val authResult = runCatching {
            Tasks.await(Identity.getAuthorizationClient(appContext).authorize(authReq))
        }.getOrNull()
        if (authResult != null) {
            if (authResult.hasResolution()) {
                val pending = authResult.pendingIntent
                if (pending != null) {
                    throw DriveAuthorizationNeededException(
                        Intent().putExtra(EXTRA_PENDING_INTENT, pending)
                    )
                }
            }
            val modernToken = authResult.accessToken?.takeIf { it.isNotBlank() }
            if (modernToken != null) return modernToken
        }

        // Fallback to GoogleAuthUtil if AuthorizationClient returns no token in this environment.
        val scope = "oauth2:${GoogleDriveSyncClient.DRIVE_APPDATA_SCOPE}"
        return try {
            GoogleAuthUtil.getToken(appContext, account, scope)
        } catch (recoverable: UserRecoverableAuthException) {
            val intent = recoverable.intent
                ?: throw IllegalStateException("Google Drive consent required")
            throw DriveAuthorizationNeededException(intent)
        }
    }

    fun isCredentialManagerConfigured(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    /** System Google account chooser intent (no legacy GoogleSignIn API required). */
    val signInIntent: Intent
        get() = AccountManager.newChooseAccountIntent(
            /* selectedAccount = */ null,
            /* allowableAccounts = */ null,
            /* allowableAccountTypes = */ arrayOf("com.google"),
            /* descriptionOverrideText = */ "Choose a Google account for Finance Manager",
            /* addAccountAuthTokenType = */ null,
            /* addAccountRequiredFeatures = */ null,
            /* addAccountOptions = */ null
        )

    fun signIn(activity: Activity) {
        @Suppress("DEPRECATION")
        activity.startActivityForResult(signInIntent, RC_SIGN_IN)
    }

    fun signInWithCredentialManager(
        activity: Activity,
        forceAccountPicker: Boolean = false,
        onFinished: ((Result<String>) -> Unit)? = null
    ) {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            onFinished?.invoke(Result.failure(IllegalStateException("GOOGLE_WEB_CLIENT_ID not configured")))
            return
        }
        val option = if (forceAccountPicker) {
            GetSignInWithGoogleOption.Builder(webClientId).build()
        } else {
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        authScope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val tokenCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val resolvedEmail = tokenCred.email?.takeIf { it.isNotBlank() } ?: tokenCred.uniqueId
                    saveCredentialSession(resolvedEmail, tokenCred.displayName ?: tokenCred.givenName)
                    notifyListeners()
                    onFinished?.invoke(Result.success(resolvedEmail))
                } else {
                    onFinished?.invoke(Result.failure(IllegalStateException("Unsupported credential type")))
                }
            } catch (e: NoCredentialException) {
                Log.w("GoogleAuthManager", "No Credential Manager account available: ${e.message}")
                onFinished?.invoke(Result.failure(e))
            } catch (e: Exception) {
                Log.w("GoogleAuthManager", "Credential Manager sign-in failed/cancelled: ${e.message}")
                onFinished?.invoke(Result.failure(e))
            }
        }
    }

    private fun saveCredentialSession(email: String?, displayName: String?) {
        credentialEmail = email?.trim()?.takeIf { it.isNotEmpty() }
        credentialDisplayName = displayName?.trim()?.takeIf { it.isNotEmpty() }
        appContext.getSharedPreferences(PREF_CREDENTIAL_AUTH, Context.MODE_PRIVATE).edit {
            putString(KEY_CRED_EMAIL, credentialEmail ?: "")
            putString(KEY_CRED_NAME, credentialDisplayName ?: "")
        }
    }

    fun signOutAndPrepareSignIn(onIntentReady: Consumer<Intent>?) {
        saveCredentialSession(null, null)
        authScope.launch {
            try { credentialManager.clearCredentialState(ClearCredentialStateRequest()) } catch (_: Exception) {}
            notifyListeners()
            onIntentReady?.accept(signInIntent)
        }
    }

    fun switchAccount(activity: Activity) {
        if (isCredentialManagerConfigured()) {
            saveCredentialSession(null, null)
            authScope.launch {
                try { credentialManager.clearCredentialState(ClearCredentialStateRequest()) } catch (_: Exception) {}
                notifyListeners()
                signInWithCredentialManager(activity, forceAccountPicker = true)
            }
            return
        }
        signOutAndPrepareSignIn { intent ->
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, RC_SIGN_IN)
        }
    }

    fun handleSignInIntentResult(data: Intent?): Boolean {
        val pickedEmail = data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return false
        saveCredentialSession(pickedEmail, pickedEmail.substringBefore('@'))
        notifyListeners()
        return true
    }

    fun signOut(onComplete: Runnable?) {
        saveCredentialSession(null, null)
        authScope.launch {
            try { credentialManager.clearCredentialState(ClearCredentialStateRequest()) } catch (_: Exception) {}
            notifyListeners()
            onComplete?.run()
        }
    }

    fun handleActivityResult(requestCode: Int, @Suppress("UNUSED_PARAMETER") resultCode: Int, data: Intent?): Boolean {
        if (requestCode != RC_SIGN_IN) return false
        handleSignInIntentResult(data)
        return true
    }

    fun handleDeepLink(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        if ("com.samiy.financemanager" == data.scheme && "oauth2redirect" == data.host) {
            notifyListeners()
            return true
        }
        return false
    }

    private fun notifyListeners() {
        val snapshot = currentEmail
        for (listener in listeners) {
            listener.onAuthStateChanged(snapshot)
        }
    }

    companion object {
        const val RC_SIGN_IN = 9001
        const val EXTRA_PENDING_INTENT = "com.samiy.financemanager.EXTRA_PENDING_INTENT"
        private const val PREF_CREDENTIAL_AUTH = "finmngr_cred_auth"
        private const val KEY_CRED_EMAIL = "credential_email"
        private const val KEY_CRED_NAME = "credential_name"

        @JvmField
        val AUTHORIZED_EMAIL: String = BuildConfig.AUTHORIZED_EMAIL

        @Volatile
        private var instance: GoogleAuthManager? = null

        @JvmStatic
        fun getInstance(context: Context): GoogleAuthManager {
            return instance ?: synchronized(this) {
                instance ?: GoogleAuthManager(context.applicationContext).also { instance = it }
            }
        }

        @JvmStatic
        fun isAuthorizedEmail(email: String?): Boolean =
            email != null && AUTHORIZED_EMAIL.equals(email.trim(), ignoreCase = true)
    }
}
