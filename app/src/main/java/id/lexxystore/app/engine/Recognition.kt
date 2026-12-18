package id.lexxystore.app.engine

import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.data.TemplateStore
import id.lexxystore.app.data.Tpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Tes pengenalan gambar (tombol TES). Tidak melakukan klik. */
object Recognition {

    private fun pct(s: Float) = (s.coerceAtLeast(0f) * 100).toInt()

    suspend fun test(t: Tpl, waitMs: Long = 3000) {
        if (!ScreenCapture.active.value) {
            EngineState.toast("Screen Capture belum aktif. Aktifkan dulu di STATUS IZIN.")
            return
        }
        val tpl = TemplateStore.load(t)
        if (tpl == null) {
            EngineState.toast("Gambar ${t.label} belum tersimpan")
            return
        }
        EngineState.toast("Buka layar game. Tes ${t.label} dalam ${waitMs / 1000} detik...")
        delay(waitMs)
        val thr = AppGraph.config.value.confidence
        val m = withContext(Dispatchers.Default) {
            val f = ScreenCapture.grab(AppGraph.app)
            if (f == null) null else TemplateMatcher.find(f, tpl)
        }
        val msg = if (m == null) {
            "TES ${t.label}: tidak ada kecocokan"
        } else {
            val ok = if (m.score >= thr) "COCOK" else "di bawah threshold"
            "TES ${t.label}: skor ${pct(m.score)}% ($ok) di (${m.x.toInt()}, ${m.y.toInt()})"
        }
        EngineState.log(msg)
        EngineState.toast(msg)
    }

    suspend fun testAll(waitMs: Long = 3000) {
        if (!ScreenCapture.active.value) {
            EngineState.toast("Screen Capture belum aktif. Aktifkan dulu di STATUS IZIN.")
            return
        }
        EngineState.toast("Buka layar game. Tes semua gambar dalam ${waitMs / 1000} detik...")
        delay(waitMs)
        val thr = AppGraph.config.value.confidence
        val frame = withContext(Dispatchers.Default) { ScreenCapture.grab(AppGraph.app) }
        if (frame == null) {
            EngineState.toast("Tidak ada frame layar")
            return
        }
        var found = 0
        for (t in Tpl.values()) {
            val tpl = TemplateStore.load(t)
            if (tpl == null) {
                EngineState.log("TES ${t.label}: belum ada gambar")
                continue
            }
            val m = withContext(Dispatchers.Default) { TemplateMatcher.find(frame, tpl) }
            if (m != null && m.score >= thr) {
                found++
                EngineState.log("TES ${t.label}: COCOK ${pct(m.score)}% di (${m.x.toInt()}, ${m.y.toInt()})")
            } else {
                EngineState.log("TES ${t.label}: tidak cocok (skor ${pct(m?.score ?: 0f)}%)")
            }
        }
        EngineState.toast("Tes selesai: $found gambar cocok di layar ini. Lihat Log Aktivitas.")
    }
}
