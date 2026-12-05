package com.hidaka.klaro

import android.graphics.Bitmap
import android.view.TextureView
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private const val BW = 128
private const val BH = 160

private class Frame(val bins: IntArray, val dots: List<Offset>)

private fun analyze(bmp: Bitmap, px: IntArray, lum: IntArray, wantHisto: Boolean, wantPeak: Boolean): Frame {
    bmp.getPixels(px, 0, BW, 0, 0, BW, BH)
    val bins = IntArray(64)
    for (i in px.indices) {
        val c = px[i]
        val l = (77 * (c shr 16 and 255) + 150 * (c shr 8 and 255) + 29 * (c and 255)) shr 8
        lum[i] = l
        if (wantHisto) bins[l shr 2]++
    }
    val dots = ArrayList<Offset>()
    if (wantPeak) {
        for (y in 1 until BH - 1) for (x in 1 until BW - 1) {
            val g = abs(lum[y * BW + x + 1] - lum[y * BW + x - 1]) + abs(lum[(y + 1) * BW + x] - lum[(y - 1) * BW + x])
            if (g > 70 && dots.size < 900) dots += Offset(x / BW.toFloat(), y / BH.toFloat())
        }
    }
    return Frame(bins, dots)
}

/** Histogram + focus peaking dari frame preview kecil (4 kali per detik, ringan). */
@Composable
fun AnalysisOverlay(previewView: PreviewView, histo: Boolean, peak: Boolean) {
    var bins by remember { mutableStateOf(IntArray(64)) }
    var dots by remember { mutableStateOf<List<Offset>>(emptyList()) }
    LaunchedEffect(histo, peak) {
        if (!histo && !peak) return@LaunchedEffect
        val bmp = Bitmap.createBitmap(BW, BH, Bitmap.Config.ARGB_8888)
        val px = IntArray(BW * BH)
        val lum = IntArray(BW * BH)
        while (isActive) {
            val tv = previewView.getChildAt(0) as? TextureView
            val ok = try { tv != null && tv.getBitmap(bmp) != null } catch (e: Throwable) { false }
            if (ok) {
                val f = withContext(Dispatchers.Default) { analyze(bmp, px, lum, histo, peak) }
                bins = f.bins
                dots = f.dots
            }
            delay(250)
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (peak) Canvas(Modifier.fillMaxSize()) {
            val dw = size.width / BW * 1.3f
            val dh = size.height / BH * 1.3f
            for (d in dots) drawRect(Color(0xFF7CFF8A).copy(0.85f), Offset(d.x * size.width, d.y * size.height), Size(dw, dh))
        }
        if (histo) Canvas(Modifier.align(Alignment.BottomStart).padding(12.dp).size(120.dp, 56.dp)) {
            drawRect(Color.Black.copy(0.35f))
            val mx = (bins.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
            val bw = size.width / 64f
            for (i in 0 until 64) {
                val hh = bins[i] / mx * size.height
                drawRect(Color.White.copy(0.8f), Offset(i * bw, size.height - hh), Size(bw * 0.9f, hh))
            }
        }
    }
}

/** Bar Pro: ISO / SS / WB / MF. Dipakai di mode PRO. */
@Composable
fun ProBar(caps: Caps, man: Manual, onChange: (Manual) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ISO", "SS", "WB", "MF")
    Glass(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), RoundedCornerShape(26.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, t ->
                    Text(
                        t, color = if (i == tab) Accent else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.tap { tab = i }.padding(8.dp)
                    )
                }
                Chip("AUTO", man.auto, h = 30.dp) { onChange(man.copy(auto = !man.auto, manualFocus = false)) }
            }
            if (man.auto) {
                Text("Otomatis. Ketuk AUTO untuk mengatur manual.", color = Color.White.copy(0.7f), fontSize = 12.sp)
            } else when (tab) {
                0 -> {
                    val iso = caps.iso
                    if (iso == null) Text("HP ini tidak mengizinkan ISO manual.", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    else {
                        LblC("ISO", "${man.iso.roundToInt()}")
                        GSlider(man.iso, iso.lower.toFloat()..iso.upper.toFloat()) { onChange(man.copy(iso = it)) }
                    }
                }
                1 -> {
                    val exp = caps.exp
                    if (exp == null) Text("HP ini tidak mengizinkan shutter manual.", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    else {
                        LblC("SHUTTER", shutterLabel(shutterNs(man.shutter, exp)))
                        GSlider(man.shutter, 0f..1f) { onChange(man.copy(shutter = it)) }
                    }
                }
                2 -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Wb.values().forEach { w -> Chip(w.label, man.wb == w, h = 32.dp) { onChange(man.copy(wb = w)) } }
                }
                else -> {
                    if (caps.focusMax <= 0f) Text("Lensa ini fokus tetap.", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    else {
                        Chip("FOKUS MANUAL", man.manualFocus, h = 32.dp) { onChange(man.copy(manualFocus = !man.manualFocus)) }
                        if (man.manualFocus) {
                            LblC("FOKUS", "${(man.focus * 100).roundToInt()}%")
                            GSlider(man.focus, 0f..1f) { onChange(man.copy(focus = it)) }
                        }
                    }
                }
            }
        }
    }
}
