package dev.binarybrains.rota

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val Pine = Color(0xFF103E36)
private val Green = Color(0xFF14634F)
private val Lime = Color(0xFFD3FA8B)
private val Mist = Color(0xFFF4F6F1)
private val Grey = Color(0xFF526961)
private val Bold = FontWeight.Bold
private val Round = RoundedCornerShape(22.dp)

class RotaActivity : ComponentActivity() {
    private val model by viewModels<RotaModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Green, background = Mist, surface = Color.White, onSurface = Pine,
                secondaryContainer = Lime, onSecondaryContainer = Pine, onBackground = Pine
            )) {
                key(state.account) { Rota(state, model) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}

private val tabs = listOf("Bugün", "Etkinlikler", "Geçmiş")

@Composable
private fun Glyph(icon: Int, ink: Color, description: String? = null) {
    Canvas(Modifier.size(24.dp).semantics { if (description != null) contentDescription = description }) {
        val u = size.width / 24f
        fun line(vararg points: Int) {
            val path = Path().apply {
                moveTo(points[0]*u, points[1]*u)
                for (i in 2 until points.size step 2) lineTo(points[i]*u, points[i+1]*u)
            }
            drawPath(path, ink, style = Stroke(2*u, cap = StrokeCap.Round))
        }
        when (icon) {
            0 -> line(3,11,12,3,21,11,21,21,15,21,15,14,9,14,9,21,3,21,3,11)
            1 -> { line(5,21,5,4,12,4,14,6,21,6,21,15,14,15,12,13,5,13) }
            2 -> {
                drawCircle(ink, 9*u, style = Stroke(2*u))
                line(12,7,12,12,16,14)
            }
            3 -> {
                drawArc(ink, -45f, 305f, false, Offset(4*u,4*u),
                    androidx.compose.ui.geometry.Size(16*u,16*u), style = Stroke(2*u))
                line(18,3,18,7,14,7)
            }
            else -> { line(2,18,8,7,13,16,21,4); line(14,4,21,4,21,11) }
        }
    }
}

@Composable
private fun Rota(state: Screen, model: RotaModel) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var accountMenu by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf<Pair<Event, Boolean>?>(null) }
    val view = state.dashboard
    val enabled = !state.busy && !state.offline && state.pending == null
    Scaffold(
        topBar = {
            Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Glyph(4, Green)
                Text(" rota", fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                Spacer(Modifier.weight(1f))
                Box {
                    TextButton({ accountMenu = true }, enabled = !state.busy) {
                        Text(if (state.account == "user-ayse") "Ayşe  ·  Demo ▾" else "Mert  ·  Demo ▾")
                    }
                    DropdownMenu(accountMenu, { accountMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (state.account == "user-ayse") "Mert’e geç" else "Ayşe’ye geç") },
                            onClick = { accountMenu = false; model.switchAccount() }
                        )
                    }
                }
                IconButton(model::refresh, enabled = !state.busy) { Glyph(3, Green, "Yenile") }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(selected = page == index, onClick = { page = index },
                        icon = { Glyph(index, if (page == index) Pine else Grey) },
                        label = { Text(label, fontWeight = Bold) })
                }
            }
        }
    ) { insets ->
        key(page) {
            LazyColumn(Modifier.fillMaxSize().padding(insets),
                contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (state.offline || state.pending != null || state.notice != null) item {
                    Surface(shape = RoundedCornerShape(16.dp), color = if (state.offline || state.pending != null)
                        Color(0xFFFFEACA) else Color(0xFFE1F4D8)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                            state.notice?.let { Text(it, fontWeight = Bold) }
                            if (state.offline) Text("Veriler güncel değil. USB bağlantısını ve demo sunucusunu kontrol et.")
                            val pending = state.pending
                            if (pending != null) {
                                Text("Son işlem doğrulanamadı. Aynı işlemi yeniden deneyebilirsin.")
                                TextButton({ model.submit(pending) }, enabled = !state.busy) { Text("Tekrar dene") }
                            } else if (state.offline) {
                                TextButton(model::refresh, enabled = !state.busy) { Text("Yenile") }
                            }
                        }
                    }
                }
                if (view == null) return@LazyColumn
                item {
                    Text(if (page == 0) "Merhaba, " + view.name.substringBefore(' ') else tabs[page],
                        Modifier.semantics { heading() }, fontWeight = Bold, fontSize = 28.sp,
                        lineHeight = 34.sp, letterSpacing = (-0.7).sp)
                }
                if (page == 2) {
                    if (view.history.isEmpty()) item { Text("Aktivite ve bağışların burada görünecek.", color = Grey) }
                    items(view.history) { entry -> History(entry) }
                } else {
                    val joined = view.events.filter { it.joined }
                    if (page == 0) {
                        item { Summary(view.events) }
                        item { Text(if (joined.isEmpty()) "İlk etkinliğini seç" else "Etkinliklerim",
                            fontSize = 21.sp, fontWeight = Bold) }
                    }
                    val events = if (page == 0 && joined.isNotEmpty()) joined else view.events
                    if (events.isEmpty()) item { Text("Şu anda etkinlik yok.") }
                    items(events, key = { it.id }) { event ->
                        EventCard(event, enabled, join = { model.submit(Command.join(event.id)) },
                            record = { input = event to false }, donate = { input = event to true })
                    }
                    if (page == 0) item {
                        TextButton({ page = 1 }, Modifier.fillMaxWidth()) { Text("Tüm etkinlikleri gör  →") }
                    }
                }
            }
        }
    }
    input?.let { (event, donation) ->
        AmountDialog(event, donation, enabled, dismiss = { input = null }) {
            input = null
            model.submit(it)
        }
    }
}

