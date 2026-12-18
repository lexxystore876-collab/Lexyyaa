package id.lexxystore.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.engine.Engine
import id.lexxystore.app.engine.EngineState
import id.lexxystore.app.engine.RunStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Panel kontrol kecil yang melayang di atas game: START / PAUSE / STOP + STEP aktif. */
class FloatingPanelService : Service() {

    companion object {
        private const val NID = 4102
        val showing = MutableStateFlow(false)

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, FloatingPanelService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FloatingPanelService::class.java))
        }
    }

    private var wm: WindowManager? = null
    private var root: View? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (root == null) setup()
        return START_NOT_STICKY
    }

    private fun setup() {
        val n = AppGraph.notification(this, "Panel kontrol aktif")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NID, n)
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val wmgr = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm = wmgr
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(0xE6101018.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xFF7C4DFF.toInt())
            }
        }

        // Header (area geser)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF8A8AA0.toInt())
            }
        }
        header.addView(dot, LinearLayout.LayoutParams(dp(10), dp(10)))
        val statusText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(dp(8), 0, dp(14), 0)
            text = "READY"
        }
        header.addView(statusText)
        val minBtn = TextView(this).apply {
            text = "–"
            setTextColor(0xFFB0B0C8.toInt())
            textSize = 18f
            setPadding(dp(8), 0, dp(4), 0)
        }
        header.addView(minBtn)
        box.addView(header)

        // Badan panel
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val stepText = TextView(this).apply {
            setTextColor(0xFFB0B0C8.toInt())
            textSize = 11f
            setPadding(0, dp(6), 0, dp(6))
            text = "STEP -"
        }
        body.addView(stepText)

        fun btn(label: String, color: Int, onClick: () -> Unit): TextView = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor((color and 0x00FFFFFF) or 0x33000000)
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), color)
            }
            setOnClickListener { onClick() }
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val lpBtn = { LinearLayout.LayoutParams(dp(46), dp(40)).apply { rightMargin = dp(6) } }
        row.addView(btn("▶", 0xFF22C55E.toInt()) { Engine.start() }, lpBtn())
        row.addView(btn("II", 0xFFF59E0B.toInt()) {
            if (EngineState.status.value == RunStatus.PAUSED) Engine.resume() else Engine.pause()
        }, lpBtn())
        row.addView(btn("■", 0xFFEF4444.toInt()) { Engine.stop() }, lpBtn())
        body.addView(row)
        box.addView(body)

        var minimized = false
        minBtn.setOnClickListener {
            minimized = !minimized
            body.visibility = if (minimized) View.GONE else View.VISIBLE
            minBtn.text = if (minimized) "+" else "–"
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(120)
        }

        // Geser panel lewat header
        var sx = 0
        var sy = 0
        var tx = 0f
        var ty = 0f
        header.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - tx).toInt()
                    lp.y = sy + (e.rawY - ty).toInt()
                    try { wmgr.updateViewLayout(box, lp) } catch (_: Exception) {}
                }
            }
            true
        }

        try {
            wmgr.addView(box, lp)
        } catch (e: Exception) {
            EngineState.toast("Gagal menampilkan panel: ${e.message}")
            stopSelf()
            return
        }
        root = box
        showing.value = true

        scope.launch {
            combine(EngineState.status, EngineState.currentStep, EngineState.steps) { s, c, l ->
                Triple(s, c, l.size)
            }.collect { (s, c, total) ->
                val color = when (s) {
                    RunStatus.READY -> 0xFF8A8AA0.toInt()
                    RunStatus.RUNNING -> 0xFF22C55E.toInt()
                    RunStatus.PAUSED -> 0xFFF59E0B.toInt()
                    RunStatus.STOPPED -> 0xFF8A8AA0.toInt()
                    RunStatus.ERROR -> 0xFFEF4444.toInt()
                }
                (dot.background as GradientDrawable).setColor(color)
                statusText.text = s.name
                stepText.text = "STEP ${if (c == 0) "-" else c.toString()} / $total"
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        root?.let {
            try { wm?.removeView(it) } catch (_: Exception) {}
        }
        root = null
        showing.value = false
        super.onDestroy()
    }
}
