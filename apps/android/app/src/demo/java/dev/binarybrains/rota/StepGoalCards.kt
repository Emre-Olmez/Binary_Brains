package dev.binarybrains.rota

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

@Composable private fun measuredSteps(user: Int): GoalTotals {
    val ctx = LocalContext.current
    val store = remember(user) { ctx.stepStore(user) }
    fun totals() = goalTotals(localDay()) { store.getInt(it.toString(), 0) }
    var steps by remember(user) { mutableStateOf(totals()) }
    DisposableEffect(store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> steps = totals() }
        store.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(store) {
        while (true) {
            steps = totals()
            delay(15_000) // Refresh at midnight even if the phone is stationary.
        }
    }
    return steps
}

private fun Int.grouped() = NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")).format(this)

@Composable private fun StepProgress(label: String, current: Int, goal: Int, daily: Boolean) {
    val ink = if (daily) Color.White else Pine
    val accent = if (daily) Lime else Green
    Text(label, color = ink, fontWeight = Bold)
    Row(full, verticalAlignment = Alignment.CenterVertically) {
        Text(current.grouped(), color = ink, fontSize = if (daily) 32.sp else 24.sp, fontWeight = Bold)
        Text(" / ${goal.grouped()} adım", color = ink)
    }
    LinearProgressIndicator(
        progress = { (current.toFloat() / goal).coerceIn(0f, 1f) },
        modifier = full.height(8.dp), color = accent,
        trackColor = if (daily) Green else Color(0xFFDDE9E3)
    )
    Text(if (current >= goal) "Hedef tamamlandı" else "${(goal - current).grouped()} adım kaldı",
        color = accent, fontSize = 14.sp)
}

@Composable internal fun StepGoals(s: Demo, settings: () -> Unit) {
    val ctx = LocalContext.current
    val user = s.user
    val supported = remember { ctx.hasCounter() }
    val owner by StepService.running.collectAsStateWithLifecycle()
    val failed by StepService.failed.collectAsStateWithLifecycle()
    val running = owner == user
    var denied by remember(user) { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted && s.tracking[user] && user == s.user) StepService.begin(ctx, user)
    }
    val measured = measuredSteps(user)
    val example = !supported || (failed && !running && measured.week == 0)
    val steps = if (example) s.sampleSteps() else measured
    Panel(Pine) {
        Text(when {
            example -> "Örnek ölçüm · Simülasyon"
            running -> "Telefon sensörü · Takip açık"
            else -> "Telefon sensörü · Takip kapalı"
        }, color = Lime, fontSize = 14.sp)
        StepProgress("Günlük hedef", steps.today, DAILY_STEPS, true)
        if (steps.streak > 0) Text("${steps.streak} günlük seri", color = Lime)
    }
    Panel {
        StepProgress("Haftalık hedef", steps.week, WEEKLY_STEPS, false)
        Note(if (example) "Pazartesi – Pazar · Örnek hafta" else "Pazartesi – Pazar")
    }
    when {
        !s.tracking[user] -> Action("Takip tercihleri", false, go = settings)
        !supported -> Note("Adım sensörü yok. Örnek ölçüm için Aktivite başlat ekranından Adım seç.")
        running -> Action("Adım takibini durdur", false) { StepService.end(ctx) }
        else -> {
            if (failed) Note("Adım sensörü başlatılamadı.")
            if (denied) Note("Fiziksel aktivite izni kapalı. Etkinliklere katılmaya devam edebilirsin.")
            Note("Açtığın andan itibaren ekran kapalıyken de sayılır. Günlük toplamlar bu telefonda kalır.")
            Action("Adım takibini aç") {
                if (Build.VERSION.SDK_INT >= 29 && !ctx.canCount())
                    permission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                else StepService.begin(ctx, user)
            }
            if (denied) TextButton({
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", ctx.packageName, null)))
            }) { Text("İzin ayarlarını aç") }
        }
    }
}