@Composable
private fun Summary(events: List<Event>) {
    Box(Modifier.fillMaxWidth().clip(Round).background(Pine)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Lime, w * .075f, Offset(w * .81f, h * .27f))
            fun hill(color: Long, vararg p: Float) {
                drawPath(Path().apply {
                    moveTo(0f, h)
                    for (i in p.indices step 2) lineTo(w * p[i], h * p[i+1])
                    lineTo(w, h); close()
                }, Color(color))
            }
            hill(0xFF338469, .42f,.8f, .73f,.30f, .84f,.45f, 1f,.17f)
            hill(0xFF216551, .32f,.9f, .67f,.52f, .82f,.60f, 1f,.39f)
            hill(0xFF154D43, 0f,.68f, .48f,.57f, .76f,.72f, 1f,.53f)
        }
        Column(Modifier.fillMaxWidth().padding(21.dp)) {
            Text("Bağışlanabilir puan", color = Color.White, fontSize = 14.sp)
            Text(events.sumOf { it.available }.toString(), color = Lime,
                fontWeight = FontWeight.Black, fontSize = 48.sp, lineHeight = 57.sp)
            Spacer(Modifier.height(18.dp))
            Row {
                Metric("Mesafe", km(events.sumOf { it.progress }) + " km")
                Metric("Kazanılan", events.sumOf { it.earned }.toString())
                Metric("Bağışlanan", events.sumOf { it.given }.toString())
            }
        }
    }
}

@Composable
private fun RowScope.Metric(label: String, value: String) {
    Column(Modifier.weight(1f)) {
        Text(label, color = Color(0xFFD0EBE1), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 17.sp, fontWeight = Bold)
    }
}

