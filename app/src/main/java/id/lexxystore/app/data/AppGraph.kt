package id.lexxystore.app.data

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.widget.Toast
import id.lexxystore.app.R
import id.lexxystore.app.engine.Engine
import id.lexxystore.app.engine.EngineState
import id.lexxystore.app.engine.Steps
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Penyimpan state global aplikasi (konfigurasi, scope, channel notifikasi). */
object AppGraph {
    const val CHANNEL = "lexxy_channel"

    lateinit var app: Application
        private set
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val config = MutableStateFlow(MatchConfig())

    private lateinit var repo: ConfigRepository
    private val loaded = CompletableDeferred<Unit>()

    fun init(a: Application) {
        app = a
        repo = ConfigRepository(a)
        TemplateStore.init(a)
        val nm = a.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lexxy STORE.ID", NotificationManager.IMPORTANCE_LOW)
        )
        scope.launch {
            config.value = repo.read()
            EngineState.previewPlan(config.value)
            loaded.complete(Unit)
        }
        scope.launch(Dispatchers.Main) {
            EngineState.toasts.collect { Toast.makeText(a, it, Toast.LENGTH_LONG).show() }
        }
    }

    /** Ubah konfigurasi; langsung berlaku di UI dan disimpan otomatis. */
    fun update(transform: (MatchConfig) -> MatchConfig) {
        config.update(transform)
        if (!Engine.isActive) EngineState.previewPlan(config.value)
        scope.launch {
            loaded.await()
            repo.write(config.value)
        }
    }

    fun notification(ctx: Context, text: String): Notification =
        Notification.Builder(ctx, CHANNEL)
            .setContentTitle("Lexxy STORE.ID")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_bolt)
            .setOngoing(true)
            .build()
}
