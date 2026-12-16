package com.example.nullvault.ui.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.AccountSort
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.filterAndSortAccounts
import com.example.nullvault.ui.components.AccountCard
import com.example.nullvault.ui.components.AddButton
import com.example.nullvault.ui.components.ChoiceDialog
import com.example.nullvault.ui.components.EmptyState
import com.example.nullvault.ui.components.EmptyVaultIllustration
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.PillButton
import com.example.nullvault.ui.components.PillStyle
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.TonalChip
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.icon
import com.example.nullvault.ui.components.vaultFieldColors
import com.example.nullvault.ui.theme.VaultMuted

@Composable
fun AllItemsScreen(
    accounts: List<Account>,
    filters: AccountFilters,
    onFiltersChange: (AccountFilters) -> Unit,
    categories: List<String>,
    onAddAccount: () -> Unit,
    onOpenAccount: (Account) -> Unit,
    onToggleFavorite: (Account) -> Unit,
    modifier: Modifier = Modifier,
    /** Increment to move focus to the search field (used by the "Search vault" shortcut). */
    focusSearchRequest: Int = 0
) {
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(focusSearchRequest) {
        if (focusSearchRequest > 0) runCatching { searchFocus.requestFocus() }
    }
    val filtered = remember(accounts, filters) { filterAndSortAccounts(accounts, filters) }
    var sortOpen by remember { mutableStateOf(false) }
    val filtering = filters.query.isNotBlank() || filters.category != "All" || filters.favoritesOnly || filters.itemType != null
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            ScreenHeader("All items")
            // Search and sort read as one split control.
            Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextField(
                    value = filters.query,
                    onValueChange = { onFiltersChange(filters.copy(query = it)) },
                    modifier = Modifier.weight(1f).focusRequester(searchFocus),
                    placeholder = { Text("Search your vault") },
                    singleLine = true,
                    shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                    colors = vaultFieldColors(MaterialTheme.colorScheme.surface),
                    leadingIcon = { Icon(VaultIcons.Search, null, Modifier.size(21.dp), tint = VaultMuted) },
                    trailingIcon = if (filters.query.isEmpty()) null else {
                        { RowIconButton(VaultIcons.Close, "Clear search", { onFiltersChange(filters.copy(query = "")) }) }
                    }
                )
                Box(
                    Modifier
                        .width(56.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(role = Role.Button) { sortOpen = true },
                    contentAlignment = Alignment.Center
                ) { Icon(VaultIcons.Sort, "Sort, now ${filters.sort.label}", Modifier.size(21.dp), tint = MaterialTheme.colorScheme.onSurface) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf<ItemType?>(null) + ItemType.entries).forEach { type ->
                    TonalChip(type?.pluralLabel ?: "Everything", filters.itemType == type, { onFiltersChange(filters.copy(itemType = type)) }, icon = type?.icon)
                }
                TonalChip("Favorites", filters.favoritesOnly, { onFiltersChange(filters.copy(favoritesOnly = !filters.favoritesOnly)) }, icon = VaultIcons.Star)
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("All") + categories).distinct().forEach { name ->
                    TonalChip(if (name == "All") "All categories" else name, filters.category == name, { onFiltersChange(filters.copy(category = name)) })
                }
            }
            GroupTitle(
                "${filtered.size} ${if (filtered.size == 1) "item" else "items"} · ${filters.sort.label}",
                Modifier.padding(top = 6.dp),
                action = if (filtering) "Clear filters" else null,
                onAction = { onFiltersChange(filters.copy(query = "", category = "All", favoritesOnly = false, itemType = null)) }
            )
            if (accounts.isEmpty()) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyVaultState(
                        illustrationHeight = (maxHeight - 150.dp).coerceIn(80.dp, 290.dp),
                        onAddAccount = onAddAccount
                    )
                }
            } else if (filtered.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)) {
                    EmptyState("No matching items", "Try another search or clear the filters.", icon = VaultIcons.Search)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
                    itemsIndexed(filtered, key = { _, account -> account.id }) { index, account ->
                        AccountCard(
                            account,
                            onClick = { onOpenAccount(account) },
                            modifier = Modifier.animateItem(),
                            index = index,
                            count = filtered.size,
                            onFavorite = { onToggleFavorite(account) }
                        )
                    }
                }
            }
        }
        if (accounts.isNotEmpty()) AddButton("Add item", onAddAccount, Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp))
    }
    if (sortOpen) ChoiceDialog(
        "Sort by",
        AccountSort.entries.map { it to it.label },
        filters.sort,
        onSelect = { onFiltersChange(filters.copy(sort = it)); sortOpen = false },
        onDismiss = { sortOpen = false }
    )
}

private val AccountSort.label: String
    get() = when (this) {
        AccountSort.RecentlyAdded -> "Recently added"
        AccountSort.RecentlyUpdated -> "Recently updated"
        AccountSort.Name -> "Name"
        AccountSort.Favorites -> "Favorites first"
    }

@Composable
private fun EmptyVaultState(illustrationHeight: Dp, onAddAccount: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyVaultIllustration(illustrationHeight)
        Text("Your vault is quiet", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleLarge)
        Text("Add your first item to get started.", Modifier.padding(top = 4.dp, bottom = 18.dp), color = VaultMuted, style = MaterialTheme.typography.bodyMedium)
        PillButton("Add item", onAddAccount, Modifier.fillMaxWidth(.7f), VaultIcons.Plus, PillStyle.Primary)
    }
}
