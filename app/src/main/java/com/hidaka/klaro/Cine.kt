package com.hidaka.klaro

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.RgbAdjustment
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.util.concurrent.Executor

/** Mode Sinematic: video 24 fps + stabilisasi, lalu color grade sinema ditanam ke file (bukan cuma di preview). */
object Cine {
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(UnstableApi::class)
    fun export(ctx: Context, src: File, io: Executor, fx: List<Effect>, done: (Uri?) -> Unit) {
        val ui = Handler(Looper.getMainLooper())
        val out = File(ctx.cacheDir, "cine_out_${stamp()}.mp4")
        try {
            val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(src)))
                .setEffects(Effects(listOf<AudioProcessor>(), fx))
                .build()
            val t = Transformer.Builder(ctx)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        io.execute {
                            val u = saveVideo(ctx, out)
                            out.delete()
                            ui.post { done(u) }
                        }
                    }

                    override fun onError(
                        composition: Composition, exportResult: ExportResult, exportException: ExportException
                    ) {
                        Log.e("Klaro", "export sinema gagal", exportException)
                        out.delete()
                        ui.post { done(null) }
                    }
                })
                .build()
            t.start(item, out.absolutePath)
        } catch (e: Throwable) {
            Log.e("Klaro", "export sinema gagal", e)
            ui.post { done(null) }
        }
    }

    fun saveVideo(ctx: Context, f: File): Uri? {
        if (!f.exists() || f.length() == 0L) return null
        val cv = ContentValues()
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "Klaro_CINE_${stamp()}.mp4")
        cv.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= 29) cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Klaro")
        val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv) ?: return null
        ctx.contentResolver.openOutputStream(uri)?.use { os -> f.inputStream().use { it.copyTo(os) } } ?: return null
        return uri
    }

    private class Rgb(val m: FloatArray) : RgbMatrix {
        override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray = m
    }

    /** Daftar efek video: grade sinema, LOG (flat), dan filter (LUT) yang dipilih di preview. */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(UnstableApi::class)
    fun effects(cine: Boolean, filt: Filt, log: Boolean): List<Effect> {
        val fx = ArrayList<Effect>()
        if (log) fx += Contrast(-0.30f)
        val a = filt.matrix
        if (a != null) {
            fx += Rgb(floatArrayOf(a[0], a[5], a[10], 0f, a[1], a[6], a[11], 0f, a[2], a[7], a[12], 0f, 0f, 0f, 0f, 1f))
            val off = (a[4] + a[9] + a[14]) / 3f / 255f
            if (kotlin.math.abs(off) > 0.001f) fx += Brightness(off.coerceIn(-1f, 1f))
        } else if (cine && !log) {
            fx += Contrast(0.12f)
            fx += RgbAdjustment.Builder().setRedScale(1.06f).setBlueScale(0.94f).build()
        }
        return fx
    }
}
