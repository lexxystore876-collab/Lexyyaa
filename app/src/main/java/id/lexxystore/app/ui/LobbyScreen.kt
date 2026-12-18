package id.lexxystore.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.lexxystore.app.R
import id.lexxystore.app.data.AppGraph
import id.lexxystore.app.data.TemplateStore
import id.lexxystore.app.data.Tpl
import id.lexxystore.app.engine.Engine
import id.lexxystore.app.engine.EngineState
import id.lexxystore.app.engine.Recognition
import id.lexxystore.app.engine.RunStatus
import id.lexxystore.app.engine.ScreenCapture
import id.lexxystore.app.engine.StepState
import id.lexxystore.app.service.ClickAccessibilityService
import id.lexxystore.app.service.FloatingPanelService
import kotlinx.coroutines.launch

class LobbyActions(
    val requestCapture: () -> Unit,
    val openAccessibility: () -> Unit,
    val openOverlay: () -> Unit,
    val pickClickPosition: () -> Unit
)

@Composable
fun LobbyScreen(tick: Int, actions: LobbyActions) {
    val cfg by AppGraph.config.collectAsState()
    val accent = if (cfg.theme == "blue") Lx.Blue else Lx.Purple

    BoxWithConstraints(Modifier.fillMaxSize().background(Lx.Bg)) {
        val wide = maxWidth >= 840.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Banner()
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusPanel()
                        ProgressPanel(accent)
                        ManualPanel(accent, actions)
                    }
                    Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ControlPanel(tick)
                        MatchPanel(accent)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermPanel(tick, actions)
                        ImagePanel(accent)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1.6f)) { LogPanel() }
                    Column(Modifier.weight(1f)) { StatPanel() }
                    Column(Modifier.weight(0.8f)) { ThemePanel(accent) }
                }
            } else {
                StatusPanel()
                ControlPanel(tick)
                PermPanel(tick, actions)
                ProgressPanel(accent)
                MatchPanel(accent)
                ImagePanel(accent)
                ManualPanel(accent, actions)
                LogPanel()
                StatPanel()
                ThemePanel(accent)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---------------------------------------------------------------- Banner

@Composable
private fun Banner() {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF05060C))
            .border(1.dp, Lx.Border, shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.banner_lexxy),
            contentDescription = "Lexxy STORE.ID - Pusat Akun Aman",
            modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
            contentScale = ContentScale.Fit
        )
    }
}

// ---------------------------------------------------------------- Status sistem

@Composable
private fun StatusPanel() {
    val status by EngineState.status.collectAsState()
    val cur by EngineState.currentStep.collectAsState()
    val steps by EngineState.steps.collectAsState()
    val cycles by EngineState.cycles.collectAsState()

    val (color, desc) = when (status) {
        RunStatus.READY -> Lx.Green to "Sistem siap menjalankan otomatisasi"
        RunStatus.RUNNING -> Lx.Green to "Otomatisasi sedang berjalan"
        RunStatus.PAUSED -> Lx.Orange to "Dijeda - tidak ada klik"
        RunStatus.STOPPED -> Lx.Muted to "Proses dihentikan"
        RunStatus.ERROR -> Lx.Red to "Terjadi error - lihat Log Aktivitas"
    }
    Panel("STATUS SISTEM", titleColor = Lx.Text) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(status.name, color = color, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                }
                Spacer(Modifier.height(4.dp))
                Text(desc, color = Lx.Muted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniBox("STEP SAAT INI", if (cur == 0) "-" else cur.toString(), "DARI ${steps.size}")
                MiniBox("SIKLUS", cycles.toString(), null)
            }
        }
    }
}

@Composable
private fun MiniBox(label: String, value: String, sub: String?) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .width(110.dp)
            .clip(shape)
            .background(Lx.Bg2)
            .border(1.dp, Lx.Border, shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Lx.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Lx.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = Lx.Muted, fontSize = 9.sp)
    }
}

// ---------------------------------------------------------------- Control center

