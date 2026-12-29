package com.karapp.drawguidance.ui.screens.sketch3d

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * v56 aşama 13 videoların MP4 yazıcısı: kareler cihazın H.264 kodlayıcısına YUV arabelleğiyle (v66; olmazsa giriş yüzeyiyle)
 * verilir, MediaMuxer ile MP4'e konur. [publish] dosyayı galeriye (Movies/DrawGuidance ya da GIF için Pictures/DrawGuidance)
 * kopyalar.
 */
object OrbitMp4 {

    private const val MIME = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val TIMEOUT_US = 10_000L

    /** v59 C4 cihazda HEVC (H.265) kodlayıcı var mı (bu boyutta). */
    fun hevcAvailable(w: Int = 1920, h: Int = 1080): Boolean = runCatching {
        android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, true) } &&
                runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_HEVC).videoCapabilities.isSizeSupported(w, h) }.getOrDefault(false)
        }
    }.getOrDefault(false)

    /**
     * v59 C4 PNG dizisi: kareler sıra numaralı PNG olarak ZIP'e (saydamlık korunur). v59 madde 5: kareler ve PNG
     * sıkıştırması [workers] iş parçacığında aynı anda; ZIP'e sırayla yazılır.
     */
    fun encodePngSequence(out: File, w: Int, h: Int, frames: Int, workers: Int = 1, cancelled: () -> Boolean = { false }, frame: (Int) -> IntArray) {
        java.util.zip.ZipOutputStream(out.outputStream().buffered()).use { zip ->
            com.karapp.drawguidance.content.model3d.VideoFrames.render(frames, workers, { i -> com.karapp.drawguidance.content.model3d.PngWriter.encode(frame(i), w, h) }, cancelled) { i, png ->
                zip.putNextEntry(java.util.zip.ZipEntry("frame_%04d.png".format(i + 1)))
                zip.write(png)
                zip.closeEntry()
            }
        }
    }

    /** Bir kodlayıcıyla yazma denemesi: kodlayıcının istediği boyut (hizalı, en küçükten büyük) ve bit hızı. */
    private class Plan(val codec: String?, val w: Int, val h: Int, val bitrate: Int, val surface: Boolean)

    /** Kodlayıcı bu kadar süre hiç ilerlemezse deneme bırakılır (ekran "Kaydediliyor"da takılı kalmaz). */
    private const val STALL_MS = 15_000L

    /**
     * v66 cihazdaki kodlayıcılar, sistemin sırasıyla. Boyut kodlayıcının hizasına ve en küçük boyutuna tamamlanır (dar seçim
     * ya da 16'ya bölünmeyen kenar kodlayıcıyı açtırmıyordu). Önce YUV arabelleği (kare zamanları bizim), olmazsa giriş yüzeyi.
     */
    private fun plans(mime: String, w: Int, h: Int, bitrate: Int): List<Plan> {
        val infos = runCatching {
            android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.filter { i -> i.isEncoder && i.supportedTypes.any { it.equals(mime, true) } }
        }.getOrDefault(emptyList())
        val yuv = ArrayList<Plan>(); val surface = ArrayList<Plan>()
        for (info in infos) runCatching {
            val caps = info.getCapabilitiesForType(mime); val v = caps.videoCapabilities
            val (ew, eh) = com.karapp.drawguidance.content.model3d.VideoFrames.encoderSize(w, h, v.widthAlignment, v.heightAlignment, v.supportedWidths.lower, v.supportedHeights.lower)
            if (!v.isSizeSupported(ew, eh)) return@runCatching
            val rate = v.bitrateRange.clamp(bitrate)
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible in caps.colorFormats) yuv += Plan(info.name, ew, eh, rate, false)
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface in caps.colorFormats) surface += Plan(info.name, ew, eh, rate, true)
        }
        return yuv + surface + Plan(null, (w + 1) / 2 * 2, (h + 1) / 2 * 2, bitrate, true)
    }

    /**
     * [frame] i. karenin ARGB pikselleri (boyu w·h). [hevc] true ise H.265. v59 madde 5: kareler [workers] iş parçacığında
     * aynı anda çizilir, kodlayıcıya sırayla verilir. v66: bir kodlayıcı açılamaz ya da yazamazsa sıradaki denenir.
     */
    fun encode(out: File, w: Int, h: Int, fps: Int, frames: Int, hevc: Boolean = false, workers: Int = 1, cancelled: () -> Boolean = { false }, bitrate: Int = w * h * 4, frame: (Int) -> IntArray) {
        val mime = if (hevc) MediaFormat.MIMETYPE_VIDEO_HEVC else MIME
        // çizim hatası kodlayıcı hatası değildir: başka kodlayıcıyla yeniden denenmez
        val drawing = java.util.concurrent.atomic.AtomicReference<Throwable?>()
        val source: (Int) -> IntArray = { i -> try { frame(i) } catch (t: Throwable) { drawing.set(t); throw t } }
        var problem: Throwable? = null
        for (p in plans(mime, w, h, bitrate)) {
            try {
                write(out, p, mime, w, h, fps, frames, workers, cancelled, source)
                return
            } catch (t: Throwable) {
                out.delete()
                if (drawing.get() != null || t is OutOfMemoryError || t is InterruptedException || t is kotlinx.coroutines.CancellationException) throw t
                com.karapp.drawguidance.diagnostics.AppLog.w("Video", "Kodlayıcı yazamadı: ${p.codec ?: "varsayılan"} ${p.w}x${p.h} ${if (p.surface) "yüzey" else "yuv"}", t)
                problem = t
            }
        }
        throw problem ?: IllegalStateException("video kodlayıcı yok")
    }

    private fun write(out: File, p: Plan, mime: String, w: Int, h: Int, fps: Int, frames: Int, workers: Int, cancelled: () -> Boolean, frame: (Int) -> IntArray) {
        val format = MediaFormat.createVideoFormat(mime, p.w, p.h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, if (p.surface) MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface else MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, p.bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (!p.surface && Build.VERSION.SDK_INT >= 24) {
                setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT601_NTSC)
                setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
                setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
            }
        }
        val codec = if (p.codec != null) MediaCodec.createByCodecName(p.codec) else MediaCodec.createEncoderByType(mime)
        var surface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var bmp: Bitmap? = null
        var muxing = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            if (p.surface) { surface = codec.createInputSurface(); bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
            codec.start()
            val mux = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            val info = MediaCodec.BufferInfo()
            var track = -1
            var written = 0
            var ended = false
            var moved = System.nanoTime()
            fun stalled() = (System.nanoTime() - moved) / 1_000_000 > STALL_MS
            /** Hazır çıkışları dosyaya yazar; [wait] µs bekler. Bir şey okunduysa true. */
            fun drain(wait: Long): Boolean {
                val idx = codec.dequeueOutputBuffer(info, wait)
                if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = mux.addTrack(codec.outputFormat); mux.start(); muxing = true; return true }
                if (idx < 0) return false
                val buf = codec.getOutputBuffer(idx)
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                if (info.size > 0 && muxing && buf != null) {
                    buf.position(info.offset); buf.limit(info.offset + info.size)
                    // yüzeyde kodlayıcı karenin çizildiği anı yazar (video çizim hızında oynardı): zaman kare sırasından
                    if (p.surface) info.presentationTimeUs = written * 1_000_000L / fps
                    mux.writeSampleData(track, buf, info)
                    written++
                }
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) ended = true
                codec.releaseOutputBuffer(idx, false)
                moved = System.nanoTime()
                return true
            }
            fun input(): Int {
                while (true) {
                    while (drain(0)) Unit
                    val i = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (i >= 0) { moved = System.nanoTime(); return i }
                    if (stalled()) error("kodlayıcı kare almıyor")
                }
            }
            var given = 0
            com.karapp.drawguidance.content.model3d.VideoFrames.render(frames, workers, frame, cancelled) { i, px ->
                moved = System.nanoTime()
                val on = surface
                if (on != null) {
                    val b = bmp!!
                    b.setPixels(px, 0, w, 0, 0, w, h)
                    val c = on.lockHardwareCanvas()
                    try { c.drawColor(px[0] or (0xFF shl 24)); c.drawBitmap(b, ((p.w - w) / 2).toFloat(), ((p.h - h) / 2).toFloat(), null) } finally { on.unlockCanvasAndPost(c) }
                    while (drain(if (i == 0) TIMEOUT_US else 0)) Unit
                } else {
                    val idx = input()
                    val size = codec.getInputBuffer(idx)?.capacity() ?: (p.w * p.h * 3 / 2)
                    fill(codec.getInputImage(idx) ?: error("giriş resmi yok"), px, w, h, p.w, p.h)
                    codec.queueInputBuffer(idx, 0, size, i * 1_000_000L / fps, 0)
                    while (drain(0)) Unit
                }
                given++
            }
            if (p.surface) codec.signalEndOfInputStream()
            else codec.queueInputBuffer(input(), 0, 0, given * 1_000_000L / fps, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            moved = System.nanoTime()
            while (!ended) if (!drain(TIMEOUT_US) && stalled()) error("kodlayıcı bitirmiyor")
            if (cancelled()) return
            check(muxing && written > given / 2) { "yalnız $written / $given kare yazıldı" }
            muxing = false
            mux.stop()
            check(out.length() > 0) { "dosya boş" }
        } finally {
            bmp?.recycle()
            runCatching { codec.stop() }; runCatching { codec.release() }; surface?.release()
            if (muxing) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    /** ARGB kareyi kodlayıcının YUV 4:2:0 resmine yazar (BT.601, sınırlı aralık); kareden büyük resimde kenar pikselleri uzatılır. */
    private fun fill(image: android.media.Image, px: IntArray, w: Int, h: Int, iw: Int, ih: Int) {
        val ox = (iw - w) / 2; val oy = (ih - h) / 2
        val xs = IntArray(iw) { (it - ox).coerceIn(0, w - 1) }
        val (yp, up, vp) = image.planes
        val yb = yp.buffer; val row = ByteArray(iw)
        for (y in 0 until ih) {
            val s = (y - oy).coerceIn(0, h - 1) * w
            for (x in 0 until iw) { val c = px[s + xs[x]]; row[x] = (((66 * (c shr 16 and 255) + 129 * (c shr 8 and 255) + 25 * (c and 255) + 128) shr 8) + 16).toByte() }
            if (yp.pixelStride == 1) { yb.position(y * yp.rowStride); yb.put(row, 0, iw) } else for (x in 0 until iw) yb.put(y * yp.rowStride + x * yp.pixelStride, row[x])
        }
        val ub = up.buffer; val vb = vp.buffer
        for (y in 0 until ih / 2) {
            val s0 = (y * 2 - oy).coerceIn(0, h - 1) * w; val s1 = (y * 2 + 1 - oy).coerceIn(0, h - 1) * w
            val ur = y * up.rowStride; val vr = y * vp.rowStride
            for (x in 0 until iw / 2) {
                val x0 = xs[x * 2]; val x1 = xs[x * 2 + 1]
                val a = px[s0 + x0]; val b = px[s0 + x1]; val c = px[s1 + x0]; val d = px[s1 + x1]
                val r = ((a shr 16 and 255) + (b shr 16 and 255) + (c shr 16 and 255) + (d shr 16 and 255) + 2) shr 2
                val g = ((a shr 8 and 255) + (b shr 8 and 255) + (c shr 8 and 255) + (d shr 8 and 255) + 2) shr 2
                val l = ((a and 255) + (b and 255) + (c and 255) + (d and 255) + 2) shr 2
                ub.put(ur + x * up.pixelStride, (((-38 * r - 74 * g + 112 * l + 128) shr 8) + 128).toByte())
                vb.put(vr + x * vp.pixelStride, (((112 * r - 94 * g - 18 * l + 128) shr 8) + 128).toByte())
            }
        }
    }

    /** Dosyayı galeriye kopyalar; içerik adresi (eski sürümlerde dosya yolu) döner. */
    fun publish(context: Context, file: File, mime: String): String? = runCatching {
        val video = mime.startsWith("video/")
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES) + "/DrawGuidance")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val coll = if (video) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = context.contentResolver.insert(coll, values) ?: return@runCatching null
            // yazılamayan kayıt galeride boş dosya olarak kalmaz
            val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) }; true } == true }.getOrDefault(false)
            if (!ok) { runCatching { context.contentResolver.delete(uri, null, null) }; return@runCatching null }
            values.clear(); values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES), "DrawGuidance")
            dir.mkdirs()
            val dst = File(dir, file.name)
            file.copyTo(dst, overwrite = true)
            android.net.Uri.fromFile(dst).toString()
        }
    }.getOrNull()
}
