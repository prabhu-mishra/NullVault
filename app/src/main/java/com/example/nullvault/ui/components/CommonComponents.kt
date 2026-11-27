package com.example.nullvault.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultRed

@Composable
fun VaultCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.animateContentSize(tween(220)),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun VaultHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = MaterialTheme.colorScheme.onBackground)
        Text(subtitle, color = VaultMuted, fontSize = 13.sp)
    }
}

@Composable
fun NullVaultWordmark(onLockVault: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        NDotLogo(Modifier.size(34.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("NULLVAULT", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, fontFamily = FontFamily.Monospace, letterSpacing = 1.sp)
            Text("PERSONAL ACCOUNT MANAGER", fontSize = 10.sp, color = VaultMuted, letterSpacing = 1.sp)
        }
        IconButton(onClick = onLockVault, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Lock vault",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Text("●  LOCAL", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 10.sp, color = VaultRed, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
fun SectionHeading(title: String, action: String = "", onAction: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
        if (action.isNotBlank()) TextButton(onClick = onAction) { Text(action, color = VaultRed, fontSize = 13.sp) }
    }
}

@Composable
fun EmptyState(title: String, message: String) {
    VaultCard(Modifier.fillMaxWidth()) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        Text(message, color = VaultMuted, fontSize = 13.sp)
    }
}

@Composable
fun MetricCard(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    VaultCard(modifier) {
        Text(label, fontSize = 11.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 5.dp))
        Text(caption, fontSize = 12.sp, color = VaultMuted)
    }
}

@Composable
fun AccountDetailRow(label: String, value: String, onCopy: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onCopy).padding(vertical = 9.dp)) {
        Text(label.uppercase(), fontSize = 11.sp, color = VaultMuted)
        Text(if (value.isBlank()) "—   tap to copy" else "$value   ⧉", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Text(title, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun SettingRow(title: String, subtitle: String) {
    Column {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun ThemeChoice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) VaultRed.copy(alpha = .15f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) VaultRed else MaterialTheme.colorScheme.outline)
    ) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) VaultRed else VaultMuted, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}
