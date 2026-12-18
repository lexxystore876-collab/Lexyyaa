package id.lexxystore.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.engine.EngineState

/** Overlay layar penuh: ketuk di mana saja untuk menetapkan koordinat Klik Manual. */
object ClickPicker {
    private var view: View? = null

    fun show(ctx: Context) {
        if (view != null) return
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = ctx.resources.displayMetrics.density

        val root = FrameLayout(ctx)
        root.setBackgroundColor(0x33000000)

        val hint = TextView(ctx).apply {
            text = "Ketuk posisi untuk KLIK MANUAL"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding((16 * d).toInt(), (10 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xCC101018.toInt())
                cornerRadius = 12 * d
                setStroke((1 * d).toInt(), 0xFF7C4DFF.toInt())
            }
        }
        root.addView(
            hint,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = (48 * d).toInt() }
        )

        val cancel = TextView(ctx).apply {
            text = "BATAL"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding((24 * d).toInt(), (12 * d).toInt(), (24 * d).toInt(), (12 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xFFEF4444.toInt())
                cornerRadius = 12 * d
            }
            setOnClickListener { dismiss(wm) }
        }
        root.addView(
            cancel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply { bottomMargin = (48 * d).toInt() }
        )

        root.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                val x = e.rawX.toInt()
                val y = e.rawY.toInt()
                AppGraph.update { it.copy(manualX = x, manualY = y) }
                EngineState.toast("Posisi klik manual: X=$x, Y=$y")
                EngineState.log("Posisi klik manual diatur ke ($x, $y)")
                dismiss(wm)
            }
            true
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try {
            wm.addView(root, lp)
            view = root
        } catch (e: Exception) {
            EngineState.toast("Gagal menampilkan overlay: ${e.message}")
        }
    }

    private fun dismiss(wm: WindowManager) {
        view?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        view = null
    }
}
