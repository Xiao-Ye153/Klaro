package com.hidaka.klaro

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.CamcorderProfile
import android.media.MediaCodecList
import android.os.Build
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ---------- Cek perangkat (layar awal) ----------
class InfoRow(val title: String, val sub: String, val badge: String, val ok: Boolean)

fun scanDevice(ctx: Context): List<InfoRow> {
    val rows = ArrayList<InfoRow>()
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    val ram = mi.totalMem / 1024.0 / 1024.0 / 1024.0
    val soc = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != "unknown")
        Build.SOC_MODEL else Build.HARDWARE
    rows += InfoRow(
        "Perangkat & SoC",
        "$soc · ${Runtime.getRuntime().availableProcessors()} core · Android ${Build.VERSION.RELEASE}",
        "%.1f GB RAM".format(ram), true
    )

    val gles = am.deviceConfigurationInfo.glEsVersion
    val vulkan = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
    rows += InfoRow("Grafis & Akselerasi", "OpenGL ES $gles" + if (vulkan) " · Vulkan" else "", "LIQUID ON", true)

    var eis = false
    var ois = false
    var cams = 0
    var ultrawide = false
    var manual = false
    var hdr = false
    var backId: String? = null
    try {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        cams = cm.cameraIdList.size
        for (id in cm.cameraIdList) {
            val ch = cm.getCameraCharacteristics(id)
            if (ch.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) continue
            if (backId == null) backId = id
            val v = ch.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
            if (v != null && v.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)) eis = true
            val o = ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
            if (o != null && o.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)) ois = true
            if (Build.VERSION.SDK_INT >= 30) {
                val z = ch.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
                if (z != null && z.lower < 1f) ultrawide = true
            }
            val caps = ch.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            if (caps != null && caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)) manual = true
            val sm = ch.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
            if (sm != null && sm.contains(CaptureRequest.CONTROL_SCENE_MODE_HDR)) hdr = true
        }
    } catch (e: Exception) { }
    rows += InfoRow(
        "Sensor Stabilisasi",
        listOfNotNull(if (eis) "EIS" else null, if (ois) "OIS" else null).joinToString(" + ").ifEmpty { "Tidak terdeteksi" },
        if (eis || ois) "ADA" else "TIDAK", eis || ois
    )

    var res = "HD"
    try {
        val id = backId?.toIntOrNull() ?: 0
        res = when {
            CamcorderProfile.hasProfile(id, CamcorderProfile.QUALITY_2160P) -> "UHD"
            CamcorderProfile.hasProfile(id, CamcorderProfile.QUALITY_1080P) -> "FHD"
            else -> "HD"
        }
    } catch (e: Exception) { }
    var avc = false
    var aac = false
    try {
        for (ci in MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos) {
            if (!ci.isEncoder) continue
            if (ci.supportedTypes.any { it.equals("video/avc", true) }) avc = true
            if (ci.supportedTypes.any { it.equals("audio/mp4a-latm", true) }) aac = true
        }
    } catch (e: Exception) { }
    rows += InfoRow(
        "Kamera & Encoder",
        "$cams kamera · ${if (avc) "H.264" else "-"} / ${if (aac) "AAC" else "-"}", res, avc && aac
    )

    rows += InfoRow(
        "Adaptasi Fitur",
        (if (ultrawide) "Ultrawide via zoom" else "Tanpa ultrawide") + " · Manual " +
            (if (manual) "ya" else "tidak") + " · HDR " + (if (hdr) "ada" else "via ekstensi"),
        "SIAP", true
    )
    return rows
}

// ---------- Level (sensor kemiringan) ----------
@Composable
fun rememberRoll(enabled: Boolean): State<Float> {
    val ctx = LocalContext.current
    val roll = remember { mutableFloatStateOf(0f) }
    DisposableEffect(enabled) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val r = Math.toDegrees(atan2(e.values[0].toDouble(), e.values[1].toDouble())).toFloat()
                roll.floatValue = roll.floatValue * 0.8f + r * 0.2f
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (enabled) {
            val s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (s != null) sm.registerListener(l, s, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(l) }
    }
    return roll
}

// ---------- Watermark prefs ----------
fun loadWm(ctx: Context): Watermark {
    val p = ctx.getSharedPreferences("klaro", Context.MODE_PRIVATE)
    return Watermark(
        style = WmStyle.values()[p.getInt("wm_style", 0).coerceIn(0, WmStyle.values().size - 1)],
        auto = p.getBoolean("wm_auto", true),
        text = p.getString("wm_text", "") ?: "",
        height = p.getFloat("wm_h", 100f),
        width = p.getFloat("wm_w", 90f),
        round = p.getFloat("wm_r", 100f)
    )
}

fun saveWm(ctx: Context, w: Watermark) {
    ctx.getSharedPreferences("klaro", Context.MODE_PRIVATE).edit()
        .putInt("wm_style", w.style.ordinal).putBoolean("wm_auto", w.auto).putString("wm_text", w.text)
        .putFloat("wm_h", w.height).putFloat("wm_w", w.width).putFloat("wm_r", w.round).apply()
}

// ---------- Camera2 interop: kontrol manual ----------
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalCamera2Interop::class)
fun readCaps(cam: Camera?): Caps {
    if (cam == null) return Caps(null, null, 0f, null)
    return try {
        val i = Camera2CameraInfo.from(cam.cameraInfo)
        val iso = i.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val exp = i.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val fm = i.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
        val fps = i.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
        val f24 = fps?.filter { it.lower <= 24 && it.upper >= 24 }?.minByOrNull { it.upper - it.lower }
        Caps(iso, exp, fm, f24)
    } catch (e: Exception) {
        Caps(null, null, 0f, null)
    }
}

fun shutterNs(v: Float, rng: android.util.Range<Long>): Long {
    val lo = max(rng.lower, 125_000L).toDouble()
    val hi = min(rng.upper, 500_000_000L).toDouble().coerceAtLeast(lo)
    return exp(ln(lo) + v * (ln(hi) - ln(lo))).toLong()
}

fun shutterLabel(ns: Long): String =
    if (ns >= 500_000_000L) "1/2" else "1/${(1_000_000_000.0 / ns).roundToInt()}"

@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalCamera2Interop::class)
fun applyManual(cam: Camera, m: Manual, caps: Caps, cinematic: Boolean, lock: Boolean = false) {
    try {
        val c2 = Camera2CameraControl.from(cam.cameraControl)
        val b = CaptureRequestOptions.Builder()
        var any = false
        val iso = caps.iso
        val exp = caps.exp
        if (!m.auto && iso != null && exp != null) {
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            b.setCaptureRequestOption(
                CaptureRequest.SENSOR_SENSITIVITY, m.iso.roundToInt().coerceIn(iso.lower, iso.upper)
            )
            b.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterNs(m.shutter, exp))
            any = true
        }
        if (!m.auto && m.manualFocus && caps.focusMax > 0f) {
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            b.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, m.focus * caps.focusMax)
            any = true
        }
        if (!m.auto && m.wb != Wb.AUTO) {
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, m.wb.v)
            any = true
        }
        if (lock) {
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, true)
            any = true
        }
        val fps = caps.fps24
        if (cinematic && fps != null) {
            b.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps)
            any = true
        }
        if (any) c2.setCaptureRequestOptions(b.build()) else c2.clearCaptureRequestOptions()
    } catch (e: Exception) { }
}
