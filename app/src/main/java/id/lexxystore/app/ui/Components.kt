package id.lexxystore.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.max
import kotlin.math.min

object Lx {
    val Bg = Color(0xFF0B0B10)
    val Bg2 = Color(0xFF1B1B24)
    val Panel = Color(0xFF14141B)
    val Border = Color(0xFF272733)
    val Text = Color(0xFFE8E8F0)
    val Muted = Color(0xFF8A8AA0)
    val Green = Color(0xFF22C55E)
    val Orange = Color(0xFFF59E0B)
    val Red = Color(0xFFEF4444)
    val Purple = Color(0xFF7C4DFF)
    val Blue = Color(0xFF2E7DFF)
}

@Composable
fun LexxyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lx.Purple,
            background = Lx.Bg,
            surface = Lx.Panel,
            onSurface = Lx.Text,
            onBackground = Lx.Text
        ),
        content = content
    )
}

@Composable
fun Panel(
    title: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = Lx.Muted,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Lx.Panel)
            .border(1.dp, Lx.Border, shape)
            .padding(14.dp)
    ) {
        if (title != null) {
            Text(title, color = titleColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
fun CtrlButton(
    label: String,
    glyph: String,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = if (enabled) color else color.copy(alpha = 0.35f)
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .shadow(if (enabled) 6.dp else 0.dp, shape, ambientColor = c, spotColor = c)
            .clip(shape)
            .background(c.copy(alpha = 0.14f))
            .border(1.dp, c.copy(alpha = 0.85f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(glyph, color = c, fontSize = 24.sp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (enabled) Lx.Text else Lx.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OptChip(label: String, selected: Boolean, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) accent else Lx.Bg2)
            .border(1.dp, if (selected) accent else Lx.Border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.White else Lx.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SmallBtn(label: String, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .size(36.dp)
            .clip(shape)
            .background(Lx.Bg2)
            .border(1.dp, accent.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Lx.Text, fontSize = 18.sp)
    }
}

@Composable
fun Stepper(value: String, accent: Color, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SmallBtn("−", accent, onMinus)
        Box(Modifier.width(84.dp), contentAlignment = Alignment.Center) {
            Text(value, color = Lx.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        SmallBtn("+", accent, onPlus)
    }
}

@Composable
fun SettingRow(label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Lx.Bg2)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Lx.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun NumberDialog(
    title: String,
    unit: String,
    initial: Long,
    min: Long,
    onDismiss: () -> Unit,
    onOk: (Long) -> Unit
) {
    var t by remember { mutableStateOf(initial.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = t,
                onValueChange = { v -> t = v.filter { it.isDigit() }.take(7) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                suffix = { Text(unit) }
            )
        },
        confirmButton = {
            TextButton(onClick = { onOk(max(min, t.toLongOrNull() ?: min)) }) { Text("SIMPAN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("BATAL") } }
    )
}

@Composable
fun ConfidenceDialog(initial: Float, onDismiss: () -> Unit, onOk: (Float) -> Unit) {
    var v by remember { mutableFloatStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confidence Threshold") },
        text = {
            Column {
                Text("${(v * 100).toInt()}%", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Slider(value = v, onValueChange = { v = it }, valueRange = 0.5f..0.99f)
                Text(
                    "Makin tinggi makin ketat. Jika gambar sering tidak ditemukan, turunkan sedikit.",
                    color = Lx.Muted, fontSize = 12.sp
                )
            }
        },
        confirmButton = { TextButton(onClick = { onOk(v) }) { Text("SIMPAN") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("BATAL") } }
    )
}

/** Crop dengan empat slider (kiri, atas, kanan, bawah) di atas preview. */
@Composable
fun CropDialog(bmp: Bitmap, accent: Color, onDismiss: () -> Unit, onSave: (Bitmap) -> Unit) {
    var l by remember { mutableFloatStateOf(0f) }
    var t by remember { mutableFloatStateOf(0f) }
    var r by remember { mutableFloatStateOf(1f) }
    var b by remember { mutableFloatStateOf(1f) }
    val gap = 0.05f

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Lx.Panel) {
            Column(
                Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Crop gambar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Pilih hanya bagian tombol/ikon yang unik. Crop yang pas membuat pengenalan lebih akurat.",
                    color = Lx.Muted, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                ) {
                    Image(
                        bmp.asImageBitmap(), null,
                        Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val dim = Color(0xAA000000)
                        drawRect(dim, Offset(0f, 0f), Size(w, t * h))
                        drawRect(dim, Offset(0f, b * h), Size(w, h - b * h))
                        drawRect(dim, Offset(0f, t * h), Size(l * w, (b - t) * h))
                        drawRect(dim, Offset(r * w, t * h), Size(w - r * w, (b - t) * h))
                        drawRect(accent, Offset(l * w, t * h), Size((r - l) * w, (b - t) * h), style = Stroke(3f))
                    }
                }
                Text("Kiri", fontSize = 12.sp, color = Lx.Muted)
                Slider(value = l, onValueChange = { l = min(it, r - gap) }, valueRange = 0f..1f)
                Text("Atas", fontSize = 12.sp, color = Lx.Muted)
                Slider(value = t, onValueChange = { t = min(it, b - gap) }, valueRange = 0f..1f)
                Text("Kanan", fontSize = 12.sp, color = Lx.Muted)
                Slider(value = r, onValueChange = { r = max(it, l + gap) }, valueRange = 0f..1f)
                Text("Bawah", fontSize = 12.sp, color = Lx.Muted)
                Slider(value = b, onValueChange = { b = max(it, t + gap) }, valueRange = 0f..1f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("BATAL") }
                    TextButton(onClick = {
                        val x = (l * bmp.width).toInt().coerceIn(0, bmp.width - 8)
                        val y = (t * bmp.height).toInt().coerceIn(0, bmp.height - 8)
                        val w = ((r - l) * bmp.width).toInt().coerceIn(8, bmp.width - x)
                        val h = ((b - t) * bmp.height).toInt().coerceIn(8, bmp.height - y)
                        onSave(Bitmap.createBitmap(bmp, x, y, w, h))
                    }) { Text("SIMPAN") }
                }
            }
        }
    }
}
