package com.hidaka.klaro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun Pill(label: String, active: Boolean, onClick: () -> Unit) {
    Glass(
        Modifier.height(38.dp).clickable(onClick = onClick),
        RoundedCornerShape(19.dp), tint = if (active) AccentA else Color.White
    ) {
        Text(
            label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun Lbl(t: String, v: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(t, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(v, color = AccentA, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Slider(
        value = value.coerceIn(range),
        onValueChange = onChange,
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = Color.White, activeTrackColor = AccentA,
            inactiveTrackColor = Color.White.copy(0.2f)
        )
    )
}

@Composable
fun Back(onClick: () -> Unit) {
    Glass(Modifier.size(36.dp).clickable(onClick = onClick), CircleShape) {
        Text("‹", color = Color.White, fontSize = 22.sp, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
fun ToolsPanel(caps: Caps, man: Manual, onChange: (Manual) -> Unit, onBack: () -> Unit) {
    Glass(Modifier.fillMaxWidth().padding(horizontal = 16.dp), RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Back(onBack)
                Text("TOOLS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Pill("AUTO", man.auto) { onChange(man.copy(auto = true, manualFocus = false)) }
                Pill("MANUAL", !man.auto) { onChange(man.copy(auto = false)) }
            }
            if (!man.auto) {
                val iso = caps.iso
                val exp = caps.exp
                if (iso != null) {
                    Lbl("ISO", "${man.iso.roundToInt()}")
                    GSlider(man.iso, iso.lower.toFloat()..iso.upper.toFloat()) { onChange(man.copy(iso = it)) }
                }
                if (exp != null) {
                    Lbl("SHUTTER", shutterLabel(shutterNs(man.shutter, exp)))
                    GSlider(man.shutter, 0f..1f) { onChange(man.copy(shutter = it)) }
                }
                if (caps.focusMax > 0f) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("FOKUS MANUAL", man.manualFocus) { onChange(man.copy(manualFocus = !man.manualFocus)) }
                    }
                    if (man.manualFocus) {
                        Lbl("FOKUS", "${(man.focus * 100).roundToInt()}%")
                        GSlider(man.focus, 0f..1f) { onChange(man.copy(focus = it)) }
                    }
                }
                if (iso == null && exp == null) {
                    Text("HP ini tidak mengizinkan ISO/shutter manual.", color = Color.White.copy(0.7f), fontSize = 12.sp)
                }
                Text("WHITE BALANCE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Wb.values().forEach { w -> Pill(w.label, man.wb == w) { onChange(man.copy(wb = w)) } }
                }
            } else {
                Text(
                    "Mode AUTO: kamera mengatur semuanya. Pilih MANUAL untuk ISO, shutter, fokus, dan white balance.",
                    color = Color.White.copy(0.7f), fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun WatermarkPanel(wm: Watermark, onChange: (Watermark) -> Unit, onBack: () -> Unit) {
    var txt by remember { mutableStateOf(wm.text) }
    Glass(Modifier.fillMaxWidth().padding(horizontal = 16.dp), RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Back(onBack)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("WATERMARK", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(wm.style.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.size(36.dp))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WmStyle.values().forEach { s -> Pill(s.label, wm.style == s) { onChange(wm.copy(style = s)) } }
            }
            if (wm.style != WmStyle.OFF) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Auto (nama HP)", wm.auto) { onChange(wm.copy(auto = true)) }
                    Pill("Custom", !wm.auto) { onChange(wm.copy(auto = false)) }
                }
                if (!wm.auto) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(0.12f)).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = txt, onValueChange = { txt = it }, singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                cursorBrush = SolidColor(AccentA)
                            )
                        }
                        Pill("Save", true) { onChange(wm.copy(text = txt)) }
                    }
                }
                Lbl("HEIGHT", "${wm.height.roundToInt()}%")
                GSlider(wm.height, 50f..150f) { onChange(wm.copy(height = it)) }
                Lbl("WIDTH", "${wm.width.roundToInt()}%")
                GSlider(wm.width, 40f..120f) { onChange(wm.copy(width = it)) }
                Lbl("ROUNDNESS", "${wm.round.roundToInt()}%")
                GSlider(wm.round, 0f..100f) { onChange(wm.copy(round = it)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Pill("RESET", false) { onChange(wm.copy(height = 100f, width = 90f, round = 100f)) }
                }
            }
        }
    }
}
