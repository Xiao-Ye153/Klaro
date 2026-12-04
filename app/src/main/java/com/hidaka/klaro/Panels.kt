package com.hidaka.klaro

import androidx.compose.foundation.background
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
fun Lbl(t: String, v: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(t, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(v, color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LblC(t: String, v: String) {
    Text(
        "$t  $v", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

@Composable
fun GSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Slider(
        value = value.coerceIn(range),
        onValueChange = onChange,
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = Color.White, activeTrackColor = Yellow,
            inactiveTrackColor = Color.White.copy(0.22f)
        )
    )
}

@Composable
fun Back(onClick: () -> Unit) {
    Glass(Modifier.size(40.dp).tap(onClick), CircleShape) {
        Text("‹", color = Color.White, fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
fun ToolsPanel(caps: Caps, man: Manual, onChange: (Manual) -> Unit, onBack: () -> Unit) {
    Glass(Modifier.fillMaxWidth().padding(horizontal = 14.dp), RoundedCornerShape(38.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Back(onBack)
                Text("MANUAL", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Chip("AUTO", man.auto) { onChange(man.copy(auto = true, manualFocus = false)) }
                Chip("MANUAL", !man.auto) { onChange(man.copy(auto = false)) }
            }
            if (!man.auto) {
                val iso = caps.iso
                val exp = caps.exp
                if (iso != null) {
                    LblC("ISO", "${man.iso.roundToInt()}")
                    GSlider(man.iso, iso.lower.toFloat()..iso.upper.toFloat()) { onChange(man.copy(iso = it)) }
                }
                if (exp != null) {
                    LblC("SHUTTER", shutterLabel(shutterNs(man.shutter, exp)))
                    GSlider(man.shutter, 0f..1f) { onChange(man.copy(shutter = it)) }
                }
                if (caps.focusMax > 0f) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Chip("FOKUS MANUAL", man.manualFocus) { onChange(man.copy(manualFocus = !man.manualFocus)) }
                    }
                    if (man.manualFocus) {
                        LblC("FOKUS", "${(man.focus * 100).roundToInt()}%")
                        GSlider(man.focus, 0f..1f) { onChange(man.copy(focus = it)) }
                    }
                }
                if (iso == null && exp == null) {
                    Text("HP ini tidak mengizinkan ISO/shutter manual.", color = Color.White.copy(0.7f), fontSize = 12.sp)
                }
                Text("WHITE BALANCE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Wb.values().forEach { w -> Chip(w.label, man.wb == w) { onChange(man.copy(wb = w)) } }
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
    Glass(Modifier.fillMaxWidth().padding(horizontal = 14.dp), RoundedCornerShape(38.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Back(onBack)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("WATERMARK", color = Color.White.copy(0.9f), fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text(wm.style.label, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.size(40.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WmStyle.values().forEach { s ->
                    Chip(s.label, wm.style == s, Modifier.weight(1f)) { onChange(wm.copy(style = s)) }
                }
            }
            if (wm.style != WmStyle.OFF) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Auto", wm.auto, Modifier.weight(1f)) { onChange(wm.copy(auto = true)) }
                    Chip("Custom", !wm.auto, Modifier.weight(1f)) { onChange(wm.copy(auto = false)) }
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
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(Yellow)
                            )
                        }
                        Chip("Save", true) { onChange(wm.copy(text = txt)) }
                    }
                }
                LblC("HEIGHT", "${wm.height.roundToInt()}%")
                GSlider(wm.height, 50f..150f) { onChange(wm.copy(height = it)) }
                LblC("WIDTH", "${wm.width.roundToInt()}%")
                GSlider(wm.width, 40f..120f) { onChange(wm.copy(width = it)) }
                LblC("ROUNDNESS", "${wm.round.roundToInt()}%")
                GSlider(wm.round, 0f..100f) { onChange(wm.copy(round = it)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Chip("RESET", false) { onChange(wm.copy(height = 100f, width = 90f, round = 100f)) }
                }
            }
        }
    }
}