@Composable
private fun ControlPanel(tick: Int) {
    val ctx = LocalContext.current
    val status by EngineState.status.collectAsState()
    val panelOn by FloatingPanelService.showing.collectAsState()
    var showSetting by remember { mutableStateOf(false) }

    val running = status == RunStatus.RUNNING
    val paused = status == RunStatus.PAUSED

    Panel("CONTROL CENTER", titleColor = Lx.Text) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CtrlButton("START", "▶", Lx.Green, !running, Modifier.weight(1f)) {
                if (Engine.start()) {
                    if (Settings.canDrawOverlays(ctx) && !FloatingPanelService.showing.value) {
                        FloatingPanelService.start(ctx)
                    }
                    EngineState.toast("Berjalan. Buka game; kontrol lewat panel mengambang.")
                }
            }
            CtrlButton(if (paused) "RESUME" else "PAUSE", "❚❚", Lx.Orange, running || paused, Modifier.weight(1f)) {
                if (paused) Engine.resume() else Engine.pause()
            }
            CtrlButton("STOP", "■", Lx.Red, running || paused || status == RunStatus.ERROR, Modifier.weight(1f)) {
                Engine.stop()
            }
            CtrlButton("SETTING", "⚙", Lx.Purple, true, Modifier.weight(1f)) { showSetting = true }
        }
        Spacer(Modifier.height(10.dp))
        SettingRow("Panel kontrol mengambang") {
            Switch(
                checked = panelOn,
                onCheckedChange = { on ->
                    if (on) {
                        if (Settings.canDrawOverlays(ctx)) FloatingPanelService.start(ctx)
                        else EngineState.toast("Aktifkan izin Overlay dulu (STATUS IZIN)")
                    } else {
                        FloatingPanelService.stop(ctx)
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = Lx.Green)
            )
        }
    }
    if (showSetting) SettingDialog { showSetting = false }
}

@Composable
private fun SettingDialog(onClose: () -> Unit) {
    val cfg by AppGraph.config.collectAsState()
    var pkg by remember { mutableStateOf(cfg.gamePackage) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Pengaturan Lanjutan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingRow("Verifikasi tampilan setelah klik") {
                    Switch(
                        checked = cfg.verifyClick,
                        onCheckedChange = { v -> AppGraph.update { it.copy(verifyClick = v) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = Lx.Green)
                    )
                }
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it.trim() },
                    label = { Text("Package game (opsional)") },
                    placeholder = { Text("com.contoh.game") },
                    singleLine = true
                )
                Text(
                    "Jika diisi, proses berhenti otomatis saat aplikasi lain (bukan game) berada di depan. " +
                        "Kosongkan untuk menonaktifkan pengecekan.",
                    color = Lx.Muted, fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                AppGraph.update { it.copy(gamePackage = pkg) }
                onClose()
            }) { Text("SIMPAN") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("TUTUP") } }
    )
}

// ---------------------------------------------------------------- Status izin

@Composable
private fun PermPanel(tick: Int, actions: LobbyActions) {
    val ctx = LocalContext.current
    val a11y by ClickAccessibilityService.connected.collectAsState()
    val capture by ScreenCapture.active.collectAsState()
    val overlay = remember(tick) { Settings.canDrawOverlays(ctx) }

    Panel("STATUS IZIN", titleColor = Lx.Text) {
        PermRow("Accessibility Service", a11y, actions.openAccessibility)
        Spacer(Modifier.height(8.dp))
        PermRow("Overlay (tampil di atas aplikasi)", overlay, actions.openOverlay)
        Spacer(Modifier.height(8.dp))
        PermRow("Screen Capture", capture, actions.requestCapture)
    }
}

