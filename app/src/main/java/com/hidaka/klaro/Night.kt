package com.hidaka.klaro

import android.graphics.Bitmap
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Night software: rata-ratakan beberapa frame (noise turun ~akar-N) lalu angkat bayangan.
 * HP harus diam selama pengambilan, kalau bergerak hasilnya berbayang.
 */
object Night {
    fun stack(frames: List<Bitmap>): Bitmap {
        if (frames.size == 1) return frames[0]
        val w = frames[0].width
        val h = frames[0].height
        val n = frames.size
        val lut = IntArray(256) { i -> (255.0 * (i / 255.0).pow(0.70)).roundToInt().coerceIn(0, 255) }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val band = 128
        val bufs = Array(n) { IntArray(w * band) }
        val ob = IntArray(w * band)
        var y0 = 0
        while (y0 < h) {
            val bh = min(band, h - y0)
            for (i in 0 until n) frames[i].getPixels(bufs[i], 0, w, 0, y0, w, bh)
            for (k in 0 until w * bh) {
                var r = 0
                var g = 0
                var b = 0
                for (i in 0 until n) {
                    val c = bufs[i][k]
                    r += c shr 16 and 255
                    g += c shr 8 and 255
                    b += c and 255
                }
                ob[k] = (0xFF shl 24) or (lut[r / n] shl 16) or (lut[g / n] shl 8) or lut[b / n]
            }
            out.setPixels(ob, 0, w, 0, y0, w, bh)
            y0 += bh
        }
        return out
    }
}
