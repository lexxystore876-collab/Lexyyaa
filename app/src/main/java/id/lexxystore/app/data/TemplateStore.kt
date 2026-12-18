package id.lexxystore.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.FileOutputStream

enum class Tpl(val key: String, val label: String) {
    PERSIAPAN("persiapan", "PERSIAPAN PERTANDINGAN"),
    MULAI("mulai", "MULAI PERTANDINGAN"),
    MYPLUS("myplus", "MY+"),
    NEXT("next", "NEXT / CONTINUE"),
    TANTANG("tantang", "MENANTANG KEMBALI"),
    KONFIRMASI("konfirmasi", "KONFIRMASI")
}

/** Enam gambar template disimpan sebagai PNG di penyimpanan internal aplikasi. */
object TemplateStore {
    private lateinit var dir: File

    /** Naik setiap kali ada template yang berubah, supaya UI menyegarkan preview. */
    val version = MutableStateFlow(0)

    fun init(ctx: Context) {
        dir = File(ctx.filesDir, "templates").apply { mkdirs() }
    }

    private fun file(t: Tpl) = File(dir, "${t.key}.png")

    fun exists(t: Tpl): Boolean = file(t).exists()

    fun load(t: Tpl): Bitmap? =
        if (exists(t)) BitmapFactory.decodeFile(file(t).absolutePath) else null

    fun save(t: Tpl, bmp: Bitmap) {
        FileOutputStream(file(t)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        version.update { it + 1 }
    }
}
