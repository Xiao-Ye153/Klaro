package com.hidaka.klaro

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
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
        Image(
            painterResource(R.drawable.klaro_logo), null,
            Modifier.size(112.dp).clip(RoundedCornerShape(26.dp))
        )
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
