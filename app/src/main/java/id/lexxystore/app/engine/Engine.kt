package id.lexxystore.app.engine

import android.os.SystemClock
import android.provider.Settings
import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.data.MatchConfig
import id.lexxystore.app.data.TemplateStore
import id.lexxystore.app.data.Tpl
import id.lexxystore.app.service.ClickAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/** Dilempar saat proses harus berhenti dengan aman (STEP gagal, izin dicabut, game tertutup). */
class FatalStop(msg: String) : Exception(msg)

/** Mesin otomatis. Hanya satu job yang boleh aktif pada satu waktu. */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val paused = MutableStateFlow(false)

    private const val VERIFY_RETRIES = 2
    private const val VERIFY_WAIT_MS = 3000L

    val isActive: Boolean get() = job?.isActive == true

    /** Pemeriksaan sebelum START. Mengembalikan pesan error, atau null jika siap. */
    fun preflight(): String? {
        if (ClickAccessibilityService.instance == null) return "Accessibility Service belum aktif"
        if (!Settings.canDrawOverlays(AppGraph.app)) return "Izin Overlay belum aktif"
        if (!ScreenCapture.active.value) return "Izin Screen Capture belum aktif"
        val missing = Tpl.values().filter { !TemplateStore.exists(it) }
        if (missing.isNotEmpty()) {
            return "Gambar template belum lengkap: " + missing.joinToString { it.label }
        }
        return null
    }

    @Synchronized
    fun start(): Boolean {
        if (job?.isActive == true) {
            if (paused.value) resume()
            return true
        }
        val err = preflight()
        if (err != null) {
            EngineState.log("ERROR: $err")
            EngineState.toast(err)
            return false
        }
        paused.value = false
        job = scope.launch { runLoop() }
        return true
    }

    @Synchronized
    fun pause() {
        if (job?.isActive != true || EngineState.status.value != RunStatus.RUNNING) return
        paused.value = true
        EngineState.status.value = RunStatus.PAUSED
        EngineState.log("PAUSE - semua aksi otomatis ditahan")
    }

    @Synchronized
    fun resume() {
        if (job?.isActive != true || EngineState.status.value != RunStatus.PAUSED) return
        paused.value = false
        EngineState.status.value = RunStatus.RUNNING
        EngineState.log("RESUME - dilanjutkan")
    }

    @Synchronized
    fun stop() {
        val j = job
        val s = EngineState.status.value
        if (j == null && (s == RunStatus.READY || s == RunStatus.STOPPED)) return
        j?.cancel()
        job = null
        paused.value = false
        EngineState.onStopped()
    }

    // ------------------------------------------------------------------

    private suspend fun runLoop() {
        EngineState.beginRun()
        val ticker = scope.launch {
            while (true) {
                delay(1000)
                if (EngineState.status.value == RunStatus.RUNNING) EngineState.elapsedSec.update { it + 1 }
            }
        }
        try {
            var done = 0
            while (currentCoroutineContext().isActive) {
                // Snapshot konfigurasi per siklus: perubahan saat RUNNING berlaku mulai siklus berikutnya.
                val cfg = AppGraph.config.value
                val plan = Steps.build(cfg)
                EngineState.setPlan(plan.map { it.title })
                for ((i, spec) in plan.withIndex()) {
                    EngineState.stepActive(i)
                    EngineState.log("STEP ${i + 1}/${plan.size}: ${spec.title}")
                    execute(spec, cfg)
                    EngineState.stepDone(i)
                    pausableDelay(cfg.normalDelayMs)
                }
                done++
                EngineState.cycleDone()
                if (cfg.repeatCount > 0 && done >= cfg.repeatCount) {
                    EngineState.finish("Selesai: $done siklus")
                    return
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FatalStop) {
            EngineState.error(e.message ?: "Error")
        } catch (e: Exception) {
            EngineState.error("Error tak terduga: ${e.message}")
        } finally {
            ticker.cancel()
        }
    }

    private suspend fun execute(spec: StepSpec, cfg: MatchConfig) {
        when (spec) {
            is StepSpec.Find -> {
                val m = locate(spec.tpl, cfg)
                clickAndVerify(spec.tpl, m, cfg)
            }
            is StepSpec.MyPlus -> {
                val m = locate(Tpl.MYPLUS, cfg)
                myPlus(m, spec.count, cfg)
            }
            is StepSpec.Manual -> {
                tap(cfg.manualX.toFloat(), cfg.manualY.toFloat())
                EngineState.log("Klik manual (${cfg.manualX}, ${cfg.manualY}) OK")
            }
        }
    }

    // ---------------------- pencarian & klik --------------------------

    private suspend fun locate(t: Tpl, cfg: MatchConfig): Match {
        val tpl = TemplateStore.load(t) ?: throw FatalStop("Template ${t.label} tidak ada")
        var deadline = SystemClock.elapsedRealtime() + cfg.searchTimeoutMs
        var best = 0f
        EngineState.log("Mencari gambar: ${t.label}")
        while (true) {
            deadline += awaitRunnable() // waktu PAUSE tidak menghabiskan timeout
            ensureAlive()
            val m = findOnce(tpl)
            if (m != null) {
                best = max(best, m.score)
                if (m.score >= cfg.confidence) {
                    EngineState.log(
                        "Ditemukan ${t.label} (${pct(m.score)}%) di (${m.x.toInt()}, ${m.y.toInt()})"
                    )
                    return m
                }
            }
            if (SystemClock.elapsedRealtime() >= deadline) {
                throw FatalStop(
                    "Gambar ${t.label} tidak ditemukan dalam ${cfg.searchTimeoutMs} ms (skor terbaik ${pct(best)}%)"
                )
            }
            delay(250)
        }
    }

    private fun findOnce(tpl: android.graphics.Bitmap): Match? {
        val frame = ScreenCapture.grab(AppGraph.app) ?: return null
        return TemplateMatcher.find(frame, tpl)
    }

    private suspend fun clickAndVerify(t: Tpl, first: Match, cfg: MatchConfig) {
        val tpl = TemplateStore.load(t) ?: throw FatalStop("Template ${t.label} tidak ada")
        var m = first
        for (attempt in 0..VERIFY_RETRIES) {
            tap(m.x, m.y)
            EngineState.log("Klik ${t.label} di (${m.x.toInt()}, ${m.y.toInt()}) OK")
            if (!cfg.verifyClick) return
            if (waitGone(tpl, cfg)) {
                EngineState.log("Terverifikasi: tampilan berubah")
                return
            }
            if (attempt < VERIFY_RETRIES) {
                EngineState.log("Tampilan belum berubah, ulangi klik (${attempt + 1}/$VERIFY_RETRIES)")
                val again = findOnce(tpl)
                if (again == null || again.score < cfg.confidence) return // sudah hilang
                m = again
            }
        }
        throw FatalStop("Klik ${t.label} tidak mengubah tampilan setelah $VERIFY_RETRIES kali ulang")
    }

    /** True jika gambar sudah tidak terlihat dalam batas waktu verifikasi. */
    private suspend fun waitGone(tpl: android.graphics.Bitmap, cfg: MatchConfig): Boolean {
        var left = VERIFY_WAIT_MS
        while (left > 0) {
            awaitRunnable()
            ensureAlive()
            val m = findOnce(tpl)
            if (m == null || m.score < cfg.confidence) return true
            delay(250)
            left -= 250
        }
        return false
    }

    private suspend fun myPlus(m: Match, count: Int, cfg: MatchConfig) {
        EngineState.log("MY+ ditemukan, klik beruntun $count kali")
        for (i in 1..count) {
            tap(m.x, m.y)
            if (cfg.myPlusIntervalMs > 0 && i < count) pausableDelay(cfg.myPlusIntervalMs)
        }
        EngineState.log("MY+ selesai ($count klik)")
    }

    private suspend fun tap(x: Float, y: Float) {
        awaitRunnable()
        ensureAlive()
        val svc = ClickAccessibilityService.instance
            ?: throw FatalStop("Accessibility Service terputus")
        var ok = svc.tap(x, y)
        if (!ok) {
            delay(100)
            awaitRunnable()
            ensureAlive()
            ok = svc.tap(x, y)
        }
        if (!ok) throw FatalStop("Gesture klik dibatalkan oleh sistem")
    }

    // ---------------------- pause, delay, keamanan --------------------

    /** Menunggu selama PAUSE. Mengembalikan lama waktu menunggu (ms). */
    private suspend fun awaitRunnable(): Long {
        currentCoroutineContext().ensureActive()
        if (!paused.value) return 0
        val t0 = SystemClock.elapsedRealtime()
        paused.first { !it }
        return SystemClock.elapsedRealtime() - t0
    }

    private suspend fun pausableDelay(ms: Long) {
        var left = ms
        while (left > 0) {
            awaitRunnable()
            val d = min(50L, left)
            delay(d)
            left -= d
        }
    }

    private fun ensureAlive() {
        if (ClickAccessibilityService.instance == null) throw FatalStop("Izin Accessibility dicabut")
        if (!ScreenCapture.active.value) throw FatalStop("Screen Capture berhenti")
        if (!Settings.canDrawOverlays(AppGraph.app)) throw FatalStop("Izin Overlay dicabut")
        val pkg = AppGraph.config.value.gamePackage.trim()
        if (pkg.isNotEmpty()) {
            val fg = ClickAccessibilityService.foregroundPackage.value
            if (fg.isNotEmpty() && fg != pkg && fg != AppGraph.app.packageName && fg != "com.android.systemui") {
                throw FatalStop("Game ditutup ($fg sedang di depan)")
            }
        }
    }

    private fun pct(s: Float): Int = (s.coerceAtLeast(0f) * 100).toInt()
}