@Composable
private fun PermRow(label: String, ok: Boolean, onFix: () -> Unit) {
    val c = if (ok) Lx.Green else Lx.Red
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Lx.Bg2)
            .let { if (!ok) it.clickable(onClick = onFix) else it }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(10.dp))
        Text(label, color = Lx.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(if (ok) "AKTIF" else "AKTIFKAN", color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Progress siklus

@Composable
private fun ProgressPanel(accent: Color) {
    val steps by EngineState.steps.collectAsState()
    val cur by EngineState.currentStep.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val done = steps.count { it.state == StepState.DONE }
    val pct = if (steps.isEmpty()) 0 else done * 100 / steps.size

    Panel("PROGRESS SIKLUS", titleColor = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Lx.Bg2)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(pct / 100f)
                        .height(8.dp)
                        .background(accent)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text("$pct%", color = Lx.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))

        val start = if (expanded) 0 else (cur - 3).coerceIn(0, maxOf(0, steps.size - 5))
        val visible = if (expanded) steps.withIndex().toList() else steps.withIndex().drop(start).take(5)
        val listMod = if (expanded) Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()) else Modifier
        Column(listMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((i, s) in visible) {
                val active = s.state == StepState.ACTIVE
                val isDone = s.state == StepState.DONE
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (active) accent else if (isDone) Lx.Green.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.dp, if (isDone) Lx.Green else if (active) accent else Lx.Border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (isDone) "✓" else "${i + 1}",
                            color = if (isDone) Lx.Green else Lx.Text,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        s.title,
                        color = if (active) Lx.Text else Lx.Muted,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Lx.Bg2)
                .clickable { expanded = !expanded }
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (expanded) "SEMBUNYIKAN" else "LIHAT SEMUA ${steps.size} STEP",
                color = Lx.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

// ---------------------------------------------------------------- Match configurations

@Composable
private fun MatchPanel(accent: Color) {
    val cfg by AppGraph.config.collectAsState()
    var dlg by remember { mutableStateOf("") }

    Panel("MATCH CONFIGURATIONS", titleColor = Lx.Text) {
        SettingRow("Jumlah Putaran") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (n in listOf(1, 2, 3, 5)) {
                    OptChip(n.toString(), cfg.rounds == n, accent, Modifier.width(42.dp)) {
                        AppGraph.update { it.copy(rounds = n) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingRow("Klik MY+ per Putaran") {
            Stepper(
                cfg.myPlusClicks.toString(), accent,
                { AppGraph.update { it.copy(myPlusClicks = (it.myPlusClicks - 1).coerceAtLeast(1)) } },
                { AppGraph.update { it.copy(myPlusClicks = (it.myPlusClicks + 1).coerceAtMost(99)) } }
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Lx.Bg2)
                .padding(12.dp)
        ) {
            Text("Pengulangan", color = Lx.Text, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OptChip("∞ Unlimited", cfg.repeatCount == 0, accent, Modifier.weight(1.5f)) {
                    AppGraph.update { it.copy(repeatCount = 0) }
                }
                for (n in listOf(5, 10, 20)) {
                    OptChip("$n Kali", cfg.repeatCount == n, accent, Modifier.weight(1f)) {
                        AppGraph.update { it.copy(repeatCount = n) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingRow("Jeda Normal") {
            Stepper(
                "${cfg.normalDelayMs} ms", accent,
                { AppGraph.update { it.copy(normalDelayMs = (it.normalDelayMs - 100).coerceAtLeast(0)) } },
                { AppGraph.update { it.copy(normalDelayMs = (it.normalDelayMs + 100).coerceAtMost(60000)) } }
            )
        }
        Spacer(Modifier.height(8.dp))
        SettingRow("Kecepatan Klik MY+", onClick = { dlg = "interval" }) {
            Text(
                if (cfg.myPlusIntervalMs == 0L) "0 ms (TANPA JEDA)" else "${cfg.myPlusIntervalMs} ms",
                color = Lx.Text, fontSize = 14.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        SettingRow("Timeout Cari Gambar", onClick = { dlg = "timeout" }) {
            Text("${cfg.searchTimeoutMs} ms", color = Lx.Text, fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        SettingRow("Confidence Threshold", onClick = { dlg = "conf" }) {
            Text("${(cfg.confidence * 100).toInt()}%", color = Lx.Text, fontSize = 14.sp)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.15f))
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Text("ⓘ  Perubahan akan diterapkan mulai siklus berikutnya", color = Lx.Text, fontSize = 12.sp)
        }
    }

    when (dlg) {
        "interval" -> NumberDialog("Kecepatan Klik MY+", "ms", cfg.myPlusIntervalMs, 0, { dlg = "" }) { v ->
            AppGraph.update { it.copy(myPlusIntervalMs = v.coerceAtMost(5000)) }; dlg = ""
        }
        "timeout" -> NumberDialog("Timeout Cari Gambar", "ms", cfg.searchTimeoutMs, 1000, { dlg = "" }) { v ->
            AppGraph.update { it.copy(searchTimeoutMs = v.coerceAtMost(120000)) }; dlg = ""
        }
        "conf" -> ConfidenceDialog(cfg.confidence, { dlg = "" }) { v ->
            AppGraph.update { it.copy(confidence = v) }; dlg = ""
        }
    }
}

// ---------------------------------------------------------------- Image recognition

@Composable
private fun ImagePanel(accent: Color) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScopeCompat()
    val version by TemplateStore.version.collectAsState()

    var pending by remember { mutableStateOf<Tpl?>(null) }
    var crop by remember { mutableStateOf<Pair<Tpl, Bitmap>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val t = pending
        if (uri != null && t != null) {
            val bmp = try {
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (e: Exception) {
                null
            }
            if (bmp != null) crop = t to bmp else EngineState.toast("Gagal membaca gambar")
        }
    }

    Panel("IMAGE RECOGNITION", titleColor = accent) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, t) in Tpl.values().withIndex()) {
                val saved = remember(version) { TemplateStore.exists(t) }
                val thumb = remember(version) { TemplateStore.load(t)?.asImageBitmap() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Lx.Bg2)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(width = 48.dp, height = 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Lx.Bg)
                            .border(1.dp, Lx.Border, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        } else {
                            Text("?", color = Lx.Muted)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${i + 1}. ${t.label}", color = Lx.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (saved) "TERSIMPAN" else "BELUM ADA",
                            color = if (saved) Lx.Green else Lx.Red,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    MiniAction("GANTI", accent) {
                        pending = t
                        picker.launch("image/*")
                    }
                    Spacer(Modifier.width(4.dp))
                    MiniAction("CROP", accent) {
                        val b = TemplateStore.load(t)
                        if (b != null) crop = t to b else EngineState.toast("Belum ada gambar untuk di-crop")
                    }
                    Spacer(Modifier.width(4.dp))
                    MiniAction("TES", Lx.Green) { scope.launch { Recognition.test(t) } }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .clickable { scope.launch { Recognition.testAll() } }
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("TES SEMUA PADA LAYAR SAAT INI", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }

    crop?.let { (t, bmp) ->
        CropDialog(bmp, accent, onDismiss = { crop = null }) { out ->
            TemplateStore.save(t, out)
            EngineState.log("Template ${t.label} disimpan (${out.width}x${out.height})")
            crop = null
        }
    }
}

@Composable
private fun rememberCoroutineScopeCompat() = androidx.compose.runtime.rememberCoroutineScope()

@Composable
private fun MiniAction(label: String, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier
            .clip(shape)
            .border(1.dp, color.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Klik manual

@Composable
private fun ManualPanel(accent: Color, actions: LobbyActions) {
    val cfg by AppGraph.config.collectAsState()
    var dlg by remember { mutableStateOf("") }

    Panel("KLIK MANUAL (SEMBARANG TEMPAT)", titleColor = accent) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Lx.Bg2)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("X: ${cfg.manualX}", color = Lx.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { dlg = "x" })
            Text("Y: ${cfg.manualY}", color = Lx.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { dlg = "y" })
        }
        Spacer(Modifier.height(4.dp))
        Text("Ketuk angka untuk mengetik manual.", color = Lx.Muted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .clickable { actions.pickClickPosition() }
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("ATUR POSISI KLIK", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
    when (dlg) {
        "x" -> NumberDialog("Koordinat X", "px", cfg.manualX.toLong(), 0, { dlg = "" }) { v ->
            AppGraph.update { it.copy(manualX = v.toInt()) }; dlg = ""
        }
        "y" -> NumberDialog("Koordinat Y", "px", cfg.manualY.toLong(), 0, { dlg = "" }) { v ->
            AppGraph.update { it.copy(manualY = v.toInt()) }; dlg = ""
        }
    }
}

// ---------------------------------------------------------------- Log, statistik, tema

@Composable
private fun LogPanel() {
    val logs by EngineState.logs.collectAsState()
    val scroll = rememberScrollState()
    LaunchedEffect(logs.size) { scroll.scrollTo(scroll.maxValue) }
    Panel("LOG AKTIVITAS", titleColor = Lx.Text) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 160.dp)
                .verticalScroll(scroll)
        ) {
            if (logs.isEmpty()) Text("Belum ada aktivitas.", color = Lx.Muted, fontSize = 12.sp)
            for (line in logs) {
                val c = if (line.contains("ERROR")) Lx.Red else Lx.Text.copy(alpha = 0.85f)
                Text(line, color = c, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StatPanel() {
    val success by EngineState.success.collectAsState()
    val failed by EngineState.failed.collectAsState()
    val sec by EngineState.elapsedSec.collectAsState()
    val dur = "%02d:%02d:%02d".format(sec / 3600, (sec % 3600) / 60, sec % 60)
    Panel("STATISTIK", titleColor = Lx.Text) {
        StatRow("Total Siklus", (success + failed).toString(), Lx.Text)
        StatRow("Sukses", success.toString(), Lx.Green)
        StatRow("Gagal", failed.toString(), Lx.Red)
        StatRow("Durasi", dur, Lx.Text)
    }
}

@Composable
private fun StatRow(label: String, value: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Lx.Muted, fontSize = 13.sp)
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ThemePanel(accent: Color) {
    val cfg by AppGraph.config.collectAsState()
    Panel("TEMA", titleColor = Lx.Text) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptChip("● Ungu", cfg.theme == "purple", Lx.Purple, Modifier.fillMaxWidth()) {
                AppGraph.update { it.copy(theme = "purple") }
            }
            OptChip("● Biru", cfg.theme == "blue", Lx.Blue, Modifier.fillMaxWidth()) {
                AppGraph.update { it.copy(theme = "blue") }
            }
        }
    }
}
