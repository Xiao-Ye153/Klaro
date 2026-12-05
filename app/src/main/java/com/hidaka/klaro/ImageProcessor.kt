package com.hidaka.klaro

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class Saved(val uri: Uri, val name: String, val live: Boolean)

fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

object ImageProcessor {

    fun process(
        src: Bitmap, rot: Int, mirror: Boolean, aspect: Float, filt: Filt,
        blur: Float, wm: Watermark, autoText: String, sharp: Float = 0f, ai: Boolean = false,
        level: Float = 0f
    ): Bitmap {
        var b = src
        if (rot != 0 || mirror) {
            val m = Matrix()
            m.postRotate(rot.toFloat())
            if (mirror) m.postScale(-1f, 1f)
            b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        }
        if (abs(level) > 0.3f) b = levelRotate(b, level)
        val cur = b.width.toFloat() / b.height
        if (abs(cur - aspect) > 0.01f) {
            b = if (cur > aspect) {
                val nw = (b.height * aspect).toInt()
                Bitmap.createBitmap(b, (b.width - nw) / 2, 0, nw, b.height)
            } else {
                val nh = (b.width / aspect).toInt()
                Bitmap.createBitmap(b, 0, (b.height - nh) / 2, b.width, nh)
            }
        }
        if (sharp > 0f) b = Sharpen.apply(b, sharp)
        if (blur > 0f) {
            val mk = if (ai) Segment.run(b) else null
            b = if (mk != null) portraitMask(b, blur, mk) else portrait(b, blur)
        }
        val fm = filt.matrix
        if (fm != null) b = applyMatrix(b, fm)
        if (wm.style != WmStyle.OFF) {
            val text = if (wm.auto || wm.text.isBlank()) autoText else wm.text
            b = when (wm.style) {
                WmStyle.GLASS -> glassMark(b, wm, text)
                WmStyle.FRAME -> frameMark(b, wm, text, false)
                WmStyle.POLAROID -> frameMark(b, wm, text, true)
                WmStyle.OFF -> b
            }
        }
        return b
    }

