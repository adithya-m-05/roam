package com.app.roam.ui.components

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.app.roam.ui.theme.LocalRoamPalette

fun canAuthenticateDevice(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    return manager.canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS
}

fun showBiometricUnlockPrompt(
    activity: FragmentActivity,
    title: String = "Unlock Roam",
    subtitle: String = "Verify to access your private journals",
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit = {}
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                ) {
                    onFailure(errString.toString())
                }
            }
        }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()

    runCatching { prompt.authenticate(info) }
        .onFailure { onFailure(it.localizedMessage ?: "Authentication unavailable") }
}

@Composable
fun AppLockScreen(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    val palette = LocalRoamPalette.current
    AmbientCanvas {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = palette.glassFillStrong,
                        tint = palette.borderTint
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Roam is locked",
                style = MaterialTheme.typography.displaySmall,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorMessage ?: "Use biometrics or device PIN to continue",
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMessage != null) palette.danger else palette.textSecondary
            )
            Spacer(Modifier.height(28.dp))
            GlassActionButton(
                label = "Unlock",
                icon = Icons.Rounded.Fingerprint,
                accentColor = palette.primaryButtonBg,
                isPrimary = true,
                onClick = onUnlockClick,
                height = 50.dp
            )
        }
    }
}
