package com.hidaka.klaro

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.View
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
import android.util.Log
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class MTile(val title: String, val ik: IK, val label: String, val off: Boolean, val on: Boolean, val onClick: () -> Unit)

@OptIn(ExperimentalAnimationApi::class)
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
    var toolsTab by remember { mutableIntStateOf(0) }
    var evIndex by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var asp by remember { mutableStateOf(Asp.FULL) }
    var fullRatio by remember { mutableFloatStateOf(0.5f) }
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
    var aiDepth by remember { mutableStateOf(true) }
    var sharp by remember { mutableStateOf(Sharp.MID) }
    var hdrBusy by remember { mutableStateOf(false) }
    var man by remember { mutableStateOf(Manual()) }
    var wm by remember { mutableStateOf(loadWm(ctx)) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var lastVideo by remember { mutableStateOf(false) }
    var lastThumb by remember { mutableStateOf<ImageBitmap?>(null) }
    val autoText = remember {
        "Shot on ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} • Klaro"
    }
    val eisOn = eis || cinematic
    val rollState = rememberRoll(levelOn)

    fun toast(s: String) = main.execute {
        toastMsg = s
        scope.launch { delay(2200); if (toastMsg == s) toastMsg = null }
    }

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

    LaunchedEffect(filt, cinematic) {
        val m = (if (cinematic) Filt.SINEMA else filt).matrix
        previewView.setLayerType(
            View.LAYER_TYPE_HARDWARE,
            if (m == null) null else Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(m)) }
        )
    }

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
                    } catch (e: Exception) {
                        Log.e("Klaro", "bind gagal (${s.size} use case): ${e.message}", e)
                    }
                }
                camera = cam
                liveActive = used.contains(videoCapture) && mode != Mode.VIDEO
                if (live && mode != Mode.VIDEO && !liveActive) {
                    toast(if (useExt) "Live mati: tidak bisa bareng HDR/Night bawaan"
                          else "Live tidak didukung kombinasi kamera HP ini")
                }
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
    fun afterSave(res: Saved?, th: Bitmap?) {
        if (res != null) {
            lastUri = res.uri
            lastVideo = false
            if (th != null) lastThumb = th.asImageBitmap()
            toast("Photo saved: " + res.name)
        } else toast("Gagal menyimpan")
    }

    suspend fun grab(): Pair<Bitmap, Int> = suspendCancellableCoroutine { cont ->
        imageCapture.takePicture(bg, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                var res: Pair<Bitmap, Int>? = null
                var err: Throwable? = null
                try { res = Pair(image.toBitmap(), image.imageInfo.rotationDegrees) }
                catch (e: Throwable) { err = e }
                finally { image.close() }
                val r = res
                if (r != null) cont.resume(r)
                else cont.resumeWithException(err ?: IllegalStateException("frame kosong"))
            }
            override fun onError(e: ImageCaptureException) { cont.resumeWithException(e) }
        })
    }

    /** HDR software: 3 foto (EV rendah, normal, tinggi) lalu digabung. */
    fun captureHdr(ar: Float, f: Filt, w: Watermark, mir: Boolean, shp: Float) {
        val cam = camera ?: return
        val es = cam.cameraInfo.exposureState
        val rng = es.exposureCompensationRange
        val step = es.exposureCompensationStep.toFloat()
        if (rng.upper == 0 || step <= 0f) { toast("HDR: HP ini mengunci EV, bracketing tidak bisa"); return }
        val base = evIndex.roundToInt()
        val d = (2f / step).roundToInt().coerceAtLeast(1)
        val idxs = listOf((base - d).coerceIn(rng.lower, rng.upper), base, (base + d).coerceIn(rng.lower, rng.upper))
        hdrBusy = true
        toast("HDR… tahan HP")
        scope.launch {
            val frames = ArrayList<Bitmap>()
            var rot = 0
            try {
                for (idx in idxs) {
                    cam.cameraControl.setExposureCompensationIndex(idx).awaitOn(main)
                    delay(400)
                    val (bmp, r) = grab()
                    frames += bmp
                    rot = r
                }
                val result = withContext(Dispatchers.Default) {
                    val fused = Hdr.fuse(frames)
                    val out = ImageProcessor.process(fused, rot, mir, ar, f, 0f, w, autoText, shp, false)
                    val th = ImageProcessor.thumb(out)
                    Pair(ImageProcessor.save(ctx, ImageProcessor.jpeg(out), null), th)
                }
                afterSave(result.first, result.second)
            } catch (e: Throwable) {
                Log.e("Klaro", "HDR gagal", e)
                toast("HDR gagal: ${e.message}")
            } finally {
                runCatching { cam.cameraControl.setExposureCompensationIndex(base) }
                hdrBusy = false
            }
        }
    }

    fun capture() {
        val ar = if (asp == Asp.FULL) fullRatio else asp.r
        val f = filt
        val w = wm
        val mir = lens == CameraSelector.LENS_FACING_FRONT
        val shp = sharp.k
        val softHdr = mode == Mode.PHOTO && ext == Ext.HDR && !availExt.contains(ExtensionMode.HDR)
        if (softHdr) { captureHdr(ar, f, w, mir, shp); return }
        val aiPortrait = mode == Mode.PORTRAIT && !nativeBokeh && aiDepth
        val blur = if (mode == Mode.PORTRAIT && !nativeBokeh)
            (1f - (fNum - 1.4f) / 14.6f).coerceIn(0f, 1f) else 0f
        val withLive = liveActive && mode != Mode.VIDEO
        val lock = Any()
        var jpeg: ByteArray? = null
        var thumb: Bitmap? = null
        var mp4: File? = null
        var mp4Done = !withLive
        var saved = false

        fun tryFinish() {
            synchronized(lock) {
                val j = jpeg
                if (j != null && mp4Done && !saved) {
                    saved = true
                    val vf = mp4
                    val th = thumb
                    bg.execute {
                        val res = ImageProcessor.save(ctx, j, vf)
                        vf?.delete()
                        if (res != null) {
                            main.execute {
                                lastUri = res.uri
                                lastVideo = false
                                if (th != null) lastThumb = th.asImageBitmap()
                            }
                            toast((if (res.live) "Live Photo" else "Photo") + " saved: " + res.name)
                        } else toast("Gagal menyimpan")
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
                        image.toBitmap(), image.imageInfo.rotationDegrees, mir, ar, f, blur, w, autoText, shp, aiPortrait
                    )
                    val th = ImageProcessor.thumb(out)
                    val bytes = ImageProcessor.jpeg(out)
                    synchronized(lock) { jpeg = bytes; thumb = th }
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
                if (ev.hasError()) toast("Video gagal") else {
                    lastUri = ev.outputResults.outputUri
                    lastVideo = true
                    toast("Video saved")
                }
            }
        }
    }

    fun onShutter() {
        if (hdrBusy) return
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

    fun openLast() {
        try {
            val u = lastUri
            val i = if (u != null)
                Intent(Intent.ACTION_VIEW).setDataAndType(u, if (lastVideo) "video/*" else "image/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            else Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            ctx.startActivity(i)
        } catch (e: Exception) { toast("Galeri tidak bisa dibuka") }
    }

    // ---------- Data turunan ----------
    val zs = camera?.cameraInfo?.zoomState?.value
    val ratios = listOf(0.6f, 1f, 2f, 3f, 5f).filter {
        it == 1f || (zs != null && it >= zs.minZoomRatio && it <= zs.maxZoomRatio)
    }
    val evState = camera?.cameraInfo?.exposureState
    val evRange = evState?.exposureCompensationRange
    val evStep = evState?.exposureCompensationStep?.toFloat() ?: 0f
    fun cycleFlash() {
        flash = when (flash) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            else -> ImageCapture.FLASH_MODE_OFF
        }
    }
    fun cycleAsp() { asp = Asp.values()[(asp.ordinal + 1) % Asp.values().size] }
    fun cycleQual() { qual = Qual.values()[(qual.ordinal + 1) % Qual.values().size] }
    fun cycleExt() {
        val opts = listOf(Ext.OFF, Ext.HDR) + listOf(Ext.NIGHT).filter { availExt.contains(it.mode) }
        ext = opts[(opts.indexOf(ext) + 1) % opts.size]
        toast(
            when (ext) {
                Ext.HDR -> if (availExt.contains(ExtensionMode.HDR)) "HDR bawaan HP aktif"
                           else "HDR software aktif (3 foto digabung, tahan HP stabil)"
                Ext.NIGHT -> "Night bawaan HP aktif"
                Ext.OFF -> "HDR mati"
            }
        )
    }
    fun cycleSharp() { sharp = Sharp.values()[(sharp.ordinal + 1) % Sharp.values().size] }

    val tiles = listOf(
        MTile("FLASH", IK.FLASH, "", flash == ImageCapture.FLASH_MODE_OFF, flash != ImageCapture.FLASH_MODE_OFF) { cycleFlash() },
        MTile("EIS", IK.EIS, "", false, eisOn) { eis = !eis },
        MTile("ASPECT", IK.ASPECT, asp.label, false, asp != Asp.FULL) { cycleAsp() },
        MTile("QUALITY", IK.QUALITY, qual.label, false, true) { cycleQual() },
        MTile("EXPOSURE", IK.EXPOSURE, "", false, evIndex != 0f) { panel = Panel.EV },
        MTile("GRID", IK.GRID, "", false, grid) { grid = !grid },
        MTile("TIMER", IK.TIMER, "", timer == 0, timer > 0) {
            timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 }
        },
        MTile("LEVEL", IK.LEVEL, "", false, levelOn) { levelOn = !levelOn },
        MTile("GLASS", IK.GLASS, "", false, glassLv != GlassLv.NORMAL) {
            glassLv = GlassLv.values()[(glassLv.ordinal + 1) % GlassLv.values().size]
        },
        MTile("TOOLS", IK.TOOLS, "", false, !man.auto || wm.style != WmStyle.OFF) { panel = Panel.TOOLS },
        MTile("CINEMATIC", IK.CINEMATIC, "", false, cinematic) {
            cinematic = !cinematic
            if (cinematic) mode = Mode.VIDEO
        },
        MTile("ABOUT", IK.ABOUT, "", false, false) { panel = Panel.ABOUT }
    )

    val modeOrder = listOf(Mode.VIDEO, Mode.PHOTO, Mode.PORTRAIT)
    val full = asp == Asp.FULL

    CompositionLocalProvider(LocalGlass provides glassLv.k) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .onSizeChanged { if (it.height > 0) fullRatio = it.width.toFloat() / it.height }
        ) {
            // ---------- Preview (full layar) ----------
            Box(
                (if (full) Modifier.fillMaxSize()
                else Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 76.dp)
                    .fillMaxWidth().aspectRatio(asp.r))
                    .clip(RoundedCornerShape(if (full) 0.dp else 24.dp))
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
                    val roll = rollState.value
                    val flat = abs(roll) < 1.5f
                    rotate(-roll) {
                        drawLine(
                            if (flat) Yellow else Color.White,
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

            // Scrim atas & bawah biar kontrol terbaca
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(150.dp)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(0.5f), Color.Transparent)))
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(380.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.6f))))
            )

            // ---------- Ikon atas (tanpa pill, seperti referensi) ----------
            Row(
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopIcon(IK.FLASH, flash != ImageCapture.FLASH_MODE_OFF, off = flash == ImageCapture.FLASH_MODE_OFF) { cycleFlash() }
                if (mode == Mode.VIDEO) {
                    TopIcon(IK.EIS, eisOn) { eis = !eis }
                    TopIcon(IK.QUALITY, true, label = qual.label) { cycleQual() }
                } else {
                    TopIcon(IK.LIVE, live) { live = !live }
                    TopIcon(IK.HDR, ext != Ext.OFF, off = ext == Ext.OFF) { cycleExt() }
                }
                TopIcon(IK.ASPECT, asp != Asp.FULL, label = asp.label) { cycleAsp() }
                if (mode != Mode.VIDEO) TopIcon(IK.SHARP, sharp != Sharp.OFF, label = sharp.label) { cycleSharp() }
            }
            if (live && mode != Mode.VIDEO) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 68.dp)) {
                    Glass(Modifier.height(34.dp), RoundedCornerShape(17.dp)) {
                        Text(
                            "●  LIVE", color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            // ---------- Tumpukan bawah ----------
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val tm = toastMsg
                if (tm != null) {
                    Glass(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), RoundedCornerShape(22.dp)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ico(IK.GALLERY, Color.White, 22.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(tm, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (mode == Mode.PORTRAIT) {
                    Glass(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), RoundedCornerShape(26.dp)) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (nativeBokeh) {
                                Text("BOKEH BAWAAN HP AKTIF", color = Yellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("f/%.1f".format(fNum), color = Yellow, fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                    Chip("AI", aiDepth, h = 32.dp) { aiDepth = true; fNum = 2.8f }
                                    Spacer(Modifier.width(8.dp))
                                    Chip("DEPTH", !aiDepth, h = 32.dp) { aiDepth = false }
                                }
                                GSlider(fNum, 1.4f..16f) { fNum = it; aiDepth = false }
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = panel,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 5 }) togetherWith
                            fadeOut(tween(120))
                    },
                    label = "panel"
                ) { p ->
                    when (p) {
                        Panel.NONE -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ZoomRow(ratios, zoom) { r ->
                                zoom = r
                                camera?.cameraControl?.setZoomRatio(r)
                            }
                            Spacer(Modifier.height(8.dp))
                            val fw = remember { Filt.values().map { (it.label.length * 8.4f + 30f).dp } }
                            SlidePill(
                                Filt.values().map { it.label }, fw, filt.ordinal,
                                { filt = Filt.values()[it] },
                                Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                                height = 42.dp, scrollable = true
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.fillMaxWidth().height(86.dp)) {
                                Shutter(mode == Mode.VIDEO, recording != null, Modifier.align(Alignment.Center), ::onShutter)
                                RoundBtn(50.dp, Modifier.align(Alignment.CenterEnd).padding(end = 34.dp),
                                    onClick = { panel = Panel.MENU }) {
                                    Box(Modifier.align(Alignment.Center)) { Ico(IK.DOTS, Color.White, 24.dp) }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RoundBtn(46.dp, onClick = { openLast() }) {
                                    val th = lastThumb
                                    if (th != null) Image(
                                        th, null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop
                                    ) else Box(Modifier.align(Alignment.Center)) { Ico(IK.GALLERY, Color.White, 22.dp) }
                                }
                                SlidePill(
                                    modeOrder.map { it.label }, listOf(64.dp, 64.dp, 72.dp),
                                    modeOrder.indexOf(mode),
                                    {
                                        if (recording == null) {
                                            mode = modeOrder[it]
                                            if (mode != Mode.VIDEO) cinematic = false
                                        }
                                    },
                                    height = 44.dp, textSize = 12.sp
                                )
                                RoundBtn(46.dp, onClick = {
                                    lens = if (lens == CameraSelector.LENS_FACING_BACK)
                                        CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                                }) { Box(Modifier.align(Alignment.Center)) { Ico(IK.FLIP, Color.White, 24.dp) } }
                            }
                        }

                        Panel.MENU -> Glass(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp), RoundedCornerShape(38.dp)
                        ) {
                            Column(Modifier.padding(vertical = 20.dp, horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                tiles.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth()) {
                                        row.forEach { t -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { MenuTile(t) } }
                                    }
                                }
                            }
                        }

                        Panel.EV -> Glass(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp), RoundedCornerShape(38.dp)
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Back { panel = Panel.MENU }
                                    Text("EXPOSURE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp, modifier = Modifier.weight(1f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    Text("RESET", color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.tap {
                                            evIndex = 0f
                                            camera?.cameraControl?.setExposureCompensationIndex(0)
                                        })
                                }
                                if (evRange != null && evRange.upper != 0) {
                                    Text("%+.1f EV".format(evIndex * evStep), color = Color.White, fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
                                    GSlider(evIndex, evRange.lower.toFloat()..evRange.upper.toFloat()) {
                                        evIndex = it
                                        camera?.cameraControl?.setExposureCompensationIndex(it.roundToInt())
                                    }
                                } else {
                                    Text("Exposure tidak didukung", color = Color.White, fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 18.dp))
                                }
                            }
                        }

                        Panel.TOOLS, Panel.WATERMARK -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SlidePill(
                                listOf("MANUAL", "WATERMARK"), listOf(110.dp, 130.dp), toolsTab,
                                { toolsTab = it }, height = 42.dp, textSize = 12.sp
                            )
                            if (toolsTab == 0) ToolsPanel(caps, man, { man = it }) { panel = Panel.MENU }
                            else WatermarkPanel(wm, { wm = it; saveWm(ctx, it) }) { panel = Panel.MENU }
                        }

                        Panel.ABOUT -> Glass(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp), RoundedCornerShape(38.dp)
                        ) {
                            Column(Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Back { panel = Panel.MENU }
                                    Spacer(Modifier.width(12.dp))
                                    Text("Klaro v0.3", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(
                                    "Kamera liquid glass dibuat oleh Hidaka. Fitur yang tampil menyesuaikan kemampuan HP.",
                                    color = Color.White.copy(0.75f), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopIcon(k: IK, on: Boolean, label: String = "", off: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(46.dp).tap(onClick), contentAlignment = Alignment.Center) {
        Ico(k, if (on) Yellow else Color.White, 30.dp, label, off)
    }
}

@Composable
private fun MenuTile(t: MTile) {
    val c = if (t.on) Yellow else Color.White
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.tap(t.onClick)) {
        Box(
            Modifier.size(62.dp).clip(CircleShape).background(Color.Black.copy(0.28f))
                .border(if (t.on) 2.dp else 1.dp, if (t.on) Yellow else Color.White.copy(0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Ico(t.ik, c, 28.dp, t.label, t.off) }
        Spacer(Modifier.height(6.dp))
        Text(t.title, color = c, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun Shutter(video: Boolean, recording: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "shutter")
    Glass(
        modifier.size(82.dp).graphicsLayer { scaleX = sc; scaleY = sc }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { pressed = true; tryAwaitRelease(); pressed = false }, onTap = { onClick() })
            },
        CircleShape
    ) {
        Box(
            Modifier.align(Alignment.Center).size(if (recording) 30.dp else 62.dp)
                .clip(if (recording) RoundedCornerShape(8.dp) else CircleShape)
                .background(if (video) Color(0xFFFF4D4D) else Color.White)
        )
    }
}
