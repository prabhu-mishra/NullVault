package com.example.nullvault.ui.screens.accounts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.AccountSort
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.filterAndSortAccounts
import com.example.nullvault.ui.components.AccountCard
import com.example.nullvault.ui.components.EmptyVaultIllustration
import com.example.nullvault.ui.components.EmptyState
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultRed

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
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("All items", fontSize = 23.sp, color = MaterialTheme.colorScheme.onBackground)
            Text("${accounts.size} saved ${if (accounts.size == 1) "item" else "items"}", fontSize = 13.sp, color = VaultMuted)
        }
        OutlinedTextField(
            value = filters.query,
            onValueChange = { onFiltersChange(filters.copy(query = it)) },
            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
            placeholder = { Text("Search items, usernames…", color = VaultMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VaultRed, unfocusedBorderColor = MaterialTheme.colorScheme.outline),
            trailingIcon = {
                if (filters.query.isNotEmpty()) IconButton(onClick = { onFiltersChange(filters.copy(query = "")) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                }
            }
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (listOf("All") + categories).distinct().forEach { item ->
                FilterChip(
                    selected = filters.category == item,
                    onClick = { onFiltersChange(filters.copy(category = item)) },
                    label = { Text(item, fontSize = 11.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VaultRed, selectedLabelColor = Color.White)
                )
            }
            FilterChip(
                selected = filters.favoritesOnly,
                onClick = { onFiltersChange(filters.copy(favoritesOnly = !filters.favoritesOnly)) },
                label = { Text("Favorites", fontSize = 11.sp) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VaultRed, selectedLabelColor = Color.White)
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (listOf<ItemType?>(null) + ItemType.entries).forEach { type ->
                FilterChip(
                    selected = filters.itemType == type,
                    onClick = { onFiltersChange(filters.copy(itemType = type)) },
                    label = { Text(type?.pluralLabel ?: "All types", fontSize = 11.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VaultRed, selectedLabelColor = Color.White)
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${filtered.size} ${if (filtered.size == 1) "item" else "items"}", Modifier.weight(1f), color = VaultMuted, fontSize = 13.sp)
            Box {
                TextButton(onClick = { sortMenuExpanded = true }) {
                    Text("${filters.sort.label}  ▾", color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp)
                }
                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                    AccountSort.entries.forEach { sort ->
                        DropdownMenuItem(text = { Text(sort.label) }, onClick = {
                            onFiltersChange(filters.copy(sort = sort))
                            sortMenuExpanded = false
                        })
                    }
                }
            }
            if (filters.query.isNotBlank() || filters.category != "All" || filters.favoritesOnly || filters.itemType != null) {
                TextButton(onClick = { onFiltersChange(filters.copy(query = "", category = "All", favoritesOnly = false, itemType = null)) }) {
                    Text("Clear filters", color = VaultRed, fontSize = 12.sp)
                }
            }
        }
        if (accounts.isEmpty()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyVaultState(
                    illustrationHeight = (maxHeight - 140.dp).coerceIn(80.dp, 290.dp),
                    onAddAccount = onAddAccount
                )
            }
        } else if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState("No matching accounts", "Try another search or change your filters.")
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(filtered, key = { it.id }) { account ->
                    AnimatedVisibility(visible = true, enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 10 }) {
                        AccountCard(account, onClick = { onOpenAccount(account) }, onFavorite = { onToggleFavorite(account) })
                    }
                }
            }
        }
        if (accounts.isNotEmpty()) {
            Button(onClick = onAddAccount, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).height(50.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = VaultRed)) {
                Text("＋  Add item")
            }
        }
    }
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
        Text("Add your first account to get started.", Modifier.padding(top = 5.dp), color = VaultMuted, style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = onAddAccount,
            modifier = Modifier.fillMaxWidth(0.78f).padding(top = 16.dp).height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VaultRed)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add Account")
        }
    }
}
