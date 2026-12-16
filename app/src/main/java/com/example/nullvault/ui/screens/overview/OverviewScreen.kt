package com.example.nullvault.ui.screens.overview

import com.example.nullvault.ui.theme.glassEdge
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.components.PillStyle
import com.example.nullvault.ui.components.ConnectedRows
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nullvault.data.model.Account
import com.example.nullvault.ui.components.AccountCard
import com.example.nullvault.ui.components.AddButton
import com.example.nullvault.ui.components.EmptyState
import com.example.nullvault.ui.components.FootNote
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.ItemIcon
import com.example.nullvault.ui.components.NullVaultWordmark
import com.example.nullvault.ui.components.PillButton
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.ShapeIcon
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.groupShape
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.PasswordHealthAccount
import com.example.nullvault.utils.PasswordHealthAnalyzer
import com.example.nullvault.utils.PasswordHealthReport

@Composable
fun OverviewScreen(
    accounts: List<Account>,
    onAddAccount: () -> Unit,
    onGeneratePassword: () -> Unit,
    onOpenItems: () -> Unit,
    onOpenAccount: (Account) -> Unit,
    onEditAccount: (Long) -> Unit,
    onLockVault: () -> Unit,
    onOpenAbout: () -> Unit,
    /** Why a backup is due, or null when none is. */
    backupReminder: String? = null,
    onSnoozeBackup: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            // Rows of one group sit 2dp apart; sections add their own space above.
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item { NullVaultWordmark(onLockVault = onLockVault, onOpenAbout = onOpenAbout) }
            item {
                Column(Modifier.padding(start = 6.dp, top = 8.dp, bottom = 14.dp)) {
                    Text("Welcome back", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "${accounts.size} ${if (accounts.size == 1) "item" else "items"} · $favoriteCount ${if (favoriteCount == 1) "favorite" else "favorites"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VaultMuted
                    )
                }
            }
            if (backupReminder != null) item(key = "backup-reminder") {
                ConnectedRows(
                    listOf(
                        { VaultRow("Back up your vault", summary = backupReminder, icon = VaultIcons.Upload, iconShape = 1) },
                        {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton("Later", onSnoozeBackup, Modifier.weight(1f))
                                PillButton("Back up", onOpenBackup, Modifier.weight(1f), style = PillStyle.Primary)
                            }
                        }
                    ),
                    Modifier.padding(bottom = 12.dp)
                )
            }
            item { PasswordHealthCard(health) }
            item {
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Browse vault", onOpenItems, Modifier.weight(1f), VaultIcons.Items)
                    PillButton("Generator", onGeneratePassword, Modifier.weight(1f), VaultIcons.Spark)
                }
            }

            healthSection("health-weak", "Needs improvement · ${health.weakCount}", health.weakAccounts, accountsById, onOpenAccount, onEditAccount)
            health.reusedGroups.forEachIndexed { groupIndex, group ->
                healthSection(
                    "health-reuse-$groupIndex",
                    "Same password in ${group.accounts.size} accounts",
                    group.accounts.map { it.copy(reasons = listOf("Use a different password for this account")) },
                    accountsById, onOpenAccount, onEditAccount
                )
            }
            healthSection("health-old", "Not changed in over a year · ${health.oldCount}", health.oldAccounts, accountsById, onOpenAccount, onEditAccount)

            if (accounts.isEmpty()) {
                item { EmptyState("Nothing here yet", "Add a login, note, card or Wi-Fi network to start your vault.", Modifier.padding(top = 12.dp)) }
            } else {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) { categoryCounts.forEach { (name, count) -> CategoryCount(name, count) } }
                }
                accountSection("favorite", "Favorites", favorites, onOpenAccount)
                accountSection("recent", "Recently added", recentlyAdded, onOpenAccount, "See all", onOpenItems)
                accountSection("updated", "Recently updated", recentlyUpdated, onOpenAccount)
            }
            item {
                FootNote("Prototype: data is encrypted on this device; its security has not been independently reviewed.", Modifier.padding(top = 20.dp))
            }
        }
        AddButton("Add item", onAddAccount, Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp))
    }
}

private fun LazyListScope.accountSection(
    key: String,
    title: String,
    accounts: List<Account>,
    onOpen: (Account) -> Unit,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    if (accounts.isEmpty()) return
    item(key = "$key-title") { GroupTitle(title, Modifier.padding(top = 14.dp), action, onAction) }
    itemsIndexed(accounts, key = { _, account -> "$key-${account.id}" }) { index, account ->
        AccountCard(account, onClick = { onOpen(account) }, index = index, count = accounts.size)
    }
}

private fun LazyListScope.healthSection(
    key: String,
    title: String,
    accounts: List<PasswordHealthAccount>,
    accountsById: Map<Long, Account>,
    onOpen: (Account) -> Unit,
    onEdit: (Long) -> Unit
) {
    if (accounts.isEmpty()) return
    item(key = "$key-title") { GroupTitle(title, Modifier.padding(top = 14.dp)) }
    itemsIndexed(accounts, key = { _, account -> "$key-${account.id}" }) { index, item ->
        val account = accountsById[item.id]
        Row(
            Modifier
                .fillMaxWidth()
                .clip(groupShape(index, accounts.size))
                .background(MaterialTheme.colorScheme.surface)
                .glassEdge(groupShape(index, accounts.size))
                .clickable { account?.let(onOpen) }
                .heightIn(min = 68.dp)
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (account != null) {
                ItemIcon(account)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    listOf(item.service, item.nickname).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.reasons.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = VaultMuted) }
            }
            RowIconButton(VaultIcons.Edit, "Edit ${item.service}", { onEdit(item.id) }, MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CategoryCount(name: String, count: Int) {
    Row(
        Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = VaultMuted)
    }
}

@Composable
private fun PasswordHealthCard(report: PasswordHealthReport) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShapeIcon(VaultIcons.Shield, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(report.overallStatus, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (report.totalChecked == 0) "Add logins to check password strength and reuse."
                    else "${report.totalChecked} ${if (report.totalChecked == 1) "password" else "passwords"} checked on this device. Leaks are not checked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultMuted
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            HealthMetric("Strong", report.strongCount, 0)
            HealthMetric("Weak", report.weakCount, 1, report.weakCount > 0)
            HealthMetric("Reused", report.reusedCount, 2, report.reusedCount > 0)
            HealthMetric("Old", report.oldCount, 3, report.oldCount > 0)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HealthMetric(label: String, count: Int, index: Int, attention: Boolean = false) {
    Column(
        Modifier
            .weight(1f)
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(6.dp, 6.dp, if (index == 3) 22.dp else 6.dp, if (index == 0) 22.dp else 6.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = if (attention) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = VaultMuted, maxLines = 1)
    }
}
