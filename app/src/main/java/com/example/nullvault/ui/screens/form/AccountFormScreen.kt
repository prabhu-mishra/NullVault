package com.example.nullvault.ui.screens.form

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiServiceTags
import com.example.nullvault.data.model.AiUsageTracker
import com.example.nullvault.utils.PasswordOptions
import com.example.nullvault.utils.PasswordGenerator
import com.example.nullvault.utils.PasswordHealthAnalyzer
import com.example.nullvault.utils.Totp
import com.example.nullvault.ui.components.PasswordField
import com.example.nullvault.ui.components.ServiceIcon
import com.example.nullvault.ui.components.SettingsSection
import com.example.nullvault.ui.components.VaultTextField
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultRed
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun AccountFormScreen(
    account: Account?,
    categories: List<String>,
    generatorDefaults: PasswordOptions,
    openGeneratorOnLaunch: Boolean = false,
    onCancel: () -> Unit,
    onSave: (Account) -> Unit,
    onCopyGenerated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var service by remember(account?.id) { mutableStateOf(account?.service.orEmpty()) }
    var nickname by remember(account?.id) { mutableStateOf(account?.nickname.orEmpty()) }
    var username by remember(account?.id) { mutableStateOf(account?.username.orEmpty()) }
    var password by remember(account?.id) { mutableStateOf(account?.password.orEmpty()) }
    var url by remember(account?.id) { mutableStateOf(account?.url.orEmpty()) }
    var category by remember(account?.id) { mutableStateOf(account?.category ?: "Personal") }
    var notes by remember(account?.id) { mutableStateOf(account?.notes.orEmpty()) }
    var favorite by remember(account?.id) { mutableStateOf(account?.favorite ?: false) }
    var passwordVisible by remember(account?.id) { mutableStateOf(false) }
    var passwordGenerationError by remember(account?.id) { mutableStateOf(false) }
    var showValidation by remember { mutableStateOf(false) }
    var generatorOpen by remember(account?.id) { mutableStateOf(openGeneratorOnLaunch) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var aiServiceTags by remember(account?.id) { mutableStateOf(AiServiceTags.normalize(account?.aiServiceTags.orEmpty())) }
    var aiTrackingEnabled by remember(account?.id) { mutableStateOf(account?.aiUsageTrackingEnabled ?: false) }
    var aiResetDay by remember(account?.id) { mutableStateOf(account?.aiResetDay?.takeIf { it in 1..31 }) }
    var aiNextResetAtMillis by remember(account?.id) { mutableStateOf(account?.aiNextResetAtMillis) }
    var aiLimitReached by remember(account?.id) { mutableStateOf(account?.aiLimitReached ?: false) }
    var totpSecret by remember(account?.id) { mutableStateOf(account?.totpSecret.orEmpty()) }
    val totpInvalid = totpSecret.isNotBlank() && !Totp.isValid(totpSecret)
    val context = LocalContext.current
    val passwordStrength = remember(password) { PasswordHealthAnalyzer.strengthLabel(password) }

    LaunchedEffect(openGeneratorOnLaunch) {
        if (openGeneratorOnLaunch) generatorOpen = true
    }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clickable(onClick = onCancel).padding(end = 14.dp), color = MaterialTheme.colorScheme.onBackground, fontSize = 30.sp)
            Column(Modifier.weight(1f)) {
                Text(if (account == null) "New account" else "Edit account", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Personal vault · Account details", fontSize = 12.sp, color = VaultMuted)
            }
            Text(if (favorite) "★" else "☆", Modifier.clickable { favorite = !favorite }, color = VaultRed, fontSize = 24.sp)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsSection("ACCOUNT DETAILS") {
                    VaultTextField(
                        "Service Name",
                        service,
                        { service = it },
                        hint = "Website or app name"
                    )
                    if (service.isNotBlank() || url.isNotBlank()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceIcon(service, url)
                            Text("Service icon preview", color = VaultMuted, fontSize = 12.sp)
                        }
                    }
                    VaultTextField(
                        "Account Nickname",
                        nickname,
                        { nickname = it },
                        hint = "Optional name to distinguish accounts"
                    )
                    VaultTextField("Username or email", username, { username = it }, keyboardType = KeyboardType.Email)
                    VaultTextField("Login URL", url, { url = it }, keyboardType = KeyboardType.Uri)
                    Text("CATEGORY", fontSize = 11.sp, color = VaultMuted)
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(onClick = { categoryMenuExpanded = true }) {
                            Text(category.ifBlank { "Other" })
                        }
                        DropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                            categories.forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = { category = option; categoryMenuExpanded = false })
                            }
                        }
                    }
                }
            }
            item {
                SettingsSection("PASSWORD") {
                    PasswordField(
                        value = password,
                        onValueChange = { password = it; passwordGenerationError = false },
                        visible = passwordVisible,
                        onToggleVisibility = { passwordVisible = !passwordVisible },
                        strengthLabel = passwordStrength,
                        onGenerate = {
                            runCatching { PasswordGenerator.generate(generatorDefaults) }
                                .onSuccess {
                                    password = it
                                    passwordVisible = false
                                    passwordGenerationError = false
                                }
                                .onFailure { passwordGenerationError = true }
                        }
                    )
                    if (passwordGenerationError) {
                        Text("Check the password generation settings and try again.", color = VaultMuted, fontSize = 12.sp)
                    }
                }
            }
            item {
                SettingsSection("TWO-FACTOR CODE · OPTIONAL") {
                    VaultTextField(
                        "Authenticator setup key",
                        totpSecret,
                        { totpSecret = it },
                        hint = "Setup key or otpauth:// link",
                        secret = true
                    )
                    Text(
                        if (totpInvalid) "This is not a valid setup key or otpauth://totp link."
                        else "Paste the key shown when you enable 2FA (\"can't scan the QR code?\").",
                        color = if (totpInvalid) VaultRed else VaultMuted,
                        fontSize = 12.sp
                    )
                }
            }
            item { SettingsSection("NOTES") { VaultTextField("Secure notes", notes, { notes = it }, multiline = true) } }
            item {
                SettingsSection("AI SERVICE TRACKER · OPTIONAL") {
                    Text("Provider tags · separate from category", fontSize = 12.sp, color = VaultMuted)
                    AiServiceTags.providers.chunked(2).forEach { rowTags ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowTags.forEach { provider ->
                                FilterChip(
                                    selected = provider in aiServiceTags,
                                    onClick = {
                                        aiServiceTags = if (provider in aiServiceTags) {
                                            aiServiceTags.filterNot { it == provider }
                                        } else {
                                            AiServiceTags.normalize(aiServiceTags + provider)
                                        }
                                    },
                                    label = { Text(provider, fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VaultRed,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                    if (aiServiceTags.isEmpty()) {
                        Text("Choose an AI provider to enable its optional monthly tracker.", color = VaultMuted, fontSize = 12.sp)
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Track usage", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                Text("Store a monthly reset date and limit status", color = VaultMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = aiTrackingEnabled,
                                onCheckedChange = { enabled ->
                                    aiTrackingEnabled = enabled
                                    if (enabled) {
                                        val day = aiResetDay ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                                        aiResetDay = day
                                        if (aiNextResetAtMillis == null || aiNextResetAtMillis!! <= System.currentTimeMillis()) {
                                            aiNextResetAtMillis = AiUsageTracker.nextResetAtMillis(day)
                                        }
                                    }
                                }
                            )
                        }
                        if (aiTrackingEnabled) {
                            val currentCalendar = Calendar.getInstance()
                            val chosenDay = aiResetDay ?: currentCalendar.get(Calendar.DAY_OF_MONTH)
                            OutlinedButton(
                                onClick = {
                                    val maxDayThisMonth = currentCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                                    val initialDay = chosenDay.coerceAtMost(maxDayThisMonth)
                                    DatePickerDialog(
                                        context,
                                        { _, _, _, selectedDay ->
                                            aiResetDay = selectedDay
                                            aiNextResetAtMillis = AiUsageTracker.nextResetAtMillis(selectedDay)
                                        },
                                        currentCalendar.get(Calendar.YEAR),
                                        currentCalendar.get(Calendar.MONTH),
                                        initialDay
                                    ).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Monthly reset · day $chosenDay")
                            }
                            val displayNextReset = aiNextResetAtMillis ?: AiUsageTracker.nextResetAtMillis(chosenDay)
                            Text(
                                "Next reset: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(displayNextReset))}",
                                color = VaultMuted,
                                fontSize = 12.sp
                            )
                            if (aiLimitReached) Text("Status: Limit Reached", color = VaultRed, fontSize = 12.sp)
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(favorite, { favorite = it }, colors = CheckboxDefaults.colors(checkedColor = VaultRed))
                    Text("Add to favorites", color = MaterialTheme.colorScheme.onBackground)
                    if (showValidation) Text("  Service name required", color = VaultRed, fontSize = 12.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) { Text("Cancel") }
            Button(
                onClick = {
                    showValidation = service.isBlank()
                    if (!showValidation && !totpInvalid) {
                        val now = System.currentTimeMillis()
                        val canonicalAiTags = AiServiceTags.normalize(aiServiceTags)
                        val trackerEnabled = canonicalAiTags.isNotEmpty() && aiTrackingEnabled
                        val savedResetDay = when {
                            canonicalAiTags.isEmpty() -> null
                            trackerEnabled -> aiResetDay ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                            else -> aiResetDay
                        }
                        val savedNextReset = when {
                            canonicalAiTags.isEmpty() -> null
                            trackerEnabled -> aiNextResetAtMillis ?: savedResetDay?.let { AiUsageTracker.nextResetAtMillis(it, now) }
                            else -> aiNextResetAtMillis
                        }
                        onSave(Account(
                            id = account?.id ?: now,
                            service = service.trim(),
                            nickname = nickname.trim(),
                            username = username.trim(),
                            password = password,
                            url = url.trim(),
                            category = category.trim().ifBlank { "Other" },
                            notes = notes.trim(),
                            favorite = favorite,
                            createdAt = account?.createdAt ?: now,
                            updatedAt = now,
                            demoKey = account?.demoKey,
                            aiServiceTags = canonicalAiTags,
                            aiUsageTrackingEnabled = trackerEnabled,
                            aiResetDay = savedResetDay,
                            aiNextResetAtMillis = savedNextReset,
                            aiLimitReached = canonicalAiTags.isNotEmpty() && aiLimitReached,
                            totpSecret = totpSecret.trim()
                        ))
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VaultRed)
            ) { Text("Save account") }
        }
    }
    if (generatorOpen) PasswordGeneratorDialog(
        defaults = generatorDefaults,
        onDismiss = { generatorOpen = false },
        onCopy = onCopyGenerated,
        onUse = { password = it; generatorOpen = false }
    )
}
