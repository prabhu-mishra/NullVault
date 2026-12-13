package com.example.nullvault.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.CardNumbers
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.ui.theme.VaultRed
import com.example.nullvault.ui.theme.VaultMuted

@Composable
fun AccountCard(
    account: Account,
    onClick: () -> Unit,
    onFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val favoriteScale by animateFloatAsState(
        targetValue = if (account.favorite) 1.13f else 1f,
        animationSpec = tween(180),
        label = "favorite-scale-${account.id}"
    )
    VaultCard(modifier.clickable(onClick = onClick)) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServiceIcon(account.service, account.url)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    account.service,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when (account.itemType) {
                        ItemType.Login -> if (account.nickname.isNotBlank()) "${account.nickname} · ${account.username}"
                            else account.username.ifBlank { account.category }
                        ItemType.Card -> listOfNotNull(
                            "Card",
                            CardNumbers.lastFour(account.cardNumber).takeIf(String::isNotEmpty)?.let { "•••• $it" },
                            account.nickname.takeIf(String::isNotBlank)
                        ).joinToString(" · ")
                        ItemType.Wifi -> listOfNotNull("Wi-Fi network", account.nickname.takeIf(String::isNotBlank)).joinToString(" · ")
                        ItemType.Note -> listOfNotNull("Secure note", account.nickname.takeIf(String::isNotBlank)).joinToString(" · ")
                    },
                    fontSize = 12.sp,
                    color = VaultMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("#${account.category}", fontSize = 11.sp, color = VaultMuted, modifier = Modifier.padding(top = 5.dp))
            }
            if (onFavorite != null) {
                TextButton(onClick = onFavorite) {
                    Text(
                        if (account.favorite) "★" else "☆",
                        Modifier.graphicsLayer { scaleX = favoriteScale; scaleY = favoriteScale },
                        fontSize = 23.sp,
                        color = if (account.favorite) VaultRed else VaultMuted
                    )
                }
            } else if (account.favorite) {
                Text("★", Modifier.padding(horizontal = 8.dp), fontSize = 19.sp, color = VaultRed)
            }
        }
    }
}
