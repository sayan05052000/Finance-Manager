package com.samiy.financemanager.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Prompts for biometric or device credential authentication when supported by the device.
 * Gracefully no-ops if no lock screen / biometric is enrolled.
 */
object BiometricLockHelper {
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
