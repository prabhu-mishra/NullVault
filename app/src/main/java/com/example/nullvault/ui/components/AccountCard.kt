package com.example.nullvault.ui.components

import com.example.nullvault.ui.theme.glassEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.CardNumbers
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.ui.theme.VaultMuted

/** One vault item. [index] and [count] place it in a joined group of rows. */
@Composable
fun AccountCard(
    account: Account,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    onFavorite: (() -> Unit)? = null
) {
    val favoriteScale by animateFloatAsState(
        targetValue = if (account.favorite) 1.1f else 1f,
        animationSpec = spring(dampingRatio = .5f),
        label = "favorite-scale-${account.id}"
    )
    Row(
        modifier
            .fillMaxWidth()
            .clip(groupShape(index, count))
            .background(MaterialTheme.colorScheme.surface)
            .glassEdge(groupShape(index, count))
            .clickable(onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ItemIcon(account)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(account.service, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subtitle = when (account.itemType) {
                ItemType.Login -> listOf(account.nickname, account.username).filter(String::isNotBlank).joinToString(" · ")
                ItemType.Card -> listOfNotNull(
                    "Card",
                    CardNumbers.lastFour(account.cardNumber).takeIf(String::isNotEmpty)?.let { "•••• $it" },
                    account.nickname.takeIf(String::isNotBlank)
                ).joinToString(" · ")
                ItemType.Wifi -> listOfNotNull("Wi-Fi network", account.nickname.takeIf(String::isNotBlank)).joinToString(" · ")
                ItemType.Note -> listOfNotNull("Secure note", account.nickname.takeIf(String::isNotBlank)).joinToString(" · ")
            }
            Text(
                listOf(subtitle, account.category).filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = VaultMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val starTint = if (account.favorite) MaterialTheme.colorScheme.primary else VaultMuted
        val star = if (account.favorite) VaultIcons.StarFilled else VaultIcons.Star
        if (onFavorite != null) {
            Box(Modifier.graphicsLayer { scaleX = favoriteScale; scaleY = favoriteScale }) {
                RowIconButton(star, if (account.favorite) "Remove ${account.service} from favorites" else "Add ${account.service} to favorites", onFavorite, starTint)
            }
        } else if (account.favorite) {
            Icon(star, "Favorite", Modifier.padding(horizontal = 12.dp).size(18.dp), tint = starTint)
        }
    }
}

/** A service logo for logins; a type icon for notes, cards and Wi-Fi. */
@Composable
fun ItemIcon(account: Account) {
    when (account.itemType) {
        ItemType.Login -> ServiceIcon(account.service, account.url)
        else -> Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            ShapeIcon(account.itemType.icon, account.itemType.ordinal)
        }
    }
}

val ItemType.icon
    get() = when (this) {
        ItemType.Login -> VaultIcons.Key
        ItemType.Note -> VaultIcons.Note
        ItemType.Card -> VaultIcons.Card
        ItemType.Wifi -> VaultIcons.Wifi
    }
