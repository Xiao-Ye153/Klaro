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
import androidx.compose.ui.unit.dp

val Accent = Color(0xFFB9A8FF)
val AccentA = Accent
val AccentB = Accent
val AccentBrush = Brush.linearGradient(listOf(Accent, Accent))

/** Opasitas dasar kaca asap (diatur lewat mode GLASS). */
val LocalGlass = compositionLocalOf { 0.62f }

/** Kaca gelap: dasar asap tembus pandang + kilau atas + tepi bercahaya. */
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
            .background(Color(0xFF1A1A1C).copy(alpha = k))
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(0.15f), Color.White.copy(0.02f)))
            )
            .then(if (tint != Color.White) Modifier.background(tint.copy(alpha = 0.12f)) else Modifier)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(0.55f), Color.White.copy(0.08f), Color.White.copy(0.28f))
                ),
                shape
            ),
        content = content
    )
}
