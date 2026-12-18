package id.lexxystore.app.engine

import android.graphics.Bitmap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class Match(val x: Float, val y: Float, val score: Float)

/**
 * Template matching ZNCC (zero-mean normalized cross-correlation) murni Kotlin,
 * tanpa dependensi OpenCV. Pencarian kasar pada gambar diperkecil, lalu
 * disempurnakan pada resolusi penuh di sekitar kandidat terbaik.
 * Skor 1.0 = identik; Confidence Threshold dibandingkan dengan skor ini.
 */
object TemplateMatcher {

    private class Prep(val tz: FloatArray, val w: Int, val h: Int, val step: Int, val norm: Double, val n: Int)

    fun find(screen: Bitmap, tpl: Bitmap): Match? {
        if (tpl.width < 8 || tpl.height < 8) return null
        if (tpl.width >= screen.width || tpl.height >= screen.height) return null

        val f = when {
            min(tpl.width, tpl.height) >= 48 -> 4
            min(tpl.width, tpl.height) >= 24 -> 2
            else -> 1
        }

        // ---- Tahap kasar ----
        val sw = screen.width / f
        val sh = screen.height / f
        val tw = max(4, tpl.width / f)
        val th = max(4, tpl.height / f)
        if (tw >= sw || th >= sh) return null
        val sSmall = if (f == 1) screen else Bitmap.createScaledBitmap(screen, sw, sh, true)
        val tSmall = if (f == 1) tpl else Bitmap.createScaledBitmap(tpl, tw, th, true)
        val sg = gray(sSmall, 0, 0, sw, sh)
        val tg = gray(tSmall, 0, 0, tw, th)
        val pc = prep(tg, tw, th, stepFor(tw, th))
        if (pc.norm < 1e-6) return null // template polos, tidak bisa dicocokkan

        var best = -2.0
        var bx = 0
        var by = 0
        for (y in 0..(sh - th)) {
            for (x in 0..(sw - tw)) {
                val s = zncc(sg, sw, x, y, pc)
                if (s > best) {
                    best = s; bx = x; by = y
                }
            }
        }

        // ---- Tahap halus (resolusi penuh) ----
        val tgFull = gray(tpl, 0, 0, tpl.width, tpl.height)
        val pf = prep(tgFull, tpl.width, tpl.height, stepFor(tpl.width, tpl.height))
        if (pf.norm < 1e-6) return null
        val r = f + 2
        val cx = bx * f
        val cy = by * f
        val x0 = max(0, cx - r)
        val y0 = max(0, cy - r)
        val x1 = min(screen.width - tpl.width, cx + r)
        val y1 = min(screen.height - tpl.height, cy + r)
        if (x1 < x0 || y1 < y0) return null
        val rw = (x1 - x0) + tpl.width
        val rh = (y1 - y0) + tpl.height
        val win = gray(screen, x0, y0, rw, rh)

        var bestF = -2.0
        var fx = x0
        var fy = y0
        for (y in y0..y1) {
            for (x in x0..x1) {
                val s = zncc(win, rw, x - x0, y - y0, pf)
                if (s > bestF) {
                    bestF = s; fx = x; fy = y
                }
            }
        }
        return Match(
            x = fx + tpl.width / 2f,
            y = fy + tpl.height / 2f,
            score = bestF.coerceIn(-1.0, 1.0).toFloat()
        )
    }

    private fun stepFor(w: Int, h: Int): Int =
        max(1, ceil(sqrt(w.toDouble() * h / 600.0)).toInt())

    private fun gray(b: Bitmap, x: Int, y: Int, w: Int, h: Int): IntArray {
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, x, y, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val bl = c and 0xFF
            px[i] = (77 * r + 150 * g + 29 * bl) shr 8
        }
        return px
    }

    private fun prep(g: IntArray, w: Int, h: Int, step: Int): Prep {
        var n = 0
        var sum = 0L
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                sum += g[y * w + x]; n++
                x += step
            }
            y += step
        }
        val mean = sum.toDouble() / n
        val tz = FloatArray(n)
        var i = 0
        var ss = 0.0
        y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val d = (g[y * w + x] - mean).toFloat()
                tz[i++] = d
                ss += d.toDouble() * d
                x += step
            }
            y += step
        }
        return Prep(tz, w, h, step, sqrt(ss), n)
    }

    private fun zncc(sg: IntArray, sw: Int, ox: Int, oy: Int, p: Prep): Double {
        var sum = 0L
        var sum2 = 0L
        var num = 0.0
        var i = 0
        var y = 0
        while (y < p.h) {
            val row = (oy + y) * sw + ox
            var x = 0
            while (x < p.w) {
                val v = sg[row + x]
                sum += v
                sum2 += v * v
                num += p.tz[i] * v
                i++
                x += p.step
            }
            y += p.step
        }
        val varS = sum2 - sum.toDouble() * sum / p.n
        if (varS < 1e-6) return -1.0
        return num / (p.norm * sqrt(varS))
    }
}
