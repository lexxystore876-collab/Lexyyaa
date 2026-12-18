package id.lexxystore.app.engine

import id.lexxystore.app.data.MatchConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RunStatus { READY, RUNNING, PAUSED, STOPPED, ERROR }
enum class StepState { PENDING, ACTIVE, DONE }
data class StepInfo(val title: String, val state: StepState)

/** State yang diamati oleh Lobby dan Floating Panel. */
object EngineState {
    val status = MutableStateFlow(RunStatus.READY)
    val steps = MutableStateFlow(
        Steps.build(MatchConfig()).map { StepInfo(it.title, StepState.PENDING) }
    )
    val currentStep = MutableStateFlow(0) // 1-based, 0 = belum ada
    val cycles = MutableStateFlow(0)
    val success = MutableStateFlow(0)
    val failed = MutableStateFlow(0)
    val elapsedSec = MutableStateFlow(0L)
    val logs = MutableStateFlow<List<String>>(emptyList())
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Synchronized
    fun log(msg: String) {
        val line = "[${fmt.format(Date())}] $msg"
        logs.update { (it + line).takeLast(200) }
    }

    fun toast(msg: String) {
        toasts.tryEmit(msg)
    }

    fun setPlan(titles: List<String>) {
        steps.value = titles.map { StepInfo(it, StepState.PENDING) }
        currentStep.value = 0
    }

    /** Saat tidak berjalan, daftar STEP mengikuti konfigurasi terbaru. */
    fun previewPlan(c: MatchConfig) {
        val s = status.value
        if (s != RunStatus.RUNNING && s != RunStatus.PAUSED) {
            setPlan(Steps.build(c).map { it.title })
        }
    }

    fun stepActive(i: Int) {
        currentStep.value = i + 1
        steps.update { l -> l.mapIndexed { idx, s -> if (idx == i) s.copy(state = StepState.ACTIVE) else s } }
    }

    fun stepDone(i: Int) {
        steps.update { l -> l.mapIndexed { idx, s -> if (idx == i) s.copy(state = StepState.DONE) else s } }
    }

    fun beginRun() {
        status.value = RunStatus.RUNNING
        cycles.value = 0
        success.value = 0
        failed.value = 0
        elapsedSec.value = 0
        currentStep.value = 0
        log("START - mesin otomatis berjalan")
    }

    fun cycleDone() {
        cycles.update { it + 1 }
        success.update { it + 1 }
        log("Siklus ${cycles.value} selesai")
    }

    fun error(msg: String) {
        status.value = RunStatus.ERROR
        failed.update { it + 1 }
        log("ERROR: $msg")
        toast(msg)
    }

    fun finish(msg: String) {
        status.value = RunStatus.STOPPED
        log(msg)
    }

    fun onStopped() {
        status.value = RunStatus.STOPPED
        steps.update { l -> l.map { it.copy(state = StepState.PENDING) } }
        currentStep.value = 0
        log("STOP - proses dihentikan")
    }
}
