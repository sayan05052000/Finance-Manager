package com.samiy.financemanager.auth

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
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

class GoogleAuthManager private constructor(context: Context) {

    fun interface AuthListener {
        fun onAuthStateChanged(account: GoogleSignInAccount?)
    }

    private val appContext: Context = context.applicationContext
    private val googleSignInClient: GoogleSignInClient
    private val credentialManager: CredentialManager by lazy { CredentialManager.create(appContext) }
    private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    var currentAccount: GoogleSignInAccount? = null
        private set

    @Volatile
    private var credentialEmail: String? = null

    @Volatile
    private var credentialDisplayName: String? = null

    private val listeners = CopyOnWriteArrayList<AuthListener>()

    init {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(Scope(GoogleDriveSyncClient.DRIVE_APPDATA_SCOPE))
            .build()
        googleSignInClient = GoogleSignIn.getClient(appContext, gso)
        currentAccount = GoogleSignIn.getLastSignedInAccount(appContext)
        val prefs = appContext.getSharedPreferences(PREF_CREDENTIAL_AUTH, Context.MODE_PRIVATE)
        credentialEmail = prefs.getString(KEY_CRED_EMAIL, null)?.takeIf { it.isNotBlank() }
        credentialDisplayName = prefs.getString(KEY_CRED_NAME, null)?.takeIf { it.isNotBlank() }
    }

    fun addListener(listener: AuthListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
        listener.onAuthStateChanged(currentAccount)
    }

    fun removeListener(listener: AuthListener) {
        listeners.remove(listener)
    }

    val currentEmail: String?
        get() = currentAccount?.email ?: credentialEmail

    val currentDisplayName: String?
        get() = currentAccount?.displayName ?: credentialDisplayName

    val isSignedIn: Boolean
        get() = currentEmail != null

    /**
     * Google Sheet sync is enabled ONLY for `AUTHORIZED_EMAIL` (samiyasti@gmail.com).
     * All other signed-in emails use full local + Google Drive / LAN P2P features.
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
        val account = currentAccount?.account ?: Account(email, "com.google")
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

    val signInIntent: Intent
        get() = googleSignInClient.signInIntent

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
            signIn(activity)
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
                    saveCredentialSession(tokenCred.id, tokenCred.displayName ?: tokenCred.givenName)
                    notifyListeners()
                    onFinished?.invoke(Result.success(tokenCred.id))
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
        credentialEmail = email?.takeIf { it.isNotBlank() }
        credentialDisplayName = displayName?.takeIf { it.isNotBlank() }
        appContext.getSharedPreferences(PREF_CREDENTIAL_AUTH, Context.MODE_PRIVATE).edit {
            putString(KEY_CRED_EMAIL, credentialEmail ?: "")
            putString(KEY_CRED_NAME, credentialDisplayName ?: "")
        }
    }

    fun signOutAndPrepareSignIn(onIntentReady: Consumer<Intent>?) {
        saveCredentialSession(null, null)
        authScope.launch {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        }
        googleSignInClient.signOut().addOnCompleteListener {
            currentAccount = null
            notifyListeners()
            onIntentReady?.accept(googleSignInClient.signInIntent)
        }
    }

    fun switchAccount(activity: Activity) {
        if (isCredentialManagerConfigured()) {
            signOutAndPrepareSignIn {
                signInWithCredentialManager(activity, forceAccountPicker = true)
            }
            return
        }
        signOutAndPrepareSignIn { intent ->
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, RC_SIGN_IN)
        }
    }

    fun handleSignInIntentResult(data: Intent?): Boolean =
        handleActivityResult(RC_SIGN_IN, Activity.RESULT_OK, data)

    fun signOut(onComplete: Runnable?) {
        saveCredentialSession(null, null)
        authScope.launch {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        }
        googleSignInClient.signOut().addOnCompleteListener {
            currentAccount = null
            notifyListeners()
            onComplete?.run()
        }
    }

    fun handleActivityResult(requestCode: Int, @Suppress("UNUSED_PARAMETER") resultCode: Int, data: Intent?): Boolean {
        if (requestCode != RC_SIGN_IN) return false
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        try {
            currentAccount = task.getResult(ApiException::class.java)
            notifyListeners()
        } catch (e: ApiException) {
            Log.w("GoogleAuthManager", "signInResult:failed code=${e.statusCode}")
            currentAccount = GoogleSignIn.getLastSignedInAccount(appContext)
            notifyListeners()
        }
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
        val snapshot = currentAccount
        for (listener in listeners) {
            listener.onAuthStateChanged(snapshot)
        }
    }

    companion object {
        const val RC_SIGN_IN = 9001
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
