package com.hidaka.klaro

import android.hardware.camera2.CaptureRequest
import android.util.Range
import android.util.Size
import androidx.camera.extensions.ExtensionMode
import androidx.camera.video.Quality

enum class Mode(val label: String) { PHOTO("PHOTO"), VIDEO("VIDEO"), PORTRAIT("PORTRAIT"), CINEMATIC("CINE"), NIGHT("NIGHT"), LAPSE("LAPSE"), PRO("PRO") }

enum class Asp(val label: String, val r: Float) {
    FULL("FULL", 0f), A34("3:4", 3f / 4f), A916("9:16", 9f / 16f), A11("1:1", 1f), A169("16:9", 16f / 9f)
}

enum class Qual(val label: String, val v: Quality, val photo: Size) {
    HD("720", Quality.HD, Size(1280, 960)),
    FHD("1080", Quality.FHD, Size(2560, 1920)),
    MAX("2160", Quality.UHD, Size(4000, 3000))
}

enum class Ext(val label: String, val mode: Int) {
    OFF("HDR OFF", -1), HDR("HDR", ExtensionMode.HDR), NIGHT("NIGHT", ExtensionMode.NIGHT)
}

enum class Sharp(val label: String, val k: Float) {
    OFF("OFF", 0f), LOW("LOW", 0.35f), MID("MID", 0.65f), HIGH("HI", 1f)
}

enum class Panel { NONE, MENU, EV, TOOLS, WATERMARK, ABOUT }

enum class GlassLv(val label: String, val k: Float) {
    CLEAR("CLEAR", 0.35f), NORMAL("NORMAL", 0.62f), FROST("FROST", 0.85f)
}

enum class Wb(val label: String, val v: Int) {
    AUTO("AUTO", CaptureRequest.CONTROL_AWB_MODE_AUTO),
    DAY("SIANG", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUD("MENDUNG", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    TUNG("LAMPU", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
    FLUO("NEON", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT)
}

data class Manual(
    val auto: Boolean = true,
    val iso: Float = 200f,
    val shutter: Float = 0.5f,
    val manualFocus: Boolean = false,
    val focus: Float = 0.3f,
    val wb: Wb = Wb.AUTO
)

enum class WmStyle(val label: String) { OFF("Off"), GLASS("Glass"), FRAME("Frame"), POLAROID("Polaroid") }

data class Watermark(
    val style: WmStyle = WmStyle.OFF,
    val auto: Boolean = true,
    val text: String = "",
    val height: Float = 100f,
    val width: Float = 90f,
    val round: Float = 100f
)

class Caps(val iso: Range<Int>?, val exp: Range<Long>?, val focusMax: Float, val fps24: Range<Int>?)
