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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import dev.binarybrains.R

private val Pine = Color(0xFF103E36)
private val Green = Color(0xFF14634F)
private val Lime = Color(0xFFD3FA8B)
private val Mist = Color(0xFFF4F6F1)
private val Grey = Color(0xFF526961)
private val Bold = FontWeight.Bold
private val Round = RoundedCornerShape(22.dp)

class RotaActivity : ComponentActivity() {
    private val model by viewModels<LocalDemo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Green, background = Mist, surface = Color.White, onSurface = Pine,
                secondaryContainer = Lime, onSecondaryContainer = Pine, onBackground = Pine
            )) {
                key(model.account, model.scene) { Rota(model) }
            }
        }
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
private fun Rota(model: LocalDemo) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var detail by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf("") }
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var scene by rememberSaveable { mutableIntStateOf(0) }
    val events = model.events()
    val mine = events.filter { it.joined }
    val list = rememberLazyListState()
    val detailList = rememberLazyListState()
    val historyList = rememberLazyListState()
    val today = rememberLazyListState()
    val scenes = listOf("İlk kullanım", "Aktif", "Bağış sonrası", "Sponsor bekliyor", "Boş ekran")
    fun navigate(next: Int) {
        page = next
        detail = ""
        segment = 0
        mode = ""
        notice = ""
    }
    fun act(id: String, action: String) {
        selected = id
        if (action == "detail") {
            detail = id
            notice = ""
        } else if (action == "history") navigate(2)
        else mode = action
    }
    BackHandler(detail.isNotEmpty() || page != 0) {
        if (detail.isNotEmpty()) detail = "" else navigate(0)
    }
    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (detail.isNotEmpty()) TextButton({ detail = "" }) { Text("←  Geri", fontSize = 16.sp) }
                else {
                    Box(Modifier.background(Pine, RoundedCornerShape(11.dp)).padding(5.dp)) { Glyph(4, Lime) }
                    Text(" rota", fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                }
                Spacer(Modifier.weight(1f))
                TextButton({ mode = "menu" }) {
                    Text(model.name + "  ·  Demo  ▾", fontSize = 14.sp, color = Green)
                }
            }
        },
        bottomBar = {
            if (detail.isEmpty()) NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(page == index, { navigate(index) },
                        icon = { Glyph(index, if (page == index) Pine else Grey) },
                        label = { Text(label, fontWeight = if (page == index) Bold else FontWeight.Medium) })
                }
            }
        }
    ) { insets ->
        val state = when {
            detail.isNotEmpty() -> detailList
            page == 0 -> today
            page == 1 -> list
            else -> historyList
        }
        LazyColumn(Modifier.fillMaxSize().padding(insets), state = state,
            contentPadding = PaddingValues(18.dp, 8.dp, 18.dp, 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (notice.isNotBlank()) item {
                Text(notice, Modifier.fillMaxWidth().background(Color(0xFFE0F2D4), RoundedCornerShape(14.dp))
                    .padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontWeight = Bold)
            }
            if (detail.isNotEmpty()) {
                val e = events.firstOrNull { it.id == detail }
                if (e != null) item { EventPanel(e, true, true, ::act) }
                return@LazyColumn
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (page == 0) "Merhaba, " + model.name else tabs[page],
                        Modifier.semantics { heading() }, fontSize = 29.sp, lineHeight = 35.sp,
                        fontWeight = Bold, letterSpacing = (-0.9).sp)
                    Text(when {
                        page == 1 -> "Sana yakın bir amaç seç."
                        page == 2 -> "Hareketlerin ve katkıların"
                        mine.isEmpty() -> "Bir etkinliğe katıl, hareket ettikçe destek ol."
                        else -> "Hedeflerine adım adım yaklaşıyorsun."
                    }, color = Grey, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
            if (page != 0) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val labels = if (page == 1) listOf("Keşfet", "Katıldıklarım")
                        else listOf("Tümü", "Aktiviteler", "Bağışlar")
                    labels.forEachIndexed { i, t ->
                        FilterChip(segment == i, { segment = i }, { Text(t, fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lime))
                    }
                }
            }
            if (page == 2) {
                val records = model.history().filter { segment == 0 || it.donated == (segment == 2) }
                if (records.isEmpty()) item {
                    Text("İlk kaydın burada görünecek.", color = Grey)
                    TextButton({ navigate(1) }) { Text("Etkinlikleri keşfet  →") }
                }
                items(records) { item ->
                    Surface(shape = Round, color = Color.White) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(item.at, color = Grey, fontSize = 13.sp)
                            Text(item.title, fontSize = 18.sp, fontWeight = Bold)
                            Text(item.detail, fontSize = 14.sp, color = Grey)
                            Text(if (item.donated) "${item.points} puan bağışladın" else "+${item.points} puan kazandın",
                                fontWeight = Bold, color = Green)
                        }
                    }
                }
            } else {
                val shown = when {
                    page == 0 && mine.isNotEmpty() -> mine
                    page == 0 -> events.take(1)
                    segment == 1 -> mine
                    else -> events
                }
                if (shown.isEmpty()) item {
                    Text(if (events.isEmpty()) "Henüz etkinlik yok." else "Henüz bir etkinliğe katılmadın.", color = Grey)
                    if (segment == 1) TextButton({ segment = 0 }) { Text("Etkinlikleri keşfet") }
                }
                items(shown, key = { it.id }) { event -> EventPanel(event, page == 0, false, ::act) }
                if (page == 0) {
                    if (mine.isEmpty()) items(events.drop(1)) { e ->
                        Surface(onClick = { act(e.id, "detail") }, shape = Round, color = Color.White) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(painterResource(R.drawable.book), null,
                                    Modifier.size(68.dp, 62.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                                Column(Modifier.weight(1f)) {
                                    Text(e.title, fontWeight = Bold, fontSize = 17.sp)
                                    Text("Bisiklet  ·  30 km", color = Grey, fontSize = 14.sp)
                                }
                                Text("→", color = Green, fontSize = 22.sp)
                            }
                        }
                    } else item {
                        Column(Modifier.fillMaxWidth().background(Pine, Round).padding(18.dp)) {
                            Text("Tüm etkinliklerim", color = Lime, fontWeight = Bold)
                            Text(km(mine.sumOf { it.progress }) + " km  ·  " + mine.sumOf { it.earned } +
                                " puan kazanıldı\n" + mine.sumOf { it.given } + " puan bağışlandı", color = Color.White)
                        }
                    }
                    item { TextButton({ navigate(1) }, Modifier.fillMaxWidth()) { Text("Tüm etkinlikler  →") } }
                }
            }
        }
    }
    if (mode == "menu") {
        AlertDialog(onDismissRequest = { mode = "" }, title = { Text("Demo ayarları") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton({ model.account = 1 - model.account; mode = "" }) {
                    Text(if (model.account == 0) "Mert’e geç" else "Ayşe’ye geç")
                }
                HorizontalDivider()
                scenes.forEachIndexed { i, t ->
                    TextButton({ scene = i; mode = "reset" }) { Text(t) }
                }
                TextButton({ model.failNext = !model.failNext; mode = "" }) {
                    Text(if (model.failNext) "Deneme hatasını kapat" else "Sonraki işlemde hata göster")
                }
            }
        }, confirmButton = { TextButton({ mode = "" }) { Text("Kapat") } })
    } else if (mode == "reset") {
        AlertDialog(onDismissRequest = { mode = "" }, title = { Text(scenes[scene]) },
            text = { Text("Yerel denemeler silinip bu örnek yüklensin mi?") },
            confirmButton = { Button({ model.load(scene); navigate(0) }) { Text("Örneği yükle") } },
            dismissButton = { TextButton({ mode = "" }) { Text("Vazgeç") } })
    } else if (mode == "join") {
        LaunchedEffect(selected) {
            if (model.failNext) {
                model.failNext = false
                notice = "Katılım kaydedilemedi. Yeniden dene."
            } else {
                model.join(selected)
                navigate(0)
                notice = "Katıldın. İlk mesafeni kaydedebilirsin."
            }
            mode = ""
        }
    } else if (mode == "give" || mode == "record") {
        val e = events.first { it.id == selected }
        AmountSheet(e, model, mode == "give", dismiss = { mode = "" },
            history = { navigate(2) }, saved = { navigate(0); notice = it })
    }
}

