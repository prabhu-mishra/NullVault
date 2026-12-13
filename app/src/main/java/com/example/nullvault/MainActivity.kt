package com.example.nullvault

import android.app.UiModeManager
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.view.WindowManager
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.data.repository.VaultSettingsRepository
import com.example.nullvault.navigation.AppNavigation

class MainActivity : FragmentActivity() {
    /** Launcher shortcut waiting to run; handled once the vault is unlocked. */
    private var pendingShortcut by mutableStateOf<String?>(null)

    internal var shouldShowStartupSplash: Boolean = false
        private set

    internal fun synchronizeLaunchTheme(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val nightMode = when (mode) {
                ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
                ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
            }
            getSystemService(UiModeManager::class.java)?.setApplicationNightMode(nightMode)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        shouldShowStartupSplash = savedInstanceState == null
        val themeMode = VaultSettingsRepository(applicationContext).themeMode()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            synchronizeLaunchTheme(themeMode)
        } else {
            when (themeMode) {
                ThemeMode.Dark -> setTheme(R.style.Theme_NullVault_Starting_Dark)
                ThemeMode.Light -> setTheme(R.style.Theme_NullVault_Starting_Light)
                ThemeMode.System -> Unit
            }
        }
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (VaultSettingsRepository(applicationContext).hideInRecents()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge()
        if (savedInstanceState == null) takeShortcut(intent)
        AppShortcuts.publish(applicationContext)
        setContent {
            AppNavigation(
                pendingShortcut = pendingShortcut,
                onShortcutHandled = { pendingShortcut = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeShortcut(intent)
    }

    private fun takeShortcut(intent: Intent?) {
        val action = intent?.action
        if (AppShortcuts.isShortcutAction(action)) pendingShortcut = action
    }
}
