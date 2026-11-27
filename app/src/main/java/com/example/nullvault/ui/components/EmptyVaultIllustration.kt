package com.example.nullvault.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.nullvault.R

@Composable
fun EmptyVaultIllustration(illustrationHeight: Dp) {
    val verticalOffset by rememberInfiniteTransition(label = "empty-vault-illustration").animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty-vault-float"
    )
    Image(
        painter = painterResource(R.drawable.empty_vault_anime),
        contentDescription = "Anime illustration of a character searching an open vault",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth(0.82f)
            .height(illustrationHeight)
            .graphicsLayer { translationY = verticalOffset }
    )
}
