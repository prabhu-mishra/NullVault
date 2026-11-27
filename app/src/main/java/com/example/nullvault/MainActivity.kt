package com.example.nullvault

import android.app.UiModeManager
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
    private var vaultSessionUnlocked = false
    internal var shouldShowStartupSplash: Boolean = false
        private set

    internal val wasUnlockedAcrossConfigurationChange: Boolean
        get() = lastCustomNonConfigurationInstance as? Boolean == true

    internal fun reportVaultUnlocked(unlocked: Boolean) {
        vaultSessionUnlocked = unlocked
    }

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

    override fun onRetainCustomNonConfigurationInstance(): Any = vaultSessionUnlocked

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
        setContent { AppNavigation() }
    }
}