    /** Luruskan horizon: putar sedikit lalu zoom-in minimum supaya tidak ada sudut kosong. */
    private fun levelRotate(b: Bitmap, deg: Float): Bitmap {
        val w = b.width
        val h = b.height
        val rad = Math.toRadians(abs(deg).toDouble())
        val ratio = max(w, h).toFloat() / min(w, h)
        val s = (kotlin.math.cos(rad) + kotlin.math.sin(rad) * ratio).toFloat()
        val m = Matrix()
        m.postTranslate(-w / 2f, -h / 2f)
        m.postRotate(deg)
        m.postScale(s, s)
        m.postTranslate(w / 2f, h / 2f)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    private fun applyMatrix(b: Bitmap, m: FloatArray): Bitmap {
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        p.colorFilter = ColorMatrixColorFilter(ColorMatrix(m))
        Canvas(out).drawBitmap(b, 0f, 0f, p)
        return out
    }

    private fun softBlur(b: Bitmap, strength: Float): Bitmap {
        val f = (4 + strength * 28).toInt().coerceAtLeast(2)
        val w1 = max(1, b.width / f)
        val h1 = max(1, b.height / f)
        var s = Bitmap.createScaledBitmap(b, w1, h1, true)
        s = Bitmap.createScaledBitmap(s, max(1, w1 / 2), max(1, h1 / 2), true)
        return Bitmap.createScaledBitmap(s, b.width, b.height, true)
    }

    /** Bokeh software: pusat fokus tajam, sisanya blur. */
    private fun portrait(b: Bitmap, blur: Float): Bitmap {
        val w = b.width.toFloat()
        val h = b.height.toFloat()
        val blurred = softBlur(b, blur).copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(blurred)
        val radius = min(w, h) * (0.62f - 0.22f * blur)
        val layer = c.saveLayer(0f, 0f, w, h, null)
        c.drawBitmap(b, 0f, 0f, null)
        val mp = Paint()
        mp.shader = RadialGradient(
            w / 2f, h * 0.45f, radius,
            intArrayOf(Color.WHITE, Color.WHITE, 0x00FFFFFF),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        mp.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        c.drawRect(0f, 0f, w, h, mp)
        c.restoreToCount(layer)
        return blurred
    }

    /** Bokeh AI: orang (hasil segmentasi ML Kit) tetap tajam, latar di-blur. */
    private fun portraitMask(b: Bitmap, blur: Float, mk: SegMask): Bitmap {
        val w = b.width.toFloat()
        val h = b.height.toFloat()
        val blurred = softBlur(b, blur).copy(Bitmap.Config.ARGB_8888, true)
        val px = IntArray(mk.w * mk.h)
        for (i in px.indices) {
            val t = ((mk.conf[i] - 0.35f) / 0.40f).coerceIn(0f, 1f)
            val a = (t * t * (3f - 2f * t) * 255f).toInt()
            px[i] = (a shl 24) or 0xFFFFFF
        }
        val mb = Bitmap.createBitmap(px, mk.w, mk.h, Bitmap.Config.ARGB_8888)
        val c = Canvas(blurred)
        val layer = c.saveLayer(0f, 0f, w, h, null)
        c.drawBitmap(b, 0f, 0f, null)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        c.drawBitmap(mb, null, RectF(0f, 0f, w, h), p)
        c.restoreToCount(layer)
        mb.recycle()
        return blurred
    }

    private fun drawFit(c: Canvas, text: String, rect: RectF, col: Int, tf: Typeface, shadow: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = col
        p.typeface = tf
        p.textAlign = Paint.Align.CENTER
        p.textSize = rect.height() * 0.45f
        while (p.measureText(text) > rect.width() * 0.88f && p.textSize > 8f) p.textSize -= 1f
        if (shadow) p.setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
        val y = rect.centerY() - (p.descent() + p.ascent()) / 2f
        c.drawText(text, rect.centerX(), y, p)
    }

    private fun glassMark(src: Bitmap, wm: Watermark, text: String): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val barW = (w * 0.62f * wm.width / 100f).coerceAtMost(w * 0.96f)
        val barH = (h * 0.055f * wm.height / 100f).coerceAtLeast(24f)
        val l = (w - barW) / 2f
        val t = h - barH - h * 0.035f
        val r = barH / 2f * (wm.round / 100f)
        val rect = RectF(l, t, l + barW, t + barH)
        val c = Canvas(out)
        val rw = barW.toInt().coerceAtMost(src.width - l.toInt())
        val rh = barH.toInt().coerceAtMost(src.height - t.toInt())
        val region = Bitmap.createBitmap(src, l.toInt(), t.toInt(), rw, rh)
        val blurred = softBlur(region, 0.4f)
        val path = Path()
        path.addRoundRect(rect, r, r, Path.Direction.CW)
        c.save()
        c.clipPath(path)
        c.drawBitmap(blurred, l, t, null)
        c.restore()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = LinearGradient(0f, t, 0f, t + barH, 0x66FFFFFF, 0x22FFFFFF, Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, r, r, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
        stroke.style = Paint.Style.STROKE
        stroke.strokeWidth = max(2f, barH * 0.03f)
        stroke.shader = LinearGradient(
            l, t, l + barW, t + barH,
            intArrayOf(0xCCFFFFFF.toInt(), 0x22FFFFFF, 0x88FFFFFF.toInt()), null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, r, r, stroke)
        drawFit(c, text, rect, Color.WHITE, Typeface.create(Typeface.DEFAULT, Typeface.BOLD), true)
        return out
    }

    private fun frameMark(src: Bitmap, wm: Watermark, text: String, polaroid: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val side = (w * (if (polaroid) 0.05f else 0.03f) * wm.width / 100f).toInt().coerceAtLeast(4)
        val bottom = side + (h * (if (polaroid) 0.12f else 0.06f) * wm.height / 100f).toInt()
        val out = Bitmap.createBitmap(w + side * 2, h + side + bottom, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(if (polaroid) 0xFFF8F4EA.toInt() else Color.WHITE)
        val corner = min(w, h) * 0.05f * wm.round / 100f
        val dst = RectF(side.toFloat(), side.toFloat(), (side + w).toFloat(), (side + h).toFloat())
        val path = Path()
        path.addRoundRect(dst, corner, corner, Path.Direction.CW)
        c.save()
        c.clipPath(path)
        c.drawBitmap(src, side.toFloat(), side.toFloat(), null)
        c.restore()
        val strip = RectF(0f, (side + h).toFloat(), out.width.toFloat(), out.height.toFloat())
        val tf = if (polaroid) Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        else Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        drawFit(c, text, strip, 0xFF222222.toInt(), tf, false)
        return out
    }

    fun thumb(b: Bitmap): Bitmap {
        val s = min(b.width, b.height)
        val sq = Bitmap.createBitmap(b, (b.width - s) / 2, (b.height - s) / 2, s, s)
        return Bitmap.createScaledBitmap(sq, 128, 128, true)
    }

    fun jpeg(b: Bitmap): ByteArray {
        val bos = ByteArrayOutputStream()
        b.compress(Bitmap.CompressFormat.JPEG, 95, bos)
        return bos.toByteArray()
    }

    /** Format Google MicroVideo (MVIMG): JPEG + XMP + MP4 di akhir file. */
    private fun withMotion(jpeg: ByteArray, video: ByteArray): ByteArray {
        val xmp = "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">" +
            "<rdf:Description rdf:about=\"\" xmlns:GCamera=\"http://ns.google.com/photos/1.0/camera/\" " +
            "xmlns:Container=\"http://ns.google.com/photos/1.0/container/\" " +
            "xmlns:Item=\"http://ns.google.com/photos/1.0/container/item/\" " +
            "GCamera:MotionPhoto=\"1\" GCamera:MotionPhotoVersion=\"1\" GCamera:MotionPhotoPresentationTimestampUs=\"0\" " +
            "GCamera:MicroVideo=\"1\" GCamera:MicroVideoVersion=\"1\" " +
            "GCamera:MicroVideoOffset=\"${video.size}\" GCamera:MicroVideoPresentationTimestampUs=\"0\">" +
            "<Container:Directory><rdf:Seq>" +
            "<rdf:li rdf:parseType=\"Resource\"><Container:Item Item:Mime=\"image/jpeg\" Item:Semantic=\"Primary\" Item:Length=\"0\" Item:Padding=\"0\"/></rdf:li>" +
            "<rdf:li rdf:parseType=\"Resource\"><Container:Item Item:Mime=\"video/mp4\" Item:Semantic=\"MotionPhoto\" Item:Length=\"${video.size}\" Item:Padding=\"0\"/></rdf:li>" +
            "</rdf:Seq></Container:Directory>" +
            "</rdf:Description></rdf:RDF></x:xmpmeta>"
        val header = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.US_ASCII)
        val payload = header + xmp.toByteArray(Charsets.UTF_8)
        val len = payload.size + 2
        val seg = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), (len shr 8).toByte(), (len and 0xFF).toByte()) + payload
        return jpeg.copyOfRange(0, 2) + seg + jpeg.copyOfRange(2, jpeg.size) + video
    }

    fun save(ctx: Context, jpeg: ByteArray, mp4: File?): Saved? {
        val live = mp4 != null && mp4.exists() && mp4.length() > 0
        val data = if (live) withMotion(jpeg, mp4!!.readBytes()) else jpeg
        val name = (if (live) "MVIMG_" else "Klaro_") + stamp() + ".jpg"
        val cv = ContentValues()
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        cv.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Klaro")
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return null
        val os = ctx.contentResolver.openOutputStream(uri) ?: return null
        os.use { it.write(data) }
        return Saved(uri, name, live)
    }
}
