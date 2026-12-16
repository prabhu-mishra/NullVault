package com.example.nullvault.ui.components

import com.example.nullvault.ui.theme.LocalGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.nullvault.ui.theme.VaultMuted

@Composable
fun VaultLockOverlay(
    authenticationAvailable: Boolean,
    hideInRecents: Boolean,
    notice: String?,
    onUnlock: () -> Unit,
    onOpenDeviceSecurity: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // With glass on, the backdrop is already behind this screen.
            .then(if (LocalGlass.current == null) Modifier.background(MaterialTheme.colorScheme.background) else Modifier)
            .semantics { paneTitle = "Vault locked" }
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(124.dp).background(MaterialTheme.colorScheme.surface, WavyShape(8)),
                contentAlignment = Alignment.Center
            ) { NDotLogo(Modifier.size(72.dp)) }
            Spacer(Modifier.height(26.dp))
            Text("Vault locked", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(
                if (authenticationAvailable) "Use your fingerprint, face or screen lock to open it."
                else "Device authentication is unavailable. Your encrypted vault stays locked.",
                style = MaterialTheme.typography.bodyMedium,
                color = VaultMuted,
                textAlign = TextAlign.Center
            )
            notice?.let {
                Spacer(Modifier.height(14.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(30.dp))
            if (authenticationAvailable) PillButton("Unlock vault", onUnlock, Modifier.fillMaxWidth(), VaultIcons.Lock, PillStyle.Primary)
            else PillButton("Open device security settings", onOpenDeviceSecurity, Modifier.fillMaxWidth(), VaultIcons.Shield)
            Spacer(Modifier.height(18.dp))
            FootNote(if (hideInRecents) "App preview is hidden in recent apps" else "App preview is visible in recent apps")
        }
    }
}
