package com.hidaka.klaro

import android.graphics.ColorMatrix

private fun build(
    sat: Float = 1f, contrast: Float = 1f, r: Float = 1f, g: Float = 1f, b: Float = 1f
): FloatArray {
    val m = ColorMatrix()
    m.setSaturation(sat)
    val t = (1f - contrast) * 128f
    val c = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, t,
            0f, contrast, 0f, 0f, t,
            0f, 0f, contrast, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    val w = ColorMatrix(
        floatArrayOf(
            r, 0f, 0f, 0f, 0f,
            0f, g, 0f, 0f, 0f,
            0f, 0f, b, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    m.postConcat(c)
    m.postConcat(w)
    return m.array
}

enum class Filt(val label: String, val matrix: FloatArray?) {
    STANDAR("Standar", null),
    VIVID("Vivid", build(sat = 1.55f, contrast = 1.05f)),
    HANGAT("Hangat", build(sat = 1.1f, r = 1.08f, b = 0.88f)),
    DRAMATIS("Dramatis", build(sat = 0.85f, contrast = 1.35f)),
    DRAMATIS_DINGIN("Dramatis Dingin", build(sat = 0.8f, contrast = 1.35f, r = 0.9f, b = 1.12f)),
    DRAMATIS_HANGAT("Dramatis Hangat", build(sat = 0.9f, contrast = 1.35f, r = 1.1f, b = 0.85f)),
    DINGIN("Dingin", build(sat = 1.05f, r = 0.9f, b = 1.12f)),
    MONO("Mono", build(sat = 0f, contrast = 1.15f)),
    SINEMA("Sinema", build(sat = 1.15f, contrast = 1.18f, r = 1.07f, g = 1.0f, b = 0.94f))
}
