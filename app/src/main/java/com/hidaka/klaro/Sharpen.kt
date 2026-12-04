package com.hidaka.klaro

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Penajaman adaptif (bukan filter blur-balik biasa):
 * - hanya detail di atas ambang noise yang diperkuat (noise tidak ikut naik),
 * - bayangan/highlight ekstrem dilindungi, dan
 * - lonjakan dibatasi supaya tidak muncul halo putih di tepi.
 * Diproses per pita baris supaya hemat RAM walau foto 12 MP.
 */
object Sharpen {
    fun apply(src: Bitmap, level: Float): Bitmap {
        if (level <= 0f) return src
        val w = src.width
        val h = src.height
        val band = 128
        val buf = IntArray(w * band)
        val luma = ByteArray(w * h)

        var y0 = 0
        while (y0 < h) {
            val bh = min(band, h - y0)
            src.getPixels(buf, 0, w, 0, y0, w, bh)
            for (i in 0 until w * bh) {
                val c = buf[i]
                val l = (77 * (c shr 16 and 255) + 150 * (c shr 8 and 255) + 29 * (c and 255)) shr 8
                luma[y0 * w + i] = l.toByte()
            }
            y0 += bh
        }

        val r = max(1, (min(w, h) / 900f).roundToInt())
        val tmp = ByteArray(w * h)
        val blur = ByteArray(w * h)
        box(luma, tmp, w, h, r, true)
        box(tmp, blur, w, h, r, false)
        box(blur, tmp, w, h, r, true)
        box(tmp, blur, w, h, r, false)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val amount = 0.7f + 1.8f * level
        val noise = 2.5f + 2.5f * (1f - level)
        val maxD = 48f
        y0 = 0
        while (y0 < h) {
            val bh = min(band, h - y0)
            src.getPixels(buf, 0, w, 0, y0, w, bh)
            for (i in 0 until w * bh) {
                val idx = y0 * w + i
                val l = luma[idx].toInt() and 255
                val d = (l - (blur[idx].toInt() and 255)).toFloat()
                val ad = abs(d)
                if (ad > noise) {
                    val tone = 1f - 0.6f * abs(l - 128f) / 128f
                    val s = min((ad - noise) * amount * tone, maxD)
                    val delta = if (d > 0f) s else -s
                    val c = buf[i]
                    val rr = ((c shr 16 and 255) + delta).roundToInt().coerceIn(0, 255)
                    val gg = ((c shr 8 and 255) + delta).roundToInt().coerceIn(0, 255)
                    val bb = ((c and 255) + delta).roundToInt().coerceIn(0, 255)
                    buf[i] = (c and 0xFF000000.toInt()) or (rr shl 16) or (gg shl 8) or bb
                }
            }
            out.setPixels(buf, 0, w, 0, y0, w, bh)
            y0 += bh
        }
        return out
    }

    private fun box(src: ByteArray, dst: ByteArray, w: Int, h: Int, r: Int, horiz: Boolean) {
        val n = if (horiz) w else h
        val lines = if (horiz) h else w
        val step = if (horiz) 1 else w
        val lineStep = if (horiz) w else 1
        val win = 2 * r + 1
        for (ln in 0 until lines) {
            val base = ln * lineStep
            var sum = 0
            for (k in -r..r) sum += src[base + k.coerceIn(0, n - 1) * step].toInt() and 255
            for (k in 0 until n) {
                dst[base + k * step] = (sum / win).toByte()
                val add = (k + r + 1).coerceAtMost(n - 1)
                val rem = (k - r).coerceAtLeast(0)
                sum += (src[base + add * step].toInt() and 255) - (src[base + rem * step].toInt() and 255)
            }
        }
    }
}
