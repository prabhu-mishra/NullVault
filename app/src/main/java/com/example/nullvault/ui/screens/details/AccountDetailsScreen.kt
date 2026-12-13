package com.example.nullvault.ui.screens.details

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiUsageTracker
import com.example.nullvault.data.model.CardNumbers
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.PasswordHistoryEntry
import com.example.nullvault.ui.components.ServiceIcon
import com.example.nullvault.ui.components.VaultCard
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultRed
import com.example.nullvault.utils.Totp
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun AccountDetailsScreen(
    account: Account,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: (label: String, value: String) -> Unit,
    onCopyPassword: (String) -> Unit,
    onCopyTotp: (String) -> Unit,
    onCopySecret: (label: String, value: String) -> Unit,
    onClearPasswordHistory: () -> Unit,
    onUpdateTracker: (Account) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var passwordVisible by remember(account.id) { mutableStateOf(false) }
    var notesExpanded by remember(account.id) { mutableStateOf(true) }
    val favoriteScale by animateFloatAsState(if (account.favorite) 1.14f else 1f, tween(180), label = "detail-favorite")
    val websiteUri = remember(account.url) { normalizeWebsiteUrl(account.url) }
    val usernameLabel = if (account.username.contains('@')) "Email" else "Username"
    val hasUsername = account.username.isNotBlank()
    val hasPassword = account.password.isNotBlank()
    val hasWebsite = account.url.isNotBlank()

    LaunchedEffect(account.id, account.aiUsageTrackingEnabled, account.aiResetDay, account.aiNextResetAtMillis, account.aiLimitReached) {
        val updated = AiUsageTracker.advanceIfDue(account)
        if (updated != account) onUpdateTracker(updated)
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clickable(onClick = onBack).padding(end = 14.dp), fontSize = 30.sp, color = MaterialTheme.colorScheme.onBackground)
            ServiceIcon(account.service, account.url)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(account.service, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (account.nickname.isNotBlank()) Text(account.nickname, fontSize = 13.sp, color = VaultMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${account.category.ifBlank { "Uncategorised" }} · Modified ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(account.updatedAt))}", fontSize = 11.sp, color = VaultMuted, maxLines = 2)
            }
            TextButton(onClick = onToggleFavorite) {
                Text(if (account.favorite) "★" else "☆", Modifier.graphicsLayer { scaleX = favoriteScale; scaleY = favoriteScale }, color = if (account.favorite) VaultRed else VaultMuted, fontSize = 24.sp)
            }
        }

        when (account.itemType) {
            ItemType.Card -> VaultCard(Modifier.fillMaxWidth()) {
                SectionLabel("CARD")
                Spacer(Modifier.height(8.dp))
                val rows = buildList<@Composable () -> Unit> {
                    if (account.cardholderName.isNotBlank()) add { CopyableDetailRow("Cardholder", account.cardholderName, "Copy cardholder name") { onCopy("Cardholder name", account.cardholderName) } }
                    if (account.cardNumber.isNotBlank()) add {
                        SecretDetailRow("Card number", CardNumbers.formatted(account.cardNumber), "•••• ${CardNumbers.lastFour(account.cardNumber)}") {
                            onCopySecret("Card number", CardNumbers.digits(account.cardNumber))
                        }
                    }
                    if (account.cardExpiry.isNotBlank()) add { CopyableDetailRow("Expires", account.cardExpiry, "Copy expiry date") { onCopy("Expiry date", account.cardExpiry) } }
                    if (account.cardSecurityCode.isNotBlank()) add { SecretDetailRow("CVV", account.cardSecurityCode) { onCopySecret("CVV", account.cardSecurityCode) } }
                    if (account.cardPin.isNotBlank()) add { SecretDetailRow("PIN", account.cardPin) { onCopySecret("PIN", account.cardPin) } }
                }
                if (rows.isEmpty()) Text("No card details have been added yet.", color = VaultMuted, fontSize = 13.sp)
                rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    row()
                }
            }
            ItemType.Wifi -> VaultCard(Modifier.fillMaxWidth()) {
                SectionLabel("WI-FI NETWORK")
                Spacer(Modifier.height(8.dp))
                CopyableDetailRow("Network name", account.service, "Copy network name") { onCopy("Network name", account.service) }
                if (account.password.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SecretDetailRow("Password", account.password) { onCopyPassword(account.password) }
                }
                if (account.wifiSecurity.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Column(Modifier.padding(vertical = 9.dp)) {
                        Text("SECURITY", fontSize = 11.sp, color = VaultMuted)
                        Text(account.wifiSecurity, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                    }
                }
            }
            ItemType.Note -> Unit
            ItemType.Login -> LoginInformationCard(account, usernameLabel, hasUsername, hasPassword, hasWebsite, websiteUri, passwordVisible, { passwordVisible = !passwordVisible }, onCopy, onCopyPassword)
        }

        TotpCard(account.totpSecret, onCopyTotp)

        if (account.passwordHistory.isNotEmpty()) {
            PasswordHistoryCard(account.passwordHistory, onCopyPassword, onClearPasswordHistory)
        }

        if (account.aiServiceTags.isNotEmpty()) {
            VaultCard(Modifier.fillMaxWidth()) {
                Text("AI SERVICE TRACKER", fontSize = 11.sp, letterSpacing = 1.2.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                account.aiServiceTags.chunked(2).forEach { rowTags ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowTags.forEach { tag ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = VaultRed.copy(alpha = .12f)
                            ) {
                                Text(tag, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = VaultRed, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
                if (account.aiUsageTrackingEnabled) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
                    Text("USAGE STATUS", fontSize = 10.sp, color = VaultMuted, fontFamily = FontFamily.Monospace)
                    Text(
                        if (account.aiLimitReached) "Limit Reached" else "Tracking enabled",
                        color = if (account.aiLimitReached) VaultRed else MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    val nextReset = account.aiNextResetAtMillis ?: account.aiResetDay?.let { AiUsageTracker.nextResetAtMillis(it) }
                    nextReset?.let {
                        Text(
                            "Next reset · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}",
                            color = VaultMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (account.aiLimitReached) {
                        TextButton(onClick = { onUpdateTracker(account.copy(aiLimitReached = false)) }) {
                            Text("Clear Limit Reached", color = VaultRed)
                        }
                    } else {
                        OutlinedButton(onClick = { onUpdateTracker(account.copy(aiLimitReached = true)) }) {
                            Text("Mark Limit Reached", color = VaultRed)
                        }
                    }
                } else {
                    Text("Usage tracking is off.", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        if (account.notes.isNotBlank()) {
            VaultCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { notesExpanded = !notesExpanded }, verticalAlignment = Alignment.CenterVertically) {
                    Text("NOTES", Modifier.weight(1f), fontSize = 10.sp, letterSpacing = 1.sp, color = VaultMuted, fontFamily = FontFamily.Monospace)
                    Text(if (notesExpanded) "−" else "+", color = VaultRed, fontSize = 18.sp)
                }
                AnimatedContent(
                    targetState = notesExpanded,
                    transitionSpec = { fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 8 } togetherWith fadeOut(tween(100)) },
                    label = "notes-expand"
                ) { expanded ->
                    if (expanded) Text(account.notes, Modifier.fillMaxWidth().padding(top = 8.dp), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Button(onClick = onEdit, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = VaultRed)) {
            Text("Edit account")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDelete) { Text("Delete account", color = VaultMuted) }
            if (websiteUri != null) TextButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, websiteUri)) }
                    .onFailure { Toast.makeText(context, "No browser is available to open this website.", Toast.LENGTH_SHORT).show() }
            }) { Text("Open Website", color = VaultRed) }
        }
    }
}

@Composable
private fun LoginInformationCard(
    account: Account,
    usernameLabel: String,
    hasUsername: Boolean,
    hasPassword: Boolean,
    hasWebsite: Boolean,
    websiteUri: Uri?,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    onCopy: (label: String, value: String) -> Unit,
    onCopyPassword: (String) -> Unit
) {
    VaultCard(Modifier.fillMaxWidth()) {
        Text("ACCOUNT INFORMATION", fontSize = 11.sp, letterSpacing = 1.2.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(8.dp))
        if (!hasUsername && !hasPassword && !hasWebsite) {
            Text("No login details have been added yet.", color = VaultMuted, fontSize = 13.sp)
        }
        if (hasUsername) {
            CopyableDetailRow(usernameLabel, account.username, "Copy $usernameLabel") {
                onCopy(usernameLabel, account.username)
            }
        }
        if (hasUsername && (hasPassword || hasWebsite)) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        if (hasPassword) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
                    Text("PASSWORD", fontSize = 11.sp, color = VaultMuted)
                    Text(
                        if (passwordVisible) account.password else "••••••••••",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        maxLines = if (passwordVisible) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onTogglePassword) {
                    AnimatedContent(
                        targetState = passwordVisible,
                        transitionSpec = { fadeIn(tween(130)) + slideInVertically(tween(130)) { it / 4 } togetherWith fadeOut(tween(100)) },
                        label = "password-reveal"
                    ) { shown -> Text(if (shown) "HIDE" else "SHOW", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = VaultRed) }
                }
                CopyIconButton("Copy password") { onCopyPassword(account.password) }
            }
        }
        if (hasPassword && hasWebsite) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        if (hasWebsite) {
            CopyableDetailRow("Website", account.url, "Copy website", maxLines = 2) {
                onCopy("Website", account.url)
            }
        }
        if (hasWebsite && websiteUri == null) {
            Text("This website address cannot be opened as a web link.", color = VaultMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 11.sp, letterSpacing = 1.2.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
}

/** A masked value with SHOW/HIDE and copy. [masked] defaults to dots. */
@Composable
private fun SecretDetailRow(label: String, value: String, masked: String = "••••••••••", onCopy: () -> Unit) {
    var visible by remember(value) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
            Text(label.uppercase(), fontSize = 11.sp, color = VaultMuted)
            Text(if (visible) value else masked, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = { visible = !visible }) {
            Text(if (visible) "HIDE" else "SHOW", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = VaultRed)
        }
        CopyIconButton("Copy ${if (label.all { it.isUpperCase() }) label else label.lowercase()}", onCopy)
    }
}

@Composable
private fun PasswordHistoryCard(
    history: List<PasswordHistoryEntry>,
    onCopy: (String) -> Unit,
    onClear: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    var confirmClear by remember { mutableStateOf(false) }
    VaultCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Text("PASSWORD HISTORY · ${history.size}", Modifier.weight(1f), fontSize = 11.sp, letterSpacing = 1.2.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
            Text(if (expanded) "−" else "+", color = VaultRed, fontSize = 18.sp)
        }
        if (expanded) {
            history.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
                        Text(
                            if (index in revealed) entry.password else "••••••••••",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Replaced ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.replacedAt))}",
                            fontSize = 11.sp,
                            color = VaultMuted
                        )
                    }
                    TextButton(onClick = { revealed = if (index in revealed) revealed - index else revealed + index }) {
                        Text(if (index in revealed) "HIDE" else "SHOW", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = VaultRed)
                    }
                    CopyIconButton("Copy old password") { onCopy(entry.password) }
                }
            }
            TextButton(onClick = { confirmClear = true }) { Text("Clear history", color = VaultMuted) }
        }
    }
    if (confirmClear) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Clear password history?") },
        text = { Text("The ${history.size} previous passwords will be removed. The current password is not changed.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text("Clear", color = VaultRed) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
    )
}