@Composable
private fun EventCard(event: Event, enabled: Boolean, join: () -> Unit, record: () -> Unit, donate: () -> Unit) {
    val sport = when (event.sport) { "running" -> "Koşu"; "cycling" -> "Bisiklet"; else -> "Yürüyüş" }
    Surface(shape = Round, color = Color.White) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sport, Modifier.background(if (sport == "Bisiklet") Color(0xFFDCEBFF) else Lime, Round)
                    .padding(12.dp, 5.dp), color = Pine, fontSize = 13.sp, fontWeight = Bold)
                Spacer(Modifier.width(10.dp))
                Text("${km(event.goal)} km  ·  ${event.rate} puan/km", color = Grey, fontSize = 13.sp)
            }
            Column {
                Text(event.title, Modifier.semantics { heading() }, fontSize = 21.sp, fontWeight = Bold,
                    lineHeight = 27.sp)
                Text(event.ngo, fontSize = 14.sp, color = Green, fontWeight = FontWeight.SemiBold)
            }
            if (!event.joined && event.description.isNotBlank()) Text(event.description, color = Grey, fontSize = 15.sp)
            if (event.joined) {
                LinearProgressIndicator(progress = { event.progress.toFloat() / event.goal.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(8.dp), color = Green, trackColor = Mist)
                Text("${km(event.progress)} / ${km(event.goal)} km  ·  ${event.available} puan hazır", fontWeight = Bold)
            }
            Text(listOf(event.place, "Bitiş ${event.end}", "${event.participants} kişi")
                .filter(String::isNotBlank).joinToString("  ·  "), fontSize = 13.sp, lineHeight = 18.sp, color = Grey)
            Text(if (event.sponsors.isEmpty()) "Sponsor bekleniyor" else "Sponsor  ·  " + event.sponsors.joinToString(),
                color = Grey, fontSize = 13.sp, lineHeight = 18.sp)
            val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            if (!event.joined) {
                Button(join, button, enabled = enabled) { Text("Etkinliğe katıl", fontWeight = Bold) }
            } else {
                if (event.progress < event.goal) {
                    Button(record, button, enabled = enabled) { Text("Mesafe kaydet", fontWeight = Bold) }
                } else Text("Hedefi tamamladın!", color = Green, fontWeight = Bold)
                if (event.available > 0) {
                    OutlinedButton(donate, button, enabled = enabled) { Text("Puan bağışla") }
                }
            }
        }
    }
}

@Composable
private fun History(entry: Entry) {
    Surface(shape = Round, color = Color.White) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(entry.at.take(10).split("-").reversed().joinToString(".") + "  ·  UTC", color = Grey, fontSize = 12.sp)
            Text(entry.title, fontWeight = Bold)
            Text(entry.detail, color = Grey, fontSize = 14.sp)
            Text(if (entry.donated) "${entry.points} puan bağışladın" else "+${entry.points} puan kazandın",
                color = Green, fontWeight = Bold)
        }
    }
}

@Composable
private fun AmountDialog(event: Event, donation: Boolean, enabled: Boolean, dismiss: () -> Unit, submit: (Command) -> Unit) {
    var value by rememberSaveable { mutableStateOf(if (donation) event.available.toString() else "") }
    val amount = if (donation) value.toLongOrNull()?.takeIf { it in 1..event.available } else metres(value)
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (donation) "Bağışı onayla" else "Mesafe kaydet", fontWeight = Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(event.title, fontWeight = Bold)
                Text(event.ngo)
                Text(if (donation) "Bu etkinlikten kalan ${event.available} puanın var."
                     else "Yalnızca hedefe kalan mesafe puan kazandırır.")
                OutlinedTextField(value, { if (it.length <= 12) value = it }, singleLine = true,
                    label = { Text(if (donation) "Puan" else "Mesafe (km)") },
                    isError = value.isNotEmpty() && amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = if (donation) KeyboardType.Number else KeyboardType.Decimal))
                if (amount == null && value.isNotEmpty()) Text(
                    if (donation) "1 ile ${event.available} arasında tam puan gir."
                    else "0,001 ile 200 km arasında bir mesafe gir.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (amount != null) submit(if (donation) Command.donation(event.id, amount)
                    else Command.activity(event.id, amount))
            }, enabled = enabled && amount != null) {
                Text(if (donation) "Bağışı onayla" else "Kaydet")
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Vazgeç") } }
    )
}
