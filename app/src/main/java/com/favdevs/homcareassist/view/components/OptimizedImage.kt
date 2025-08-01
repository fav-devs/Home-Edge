package com.favdevs.homcareassist.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shimmer effect for loading states
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    var shimmerTranslateAnim by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        // Simple shimmer animation
        while (true) {
            shimmerTranslateAnim = if (shimmerTranslateAnim == 0f) 1f else 0f
            kotlinx.coroutines.delay(1000)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                if (shimmerTranslateAnim > 0.5f)
                    Color(0xFF3D3D3D)
                else
                    Color(0xFF2D2D2D)
            )
    )
}

/**
 * Simple loading indicator
 */
@Composable
fun LoadingCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF2D2D2D)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = Color(0xFF4285F4),
            strokeWidth = 2.dp
        )
    }
}