@Composable
private fun EventPanel(e: Event, active: Boolean, detail: Boolean, action: (String, String) -> Unit) {
    val run = e.sport == "running"
    val focus = active && e.joined
    val canGive = e.available > 0 && e.sponsors.isNotEmpty()
    val canMove = e.progress < e.goal
    val full = Modifier.fillMaxWidth()
    val button = full.heightIn(min = 50.dp)
    Surface(shape = Round, color = Color.White) {
        Column {
            Box {
                Image(painterResource(if (run) R.drawable.lake else R.drawable.book), null,
                    full.height(if (focus) 118.dp else 156.dp), contentScale = ContentScale.Crop)
                Text(if (run) "Koşu" else "Bisiklet", Modifier.padding(14.dp)
                    .background(Color.White, Round).padding(horizontal = 12.dp, vertical = 5.dp),
                    color = Green, fontSize = 13.sp, fontWeight = Bold)
            }
            Column(full.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(e.title, Modifier.semantics { heading() }, fontSize = 23.sp,
                        lineHeight = 29.sp, fontWeight = Bold, letterSpacing = (-0.5).sp)
                    Text(e.ngo, color = Green, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (!focus || detail) {
                    Text(e.description, fontSize = 15.sp, lineHeight = 21.sp, color = Grey)
                    Text("Kişi başı ${km(e.goal)} km  ·  ${e.rate} puan/km", fontSize = 15.sp, fontWeight = Bold)
                }
                if (detail) {
                    Text((if (run) "14 Haz" else "15 Haz") + " – " + e.end + "\n" + e.place +
                        "  ·  ${e.participants} katılım", color = Grey, fontSize = 14.sp)
                    Text("Bu etkinlikteki puanlarını yalnızca bu STK’ya bağışlayabilirsin.", color = Grey, fontSize = 14.sp)
                } else if (!focus) Text("Bitiş · " + e.end, color = Grey, fontSize = 14.sp)
                if (focus) {
                    Column(full.background(Mist, RoundedCornerShape(14.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${km(e.progress)} / ${km(e.goal)} km", fontSize = 22.sp, fontWeight = Bold)
                        LinearProgressIndicator(progress = { e.progress.toFloat() / e.goal },
                            modifier = full.height(8.dp), color = Green, trackColor = Color(0xFFD9E6DB))
                        Text(if (canMove) "${km(e.goal - e.progress)} km kaldı" else "Hedef tamamlandı", color = Grey)
                    }
                    Text("${e.available} puan  ·  ${tl(e.available * 10)}", fontWeight = Bold, fontSize = 19.sp)
                }
                if (e.sponsors.isEmpty()) Text("Sponsor bekleniyor. Puanların korunur.", color = Color(0xFF87430D), fontSize = 14.sp)
                else if (detail || focus) Text("Sponsor · " + e.sponsors.first(), color = Grey, fontSize = 14.sp)
                if (!active || !e.joined) {
                    Button({ action(e.id, if (detail) "join" else "detail") }, button,
                        shape = RoundedCornerShape(14.dp)) {
                        Text(when { detail -> "Etkinliğe katıl"; e.joined -> "İlerlemeyi gör"; else -> "Etkinliği incele  →" },
                            fontWeight = Bold, fontSize = 16.sp)
                    }
                } else {
                    if (canGive) Button({ action(e.id, "give") }, button, shape = RoundedCornerShape(14.dp)) {
                        Text("Puan bağışla", fontWeight = Bold)
                    }
                    if (canMove) {
                        if (canGive) OutlinedButton({ action(e.id, "record") }, button, shape = RoundedCornerShape(14.dp)) {
                            Text("Mesafe kaydet")
                        } else Button({ action(e.id, "record") }, button, shape = RoundedCornerShape(14.dp)) {
                            Text("Mesafe kaydet", fontWeight = Bold)
                        }
                    } else TextButton({ action(e.id, "history") }, full) { Text("Geçmişi gör") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AmountSheet(e: Event, model: LocalDemo, give: Boolean, dismiss: () -> Unit,
                        history: () -> Unit, saved: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var error by rememberSaveable { mutableStateOf("") }
    val n = if (give) value.toLongOrNull()?.takeIf { it in 1..e.available } else metres(value)
    val full = Modifier.fillMaxWidth()
    val valid = n != null && (!give || model.canFund(e.id, n))
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = Color.White,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(full.imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(when { step == 2 -> "Bağış kaydedildi"; step == 1 -> "Bağışını incele"
                give -> "Puan bağışı"; else -> "Mesafe kaydet" }, fontWeight = Bold, fontSize = 25.sp)
            Text(e.title + "\n" + e.ngo, fontWeight = Bold)
            if (step == 2) {
                Text("Senin katkın · " + tl(value.toLong() * 10), color = Green, fontWeight = Bold, fontSize = 21.sp)
                Text("Etkinlik toplamı · " + tl(model.used(e.id)))
                Text("Gerçek ödeme yapılmaz.", color = Grey)
                Button(history, full) { Text("Geçmişi gör") }
                TextButton({ saved("") }, full) { Text("Bugüne dön") }
            } else {
                if (step == 0) {
                    if (give) TextButton({ value = e.available.toString() }) { Text("Tümünü seç · ${e.available} puan") }
                    else Text("Hedefe ${km(e.goal - e.progress)} km kaldı.", color = Grey)
                    OutlinedTextField(value, { if (it.length <= 10) { value = it; error = "" } }, full, singleLine = true,
                        isError = value.isNotEmpty() && !valid, label = { Text(if (give) "Puan" else "Mesafe (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = if (give) KeyboardType.Number else KeyboardType.Decimal))
                }
                if (n != null && valid) {
                    val counted = minOf(n, e.goal - e.progress)
                    Text(if (give) "$n puan = ${tl(n * 10)} · ${e.available - n} puan kalacak."
                        else "${km(counted)} km hedefe sayılacak. Tahmini ${counted * e.rate / 1000} puan.",
                        full.background(Mist, RoundedCornerShape(12.dp)).padding(14.dp))
                } else if (value.isNotEmpty()) {
                    Text(if (!give) "0,001 ile 200 km arasında bir mesafe gir."
                        else if (n == null) "1 ile ${e.available} arasında tam puan gir."
                        else "Sponsor bütçesi yetersiz. Puanların korunuyor.", color = MaterialTheme.colorScheme.error)
                }
                if (give) Text("Sponsor bütçesinden karşılanır. Gerçek ödeme yapılmaz.", color = Grey)
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    if (n != null && step < 2) {
                        if (give && step == 0) step = 1
                        else if (model.failNext) {
                            model.failNext = false
                            error = "İşlem kaydedilemedi. Tekrar dene."
                        } else if (give) {
                            if (model.give(e.id, n)) step = 2 else error = "Bağış kaydedilemedi."
                        } else {
                            step = 2
                            saved("Mesafe kaydedildi · +${model.record(e.id, n)} puan")
                        }
                    }
                }, enabled = valid, modifier = full.heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(if (!give) "Kaydet" else if (step == 1) "$value puan bağışla" else "Bağışı incele")
                }
                TextButton({ if (step == 1) step = 0 else dismiss() }, full) {
                    Text(if (step == 1) "Düzenle" else "Vazgeç")
                }
            }
        }
    }
}
