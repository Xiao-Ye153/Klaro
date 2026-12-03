package com.hidaka.klaro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp

val AccentA = Color(0xFF5EF2FF)
val AccentB = Color(0xFF9B7BFF)
val AccentBrush = Brush.linearGradient(listOf(AccentA, AccentB))

val LocalGlass = compositionLocalOf { 1f }

/** Efek kaca: gradient tembus pandang + tepi bercahaya (specular). */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    shape: Shape,
    tint: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    val k = LocalGlass.current
    Box(
        modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = (0.18f * k).coerceAtMost(0.6f)))
            .background(
                Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = (0.24f * k).coerceAtMost(0.7f)),
                        tint.copy(alpha = (0.07f * k).coerceAtMost(0.4f))
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(0.75f), Color.White.copy(0.05f), Color.White.copy(0.35f))
                ),
                shape
            ),
        content = content
    )
}
