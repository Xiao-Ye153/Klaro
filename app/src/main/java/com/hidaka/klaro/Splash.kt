package com.hidaka.klaro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
        Modifier.fillMaxSize().background(Color(0xFF0B0B12)).systemBarsPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(36.dp))
        Canvas(Modifier.size(120.dp)) {
            drawRoundRect(AccentBrush, cornerRadius = CornerRadius(34.dp.toPx()))
            drawCircle(Color(0xFF0B0B12), radius = size.minDimension * 0.28f)
            drawCircle(Color.White.copy(0.35f), radius = size.minDimension * 0.16f)
            drawCircle(Color.White.copy(0.8f), radius = size.minDimension * 0.04f,
                center = Offset(size.width * 0.58f, size.height * 0.42f))
        }
        Spacer(Modifier.height(14.dp))
        Text("Klaro", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            if (allOk) "Perangkat siap" else "Perangkat didukung sebagian",
            color = Color.White.copy(0.7f), fontSize = 15.sp
        )
        Spacer(Modifier.height(26.dp))

        Glass(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                rows.forEach { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(10.dp).clip(CircleShape)
                                .background(if (r.ok) Color(0xFF3DDC84) else Color(0xFFFFB020))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(r.sub, color = Color.White.copy(0.65f), fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(0.1f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(r.badge, color = AccentA, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Box(
            Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp))
                .background(AccentBrush).clickable(onClick = onStart),
            contentAlignment = Alignment.Center
        ) {
            Text("Mulai", color = Color(0xFF0B0B12), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
    }
}
