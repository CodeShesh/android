package net.shesh.android.ui.app

import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.withResumed
import javax.crypto.Cipher
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.shesh.android.R

typealias Authenticate = suspend (Cipher) -> Cipher?

@Composable
fun rememberAuthenticate(): Authenticate {
    val activity = LocalActivity.current as? FragmentActivity
    val title = stringResource(R.string.unlock_shortcut_prompt_title)
    val subtitle = stringResource(R.string.unlock_shortcut_prompt_text)
    return remember(activity, title, subtitle) {
        { cipher ->
            activity?.let {
                withContext(Dispatchers.Main.immediate) {
                    it.lifecycle.withResumed {}
                    authenticate(it, title, subtitle, cipher)
                }
            }
        }
    }
}

private suspend fun authenticate(activity: FragmentActivity, title: String, subtitle: String, cipher: Cipher): Cipher? =
    suspendCancellableCoroutine { continuation ->
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (continuation.isActive) continuation.resume(result.cryptoObject?.cipher)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()
        continuation.invokeOnCancellation { prompt.cancelAuthentication() }
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }
