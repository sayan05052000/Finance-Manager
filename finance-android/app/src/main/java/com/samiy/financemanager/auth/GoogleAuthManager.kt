package com.samiy.financemanager.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.samiy.financemanager.BuildConfig
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

class GoogleAuthManager private constructor(context: Context) {

    fun interface AuthListener {
        fun onAuthStateChanged(account: GoogleSignInAccount?)
    }

    private val appContext: Context = context.applicationContext
    private val googleSignInClient: GoogleSignInClient
    @Volatile
    var currentAccount: GoogleSignInAccount? = null
        private set
    private val listeners = CopyOnWriteArrayList<AuthListener>()

    init {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .build()
        googleSignInClient = GoogleSignIn.getClient(appContext, gso)
        currentAccount = GoogleSignIn.getLastSignedInAccount(appContext)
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

    val isSignedIn: Boolean
        get() = currentAccount != null

    val isAuthorized: Boolean
        get() = currentAccount != null && isAuthorizedEmail(currentAccount?.email)

    val signInIntent: Intent
        get() = googleSignInClient.signInIntent

    fun signIn(activity: Activity) {
        @Suppress("DEPRECATION")
        activity.startActivityForResult(signInIntent, RC_SIGN_IN)
    }

    fun signOutAndPrepareSignIn(onIntentReady: Consumer<Intent>?) {
        googleSignInClient.signOut().addOnCompleteListener {
            currentAccount = null
            notifyListeners()
            onIntentReady?.accept(googleSignInClient.signInIntent)
        }
    }

    fun switchAccount(activity: Activity) {
        signOutAndPrepareSignIn { intent ->
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, RC_SIGN_IN)
        }
    }

    fun handleSignInIntentResult(data: Intent?): Boolean =
        handleActivityResult(RC_SIGN_IN, Activity.RESULT_OK, data)

    fun signOut(onComplete: Runnable?) {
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
