package com.hidaka.klaro

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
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
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import android.util.Log
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    var asp by remember { mutableStateOf(Asp.A34) }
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
    var horizon by remember { mutableStateOf(false) }
    var histo by remember { mutableStateOf(false) }
    var peak by remember { mutableStateOf(false) }
    var logOn by remember { mutableStateOf(false) }
    var lapseOn by remember { mutableStateOf(false) }
    var lapseCount by remember { mutableIntStateOf(0) }
    var lapseSec by remember { mutableIntStateOf(2) }
    var lapseJob by remember { mutableStateOf<Job?>(null) }
    var lapseDir by remember { mutableStateOf<File?>(null) }
    var lock by remember { mutableStateOf(false) }
    var lockedOnce by remember { mutableStateOf(false) }
    var zMin by remember { mutableFloatStateOf(1f) }
    var zMax by remember { mutableFloatStateOf(1f) }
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
    val cinematic = mode == Mode.CINEMATIC
    val isVideo = mode == Mode.VIDEO || mode == Mode.CINEMATIC
    // Rasio sensor harus sama dengan kotak preview, kalau tidak PreviewView memotong tengah = terlihat zoom 2x
    val ratio169 = isVideo || asp == Asp.FULL || asp == Asp.A916 || asp == Asp.A169
    val eisOn = eis || cinematic
    val rollState = rememberRoll(levelOn || horizon)

    fun toast(s: String) = main.execute {
        toastMsg = s
        scope.launch { delay(2200); if (toastMsg == s) toastMsg = null }
    }

    val imageCapture = remember(qual, ratio169) {
        val sz = if (ratio169) android.util.Size(qual.photo.width, qual.photo.width * 9 / 16) else qual.photo
        val rs = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                if (ratio169) AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                else AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            )
            .setResolutionStrategy(
                ResolutionStrategy(sz, ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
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

    DisposableEffect(lens, mode, ext, live, imageCapture, videoCapture, ratio169) {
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
                    Mode.VIDEO, Mode.CINEMATIC, Mode.NIGHT, Mode.LAPSE, Mode.PRO -> -1
                }
                val useExt = avail(want)
                val selector = if (useExt) em!!.getExtensionEnabledCameraSelector(base, want) else base
                nativeBokeh = useExt && want == ExtensionMode.BOKEH
                val prs = ResolutionSelector.Builder().setAspectRatioStrategy(
                    if (ratio169) AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                    else AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                ).build()
                val preview = Preview.Builder().setResolutionSelector(prs).build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val sets: List<List<UseCase>> = when {
                    isVideo -> listOf(listOf(preview, videoCapture))
                    live && !useExt && (mode == Mode.PHOTO || mode == Mode.PORTRAIT || mode == Mode.PRO) -> listOf(listOf(preview, imageCapture, videoCapture), listOf(preview, imageCapture))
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
                liveActive = used.contains(videoCapture) && !isVideo
                if (live && !isVideo && !liveActive) {
                    toast(if (useExt) "Live mati: tidak bisa bareng HDR/Night bawaan"
                          else "Live tidak didukung kombinasi kamera HP ini")
                }
                zoom = 1f
                evIndex = 0f
                cam?.cameraInfo?.zoomState?.value?.let { z -> zMin = z.minZoomRatio; zMax = z.maxZoomRatio }
            }, main)
        }, main)
        onDispose { }
    }

    LaunchedEffect(flash, imageCapture) { imageCapture.flashMode = flash }
    LaunchedEffect(camera, mode, flash) {
        camera?.cameraControl?.enableTorch(isVideo && flash == ImageCapture.FLASH_MODE_ON)
    }
    val caps = remember(camera) { readCaps(camera) }
    LaunchedEffect(camera, man, cinematic, lock) { camera?.let { applyManual(it, man, caps, cinematic, lock) } }
    LaunchedEffect(lock, camera) {
        val c = camera ?: return@LaunchedEffect
        if (lock) {
            lockedOnce = true
            val pt = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(0.5f, 0.5f)
            c.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(pt).disableAutoCancel().build())
        } else if (lockedOnce) {
            c.cameraControl.cancelFocusAndMetering()
        }
    }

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
    /** Koreksi putar (derajat, searah jarum jam positif) untuk meluruskan horizon. */
    fun levelDeg(): Float {
        if (!horizon) return 0f
        val r = rollState.value
        if (abs(r) > 45f) return 0f
        val front = lens == CameraSelector.LENS_FACING_FRONT
        return (if (front) r else -r).coerceIn(-15f, 15f)
    }

    fun captureHdr(ar: Float, f: Filt, w: Watermark, mir: Boolean, shp: Float, lv: Float) {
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
                    val out = ImageProcessor.process(fused, rot, mir, ar, f, 0f, w, autoText, shp, false, lv)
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

    fun captureNight(ar: Float, f: Filt, w: Watermark, mir: Boolean, shp: Float, lv: Float) {
        if (hdrBusy) return
        hdrBusy = true
        toast("Night… tahan HP diam")
        scope.launch {
            val frames = ArrayList<Bitmap>()
            var rot = 0
            try {
                var n = 5
                var i = 0
                while (i < n) {
                    val (b, r) = grab()
                    frames += b
                    rot = r
                    if (i == 0 && b.width * b.height > 8_000_000) n = 3
                    i++
                    delay(120)
                }
                val result = withContext(Dispatchers.Default) {
                    val st = Night.stack(frames)
                    val out = ImageProcessor.process(st, rot, mir, ar, f, 0f, w, autoText, max(shp, 0.35f), false, lv)
                    val th = ImageProcessor.thumb(out)
                    Pair(ImageProcessor.save(ctx, ImageProcessor.jpeg(out), null), th)
                }
                afterSave(result.first, result.second)
            } catch (e: Throwable) {
                Log.e("Klaro", "Night gagal", e)
                toast("Night gagal: ${e.message}")
            } finally {
                hdrBusy = false
            }
        }
    }

    fun startLapse() {
        val dir = File(ctx.cacheDir, "lapse_${stamp()}")
        dir.mkdirs()
        lapseDir = dir
        lapseCount = 0
        lapseOn = true
        toast("Time-lapse mulai, 1 frame tiap ${lapseSec}s")
        lapseJob = scope.launch {
            try {
                while (true) {
                    val (bmp, rot) = grab()
                    val idx = lapseCount
                    withContext(Dispatchers.Default) {
                        val m = Matrix()
                        m.postRotate(rot.toFloat())
                        val k = min(1f, 1280f / max(bmp.width, bmp.height))
                        m.postScale(k, k)
                        val sb = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                        File(dir, "%05d.jpg".format(idx)).outputStream().use { sb.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                        if (sb !== bmp) sb.recycle()
                        bmp.recycle()
                    }
                    lapseCount = idx + 1
                    delay(lapseSec * 1000L)
                }
            } catch (e: Throwable) {
                if (e !is kotlinx.coroutines.CancellationException) Log.e("Klaro", "lapse gagal", e)
            }
        }
    }

    fun stopLapse() {
        lapseJob?.cancel()
        lapseOn = false
        val dir = lapseDir ?: return
        toast("Memproses time-lapse…")
        scope.launch {
            val uri = withContext(Dispatchers.Default) {
                val files = (dir.listFiles() ?: emptyArray()).sortedBy { it.name }
                val out = File(ctx.cacheDir, "lapse_out_${stamp()}.mp4")
                val ok = Timelapse.encode(files, out, 30)
                val u = if (ok) Cine.saveVideo(ctx, out) else null
                out.delete()
                dir.deleteRecursively()
                u
            }
            if (uri != null) { lastUri = uri; lastVideo = true; toast("Time-lapse saved") }
            else toast("Time-lapse gagal (frame terlalu sedikit?)")
        }
    }

    fun capture() {
        val ar = if (asp == Asp.FULL) fullRatio else asp.r
        val f = filt
        val w = wm
        val mir = lens == CameraSelector.LENS_FACING_FRONT
        val shp = sharp.k
        val softHdr = mode == Mode.PHOTO && ext == Ext.HDR && !availExt.contains(ExtensionMode.HDR)
        val lv = levelDeg()
        if (mode == Mode.NIGHT) { captureNight(ar, f, w, mir, shp, lv); return }
        if (softHdr) { captureHdr(ar, f, w, mir, shp, lv); return }
        val aiPortrait = mode == Mode.PORTRAIT && !nativeBokeh && aiDepth
        val blur = if (mode == Mode.PORTRAIT && !nativeBokeh)
            (1f - (fNum - 1.4f) / 14.6f).coerceIn(0f, 1f) else 0f
        val withLive = liveActive && !isVideo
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
                        image.toBitmap(), image.imageInfo.rotationDegrees, mir, ar, f, blur, w, autoText, shp, aiPortrait, lv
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

    fun startCineRecord() {
        val tmp = File(ctx.cacheDir, "cine_${stamp()}.mp4")
        var pr = videoCapture.output.prepareRecording(ctx, FileOutputOptions.Builder(tmp).build())
        if (hasAudio) pr = pr.withAudioEnabled()
        recording = pr.start(main) { ev ->
            if (ev is VideoRecordEvent.Finalize) {
                if (ev.hasError()) { toast("Video gagal"); tmp.delete() }
                else {
                    toast("Memproses look video…")
                    Cine.export(ctx, tmp, bg, Cine.effects(cinematic, filt, logOn)) { uri ->
                        tmp.delete()
                        if (uri != null) { lastUri = uri; lastVideo = true; toast("Video saved") }
                        else toast("Gagal memproses video")
                    }
                }
            }
        }
    }

    fun startRecord() {
        if (cinematic || filt != Filt.STANDAR || logOn) { startCineRecord(); return }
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
        if (mode == Mode.LAPSE) { if (lapseOn) stopLapse() else startLapse(); return }
        val active = recording
        if (active != null) { active.stop(); recording = null; return }
        val action = { if (isVideo) startRecord() else capture() }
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
    val ratios = listOf(0.6f, 1f, 2f, 3f, 5f).filter { it == 1f || (it >= zMin && it <= zMax) }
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
            if (recording == null) mode = if (cinematic) Mode.VIDEO else Mode.CINEMATIC
        },
        MTile("HISTOGRAM", IK.HISTO, "", false, histo) { histo = !histo },
        MTile("PEAKING", IK.SHARP, "", false, peak) { peak = !peak },
        MTile("HORIZON", IK.HORIZON, "", false, horizon) {
            horizon = !horizon
            toast(if (horizon) "Horizon stabilizer aktif (foto + preview)" else "Horizon stabilizer mati")
        },
        MTile("LOCK", IK.LOCK, "", false, lock) {
            lock = !lock
            toast(if (lock) "AE/AF terkunci. Tap layar untuk pindah titik" else "Kunci dibuka")
        },
        MTile("ABOUT", IK.ABOUT, "", false, false) { panel = Panel.ABOUT }
    )

    val modeOrder = listOf(Mode.CINEMATIC, Mode.VIDEO, Mode.LAPSE, Mode.PHOTO, Mode.PORTRAIT, Mode.NIGHT, Mode.PRO)
    val boxAsp = if (isVideo) Asp.A916 else asp
    val full = boxAsp == Asp.FULL

    CompositionLocalProvider(LocalGlass provides glassLv.k) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .onSizeChanged { if (it.height > 0) fullRatio = it.width.toFloat() / it.height }
        ) {
            // ---------- Preview (full layar) ----------
            Box(
                (if (full) Modifier.fillMaxSize()
                else Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 76.dp)
                    .fillMaxWidth().aspectRatio(boxAsp.r))
                    .clip(RoundedCornerShape(if (full) 0.dp else 24.dp))
                    .pointerInput(camera) {
                        detectTransformGestures { _, _, z, _ ->
                            val nz = (zoom * z).coerceIn(zMin, zMax)
                            if (nz != zoom) { zoom = nz; camera?.cameraControl?.setZoomRatio(nz) }
                        }
                    }
                    .pointerInput(camera, lock) {
                        detectTapGestures { o ->
                            panel = Panel.NONE
                            camera?.let {
                                val p = previewView.meteringPointFactory.createPoint(o.x, o.y)
                                val fb = FocusMeteringAction.Builder(p)
                                if (lock) fb.disableAutoCancel()
                                it.cameraControl.startFocusAndMetering(fb.build())
                            }
                        }
                    }
            ) {
                AndroidView(
                    { previewView },
                    Modifier.fillMaxSize().graphicsLayer {
                        val r = rollState.value
                        if (horizon && abs(r) <= 45f) {
                            val front = lens == CameraSelector.LENS_FACING_FRONT
                            val deg = (if (front) r else -r).coerceIn(-15f, 15f)
                            val rad = Math.toRadians(abs(deg).toDouble())
                            val ratio = max(size.width, size.height) / min(size.width, size.height)
                            val sc = (cos(rad) + sin(rad) * ratio).toFloat()
                            rotationZ = deg
                            scaleX = sc
                            scaleY = sc
                        }
                    }
                )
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
                    rotate(roll) {
                        drawLine(
                            if (flat) Accent else Color.White,
                            Offset(size.width * 0.3f, size.height / 2), Offset(size.width * 0.7f, size.height / 2), 4f
                        )
                    }
                    drawLine(
                        Color.White.copy(0.5f),
                        Offset(size.width * 0.44f, size.height / 2), Offset(size.width * 0.56f, size.height / 2), 2f
                    )
                }
                if (histo || peak) AnalysisOverlay(previewView, histo, peak)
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
                if (isVideo) {
                    TopIcon(IK.EIS, eisOn) { eis = !eis }
                    TopIcon(IK.QUALITY, true, label = qual.label) { cycleQual() }
                    TopIcon(IK.QUALITY, logOn, label = "LOG") { logOn = !logOn }
                } else {
                    if (mode == Mode.LAPSE) {
                        TopIcon(IK.QUALITY, true, label = "${lapseSec}s") {
                            if (!lapseOn) lapseSec = when (lapseSec) { 1 -> 2; 2 -> 5; 5 -> 10; else -> 1 }
                        }
                    } else TopIcon(IK.LIVE, live) { live = !live }
                    TopIcon(IK.HDR, ext != Ext.OFF, off = ext == Ext.OFF) { cycleExt() }
                }
                TopIcon(IK.ASPECT, asp != Asp.FULL, label = asp.label) { cycleAsp() }
                if (!isVideo) TopIcon(IK.SHARP, sharp != Sharp.OFF, label = sharp.label) { cycleSharp() }
            }
            if (cinematic) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 68.dp)) {
                    Glass(Modifier.height(34.dp), RoundedCornerShape(17.dp)) {
                        Text(
                            "CINEMATIC · 24 FPS", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp)
                        )
                    }
                }
            }
            if (lapseOn) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 68.dp)) {
                    Glass(Modifier.height(34.dp), RoundedCornerShape(17.dp)) {
                        Text(
                            "LAPSE · $lapseCount frame", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp)
                        )
                    }
                }
            }
            if (lock) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (live || cinematic || lapseOn) 108.dp else 68.dp)) {
                    Glass(Modifier.height(34.dp), RoundedCornerShape(17.dp)) {
                        Text(
                            "AE/AF LOCK", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp)
                        )
                    }
                }
            }
            if (live && !isVideo) {
                Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 68.dp)) {
                    Glass(Modifier.height(34.dp), RoundedCornerShape(17.dp)) {
                        Text(
                            "●  LIVE", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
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
                                Text("BOKEH BAWAAN HP AKTIF", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("f/%.1f".format(fNum), color = Accent, fontSize = 16.sp,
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

                if (mode == Mode.PRO && panel == Panel.NONE) ProBar(caps, man) { man = it }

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
                                val from = zoom
                                scope.launch {
                                    Animatable(from).animateTo(r, tween(420, easing = CubicBezierEasing(0.42f, 0f, 0.2f, 1f))) {
                                        zoom = value
                                        camera?.cameraControl?.setZoomRatio(value)
                                    }
                                }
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
                                Shutter(isVideo || mode == Mode.LAPSE, recording != null || lapseOn, Modifier.align(Alignment.Center), ::onShutter)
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
                                    modeOrder.map { it.label }, listOf(54.dp, 60.dp, 62.dp, 62.dp, 80.dp, 62.dp, 50.dp),
                                    modeOrder.indexOf(mode),
                                    {
                                        if (recording == null && !lapseOn) {
                                            val nm = modeOrder[it]
                                            if (nm == Mode.PRO) man = man.copy(auto = false)
                                            else if (mode == Mode.PRO) man = man.copy(auto = true, manualFocus = false)
                                            mode = nm
                                        }
                                    },
                                    Modifier.weight(1f).padding(horizontal = 10.dp),
                                    height = 44.dp, scrollable = true, textSize = 12.sp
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
                            Column(
                                Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())
                                    .padding(vertical = 20.dp, horizontal = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                tiles.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth()) {
                                        row.forEach { t -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { MenuTile(t) } }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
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
                                    Text("RESET", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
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
                                    Text("Klaro v0.6", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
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
        Ico(k, if (on) Accent else Color.White, 30.dp, label, off)
    }
}

@Composable
private fun MenuTile(t: MTile) {
    val c = if (t.on) Accent else Color.White
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.tap(t.onClick)) {
        Box(
            Modifier.size(62.dp).clip(CircleShape).background(Color.Black.copy(0.28f))
                .border(if (t.on) 2.dp else 1.dp, if (t.on) Accent else Color.White.copy(0.35f), CircleShape),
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
