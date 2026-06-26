package com.yongda.weatherapp.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.presentation.theme.spacing

@Composable
fun WeatherLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        ShimmerCard(height = 220.dp)
        ShimmerLine(widthFraction = 0.35f, height = 20.dp)
        repeat(4) {
            ShimmerForecastRow()
        }
    }
}

@Composable
private fun ShimmerCard(height: androidx.compose.ui.unit.Dp) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        ) {
            ShimmerBox(
                modifier = Modifier
                    .width(120.dp)
                    .height(18.dp),
            )
            ShimmerBox(
                modifier = Modifier
                    .width(180.dp)
                    .height(64.dp),
            )
            ShimmerBox(
                modifier = Modifier
                    .width(100.dp)
                    .height(16.dp),
            )
        }
    }
}

@Composable
private fun ShimmerForecastRow() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShimmerBox(
                modifier = Modifier
                    .width(56.dp)
                    .height(14.dp),
            )
            Spacer(Modifier.width(MaterialTheme.spacing.md))
            ShimmerBox(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
            )
            Spacer(Modifier.weight(1f))
            ShimmerBox(
                modifier = Modifier
                    .width(72.dp)
                    .height(14.dp),
            )
        }
    }
}

@Composable
private fun ShimmerLine(
    widthFraction: Float,
    height: androidx.compose.ui.unit.Dp,
) {
    ShimmerBox(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height),
    )
}

@Composable
private fun ShimmerBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .shimmer(),
    )
}

@Composable
private fun Modifier.shimmer(): Modifier {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_progress",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            base.copy(alpha = 0.55f),
            highlight.copy(alpha = 0.95f),
            base.copy(alpha = 0.55f),
        ),
        start = Offset(x = progress * 800f - 200f, y = 0f),
        end = Offset(x = progress * 800f + 200f, y = 0f),
    )
    return background(brush)
}
