package com.hidaka.klaro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

// ---------------- Ikon (digambar sendiri) ----------------
enum class IK { FLASH, LIVE, HDR, ASPECT, QUALITY, EIS, EXPOSURE, GRID, TIMER, LEVEL, GLASS, TOOLS, CINEMATIC, ABOUT, DOTS, FLIP, GALLERY, SHARP, HORIZON, LOCK, HISTO }

private fun DrawScope.corners(c: Color, s: Float, sw: Float) {
    val m = s * 0.06f
    val a = s * 0.26f
    val e = s - m
    val cap = StrokeCap.Round
    drawLine(c, Offset(m, m + a), Offset(m, m), sw, cap); drawLine(c, Offset(m, m), Offset(m + a, m), sw, cap)
    drawLine(c, Offset(e - a, m), Offset(e, m), sw, cap); drawLine(c, Offset(e, m), Offset(e, m + a), sw, cap)
    drawLine(c, Offset(m, e - a), Offset(m, e), sw, cap); drawLine(c, Offset(m, e), Offset(m + a, e), sw, cap)
    drawLine(c, Offset(e - a, e), Offset(e, e), sw, cap); drawLine(c, Offset(e, e - a), Offset(e, e), sw, cap)
}

@Composable
fun Ico(k: IK, tint: Color, sz: Dp = 30.dp, label: String = "", off: Boolean = false) {
    val txt = when (k) {
        IK.CINEMATIC -> "f"
        IK.ABOUT -> "i"
        IK.HDR -> "HDR"
        else -> label
    }
    Box(Modifier.size(sz), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val sw = s * 0.08f
            val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cap = StrokeCap.Round
            fun o(x: Float, y: Float) = Offset(x * s, y * s)
            when (k) {
                IK.FLASH -> {
                    val p = Path()
                    p.moveTo(.58f * s, .05f * s); p.lineTo(.22f * s, .55f * s); p.lineTo(.47f * s, .55f * s)
                    p.lineTo(.40f * s, .95f * s); p.lineTo(.78f * s, .40f * s); p.lineTo(.52f * s, .40f * s); p.close()
                    if (off) {
                        drawPath(p, tint, style = st)
                        drawLine(tint, o(.12f, .12f), o(.9f, .9f), sw, cap)
                    } else drawPath(p, tint)
                }
                IK.LIVE -> {
                    drawCircle(tint, s * .14f, o(.5f, .5f))
                    drawCircle(tint, s * .30f, o(.5f, .5f), style = st)
                    drawArc(color = tint, startAngle = 145f, sweepAngle = 70f, useCenter = false,
                        topLeft = Offset(s * .04f, s * .04f), size = Size(s * .92f, s * .92f), style = st)
                    drawArc(color = tint, startAngle = -35f, sweepAngle = 70f, useCenter = false,
                        topLeft = Offset(s * .04f, s * .04f), size = Size(s * .92f, s * .92f), style = st)
                }
                IK.HDR -> {
                    drawRoundRect(color = tint, topLeft = o(.04f, .22f), size = Size(.92f * s, .56f * s),
                        cornerRadius = CornerRadius(.14f * s), style = st)
                    if (off) drawLine(tint, o(.1f, .9f), o(.9f, .1f), sw, cap)
                }
                IK.ASPECT, IK.QUALITY -> corners(tint, s, sw)
                IK.EIS -> {
                    corners(tint, s, sw)
                    drawCircle(tint, s * .20f, o(.5f, .5f), style = st)
                    drawCircle(tint, s * .07f, o(.5f, .5f))
                }
                IK.EXPOSURE -> {
                    drawCircle(tint, s * .44f, o(.5f, .5f), style = st)
                    drawLine(tint, o(.4f, .35f), o(.6f, .35f), sw, cap)
                    drawLine(tint, o(.5f, .25f), o(.5f, .45f), sw, cap)
                    drawLine(tint, o(.4f, .66f), o(.6f, .66f), sw, cap)
                }
                IK.GRID -> {
                    drawRoundRect(color = tint, topLeft = o(.08f, .08f), size = Size(.84f * s, .84f * s),
                        cornerRadius = CornerRadius(.1f * s), style = st)
                    drawLine(tint, o(.36f, .08f), o(.36f, .92f), sw * .7f); drawLine(tint, o(.64f, .08f), o(.64f, .92f), sw * .7f)
                    drawLine(tint, o(.08f, .36f), o(.92f, .36f), sw * .7f); drawLine(tint, o(.08f, .64f), o(.92f, .64f), sw * .7f)
                }
                IK.TIMER -> {
                    drawCircle(tint, s * .34f, o(.5f, .58f), style = st)
                    drawLine(tint, o(.4f, .1f), o(.6f, .1f), sw, cap)
                    drawLine(tint, o(.5f, .58f), o(.5f, .4f), sw, cap)
                    drawLine(tint, o(.5f, .58f), o(.62f, .58f), sw, cap)
                    if (off) drawLine(tint, o(.1f, .1f), o(.9f, .92f), sw, cap)
                }
                IK.LEVEL -> {
                    drawLine(tint, o(.06f, .5f), o(.36f, .5f), sw, cap)
                    drawLine(tint, o(.64f, .5f), o(.94f, .5f), sw, cap)
                    drawCircle(tint, s * .08f, o(.5f, .5f))
                }
                IK.GLASS -> {
                    drawCircle(tint, s * .26f, o(.38f, .5f), style = st)
                    drawCircle(tint, s * .26f, o(.62f, .5f), style = st)
                }
                IK.TOOLS -> {
                    val p = Path()
                    p.moveTo(.16f * s, .78f * s)
                    p.cubicTo(.3f * s, .1f * s, .7f * s, .95f * s, .84f * s, .22f * s)
                    drawPath(p, tint, style = st)
                    drawCircle(tint, s * .07f, o(.16f, .78f))
                    drawCircle(tint, s * .07f, o(.84f, .22f))
                }
                IK.CINEMATIC, IK.ABOUT -> drawCircle(tint, s * .44f, o(.5f, .5f), style = st)
                IK.DOTS -> for (i in 0..2) for (j in 0..2) drawCircle(tint, s * .075f, o(.2f + .3f * i, .2f + .3f * j))
                IK.FLIP -> {
                    drawArc(color = tint, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(s * .14f, s * .14f), size = Size(s * .72f, s * .72f), style = st)
                    drawArc(color = tint, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(s * .14f, s * .14f), size = Size(s * .72f, s * .72f), style = st)
                    drawLine(tint, o(.84f, .38f), o(.9f, .24f), sw, cap); drawLine(tint, o(.84f, .38f), o(.70f, .34f), sw, cap)
                    drawLine(tint, o(.16f, .62f), o(.10f, .76f), sw, cap); drawLine(tint, o(.16f, .62f), o(.30f, .66f), sw, cap)
                }
                IK.HISTO -> {
                    val hs = floatArrayOf(.35f, .6f, .85f, .5f, .7f, .3f)
                    for (i in hs.indices) {
                        val x = (.12f + i * .15f) * s
                        drawLine(tint, Offset(x, .9f * s), Offset(x, (.9f - hs[i] * .7f) * s), sw, cap)
                    }
                }
                IK.HORIZON -> {
                    drawLine(tint, o(.04f, .5f), o(.96f, .5f), sw, cap)
                    drawLine(tint, o(.5f, .22f), o(.5f, .38f), sw, cap)
                    drawLine(tint, o(.5f, .62f), o(.5f, .78f), sw, cap)
                    drawCircle(tint, s * .10f, o(.5f, .5f), style = st)
                }
                IK.LOCK -> {
                    drawRoundRect(color = tint, topLeft = o(.2f, .44f), size = Size(.6f * s, .46f * s),
                        cornerRadius = CornerRadius(.1f * s), style = st)
                    drawArc(color = tint, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(s * .3f, s * .1f), size = Size(s * .4f, s * .6f), style = st)
                    drawCircle(tint, s * .06f, o(.5f, .67f))
                }
                IK.SHARP -> {
                    val p = Path()
                    p.moveTo(.5f * s, .06f * s); p.lineTo(.95f * s, .92f * s); p.lineTo(.05f * s, .92f * s); p.close()
                    drawPath(p, tint, style = st)
                }
                IK.GALLERY -> {
                    drawRoundRect(color = tint, topLeft = o(.1f, .16f), size = Size(.8f * s, .68f * s),
                        cornerRadius = CornerRadius(.12f * s), style = st)
                    drawCircle(tint, s * .08f, o(.34f, .38f))
                    drawLine(tint, o(.14f, .78f), o(.42f, .54f), sw, cap); drawLine(tint, o(.42f, .54f), o(.86f, .8f), sw, cap)
                }
            }
        }
        if (txt.isNotEmpty()) {
            val fs = if (k == IK.CINEMATIC || k == IK.ABOUT) sz.value * 0.42f else sz.value * 0.27f
            Text(txt, color = tint, fontSize = fs.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

// ---------------- Tombol & chip ----------------
@Composable
fun RoundBtn(size: Dp, modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Glass(modifier.size(size).tap(onClick), CircleShape, content = content)
}

@Composable
fun Chip(label: String, sel: Boolean, modifier: Modifier = Modifier, h: Dp = 38.dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier.height(h).clip(shape).background(Color.Black.copy(0.25f))
            .border(1.5.dp, if (sel) Accent else Color.White.copy(0.35f), shape)
            .tap(onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, color = if (sel) Accent else Color.White, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1
        )
    }
}

// ---------------- Selector kaca yang bisa digeser ----------------
@Composable
fun SlidePill(
    labels: List<String>,
    widths: List<Dp>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
    scrollable: Boolean = false,
    textSize: TextUnit = 13.sp
) {
    val density = LocalDensity.current
    val wPx = widths.map { with(density) { it.toPx() } }
    val starts = remember(wPx) {
        var a = 0f
        wPx.map { v -> val r = a; a += v; r }
    }
    val total = wPx.sum()
    val totalDp = with(density) { total.toDp() }
    val ax = remember { Animatable(starts[selected]) }
    val aw = remember { Animatable(wPx[selected]) }
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val spec = spring<Float>(dampingRatio = 0.6f, stiffness = 300f)
    val scroll = rememberScrollState()
    val sc by animateFloatAsState(if (dragging) 1.08f else 1f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "sq")

    fun nearest(c: Float): Int = starts.indices.firstOrNull { c < starts[it] + wPx[it] } ?: (labels.size - 1)

    LaunchedEffect(selected) {
        if (!dragging) {
            launch { ax.animateTo(starts[selected], spec) }
            launch { aw.animateTo(wPx[selected], spec) }
        }
        if (scrollable) scroll.animateScrollTo((starts[selected] - 80f).toInt().coerceAtLeast(0))
    }

    val shape = RoundedCornerShape(height / 2)
    val cur = nearest(ax.value + aw.value / 2f)
    Glass((if (scrollable) modifier else modifier.width(totalDp + 10.dp)).height(height), shape) {
        Box(
            Modifier.fillMaxSize()
                .then(if (scrollable) Modifier.horizontalScroll(scroll) else Modifier)
                .padding(horizontal = 5.dp)
        ) {
            Box(
                Modifier.width(totalDp).fillMaxHeight().then(
                    if (scrollable) Modifier else Modifier.pointerInput(wPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = {
                                dragging = false
                                val idx = nearest(ax.value + aw.value / 2f)
                                onSelect(idx)
                                scope.launch {
                                    launch { ax.animateTo(starts[idx], spec) }
                                    launch { aw.animateTo(wPx[idx], spec) }
                                }
                            },
                            onDragCancel = { dragging = false },
                            onHorizontalDrag = { change, d ->
                                change.consume()
                                scope.launch { ax.snapTo((ax.value + d).coerceIn(0f, total - aw.value)) }
                            }
                        )
                    }
                )
            ) {
                Box(
                    Modifier.offset { IntOffset(ax.value.roundToInt(), 0) }
                        .width(with(density) { aw.value.toDp() }).fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .graphicsLayer { scaleX = sc; scaleY = sc }
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(0.10f))
                        .border(1.5.dp, Accent, RoundedCornerShape(50))
                )
                Row(Modifier.fillMaxHeight()) {
                    labels.forEachIndexed { i, t ->
                        Box(
                            Modifier.width(widths[i]).fillMaxHeight().tap { onSelect(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                t, fontSize = textSize, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                color = if (i == cur) Accent else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Zoom: teks polos + bulatan kaca yang meluncur ----------------
@Composable
fun ZoomRow(ratios: List<Float>, zoom: Float, onPick: (Float) -> Unit) {
    val itemW = 46.dp
    val sel = ratios.indices.minByOrNull { kotlin.math.abs(ratios[it] - zoom) } ?: 0
    val x by animateDpAsState(itemW * sel, spring(dampingRatio = 0.55f, stiffness = 300f), label = "zoom")
    fun fmt(r: Float): String = if (r < 1f) "0,6" else r.toInt().toString()
    Box(Modifier.height(46.dp)) {
        Glass(Modifier.offset(x = x + 3.dp, y = 3.dp).size(40.dp), CircleShape) {}
        Row {
            ratios.forEachIndexed { i, r ->
                Box(Modifier.width(itemW).fillMaxHeight().tap { onPick(r) }, contentAlignment = Alignment.Center) {
                    Text(
                        fmt(r) + if (i == sel) "×" else "", color = Color.White,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
