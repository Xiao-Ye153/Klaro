package com.hidaka.klaro

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Tile(val title: String, val value: String, val on: Boolean, val onClick: () -> Unit)

@SuppressLint("MissingPermission")
@Composable
fun KlaroScreen() {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val main = ContextCompat.getMainExecutor(ctx)
    val bg = remember { Executors.newSingleThreadExecutor() }
    val hasAudio = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    var lens by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var mode by remember { mutableStateOf(Mode.PHOTO) }
    var flash by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var grid by remember { mutableStateOf(false) }
    var levelOn by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(Panel.NONE) }
    var evIndex by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var asp by remember { mutableStateOf(Asp.A34) }
    var qual by remember { mutableStateOf(Qual.FHD) }
    var eis by remember { mutableStateOf(false) }
    var timer by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var glassLv by remember { mutableStateOf(GlassLv.NORMAL) }
    var live by remember { mutableStateOf(false) }
    var ext by remember { mutableStateOf(Ext.OFF) }
    var availExt by remember { mutableStateOf(setOf<Int>()) }
    var liveActive by remember { mutableStateOf(false) }
    var nativeBokeh by remember { mutableStateOf(false) }
    var filt by remember { mutableStateOf(Filt.STANDAR) }
    var cinematic by remember { mutableStateOf(false) }
    var fNum by remember { mutableFloatStateOf(2.8f) }
    var man by remember { mutableStateOf(Manual()) }
    var wm by remember { mutableStateOf(loadWm(ctx)) }
    val autoText = remember {
        "Shot on ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} • Klaro"
    }
    val eisOn = eis || cinematic
    val roll by rememberRoll(levelOn)

    fun toast(s: String) = main.execute { Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show() }

    val imageCapture = remember(qual) {
        val rs = ResolutionSelector.Builder().setResolutionStrategy(
            ResolutionStrategy(qual.photo, ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
        ).build()
        ImageCapture.Builder().setResolutionSelector(rs).setCaptureMode(
            if (qual == Qual.MAX) ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            else ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        ).build()
    }
    val videoCapture = remember(qual, eisOn) {
        val rec = Recorder.Builder().setQualitySelector(
            QualitySelector.from(qual.v, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))
        ).build()
        VideoCapture.Builder(rec).setVideoStabilizationEnabled(eisOn).build()
    }
    val previewView = remember {
        PreviewView(ctx).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Filter live di preview
    LaunchedEffect(filt, cinematic) {
        val m = (if (cinematic) Filt.SINEMA else filt).matrix
        previewView.setLayerType(
            View.LAYER_TYPE_HARDWARE,
            if (m == null) null else Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(m)) }
        )
    }

    // Bind kamera
    DisposableEffect(lens, mode, ext, live, imageCapture, videoCapture) {
        val pf = ProcessCameraProvider.getInstance(ctx)
        pf.addListener({
            val provider = pf.get()
            val ef = ExtensionsManager.getInstanceAsync(ctx, provider)
            ef.addListener({
                val em = try { ef.get() } catch (e: Exception) { null }
                val base = CameraSelector.Builder().requireLensFacing(lens).build()
                fun avail(m: Int): Boolean =
                    em != null && m >= 0 && runCatching { em.isExtensionAvailable(base, m) }.getOrDefault(false)
                availExt = listOf(ExtensionMode.HDR, ExtensionMode.NIGHT, ExtensionMode.BOKEH)
                    .filter { avail(it) }.toSet()
                val want: Int = when (mode) {
                    Mode.PHOTO -> ext.mode
                    Mode.PORTRAIT -> ExtensionMode.BOKEH
                    Mode.VIDEO -> -1
                }
                val useExt = avail(want)
                val selector = if (useExt) em!!.getExtensionEnabledCameraSelector(base, want) else base
                nativeBokeh = useExt && want == ExtensionMode.BOKEH
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val sets: List<List<UseCase>> = when {
                    mode == Mode.VIDEO -> listOf(listOf(preview, videoCapture))
                    live && !useExt -> listOf(listOf(preview, imageCapture, videoCapture), listOf(preview, imageCapture))
                    else -> listOf(listOf(preview, imageCapture))
                }
                var cam: Camera? = null
                var used: List<UseCase> = emptyList()
                for (s in sets) {
                    try {
                        provider.unbindAll()
                        cam = provider.bindToLifecycle(owner, selector, *s.toTypedArray())
                        used = s
                        break
                    } catch (e: Exception) { }
                }
                camera = cam
                liveActive = used.contains(videoCapture) && mode != Mode.VIDEO
                zoom = 1f
                evIndex = 0f
            }, main)
        }, main)
        onDispose { }
    }

    LaunchedEffect(flash, imageCapture) { imageCapture.flashMode = flash }
    LaunchedEffect(camera, mode, flash) {
        camera?.cameraControl?.enableTorch(mode == Mode.VIDEO && flash == ImageCapture.FLASH_MODE_ON)
    }
    val caps = remember(camera) { readCaps(camera) }
    LaunchedEffect(camera, man, cinematic) { camera?.let { applyManual(it, man, caps, cinematic) } }

    // ---------- Aksi ----------
    fun capture() {
        val ar = asp.r
        val f = filt
        val w = wm
        val mir = lens == CameraSelector.LENS_FACING_FRONT
        val blur = if (mode == Mode.PORTRAIT && !nativeBokeh)
            (1f - (fNum - 1.4f) / 14.6f).coerceIn(0f, 1f) else 0f
        val withLive = liveActive && mode != Mode.VIDEO
        val lock = Any()
        var jpeg: ByteArray? = null
        var mp4: File? = null
        var mp4Done = !withLive
        var saved = false

        fun tryFinish() {
            synchronized(lock) {
                val j = jpeg
                if (j != null && mp4Done && !saved) {
                    saved = true
                    val vf = mp4
                    bg.execute {
                        val ok = ImageProcessor.save(ctx, j, vf)
                        vf?.delete()
                        toast(if (ok) (if (vf != null) "Live Photo tersimpan" else "Foto tersimpan") else "Gagal menyimpan")
                    }
                }
            }
        }

        if (withLive) {
            val f2 = File(ctx.cacheDir, "live_${stamp()}.mp4")
            var pr = videoCapture.output.prepareRecording(ctx, FileOutputOptions.Builder(f2).build())
            if (hasAudio) pr = pr.withAudioEnabled()
            val rec = pr.start(main) { ev ->
                if (ev is VideoRecordEvent.Finalize) {
                    if (!ev.hasError()) mp4 = f2
                    mp4Done = true
                    tryFinish()
                }
            }
            scope.launch { delay(1500); rec.stop() }
        }

        imageCapture.takePicture(bg, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val out = ImageProcessor.process(
                        image.toBitmap(), image.imageInfo.rotationDegrees, mir, ar, f, blur, w, autoText
                    )
                    val bytes = ImageProcessor.jpeg(out)
                    out.recycle()
                    synchronized(lock) { jpeg = bytes }
                    tryFinish()
                } catch (e: Throwable) {
                    toast("Gagal: ${e.message}")
                } finally {
                    image.close()
                }
            }

            override fun onError(e: ImageCaptureException) {
                toast("Gagal: ${e.message}")
            }
        })
    }

    fun startRecord() {
        val cv = ContentValues()
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "Klaro_${stamp()}")
        if (Build.VERSION.SDK_INT >= 29) cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Klaro")
        val opts = MediaStoreOutputOptions.Builder(
            ctx.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(cv).build()
        var pr = videoCapture.output.prepareRecording(ctx, opts)
        if (hasAudio) pr = pr.withAudioEnabled()
        recording = pr.start(main) { ev ->
            if (ev is VideoRecordEvent.Finalize) {
                toast(if (ev.hasError()) "Video gagal" else "Video tersimpan")
            }
        }
    }

    fun onShutter() {
        val active = recording
        if (active != null) { active.stop(); recording = null; return }
        val action = { if (mode == Mode.VIDEO) startRecord() else capture() }
        if (timer > 0) {
            scope.launch {
                for (i in timer downTo 1) { countdown = i; delay(1000) }
                countdown = 0
                action()
            }
        } else action()
    }

    // ---------- Data turunan ----------
    val zs = camera?.cameraInfo?.zoomState?.value
    val ratios = listOf(0.6f, 1f, 2f, 5f).filter {
        it == 1f || (zs != null && it >= zs.minZoomRatio && it <= zs.maxZoomRatio)
    }
    val evState = camera?.cameraInfo?.exposureState
    val evRange = evState?.exposureCompensationRange
    val evStep = evState?.exposureCompensationStep?.toFloat() ?: 0f
    val flashLabel = when (flash) {
        ImageCapture.FLASH_MODE_ON -> "ON"
        ImageCapture.FLASH_MODE_AUTO -> "AUTO"
        else -> "OFF"
    }
    fun cycleFlash() {
        flash = when (flash) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            else -> ImageCapture.FLASH_MODE_OFF
        }
    }

    val tiles = listOf(
        Tile("FLASH", flashLabel, flash != ImageCapture.FLASH_MODE_OFF) { cycleFlash() },
        Tile("EIS", if (eisOn) "ON" else "OFF", eisOn) { eis = !eis },
        Tile("ASPECT", asp.label, true) { asp = Asp.values()[(asp.ordinal + 1) % Asp.values().size] },
        Tile("QUALITY", qual.label, true) { qual = Qual.values()[(qual.ordinal + 1) % Qual.values().size] },
        Tile("EXPOSURE", "%+.1f".format(evIndex * evStep), evIndex != 0f) { panel = Panel.EV },
        Tile("GRID", if (grid) "ON" else "OFF", grid) { grid = !grid },
        Tile("TIMER", if (timer == 0) "OFF" else "${timer}s", timer > 0) {
            timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 }
        },
        Tile("LEVEL", if (levelOn) "ON" else "OFF", levelOn) { levelOn = !levelOn },
        Tile("GLASS", glassLv.label, true) { glassLv = GlassLv.values()[(glassLv.ordinal + 1) % GlassLv.values().size] },
        Tile("TOOLS", if (man.auto) "AUTO" else "MANUAL", !man.auto) { panel = Panel.TOOLS },
        Tile("CINEMATIC", if (cinematic) "ON" else "OFF", cinematic) {
            cinematic = !cinematic
            if (cinematic) mode = Mode.VIDEO
        },
        Tile("WATERMARK", wm.style.label, wm.style != WmStyle.OFF) { panel = Panel.WATERMARK },
        Tile("ABOUT", "v0.2", false) { panel = Panel.ABOUT }
    )
    val tall = panel == Panel.TOOLS || panel == Panel.WATERMARK

    CompositionLocalProvider(LocalGlass provides glassLv.k) {
        Box(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {

            // Preview
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 72.dp)
                    .fillMaxWidth().aspectRatio(asp.r)
                    .clip(RoundedCornerShape(28.dp))
                    .pointerInput(camera) {
                        detectTapGestures { o ->
                            panel = Panel.NONE
                            camera?.let {
                                val p = previewView.meteringPointFactory.createPoint(o.x, o.y)
                                it.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(p).build())
                            }
                        }
                    }
            ) {
                AndroidView({ previewView }, Modifier.fillMaxSize())
                if (grid) Canvas(Modifier.fillMaxSize()) {
                    val c = Color.White.copy(0.35f)
                    for (i in 1..2) {
                        drawLine(c, Offset(size.width * i / 3, 0f), Offset(size.width * i / 3, size.height), 2f)
                        drawLine(c, Offset(0f, size.height * i / 3), Offset(size.width, size.height * i / 3), 2f)
                    }
                }
                if (levelOn) Canvas(Modifier.fillMaxSize()) {
                    val flat = abs(roll) < 1.5f
                    rotate(-roll) {
                        drawLine(
                            if (flat) AccentA else Color.White,
                            Offset(size.width * 0.3f, size.height / 2), Offset(size.width * 0.7f, size.height / 2), 4f
                        )
                    }
                    drawLine(
                        Color.White.copy(0.5f),
                        Offset(size.width * 0.44f, size.height / 2), Offset(size.width * 0.56f, size.height / 2), 2f
                    )
                }
                if (cinematic) Canvas(Modifier.fillMaxSize()) {
                    val bar = ((size.height - size.width / 2.39f) / 2f).coerceAtLeast(0f)
                    drawRect(Color.Black, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, bar))
                    drawRect(Color.Black, Offset(0f, size.height - bar), androidx.compose.ui.geometry.Size(size.width, bar))
                }
                if (countdown > 0) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("$countdown", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Top pills
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pill("FLASH $flashLabel", flash != ImageCapture.FLASH_MODE_OFF) { cycleFlash() }
                Pill(if (live) "LIVE ON" else "LIVE", live) { live = !live }
                Pill(if (availExt.isEmpty() && ext == Ext.OFF) "HDR -" else ext.label, ext != Ext.OFF) {
                    val opts = listOf(Ext.OFF) + listOf(Ext.HDR, Ext.NIGHT).filter { availExt.contains(it.mode) }
                    if (opts.size == 1) toast("HDR/Night bawaan HP tidak tersedia")
                    else ext = opts[(opts.indexOf(ext) + 1) % opts.size]
                }
                Pill(asp.label, false) { asp = Asp.values()[(asp.ordinal + 1) % Asp.values().size] }
            }

            // Bottom stack
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (panel) {
                    Panel.MENU -> Glass(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp), RoundedCornerShape(28.dp)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tiles.chunked(4).forEach { rowTiles ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowTiles.forEach { t -> TileView(t) }
                                    repeat(4 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    Panel.EV -> Glass(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp), RoundedCornerShape(26.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            if (evRange != null && evRange.upper != 0) {
                                Lbl("EXPOSURE", "%+.1f EV".format(evIndex * evStep))
                                GSlider(evIndex, evRange.lower.toFloat()..evRange.upper.toFloat()) {
                                    evIndex = it
                                    camera?.cameraControl?.setExposureCompensationIndex(it.roundToInt())
                                }
                            } else {
                                Text("Exposure tidak didukung", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                    Panel.TOOLS -> ToolsPanel(caps, man, { man = it }) { panel = Panel.NONE }
                    Panel.WATERMARK -> WatermarkPanel(wm, { wm = it; saveWm(ctx, it) }) { panel = Panel.NONE }
                    Panel.ABOUT -> Glass(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp), RoundedCornerShape(26.dp)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Klaro v0.2", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Kamera liquid glass. Dibuat oleh Hidaka. Fitur yang tampil menyesuaikan kemampuan HP.",
                                color = Color.White.copy(0.75f), fontSize = 12.sp
                            )
                        }
                    }
                    Panel.NONE -> {}
                }

                if (!tall) {
                    // Zoom
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        ratios.forEachIndexed { i, r ->
                            val sel = abs(zoom - r) < 0.01f
                            val lift = abs(i - (ratios.size - 1) / 2f) * 8
                            Glass(
                                Modifier.offset(y = lift.dp).size(if (sel) 46.dp else 38.dp).clickable {
                                    zoom = r
                                    camera?.cameraControl?.setZoomRatio(r)
                                },
                                CircleShape, tint = if (sel) AccentA else Color.White
                            ) {
                                Text(
                                    (if (r % 1f == 0f) r.toInt().toString() else r.toString()) + "x",
                                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }

                    // Aperture (portrait)
                    if (mode == Mode.PORTRAIT) {
                        Glass(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp), RoundedCornerShape(22.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                if (nativeBokeh) {
                                    Text("BOKEH BAWAAN HP AKTIF", color = AccentA, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Lbl("DEPTH (software)", "f/%.1f".format(fNum))
                                    GSlider(fNum, 1.4f..16f) { fNum = it }
                                }
                            }
                        }
                    }

                    // Filter strip
                    Glass(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp), RoundedCornerShape(22.dp)
                    ) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Filt.values().forEach { f ->
                                val s = f == filt
                                Box(
                                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp))
                                        .then(if (s) Modifier.background(AccentBrush) else Modifier)
                                        .clickable { filt = f }.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        f.label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                        color = if (s) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }

                    ModeSwitch(mode) {
                        if (recording == null) {
                            mode = it
                            if (it != Mode.VIDEO) cinematic = false
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Glass(
                            Modifier.size(56.dp).clickable {
                                panel = if (panel == Panel.MENU) Panel.NONE else Panel.MENU
                            },
                            CircleShape, tint = if (panel == Panel.MENU) AccentA else Color.White
                        ) {
                            Text("MENU", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center))
                        }
                        Shutter(mode == Mode.VIDEO, recording != null, ::onShutter)
                        Glass(
                            Modifier.size(56.dp).clickable {
                                lens = if (lens == CameraSelector.LENS_FACING_BACK)
                                    CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                            },
                            CircleShape
                        ) {
                            Text("FLIP", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.TileView(t: Tile) {
    Glass(
        Modifier.weight(1f).height(62.dp).clickable(onClick = t.onClick),
        RoundedCornerShape(18.dp), tint = if (t.on) AccentA else Color.White
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(t.value, color = AccentA, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ModeSwitch(mode: Mode, onSelect: (Mode) -> Unit) {
    val w = 92.dp
    val x by animateDpAsState(w * mode.ordinal, label = "mode")
    Glass(Modifier.width(w * 3 + 8.dp).height(40.dp), RoundedCornerShape(20.dp)) {
        Box(
            Modifier.offset(x = x + 4.dp).padding(vertical = 4.dp).width(w).fillMaxHeight()
                .clip(RoundedCornerShape(16.dp)).background(AccentBrush)
        )
        Row(Modifier.padding(horizontal = 4.dp)) {
            Mode.values().forEach { m ->
                Box(
                    Modifier.width(w).fillMaxHeight().clickable { onSelect(m) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        m.label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = if (mode == m) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun Shutter(video: Boolean, recording: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(84.dp).border(3.dp, AccentBrush, CircleShape).padding(7.dp)
            .clip(CircleShape).background(Color.White.copy(0.12f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val inner = if (recording) 28.dp else 62.dp
        Box(
            Modifier.size(inner)
                .clip(if (recording) RoundedCornerShape(8.dp) else CircleShape)
                .background(if (video) Color(0xFFFF4D6D) else Color.White)
        )
    }
}
