package com.example.nullvault.ui.screens.details

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiUsageTracker
import com.example.nullvault.data.model.CardNumbers
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.PasswordHistoryEntry
import com.example.nullvault.ui.components.ActionBar
import com.example.nullvault.ui.components.BarAction
import com.example.nullvault.ui.components.ConnectedRows
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.ItemIcon
import com.example.nullvault.ui.components.PillButton
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.ShapeIconButton
import com.example.nullvault.ui.components.VaultCard
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.Totp
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

private const val MASK = "••••••••••"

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
    var notesExpanded by remember(account.id) { mutableStateOf(true) }
    val websiteUri = remember(account.url) { normalizeWebsiteUrl(account.url) }
    val usernameLabel = if (account.username.contains('@')) "Email" else "Username"

    LaunchedEffect(account.id, account.aiUsageTrackingEnabled, account.aiResetDay, account.aiNextResetAtMillis, account.aiLimitReached) {
        val updated = AiUsageTracker.advanceIfDue(account)
        if (updated != account) onUpdateTracker(updated)
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeader(account.itemType.label, onBack = onBack) {
            ShapeIconButton(
                if (account.favorite) VaultIcons.StarFilled else VaultIcons.Star,
                if (account.favorite) "Remove from favorites" else "Add to favorites",
                onToggleFavorite,
                tint = if (account.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(account)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(account.service, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(account.nickname, account.category.ifBlank { "Uncategorised" }).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = VaultMuted, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        ActionBar(listOfNotNull(
            BarAction(VaultIcons.Edit, "Edit", onClick = onEdit),
            websiteUri?.let { uri ->
                BarAction(VaultIcons.OpenLink, "Open site") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        .onFailure { Toast.makeText(context, "No browser is available to open this website.", Toast.LENGTH_SHORT).show() }
                }
            },
            BarAction(VaultIcons.Trash, "Delete", danger = true, onClick = onDelete)
        ))

        TotpCard(account.totpSecret, onCopyTotp)

        when (account.itemType) {
            ItemType.Login -> DetailGroup(
                "Login details",
                buildList {
                    if (account.username.isNotBlank()) add { CopyRow(usernameLabel, account.username) { onCopy(usernameLabel, account.username) } }
                    if (account.password.isNotBlank()) add { SecretRow("Password", account.password) { onCopyPassword(account.password) } }
                    if (account.url.isNotBlank()) add {
                        CopyRow("Website", account.url, if (websiteUri == null) "This address cannot be opened as a web link" else null) { onCopy("Website", account.url) }
                    }
                },
                "No login details have been added yet."
            )
            ItemType.Card -> DetailGroup(
                "Card details",
                buildList {
                    if (account.cardholderName.isNotBlank()) add { CopyRow("Cardholder", account.cardholderName) { onCopy("Cardholder name", account.cardholderName) } }
                    if (account.cardNumber.isNotBlank()) add {
                        SecretRow("Card number", CardNumbers.formatted(account.cardNumber), "•••• ${CardNumbers.lastFour(account.cardNumber)}") {
                            onCopySecret("Card number", CardNumbers.digits(account.cardNumber))
                        }
                    }
                    if (account.cardExpiry.isNotBlank()) add { CopyRow("Expires", account.cardExpiry) { onCopy("Expiry date", account.cardExpiry) } }
                    if (account.cardSecurityCode.isNotBlank()) add { SecretRow("CVV", account.cardSecurityCode) { onCopySecret("CVV", account.cardSecurityCode) } }
                    if (account.cardPin.isNotBlank()) add { SecretRow("PIN", account.cardPin) { onCopySecret("PIN", account.cardPin) } }
                },
                "No card details have been added yet."
            )
            ItemType.Wifi -> DetailGroup(
                "Network details",
                buildList {
                    add { CopyRow("Network name", account.service) { onCopy("Network name", account.service) } }
                    if (account.password.isNotBlank()) add { SecretRow("Password", account.password) { onCopyPassword(account.password) } }
                    if (account.wifiSecurity.isNotBlank()) add { ValueRow("Security", account.wifiSecurity) }
                }
            )
            ItemType.Note -> Unit
        }

        if (account.notes.isNotBlank()) Column {
            GroupTitle(if (account.itemType == ItemType.Note) "Note" else "Notes")
            VaultCard(Modifier.fillMaxWidth()) {
                SelectionContainer { Text(account.notes, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface) }
            }
        }

        if (account.passwordHistory.isNotEmpty()) PasswordHistory(account.passwordHistory, onCopyPassword, onClearPasswordHistory)

        if (account.aiServiceTags.isNotEmpty()) AiTracker(account, onUpdateTracker)

        Text(
            "Modified ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(account.updatedAt))}",
            Modifier.fillMaxWidth().padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = VaultMuted, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DetailGroup(title: String, rows: List<@Composable () -> Unit>, empty: String = "") {
    Column {
        GroupTitle(title)
        if (rows.isEmpty()) VaultCard(Modifier.fillMaxWidth()) {
            Text(empty, style = MaterialTheme.typography.bodyMedium, color = VaultMuted)
        } else ConnectedRows(rows)
    }
}

/** A small label over its value, with buttons at the end. */
@Composable
private fun ValueRow(label: String, value: String, note: String? = null, mono: Boolean = false, buttons: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = VaultMuted)
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge.let { if (mono) it.copy(fontFamily = FontFamily.Monospace) else it },
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = VaultMuted)
        }
        buttons()
    }
}

private fun String.inSentence() = if (all { !it.isLowerCase() }) this else lowercase()

@Composable
private fun CopyRow(label: String, value: String, note: String? = null, onCopy: () -> Unit) {
    ValueRow(label, value, note) { RowIconButton(VaultIcons.Copy, "Copy ${label.inSentence()}", onCopy) }
}

/** A masked value that can be shown and copied. [masked] defaults to dots. */
@Composable
private fun SecretRow(label: String, value: String, masked: String = MASK, note: String? = null, onCopy: () -> Unit) {
    var visible by remember(value) { mutableStateOf(false) }
    ValueRow(label, if (visible) value else masked, note, mono = visible) {
        RowIconButton(if (visible) VaultIcons.EyeOff else VaultIcons.Eye, "${if (visible) "Hide" else "Show"} ${label.inSentence()}", { visible = !visible })
        RowIconButton(VaultIcons.Copy, "Copy ${label.inSentence()}", onCopy)
    }
}

@Composable
private fun PasswordHistory(history: List<PasswordHistoryEntry>, onCopy: (String) -> Unit, onClear: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val rows = buildList<@Composable () -> Unit> {
        add {
            VaultRow(
                "Password history",
                modifier = Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
                summary = "${history.size} previous ${if (history.size == 1) "password" else "passwords"}",
                icon = VaultIcons.History, iconShape = 1,
                onClick = { expanded = !expanded }
            ) {
                val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "history")
                Icon(VaultIcons.ChevronDown, null, Modifier.rotate(turn), tint = VaultMuted)
            }
        }
        if (expanded) {
            history.forEach { entry ->
                add {
                    SecretRow("Old password", entry.password, note = "Replaced ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(entry.replacedAt))}") { onCopy(entry.password) }
                }
            }
            add { VaultRow("Clear history", icon = VaultIcons.Trash, iconShape = 2, danger = true, onClick = { confirmClear = true }) }
        }
    }
    ConnectedRows(rows, Modifier.padding(top = 10.dp))
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Clear password history?") },
        text = { Text("The ${history.size} previous passwords will be removed. The current password is not changed.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text("Clear", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTracker(account: Account, onUpdateTracker: (Account) -> Unit) {
    Column {
        GroupTitle("AI service tracker")
        VaultCard(Modifier.fillMaxWidth()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                account.aiServiceTags.forEach { tag ->
                    Text(
                        tag,
                        Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (account.aiUsageTrackingEnabled) {
                Text(
                    if (account.aiLimitReached) "Limit reached" else "Tracking on",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (account.aiLimitReached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                val nextReset = account.aiNextResetAtMillis ?: account.aiResetDay?.let { AiUsageTracker.nextResetAtMillis(it) }
                nextReset?.let {
                    Text("Next reset ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}", style = MaterialTheme.typography.bodySmall, color = VaultMuted)
                }
                Spacer(Modifier.height(12.dp))
                PillButton(
                    if (account.aiLimitReached) "Clear limit reached" else "Mark limit reached",
                    { onUpdateTracker(account.copy(aiLimitReached = !account.aiLimitReached)) },
                    Modifier.fillMaxWidth()
                )
            } else Text("Usage tracking is off.", style = MaterialTheme.typography.bodySmall, color = VaultMuted)
        }
    }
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
    Column {
        GroupTitle("Two-factor code")
        VaultCard(Modifier.fillMaxWidth()) {
            if (config == null) {
                Text("The saved setup key is invalid. Edit the account to fix it.", style = MaterialTheme.typography.bodyMedium, color = VaultMuted)
                return@VaultCard
            }
            val code = Totp.generate(config, now)
            val formatted = if (code.code.length == 6) code.code.chunked(3).joinToString(" ") else code.code
            val accent = if (code.secondsRemaining <= 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatted,
                    Modifier.weight(1f).semantics { contentDescription = "Two-factor code ${code.code}" },
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Monospace),
                    color = accent,
                    maxLines = 1
                )
                Box(Modifier.semantics { contentDescription = "${code.secondsRemaining} seconds left" }, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { code.secondsRemaining / code.periodSeconds.toFloat() },
                        modifier = Modifier.size(40.dp),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 3.dp
                    )
                    Text(code.secondsRemaining.toString(), style = MaterialTheme.typography.labelMedium, color = VaultMuted)
                }
                Spacer(Modifier.width(4.dp))
                RowIconButton(VaultIcons.Copy, "Copy two-factor code", { onCopy(code.code) })
            }
        }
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
