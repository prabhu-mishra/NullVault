package com.example.nullvault.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.example.nullvault.ui.components.ConnectedRows
import com.example.nullvault.ui.components.EmptyState
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.components.vaultFieldColors
import com.example.nullvault.ui.theme.VaultMuted

/** Finds a setting by its name or by what it does, and opens the page it is on. */
@Composable
fun SettingsSearchScreen(onBack: () -> Unit, onOpenPage: (SettingsPage) -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val found = remember(query) { SettingsSearch.find(query) }
    LaunchedEffect(Unit) { if (query.isEmpty()) runCatching { focus.requestFocus() } }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Search settings", onBack = onBack) }
        item {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text("Name, or what it does") },
                singleLine = true,
                shape = CircleShape,
                colors = vaultFieldColors(MaterialTheme.colorScheme.surface),
                leadingIcon = { Icon(VaultIcons.Search, null, Modifier.size(21.dp), tint = VaultMuted) },
                trailingIcon = if (query.isEmpty()) null else { { RowIconButton(VaultIcons.Close, "Clear search", { query = "" }) } }
            )
        }
        when {
            found.isNotEmpty() -> item {
                ConnectedRows(found.mapIndexed { index, entry ->
                    { VaultRow(entry.title, summary = entry.page.title, icon = entry.page.icon, iconShape = index, onClick = { onOpenPage(entry.page) }) }
                })
            }
            query.isBlank() -> item { EmptyState("Find a setting", "Try \"fingerprint\", \"color\" or \"backup\".", icon = VaultIcons.Search) }
            else -> item { EmptyState("No setting found", "Try a different word.", icon = VaultIcons.Search) }
        }
    }
}
