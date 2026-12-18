package id.lexxystore.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.content.IntentCompat
import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.engine.EngineState
import id.lexxystore.app.engine.ScreenCapture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Foreground service yang memegang MediaProjection (wajib sejak Android 10+). */
class ProjectionService : Service() {

    companion object {
        private const val NID = 4101
        const val EXTRA_CODE = "rc"
        const val EXTRA_DATA = "data"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getIntExtra(EXTRA_CODE, 0) ?: 0
        val data = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_DATA, Intent::class.java) }
        if (data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val n = AppGraph.notification(this, "Screen Capture aktif")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NID, n)
        }
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mpm.getMediaProjection(code, data)
            ScreenCapture.attach(this, projection)
            EngineState.log("Screen Capture: AKTIF")
            // Jika capture berhenti (mis. dari sistem), hentikan service ini.
            scope.launch {
                ScreenCapture.active.drop(1).collect { if (!it) stopSelf() }
            }
        } catch (e: Exception) {
            EngineState.log("ERROR: Screen Capture gagal (${e.message})")
            EngineState.toast("Screen Capture gagal diaktifkan")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        ScreenCapture.release()
        super.onDestroy()
    }
}
