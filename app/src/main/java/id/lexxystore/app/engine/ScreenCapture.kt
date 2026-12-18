package id.lexxystore.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow

/** Menangkap layar lewat MediaProjection (izin diberikan pengguna). */
object ScreenCapture {
    val active = MutableStateFlow(false)

    private var mp: MediaProjection? = null
    private var reader: ImageReader? = null
    private var vd: VirtualDisplay? = null
    private var curW = 0
    private var curH = 0
    private var dpi = 320
    private var last: Bitmap? = null

    fun realSize(ctx: Context): Pair<Int, Int> {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            Pair(b.width(), b.height())
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            Pair(m.widthPixels, m.heightPixels)
        }
    }

    @Synchronized
    fun attach(ctx: Context, projection: MediaProjection) {
        release()
        mp = projection
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                release()
            }
        }, Handler(Looper.getMainLooper()))
        val (w, h) = realSize(ctx)
        dpi = ctx.resources.displayMetrics.densityDpi
        curW = w
        curH = h
        val rd = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        reader = rd
        vd = projection.createVirtualDisplay(
            "LexxyCapture", w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            rd.surface, null, null
        )
        last = null
        active.value = true
    }

    @Synchronized
    fun release() {
        val p = mp
        mp = null
        try { vd?.release() } catch (_: Exception) {}
        try { reader?.close() } catch (_: Exception) {}
        vd = null
        reader = null
        last = null
        active.value = false
        try { p?.stop() } catch (_: Exception) {}
    }

    /**
     * Ambil frame terbaru. VirtualDisplay hanya mengirim frame saat layar berubah,
     * jadi jika tidak ada frame baru, frame terakhir (layar masih sama) dikembalikan.
     * Dipanggil dari thread latar belakang.
     */
    @Synchronized
    fun grab(ctx: Context): Bitmap? {
        if (mp == null || reader == null) return null
        val (w, h) = realSize(ctx)
        if (w != curW || h != curH) rebuild(w, h)
        val rd = reader ?: return null

        var img: Image? = null
        val t0 = SystemClock.elapsedRealtime()
        while (true) {
            img = rd.acquireLatestImage()
            if (img != null || last != null || SystemClock.elapsedRealtime() - t0 > 1000) break
            Thread.sleep(30)
        }
        if (img != null) {
            try {
                last = toBitmap(img)
            } finally {
                img.close()
            }
        }
        return last
    }

    private fun rebuild(w: Int, h: Int) {
        try { reader?.close() } catch (_: Exception) {}
        val rd = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        reader = rd
        vd?.surface = rd.surface
        vd?.resize(w, h, dpi)
        curW = w
        curH = h
        last = null
    }

    private fun toBitmap(img: Image): Bitmap {
        val w = img.width
        val h = img.height
        val plane = img.planes[0]
        val ps = plane.pixelStride
        val rs = plane.rowStride
        val pad = rs - ps * w
        val raw = Bitmap.createBitmap(w + pad / ps, h, Bitmap.Config.ARGB_8888)
        raw.copyPixelsFromBuffer(plane.buffer)
        if (pad == 0) return raw
        val cropped = Bitmap.createBitmap(raw, 0, 0, w, h)
        raw.recycle()
        return cropped
    }
}
