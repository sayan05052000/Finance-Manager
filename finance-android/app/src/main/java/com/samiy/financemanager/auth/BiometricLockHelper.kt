package com.samiy.financemanager.auth

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Prompts for biometric (fingerprint) or device credential authentication when supported by the device.
 */
object BiometricLockHelper {
    @JvmStatic
    fun canUseFingerprint(context: Context): Boolean {
        val status = BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    @JvmStatic
    fun authenticateFingerprint(
        activity: FragmentActivity,
        onUnlocked: () -> Unit,
        onUsePin: () -> Unit = {}
    ) {
        if (!canUseFingerprint(activity)) {
            onUsePin()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onUsePin()
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Finance Manager")
            .setSubtitle("Use your fingerprint to unlock, or switch to your PIN")
            .setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(info)
    }

    @JvmStatic
    fun authenticateIfAvailable(
        activity: FragmentActivity,
        onUnlocked: Runnable,
        onFailed: Runnable? = null
    ) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = BiometricManager.from(activity).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnlocked.run()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked.run()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFailed?.run()
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Finance Manager")
            .setSubtitle("Verify your identity to view financial data")
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(info)
    }
}
