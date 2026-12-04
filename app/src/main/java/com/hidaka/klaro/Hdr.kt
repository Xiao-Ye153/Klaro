package com.hidaka.klaro

import android.graphics.Bitmap
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * HDR software: gabungkan beberapa foto beda exposure (exposure fusion ala Mertens).
 * Bobot tiap piksel = kontras x saturasi x "well-exposedness", dihitung di resolusi kecil,
 * diperhalus, lalu di-interpolasi ke resolusi penuh. Proses per pita baris (hemat RAM).
 */
object Hdr {
    fun fuse(frames: List<Bitmap>): Bitmap {
        if (frames.size == 1) return frames[0]
        val w = frames[0].width
        val h = frames[0].height
        val n = frames.size
        val sw = max(8, w / 8)
        val sh = max(8, h / 8)
        val weights = Array(n) { FloatArray(sw * sh) }

        for (i in 0 until n) {
            val s = Bitmap.createScaledBitmap(frames[i], sw, sh, true)
            val px = IntArray(sw * sh)
            s.getPixels(px, 0, sw, 0, 0, sw, sh)
            if (s !== frames[i]) s.recycle()
            val l = FloatArray(sw * sh)
            for (k in px.indices) {
                val c = px[k]
                l[k] = (0.299f * (c shr 16 and 255) + 0.587f * (c shr 8 and 255) + 0.114f * (c and 255)) / 255f
            }
            for (y in 0 until sh) for (x in 0 until sw) {
                val k = y * sw + x
                val c = px[k]
                val r = (c shr 16 and 255) / 255f
                val g = (c shr 8 and 255) / 255f
                val b = (c and 255) / 255f
                val up = l[max(y - 1, 0) * sw + x]
                val dn = l[min(y + 1, sh - 1) * sw + x]
                val lf = l[y * sw + max(x - 1, 0)]
                val rt = l[y * sw + min(x + 1, sw - 1)]
                val contrast = kotlin.math.abs(4f * l[k] - up - dn - lf - rt)
                val mean = (r + g + b) / 3f
                val sat = sqrt(((r - mean) * (r - mean) + (g - mean) * (g - mean) + (b - mean) * (b - mean)) / 3f)
                val we = exp(-((r - 0.5f) * (r - 0.5f)) / 0.08f) *
                    exp(-((g - 0.5f) * (g - 0.5f)) / 0.08f) *
                    exp(-((b - 0.5f) * (b - 0.5f)) / 0.08f)
                weights[i][k] = (contrast + 0.01f) * (sat + 0.01f) * (we + 1e-6f)
            }
        }
        normalize(weights)
        for (i in 0 until n) {
            blur(weights[i], sw, sh, 2)
            blur(weights[i], sw, sh, 2)
        }
        normalize(weights)

        // Tabel interpolasi horizontal (dipakai ulang tiap baris)
        val x0 = IntArray(w)
        val x1 = IntArray(w)
        val tx = FloatArray(w)
        for (x in 0 until w) {
            val fx = ((x + 0.5f) * sw / w - 0.5f).coerceIn(0f, (sw - 1).toFloat())
            val a = fx.toInt()
            x0[x] = a
            x1[x] = min(a + 1, sw - 1)
            tx[x] = fx - a
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val band = 128
        val bufs = Array(n) { IntArray(w * band) }
        val ob = IntArray(w * band)
        var yStart = 0
        while (yStart < h) {
            val bh = min(band, h - yStart)
            for (i in 0 until n) frames[i].getPixels(bufs[i], 0, w, 0, yStart, w, bh)
            for (yy in 0 until bh) {
                val y = yStart + yy
                val fy = ((y + 0.5f) * sh / h - 0.5f).coerceIn(0f, (sh - 1).toFloat())
                val ya = fy.toInt()
                val yb = min(ya + 1, sh - 1)
                val ty = fy - ya
                for (x in 0 until w) {
                    var r = 0f
                    var g = 0f
                    var b = 0f
                    for (i in 0 until n) {
                        val wm = weights[i]
                        val top = wm[ya * sw + x0[x]] * (1f - tx[x]) + wm[ya * sw + x1[x]] * tx[x]
                        val bot = wm[yb * sw + x0[x]] * (1f - tx[x]) + wm[yb * sw + x1[x]] * tx[x]
                        val wt = top * (1f - ty) + bot * ty
                        val c = bufs[i][yy * w + x]
                        r += wt * (c shr 16 and 255)
                        g += wt * (c shr 8 and 255)
                        b += wt * (c and 255)
                    }
                    ob[yy * w + x] = (0xFF shl 24) or
                        (r.roundToInt().coerceIn(0, 255) shl 16) or
                        (g.roundToInt().coerceIn(0, 255) shl 8) or
                        b.roundToInt().coerceIn(0, 255)
                }
            }
            out.setPixels(ob, 0, w, 0, yStart, w, bh)
            yStart += bh
        }
        return out
    }

    private fun normalize(ws: Array<FloatArray>) {
        val len = ws[0].size
        for (k in 0 until len) {
            var sum = 0f
            for (w in ws) sum += w[k]
            if (sum <= 0f) for (w in ws) w[k] = 1f / ws.size
            else for (w in ws) w[k] /= sum
        }
    }

    private fun blur(a: FloatArray, w: Int, h: Int, r: Int) {
        val t = FloatArray(a.size)
        val win = (2 * r + 1).toFloat()
        for (y in 0 until h) for (x in 0 until w) {
            var s = 0f
            for (k in -r..r) s += a[y * w + (x + k).coerceIn(0, w - 1)]
            t[y * w + x] = s / win
        }
        for (y in 0 until h) for (x in 0 until w) {
            var s = 0f
            for (k in -r..r) s += t[(y + k).coerceIn(0, h - 1) * w + x]
            a[y * w + x] = s / win
        }
    }
}
