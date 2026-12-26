package com.app.roam

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.roam.navigation.RoamNavHost
import com.app.roam.ui.components.AppLockScreen
import com.app.roam.ui.components.canAuthenticateDevice
import com.app.roam.ui.components.showBiometricUnlockPrompt
import com.app.roam.ui.theme.RoamTheme
import com.app.roam.ui.theme.rememberIsDarkTheme

class MainActivity : FragmentActivity() {

    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var backgroundedWhileLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as RoamApplication).container
        val initialSettings = container.settingsRepository.settings.value

        applyHighestRefreshRate()

        if (initialSettings.appLockEnabled && canAuthenticateDevice(this)) {
            isUnlocked = false
            promptUnlock()
        } else {
            isUnlocked = true
        }

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
            val isDark = rememberIsDarkTheme(settings.themeMode)

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            RoamTheme(settings = settings) {
                if (settings.appLockEnabled && !isUnlocked) {
                    AppLockScreen(
                        errorMessage = lockError,
                        onUnlockClick = { promptUnlock() }
                    )
                } else {
                    RoamNavHost(container = container)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val settings = (application as RoamApplication).container.settingsRepository.settings.value
        if (settings.appLockEnabled && canAuthenticateDevice(this)) {
            backgroundedWhileLocked = true
            isUnlocked = false
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val settings = (application as RoamApplication).container.settingsRepository.settings.value
            applyHighestRefreshRate()
            if (backgroundedWhileLocked && settings.appLockEnabled && !isUnlocked) {
                backgroundedWhileLocked = false
                promptUnlock()
            }
        }
    }

    private fun promptUnlock() {
        lockError = null
        showBiometricUnlockPrompt(
            activity = this,
            onSuccess = {
                isUnlocked = true
                lockError = null
            },
            onFailure = { msg -> lockError = msg }
        )
    }

    /**
     * Always selects the highest available display refresh rate matching the current
     * physical resolution (e.g. 120Hz/144Hz on Android 14 high-refresh displays).
     */
    private fun applyHighestRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val params = window.attributes
        val currentMode = currentDisplay.mode
        val bestMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return

        if (params.preferredDisplayModeId != bestMode.modeId ||
            params.preferredRefreshRate != bestMode.refreshRate
        ) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }
}
