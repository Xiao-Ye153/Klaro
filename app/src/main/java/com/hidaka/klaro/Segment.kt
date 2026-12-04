package com.hidaka.klaro

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.util.concurrent.TimeUnit
import kotlin.math.max

/** Peta kepercayaan "ini orang" (0..1) per piksel. */
class SegMask(val w: Int, val h: Int, val conf: FloatArray)

/** Segmentasi orang beneran (ML Kit, model on-device). Panggil dari thread background. */
object Segment {
    private val segmenter by lazy {
        Segmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()
        )
    }

    /** null jika gagal atau tidak ada orang di foto (nanti dipakai bokeh radial sebagai cadangan). */
    fun run(src: Bitmap): SegMask? = try {
        val longest = max(src.width, src.height)
        val k = if (longest > 768) 768f / longest else 1f
        val small = if (k < 1f)
            Bitmap.createScaledBitmap(src, (src.width * k).toInt().coerceAtLeast(1), (src.height * k).toInt().coerceAtLeast(1), true)
        else src
        val mask = Tasks.await(segmenter.process(InputImage.fromBitmap(small, 0)), 10, TimeUnit.SECONDS)
        val w = mask.width
        val h = mask.height
        val buf = mask.buffer
        buf.rewind()
        val arr = FloatArray(w * h)
        for (i in arr.indices) arr[i] = buf.float
        if (small !== src) small.recycle()
        var fg = 0
        for (v in arr) if (v > 0.5f) fg++
        if (fg < arr.size * 0.02f) null else SegMask(w, h, arr)
    } catch (e: Throwable) {
        android.util.Log.e("Klaro", "segmentasi gagal", e)
        null
    }
}
