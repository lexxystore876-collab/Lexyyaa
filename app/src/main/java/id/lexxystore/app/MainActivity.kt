package id.lexxystore.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import id.lexxystore.app.engine.EngineState
import id.lexxystore.app.service.ClickPicker
import id.lexxystore.app.service.ProjectionService
import id.lexxystore.app.ui.LexxyTheme
import id.lexxystore.app.ui.LobbyActions
import id.lexxystore.app.ui.LobbyScreen

class MainActivity : ComponentActivity() {

    private val resumeTick = mutableIntStateOf(0)

    private val captureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            val data = r.data
            if (r.resultCode == RESULT_OK && data != null) {
                val i = Intent(this, ProjectionService::class.java)
                    .putExtra(ProjectionService.EXTRA_CODE, r.resultCode)
                    .putExtra(ProjectionService.EXTRA_DATA, data)
                ContextCompat.startForegroundService(this, i)
            } else {
                EngineState.toast("Izin Screen Capture ditolak")
            }
        }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val actions = LobbyActions(
            requestCapture = {
                val mpm = getSystemService(MediaProjectionManager::class.java)
                captureLauncher.launch(mpm.createScreenCaptureIntent())
            },
            openAccessibility = {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                EngineState.toast("Cari \"Lexxy STORE.ID\" lalu aktifkan layanannya")
            },
            openOverlay = {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                )
            },
            pickClickPosition = {
                if (!Settings.canDrawOverlays(this)) {
                    EngineState.toast("Aktifkan izin Overlay dulu")
                } else {
                    EngineState.toast("Buka layar game dalam 5 detik, lalu ketuk posisi klik")
                    moveTaskToBack(true)
                    Handler(Looper.getMainLooper()).postDelayed({ ClickPicker.show(applicationContext) }, 5000)
                }
            }
        )

        setContent {
            LexxyTheme {
                LobbyScreen(resumeTick.intValue, actions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue = resumeTick.intValue + 1
    }
}
