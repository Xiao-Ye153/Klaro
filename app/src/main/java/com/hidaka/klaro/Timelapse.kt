package com.hidaka.klaro

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File

/** Gabungkan kumpulan JPEG jadi video H.264 (tanpa library tambahan). */
object Timelapse {
    fun encode(files: List<File>, out: File, fps: Int = 30): Boolean {
        if (files.isEmpty()) return false
        val probe = BitmapFactory.decodeFile(files[0].path) ?: return false
        val w = probe.width and 1.inv()
        val h = probe.height and 1.inv()
        probe.recycle()
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var surface: android.view.Surface? = null
        try {
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h)
            fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            fmt.setInteger(MediaFormat.KEY_BIT_RATE, (w * h * 4).coerceAtMost(40_000_000))
            fmt.setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            val c = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec = c
            c.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val s = c.createInputSurface()
            surface = s
            c.start()
            val m = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            var track = -1
            var started = false
            var outFrames = 0L
            val info = MediaCodec.BufferInfo()

            fun drain(end: Boolean) {
                if (end) c.signalEndOfInputStream()
                while (true) {
                    val idx = c.dequeueOutputBuffer(info, 10_000)
                    if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!end) return
                    } else if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        track = m.addTrack(c.outputFormat)
                        m.start()
                        started = true
                    } else if (idx >= 0) {
                        val buf = c.getOutputBuffer(idx)
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (buf != null && info.size > 0 && started) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            info.presentationTimeUs = outFrames * 1_000_000L / fps
                            outFrames++
                            m.writeSampleData(track, buf, info)
                        }
                        c.releaseOutputBuffer(idx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    }
                }
            }

            for (f in files) {
                val bmp = BitmapFactory.decodeFile(f.path) ?: continue
                val cv = s.lockCanvas(null)
                cv.drawBitmap(bmp, null, Rect(0, 0, w, h), null)
                s.unlockCanvasAndPost(cv)
                bmp.recycle()
                drain(false)
            }
            drain(true)
            return started
        } catch (e: Throwable) {
            Log.e("Klaro", "encode time-lapse gagal", e)
            return false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { surface?.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }
}
