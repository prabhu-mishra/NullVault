package com.example.nullvault.ui.screens.about

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.nullvault.BuildConfig
import com.example.nullvault.ui.components.ConnectedRows
import com.example.nullvault.ui.components.FootNote
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.NDotLogo
import com.example.nullvault.ui.components.PillButton
import com.example.nullvault.ui.components.PillStyle
import com.example.nullvault.ui.components.RowValue
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.VaultCard
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.components.WavyShape
import com.example.nullvault.ui.theme.VaultMuted

/** Opened by the NullVault button on Overview. [page] is null for the main screen. */
@Composable
fun AboutScreen(page: AboutPage?, onOpenPage: (AboutPage) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader(page?.title ?: "About", onBack = onBack) }
        when (page) {
            null -> aboutItems(context, onOpenPage)
            AboutPage.Updates -> updateItems(context, onOpenPage)
            AboutPage.Releases -> releaseItems(context)
            AboutPage.Documentation -> documentationItems(context)
        }
    }
}

private fun LazyListScope.aboutItems(context: Context, onOpenPage: (AboutPage) -> Unit) {
    item { VersionCard("Your passwords, only on your device.") }
    item {
        Column {
            GroupTitle("App")
            ConnectedRows(listOf(
                { PageRow(AboutPage.Updates, "You have version ${BuildConfig.VERSION_NAME}", VaultIcons.Download, 0, onOpenPage) },
                { PageRow(AboutPage.Releases, "What's new in each version", VaultIcons.Spark, 1, onOpenPage) },
                { PageRow(AboutPage.Documentation, "How to use NullVault. Works offline", VaultIcons.Book, 2, onOpenPage) }
            ))
        }
    }
    item {
        Column {
            GroupTitle("Developer")
            ConnectedRows(listOf { LinkRow("prabhu-mishra", "GitHub profile and other projects", VaultIcons.Person, 3) { context.openLink(ProjectLinks.DEVELOPER) } })
        }
    }
    item {
        Column {
            GroupTitle("Help NullVault grow")
            ConnectedRows(listOf(
                { LinkRow("Star the project", "Helps other people find it", VaultIcons.Star, 0) { context.openLink(ProjectLinks.SOURCE) } },
                { VaultRow("Share NullVault", summary = "Send a friend the download link", icon = VaultIcons.Share, iconShape = 1, onClick = { context.shareApp() }) },
                { LinkRow("Report a problem", "Issues are public, so never include passwords", VaultIcons.Bug, 2) { context.openLink(ProjectLinks.NEW_ISSUE) } },
                { LinkRow("Source code", "Free software under the GPL-3.0 license", VaultIcons.Code, 3) { context.openLink(ProjectLinks.SOURCE) } }
            ))
        }
    }
    item { FootNote("Links open in your browser. NullVault itself has no internet access.", Modifier.padding(top = 6.dp)) }
}

private fun LazyListScope.updateItems(context: Context, onOpenPage: (AboutPage) -> Unit) {
    item { VersionCard("This is the version on your device.") }
    item {
        PillButton(
            "Check for updates on GitHub", { context.openLink(ProjectLinks.LATEST_RELEASE) },
            Modifier.fillMaxWidth(), VaultIcons.OpenLink, PillStyle.Primary
        )
    }
    item {
        Column {
            GroupTitle("How to update")
            VaultCard(Modifier.fillMaxWidth()) {
                Steps(listOf(
                    "Make a backup first, to be safe.",
                    "Tap the button above. If the version there is higher than ${BuildConfig.VERSION_NAME}, download its APK file.",
                    "Open the file and tap Update. Your items stay in place.",
                    "If Android refuses to install it, don't uninstall NullVault: that deletes your vault. Make a backup before anything else."
                ))
            }
        }
    }
    item {
        ConnectedRows(listOf { PageRow(AboutPage.Releases, "What's new in each version", VaultIcons.Spark, 1, onOpenPage) })
    }
    item { FootNote("NullVault can't check by itself, because it has no internet access. That keeps your passwords on this device.", Modifier.padding(top = 6.dp)) }
}

private fun LazyListScope.releaseItems(context: Context) {
    item {
        ConnectedRows(releases.mapIndexed { index, release ->
            {
                val installed = index == 0
                ExpandableRow("${release.version} · ${release.title}", if (installed) "Installed" else null, openAtFirst = installed) { Bullets(release.changes) }
            }
        })
    }
    item { PillButton("All releases on GitHub", { context.openLink(ProjectLinks.ALL_RELEASES) }, Modifier.fillMaxWidth(), VaultIcons.OpenLink) }
}

private fun LazyListScope.documentationItems(context: Context) {
    item {
        ConnectedRows(guides.mapIndexed { index, guide ->
            { ExpandableRow(guide.title, null, openAtFirst = index == 0) { Bullets(guide.steps) } }
        })
    }
    item { PillButton("Read more on GitHub", { context.openLink(ProjectLinks.README) }, Modifier.fillMaxWidth(), VaultIcons.OpenLink) }
}

@Composable
private fun VersionCard(message: String) {
    VaultCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(88.dp).background(MaterialTheme.colorScheme.surfaceVariant, WavyShape(8)), contentAlignment = Alignment.Center) {
                NDotLogo(Modifier.size(52.dp))
            }
            Text("NullVault ${BuildConfig.VERSION_NAME}", Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(message, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = VaultMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PageRow(page: AboutPage, summary: String, icon: ImageVector, shape: Int, onOpenPage: (AboutPage) -> Unit) {
    VaultRow(page.title, summary = summary, icon = icon, iconShape = shape, onClick = { onOpenPage(page) }) {
        Icon(VaultIcons.ChevronRight, null, tint = VaultMuted)
    }
}

/** A row that leaves the app for the browser. */
@Composable
private fun LinkRow(title: String, summary: String, icon: ImageVector, shape: Int, onClick: () -> Unit) {
    VaultRow(title, summary = summary, icon = icon, iconShape = shape, onClick = onClick) {
        Icon(VaultIcons.OpenLink, null, Modifier.size(18.dp), tint = VaultMuted)
    }
}

@Composable
private fun ExpandableRow(title: String, value: String?, openAtFirst: Boolean, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(openAtFirst) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    Column {
        VaultRow(title, Modifier.semantics { stateDescription = if (open) "Expanded" else "Collapsed" }, onClick = { open = !open }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (value != null) RowValue(value)
                Icon(VaultIcons.ChevronDown, null, Modifier.rotate(turn), tint = VaultMuted)
            }
        }
        AnimatedVisibility(open) { Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) { content() } }
    }
}

@Composable
private fun Bullets(lines: List<String>) = MarkedLines(lines) { "•" }

@Composable
private fun Steps(lines: List<String>) = MarkedLines(lines) { "${it + 1}." }

@Composable
private fun MarkedLines(lines: List<String>, mark: (Int) -> String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEachIndexed { index, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(mark(index), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text(line, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = VaultMuted)
            }
        }
    }
}

private fun Context.openLink(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
        .onFailure { Toast.makeText(this, "No app found to open links", Toast.LENGTH_SHORT).show() }
}

private fun Context.shareApp() {
    val message = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, "NullVault, a password manager that keeps everything on your device: ${ProjectLinks.LATEST_RELEASE}")
    runCatching { startActivity(Intent.createChooser(message, null)) }
}