@Composable
private fun TotpCard(secret: String, onCopy: (String) -> Unit) {
    if (secret.isBlank()) return
    val config = remember(secret) { Totp.parse(secret) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(config) {
        while (config != null) {
            now = System.currentTimeMillis()
            delay(1_000L - now % 1_000L)
        }
    }
    VaultCard(Modifier.fillMaxWidth()) {
        Text("TWO-FACTOR CODE", fontSize = 11.sp, letterSpacing = 1.2.sp, color = VaultRed, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
        if (config == null) {
            Text("The saved setup key is invalid. Edit the account to fix it.", color = VaultMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            return@VaultCard
        }
        val code = Totp.generate(config, now)
        val formatted = if (code.code.length == 6) code.code.chunked(3).joinToString(" ") else code.code
        val expiring = code.secondsRemaining <= 5
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
                Text(
                    formatted,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    color = if (expiring) VaultRed else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { contentDescription = "Two-factor code ${code.code}" }
                )
                Text("Refreshes in ${code.secondsRemaining}s", fontSize = 11.sp, color = VaultMuted)
            }
            CopyIconButton("Copy two-factor code") { onCopy(code.code) }
        }
        LinearProgressIndicator(
            progress = { code.secondsRemaining / code.periodSeconds.toFloat() },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = VaultRed,
            trackColor = MaterialTheme.colorScheme.outline,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    contentDescription: String,
    maxLines: Int = 1,
    onCopy: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
            Text(label.uppercase(), fontSize = 11.sp, color = VaultMuted)
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        }
        CopyIconButton(contentDescription, onCopy)
    }
}

@Composable
private fun CopyIconButton(contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Text(
            "⧉",
            color = VaultMuted,
            fontSize = 20.sp,
            modifier = Modifier.semantics { this.contentDescription = contentDescription }
        )
    }
}

private fun normalizeWebsiteUrl(value: String): Uri? {
    val input = value.trim()
    if (input.isEmpty() || input.any(Char::isWhitespace)) return null
    val hasExplicitScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:").containsMatchIn(input)
    if (hasExplicitScheme && !input.startsWith("http://", ignoreCase = true) && !input.startsWith("https://", ignoreCase = true)) return null
    val uri = Uri.parse(if (hasExplicitScheme) input else "https://$input")
    val scheme = uri.scheme?.lowercase()
    if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank() || uri.userInfo != null) return null
    return uri
}
