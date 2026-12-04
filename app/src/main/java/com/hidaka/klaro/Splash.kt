package com.hidaka.klaro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SplashScreen(onStart: () -> Unit) {
    val ctx = LocalContext.current
    val rows = remember { scanDevice(ctx) }
    val allOk = rows.all { it.ok }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0B0F)).systemBarsPadding().padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Canvas(Modifier.size(96.dp)) {
            val s = size.minDimension
            drawRoundRect(Color(0xFF14172A), cornerRadius = CornerRadius(s * 0.26f))
            drawRoundRect(Color.White.copy(0.9f), cornerRadius = CornerRadius(s * 0.26f), style = Stroke(s * 0.03f))
            drawRoundRect(Color(0xFFE9ECF4), topLeft = Offset(s * 0.2f, s * 0.3f), size = Size(s * 0.6f, s * 0.42f),
                cornerRadius = CornerRadius(s * 0.08f))
            drawCircle(Color(0xFF0B0B0F), s * 0.15f, Offset(s * 0.5f, s * 0.51f))
            drawCircle(Color.White.copy(0.35f), s * 0.07f, Offset(s * 0.5f, s * 0.51f))
            drawCircle(Yellow, s * 0.025f, Offset(s * 0.71f, s * 0.37f))
        }
        Spacer(Modifier.height(12.dp))
        Text("Klaro", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            if (allOk) "Perangkat siap" else "Perangkat didukung sebagian",
            color = Color.White.copy(0.7f), fontSize = 15.sp
        )
        Spacer(Modifier.height(26.dp))

        Glass(Modifier.fillMaxWidth(), RoundedCornerShape(34.dp)) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                rows.forEach { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(9.dp).clip(CircleShape)
                                .background(if (r.ok) Color(0xFF34D058) else Color(0xFFFFB020))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text(r.sub, color = Color.White.copy(0.65f), fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF16301F))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(r.badge, color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Box(
            Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(30.dp))
                .background(Color(0xFFE8C20D)).tap(onStart),
            contentAlignment = Alignment.Center
        ) {
            Text("Mulai", color = Color(0xFF1A1500), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
    }
}
