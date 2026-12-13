package com.example.nullvault.ui.screens.overview

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.utils.PasswordHealthAccount
import com.example.nullvault.utils.PasswordHealthAnalyzer
import com.example.nullvault.utils.PasswordHealthReport
import com.example.nullvault.ui.components.AccountCard
import com.example.nullvault.ui.components.EmptyState
import com.example.nullvault.ui.components.MetricCard
import com.example.nullvault.ui.components.NullVaultWordmark
import com.example.nullvault.ui.components.SectionHeading
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultRed

@Composable
fun OverviewScreen(
    accounts: List<Account>,
    onAddAccount: () -> Unit,
    onGeneratePassword: () -> Unit,
    onOpenItems: () -> Unit,
    onOpenAccount: (Account) -> Unit,
    onEditAccount: (Long) -> Unit,
    onLockVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val health = remember(accounts) { PasswordHealthAnalyzer.analyze(accounts) }
    val accountsById = remember(accounts) { accounts.associateBy(Account::id) }
    val favoriteCount = remember(accounts) { accounts.count(Account::favorite) }
    val categoryCounts = remember(accounts) {
        accounts.groupingBy { it.category.ifBlank { "Other" } }.eachCount().toList()
    }
    val recentlyAdded = remember(accounts) { accounts.sortedByDescending { it.createdAt }.take(4) }
    val recentlyUpdated = remember(accounts) {
        accounts.sortedWith(compareByDescending<Account> { it.updatedAt }.thenBy { it.id }).take(3)
    }
    val favorites = remember(accounts) { accounts.filter(Account::favorite) }
    Box(modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { NullVaultWordmark(onLockVault = onLockVault) }
        item {
            Column {
                Text("Welcome back", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Your accounts, organized.", fontSize = 15.sp, color = VaultMuted)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("ITEMS", accounts.size.toString(), "In your vault", Modifier.weight(1f))
                MetricCard("FAVORITES", favoriteCount.toString(), "Quick access", Modifier.weight(1f))
            }
        }
        item { PasswordHealthCard(health) }
        if (health.weakAccounts.isNotEmpty()) {
            item { SectionHeading("Needs improvement · ${health.weakCount}") }
            items(health.weakAccounts, key = { "health-weak-${it.id}" }) { item ->
                HealthAccountRow(item, onOpen = { accountsById[item.id]?.let(onOpenAccount) }, onEdit = { onEditAccount(item.id) })
            }
        }
        if (health.reusedGroups.isNotEmpty()) {
            item { SectionHeading("Reused passwords · ${health.reusedCount} accounts") }
            health.reusedGroups.forEachIndexed { groupIndex, group ->
                item(key = "health-reuse-group-$groupIndex") {
                    Text("Same password appears in ${group.accounts.size} accounts", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
                items(group.accounts, key = { "health-reuse-$groupIndex-${it.id}" }) { item ->
                    HealthAccountRow(item.copy(reasons = listOf("Use a different password for this account")), onOpen = { accountsById[item.id]?.let(onOpenAccount) }, onEdit = { onEditAccount(item.id) })
                }
            }
        }
        if (health.oldAccounts.isNotEmpty()) {
            item { SectionHeading("Not changed in over a year · ${health.oldCount}") }
            items(health.oldAccounts, key = { "health-old-${it.id}" }) { item ->
                HealthAccountRow(item, onOpen = { accountsById[item.id]?.let(onOpenAccount) }, onEdit = { onEditAccount(item.id) })
            }
        }
        if (health.attentionAccounts.isNotEmpty()) {
            item { SectionHeading("Accounts needing attention · ${health.attentionAccounts.size} unique") }
            items(health.attentionAccounts, key = { "health-attention-${it.id}" }) { item ->
                HealthAccountRow(item, onOpen = { accountsById[item.id]?.let(onOpenAccount) }, onEdit = { onEditAccount(item.id) })
            }
        }
        if (accounts.isNotEmpty()) item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryCounts.forEach { (name, count) ->
                    Surface(shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Text("${name.uppercase()}  /  $count", Modifier.padding(horizontal = 11.dp, vertical = 9.dp), fontSize = 10.sp, color = VaultMuted, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenItems, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("Browse vault", maxLines = 1)
                }
                OutlinedButton(onClick = onGeneratePassword, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("Generator  ↗", color = VaultRed, maxLines = 1)
                }
            }
        }
        item { SectionHeading("Recently added", "See all →", onOpenItems) }
        if (accounts.isEmpty()) item { EmptyState("No accounts yet", "Add an account to start your local vault.") }
        else items(recentlyAdded, key = { "recent-${it.id}" }) { account ->
            AccountCard(account, onClick = { onOpenAccount(account) })
        }
        item { SectionHeading("Recently updated", "See all →", onOpenItems) }
        if (accounts.isNotEmpty()) items(recentlyUpdated, key = { "updated-${it.id}" }) { account ->
            AccountCard(account, onClick = { onOpenAccount(account) })
        }
        item { SectionHeading("★  Favorites") }
        if (favorites.isEmpty()) item { Text("Star an account to keep it close.", color = VaultMuted, fontSize = 13.sp) }
        else items(favorites, key = { "favorite-${it.id}" }) { account ->
            AccountCard(account, onClick = { onOpenAccount(account) })
        }
        item {
            Text("Prototype: account data is encrypted on this device; security still needs device validation.", color = VaultMuted, fontSize = 12.sp)
        }
    }
    SmallFloatingActionButton(
        onClick = onAddAccount,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp),
        containerColor = VaultRed,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(Icons.Filled.Add, contentDescription = "Add account")
    }
    }
}

@Composable
private fun PasswordHealthCard(report: PasswordHealthReport) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("PASSWORD HEALTH", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = VaultMuted)
                    Text(report.overallStatus, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                }
                Text("LOCAL", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = VaultRed)
            }
            Text("${report.totalChecked} passwords checked · no breach lookup", color = VaultMuted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HealthMetric("STRONG", report.strongCount, Modifier.weight(1f))
                HealthMetric("NEEDS WORK", report.weakCount, Modifier.weight(1f))
                HealthMetric("REUSED", report.reusedCount, Modifier.weight(1f))
                HealthMetric("OLD", report.oldCount, Modifier.weight(1f))
            }
            if (report.totalChecked == 0) Text("Add accounts to check password strength and reuse on this device.", color = VaultMuted, fontSize = 13.sp)
            Text("Local estimates do not prove an account is secure or check for leaked passwords.", color = VaultMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun HealthMetric(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(11.dp)) {
        Column(Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(count.toString(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(label, color = VaultMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HealthAccountRow(account: PasswordHealthAccount, onOpen: () -> Unit, onEdit: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(account.service, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (account.nickname.isNotBlank()) Text(account.nickname, color = VaultMuted, fontSize = 12.sp, maxLines = 1)
                account.reasons.forEach { reason -> Text(reason, color = VaultMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
            TextButton(onClick = onEdit) { Text("Edit", color = VaultRed) }
        }
    }
}
