package dev.binarybrains.rota

import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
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

internal val Pine = Color(0xFF103E36)
internal val Green = Color(0xFF14634F)
internal val Lime = Color(0xFFD3FA8B)
internal val Mist = Color(0xFFF4F6F1)
internal val Grey = Color(0xFF526961)
internal val Bold = FontWeight.Bold
internal val Round = RoundedCornerShape(22.dp)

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
                Rota(model)
            }
        }
    }

}

internal val tabs = listOf("Bugün", "Etkinlikler", "Puanlar", "Geçmiş")

@Composable
internal fun Glyph(icon: Int, ink: Color, description: String? = null) {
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
            3 -> {
                drawCircle(ink, 9*u, style = Stroke(2*u))
                line(12,7,12,12,16,14)
            }
            2 -> {
                drawArc(ink, -45f, 305f, false, Offset(4*u,4*u),
                    androidx.compose.ui.geometry.Size(16*u,16*u), style = Stroke(2*u))
                line(18,3,18,7,14,7)
            }
            else -> { line(2,18,8,7,13,16,21,4); line(14,4,21,4,21,11) }
        }
    }
}


internal val full = Modifier.fillMaxWidth()
internal val gap = Arrangement.spacedBy(12.dp)

@Composable internal fun Title(t: String, big: Boolean=false) {
    Text(t,fontSize=if(big) 26.sp else 19.sp,lineHeight=if(big) 32.sp else 24.sp,
        fontWeight=Bold,color=Pine, modifier=Modifier.semantics { heading() })
}
@Composable internal fun Note(t: String) { Text(t,color=Grey,fontSize=14.sp,lineHeight=20.sp) }
@Composable internal fun Panel(tint: Color=Color.White, body: @Composable ColumnScope.()->Unit) {
    Column(full.background(tint,Round).padding(17.dp),Arrangement.spacedBy(9.dp),content=body)
}
@Composable internal fun Action(t: String, primary: Boolean=true, enabled: Boolean=true, go: ()->Unit) {
    val m=full.heightIn(min=50.dp)
    if(primary) Button(go,m,enabled=enabled,shape=RoundedCornerShape(16.dp)) { Text(t,fontWeight=Bold) }
    else OutlinedButton(go,m,enabled=enabled,shape=RoundedCornerShape(16.dp)) { Text(t) }
}
@Composable internal fun Pick(labels: List<String>, selected: Int, pick: (Int)->Unit) {
    FlowRow(full,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        labels.forEachIndexed { i,t -> FilterChip(i==selected, { pick(i) }, { Text(t) }) }
    }
}
@Composable internal fun Field(label: String, value: String, numeric: Boolean=false, set: (String)->Unit) {
    OutlinedTextField(value,{set(it.take(if(numeric) 7 else 60))},full,label={Text(label)},
        singleLine=true,shape=RoundedCornerShape(15.dp),
        keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text))
}
@Composable internal fun Bar(value: Long,max: Long) {
    LinearProgressIndicator(progress={ (value.toFloat()/max).coerceIn(0f,1f) },
        modifier=full.height(8.dp).clip(Round),color=Green,trackColor=Color(0xFFE5EEE6))
}
@Composable internal fun SwitchRow(t: String, checked: Boolean, toggle: (Boolean)->Unit) {
    Row(full,verticalAlignment=Alignment.CenterVertically) {
        Text(t,Modifier.weight(1f))
        Switch(checked,toggle,Modifier.semantics { contentDescription=t })
    }
}
@Composable internal fun Landscape(e: Route, small: Boolean=false) {
    Box {
        Image(painterResource(if(e.sport==2) R.drawable.book else R.drawable.lake),null,
            full.height(if(small) 105.dp else 148.dp).clip(Round),contentScale=ContentScale.Crop)
        Text(sports[e.sport]+"   ·   "+km(e.goal)+" km",Modifier.padding(12.dp)
            .background(Color.White,Round).padding(11.dp,5.dp),fontWeight=Bold,color=Pine,fontSize=13.sp)
    }
}
@Composable internal fun SummaryCard(s: Demo,r: Summary) {
    Panel {
        val w=r.w
        Title(sports[w.sport]+"  ·  "+if(w.sport==3) "${w.distance} adım" else km(w.distance)+" km")
        Note(sources[w.source]+" · "+whenDay(w.day)+" · "+(w.route?.let { s.routes[it].title } ?: "Günlük hedef"))
        if(w.route!=null) Note("Hedefe sayılan "+km(r.counted)+" km")
        Text((if(r.pending) "Bekleyen " else "+ ")+pts(r.units),color=Green,fontWeight=Bold,fontSize=21.sp)
        if(r.pending) Note("Cihazda saklandı. Eşitlenince puanlarına eklenecek.")
        if(r.matched) Note("Kaynaklar eşleşti. Tek kazanım.")
        if(r.review) Note("İkinci kayıt incelemede. Ek puan verilmedi.")
        if(r.units==0L) Note(if(w.route!=null) "Bu spor etkinlik hedefine uygun değil." else "Günlük üst sınıra ulaştın.")
    }
}

@Composable internal fun Rota(model: LocalDemo) {
    val s=model.state
    val gate=rememberPermissionGate()
    // Remember the public preset only, so restoring a workout never substitutes a different target.
    val preferences=LocalContext.current.getSharedPreferences("movefor-map",android.content.Context.MODE_PRIVATE)
    val choiceKey="target-${s.user}"
    var target by rememberSaveable(s.user) {
        mutableIntStateOf(preferences.getInt(choiceKey,0).coerceIn(destinations.indices))
    }
    val active=s.active()
    val pending=s.mine().count { it.pending }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var screen by remember { mutableStateOf(if(s.session()!=null) "run" else "") }
    var selected by remember { mutableIntStateOf(0) }
    var charity by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf("") }
    var scene by remember { mutableIntStateOf(0) }
    var role by remember { mutableIntStateOf(2) }
    val scenes=listOf("İlk kullanım","Aktif","Bağış sonrası","İncelemede","Sonuç yayımlandı","Boş ekran")
    fun refresh(msg: String="") { model.save(s); notice=msg }
    fun go(next: String="", dest: Int=tab) {
        screen=next
        if(dest!=tab) filter=0
        tab=dest
        notice=""
    }
    fun back() {
        when(screen) {
            "run" -> dialog="discard"
            "settings","org" -> go("profile")
            else -> go()
        }
    }
    BackHandler(screen!=""||tab!=0) { if(screen=="") go("",0) else back() }
    val notices=s.results().count { s.unread(it) }
    Scaffold(topBar={
        Row(full.statusBarsPadding().padding(horizontal=16.dp,vertical=5.dp),
            horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            if(screen!="") TextButton({back()}) { Text("←  Geri") }
            else {
                Row(Modifier.weight(1f,fill=false),verticalAlignment=Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.rota),null,Modifier.size(36.dp))
                    Text(" MoveFor",fontWeight=FontWeight.Black,fontSize=23.sp,
                        letterSpacing=(-1).sp,maxLines=1)
                }
            }
            if(screen!="") Spacer(Modifier.weight(1f))
            if(screen=="") {
                if(notices>0) TextButton({go("inbox")}) { Text("$notices yeni") }
                TextButton({go("profile")}) { Text(roles[s.user]+" ▾") }
            } else Text(if(s.online) "MoveFor" else "Çevrimdışı",color=Green,fontWeight=Bold)
        }
    },bottomBar={
        if(screen=="") NavigationBar(containerColor=Color.White) {
            tabs.forEachIndexed { i,t ->
                NavigationBarItem(tab==i,{ go("",i) },icon={ Glyph(i,if(tab==i) Pine else Grey) },
                    label={Text(t,fontSize=12.sp,fontWeight=if(tab==i) Bold else FontWeight.Normal)})
            }
        }
    }) { insets ->
        key(tab,screen,s.user) {
            Column(full.padding(insets).imePadding().verticalScroll(rememberScrollState())
                .padding(17.dp,6.dp,17.dp,24.dp),gap) {
                if(model.failed) Note("Yerel kayıt başarısız. Uygulamayı kapatmadan tekrar dene.")
                if(notice!="") Text(notice,full.background(Lime,Round).padding(14.dp)
                    .semantics { liveRegion=LiveRegionMode.Polite },color=Pine)
                if((!s.online||pending>0)&&screen=="") Panel {
                    Title(if(!s.online) "Çevrimdışısın" else "Eşitleme")
                    Note("$pending aktivite bekliyor. Bağış için bağlantı gerekir.")
                    Action(if(!s.online) "Bağlantıyı geri getir" else "Şimdi eşitle",false) {
                        s.online=true; s.sync(); refresh("Kayıtlar eşitlendi.")
                    }
                }
                when(screen) {
                    "profile" -> {
                        Title("Hesap ve ayarlar",true)
                        Note(whenDay(s.day)+" · Yalnızca örnek kayıtlar. Gerçek sensör verisi kullanılmaz.")
                        Panel {
                            Pick(roles.take(2),s.user) { s.user=it; go(if(s.session()!=null) "run" else "",0); refresh() }
                            SwitchRow("Bağlantı simülasyonu",s.online) { s.online=it; refresh() }
                            Action("Takip ve araştırma",false) { go("settings") }
                            Action("Bildirimler · $notices yeni",false) { go("inbox") }
                            Action("Kurum rollerini dene") { go("org") }
                        }
                        Panel {
                            Title("Cihaz örneği")
                            Note("Her oturumda kullanılacak temsili ölçüm. Adım örneği 5.000 adımdır.")
                            val sizes=listOf(3,5,12,80)
                            Pick(sizes.map{"$it km"},sizes.indexOf((s.sample/1000).toInt())) {
                                s.sample=sizes[it]*1000L; refresh()
                            }
                            Action("Bir gün ilerle",false) { s.nextDay(); refresh(whenDay(s.day)) }
                            if(s.mine().isNotEmpty()) {
                                Action("Aynı özeti tekrar al",false) { s.replay(false); go("",3); refresh() }
                                Action("Belirsiz çakışma dene",false) { s.replay(true); go("",3); refresh() }
                            }
                            SwitchRow("Sonraki bağışı başarısız yap",s.failNext) { s.failNext=it; refresh() }
                        }
                        Title("Örnek senaryolar")
                        scenes.forEachIndexed { i,t -> Action(t,false) { scene=i; dialog="reset" } }
                    }
                    "settings" -> {
                        Title("Tercihler",true)
                        Panel {
                            SwitchRow("Aktivite takibi",s.tracking[s.user]) { s.tracking[s.user]=it; refresh() }
                            Note("Telefon ve saat simülasyonlarını açar. Kapalıyken etkinliğe elle beyan ekleyebilirsin.")
                            SwitchRow("Araştırma izni",s.research[s.user]) { s.research[s.user]=it; refresh() }
                            Note("Seçimin puanlarını etkilemez. Örnek raporda kişisel kayıtların kullanılmaz.")
                        }
                    }
                    "org" -> {
                        Title("Kurum simülasyonu",true)
                        Pick(roles.drop(2),role-2) { role=it+2 }
                        s.periods.forEachIndexed { i,p ->
                            if((role==2||role==3+p.charity)&&s.total(p.charity,p.number)>0) Panel {
                                Title(charities[p.charity])
                                Note("${p.number}. dönem · "+stages[p.stage]+" · R-${p.charity+1}-${p.number}")
                                Title("${s.total(p.charity,p.number)} puan",true)
                                if(p.stage==2) Note("Eksik eşleşme. Bildirilen puanların yalnızca %90’ı doğrulandı.")
                                fun step(short: Boolean=false) { s.advance(i,role,short); refresh() }
                                when {
                                    p.stage==0 && role==2 -> Action("Dönemi kapat ve bildir",enabled=s.online){ step() }
                                    p.stage in 1..2 && role!=2 -> {
                                        Action("Tamamını doğrula",enabled=s.online){ step() }
                                        if(p.stage==1) Action("Eksik eşleşme bildir",false,s.online){step(true)}
                                    }
                                    p.stage==3 && role!=2 -> Action("Sonucu yayımla",enabled=s.online){step()}
                                    p.stage==0 -> Note("Şirketin dönem bildirimi bekleniyor.")
                                    p.stage in 1..3 -> Note("STK işlemi bekleniyor.")
                                }
                            }
                        }
                        if(role==2) Report()
                        else Note("Yalnızca bu STK’ya ait puan dönemleri listelenir.")
                    }
                    "inbox" -> {
                        Title("Bildirimler",true)
                        if(s.results().isEmpty()) Note("Katkı sunduğun bir sonuç yayımlandığında burada görünecek.")
                        s.results().reversed().forEach { p -> Panel {
                            Title(charities[p.charity])
                            Note("${p.number}. dönem · "+whenDay(p.closed)+" · Doğrulandı")
                            Text("Senin katkın   ${s.share(p)} puan",fontWeight=Bold,color=Green)
                            Text("Toplam   ${s.total(p.charity,p.number)} puan")
                            if(s.unread(p)) Action("Okundu olarak işaretle",false) {
                                s.read.add(Triple(s.user,p.charity,p.number)); refresh()
                            }
                        } }
                    }
                    "create" -> Create(s) { e ->
                        if(s.create(e)) { selected=s.routes.lastIndex; go("detail"); refresh("Etkinlik oluşturuldu. Katıldın.") }
                        else refresh("Tarih çakışıyor. Mevcut etkinliğinin dışındaki bir aralığı seç.")
                    }
                    "give" -> Give(s,charity,{go("",2); refresh("Bağışın kaydedildi. Durumunu Geçmiş’ten izleyebilirsin.")},{ refresh() })
                    "start","run" -> Session(s,screen=="run",gate,target, { choice ->
                        target=choice
                        preferences.edit { putInt(choiceKey,choice) }
                        go("run")
                        refresh()
                    },{ refresh() },{ go("summary"); refresh() })
                    "summary" -> {
                        Title("Aktivite özeti",true)
                        s.mine().firstOrNull()?.let { SummaryCard(s,it) }
                        Action("Puanlarımı gör") {go("",2)}
                        Action("Bugüne dön",false){go("",0)}
                    }
                    "detail" -> {
                        val e=s.routes[selected]
                        val fixed = fixedTarget(e)
                        if (fixed == null) Landscape(e) else MapPreview(fixed)
                        Title(e.title,true)
                        Note(charities[e.charity]+" · "+s.status(selected))
                        Panel {
                            Text((if(e.personal) "Kişisel" else "Topluluk")+" · "+if(e.onsite) "Yerinde · Tek oturum" else "Uzaktan · Birikimli")
                            Note(whenDay(e.start)+" – "+whenDay(e.end))
                            if(e.location.isNotBlank()) Note(e.location)
                            Note("Kişi başı ${km(e.goal)} km · "+(if(e.sport==2) 5 else 10)+" puan/km")
                            if(s.member(selected)) {
                                Title("${km(s.progress(selected))} / ${km(e.goal)} km")
                                Bar(s.progress(selected),e.goal)
                                Note("Kazanılan "+pts(s.mine().filter{it.w.route==selected&&!it.pending}.sumOf{it.units}))
                            }
                        }
                        if(selected==active) Action("Aktivite başlat") {go("start")}
                        if(!s.member(selected)&&!e.canceled&&e.end>=s.day) {
                            Note("Katılım puan kazandırmaz. Uygun hareketten kazanılan puanlar bu STK’ya ayrılır.")
                            Action("Etkinliğe katıl") {
                                if(s.join(selected)) {go("",0);refresh("Katıldın. "+s.status(selected))}
                                else refresh("Aynı tarihlerde yalnız bir etkinliğe katılabilirsin.")
                            }
                        }
                        if(s.bound(e.charity)>=1000) Action("Puan bağışla",false) { charity=e.charity; go("give") }
                        if(s.member(selected)&&s.status(selected) in listOf("Aktif","Planlandı")) {
                            Action("Etkinlikten ayrıl",false) {dialog="leave"}
                        }
                        if(e.owner==s.user&&!e.canceled&&s.day<=e.end) Action("Etkinliği iptal et",false){dialog="cancel"}
                        s.mine().filter { it.w.route==selected }.forEach { SummaryCard(s,it) }
                    }
                    else -> when(tab) {
                        0 -> {
                            Title("Merhaba ${roles[s.user]}",true)
                            Panel(Pine) {
                                Text(whenDay(s.day)+"    /    ${s.streak[s.user]} günlük seri",color=Lime)
                                Text(if(active==null) "Günlük hedef" else "Günlük hedef ve seri dondu",color=Color.White)
                                Text("${km(s.daily())} / 50 puan",fontWeight=Bold,fontSize=28.sp,color=Color.White)
                                LinearProgressIndicator(progress={ (s.daily()/50000f).coerceAtMost(1f) },modifier=full.height(7.dp),
                                    color=Lime,trackColor=Green)
                                Text(when {
                                    active!=null -> "Etkinlik bitince günlük hedefin yeniden açılır."
                                    !s.tracking[s.user] -> "Takip kapalı. Günlük kazanım için cihaz gerekli."
                                    s.daily()>=100000 -> "Günlük sınır doldu. Hareketlerin geçmişe eklenir."
                                    else -> "Günlük üst sınır 100 puan"
                                },fontSize=14.sp,color=Color.White)
                            }
                            if(active==null) {
                                if(s.tracking[s.user]) Action("Aktivite başlat") {go("start")}
                                else Action("Takip tercihleri"){go("settings")}
                            }
                            val featured=active ?: s.routes.indices.firstOrNull { s.member(it)&&s.status(it)=="Planlandı" }
                                ?: s.routes.indices.firstOrNull { s.visible(it)&&!s.member(it)&&s.status(it)=="Katılıma açık" }
                            if(featured!=null) {
                                val e=s.routes[featured]
                                Panel {
                                    Landscape(e,true)
                                    Note(s.status(featured)+" · "+charities[e.charity])
                                    Title(e.title)
                                    if(featured==active) {
                                        Bar(s.progress(featured),e.goal)
                                        Note("${km(s.progress(featured))} / ${km(e.goal)} km · ${km(e.goal-s.progress(featured))} km kaldı")
                                        Action("Aktivite başlat") {go("start")}
                                    }
                                    Action(if(featured==active) "İlerlemeyi gör" else "Etkinliği incele",false) {
                                        selected=featured;go("detail")
                                    }
                                }
                            }
                            s.routes.indices.filter { s.member(it)&&it!=featured }.forEach { i ->
                                Action(s.routes[i].title+" · "+s.status(i),false){ selected=i;go("detail") }
                            }
                            Action("Tüm etkinlikler",false){go("",1)}
                        }
                        1 -> {
                            Title("Etkinlikler",true)
                            Action("+  Etkinlik oluştur"){go("create")}
                            Pick(listOf("Keşfet","Katıldıklarım","Açtıklarım"),filter){filter=it}
                            val list=s.routes.indices.filter { s.visible(it) && when(filter) {
                                1 -> s.member(it)
                                2 -> s.routes[it].owner==s.user
                                else -> !s.routes[it].canceled && s.routes[it].end>=s.day
                            }}
                            if(list.isEmpty()) Note("Burada henüz etkinlik yok.")
                            list.forEachIndexed { pos,i ->
                                val e=s.routes[i]
                                Panel {
                                    Landscape(e,true)
                                    Title(e.title)
                                    Note(charities[e.charity]+" · "+s.status(i))
                                    Note((if(e.onsite) "Yerinde" else "Uzaktan")+" · "+whenDay(e.start))
                                    Action(if(s.member(i)) "İlerlemeyi gör" else "Etkinliği incele",false){selected=i;go("detail")}
                                }
                                if(pos==0 && filter==0) Panel(Color(0xFFE5EFDA)) {
                                    Note("Örnek reklam · MoveFor Atölye")
                                    Title("Tekrar doldur, yola devam et.")
                                    Note("Günlük yürüyüşler için yeniden kullanılabilir matara.")
                                }
                            }
                        }
                        2 -> {
                            Title("Puanlarım",true)
                            Panel(Pine) {
                                Text("Serbest puan",color=Lime)
                                Text(pts(s.free()),fontSize=30.sp,fontWeight=Bold,color=Color.White)
                                Text("İki dernekten birine istediğin zaman bağışlayabilirsin.",color=Color.White)
                            }
                            Title("STK’ya ayrılmış")
                            charities.forEachIndexed { i,c -> Panel {
                                Title(c)
                                Text(pts(s.bound(i)),color=Green,fontSize=23.sp,fontWeight=Bold)
                                Note("Etkinlikten kazanılan bu puanlar yalnızca bu kuruma gider.")
                                Action("Puan bağışla",enabled=s.online&&(s.bound(i)>=1000 || s.free()>=1000)) {
                                    charity=i;go("give")
                                }
                            } }
                            Note("Yalnız tam puanlar bağışlanır. Kesirli puanlar birikir.")
                        }
                        3 -> {
                            Title("Geçmiş",true)
                            Action("Bildirimler ve sonuçlar · $notices yeni",false){go("inbox")}
                            Pick(listOf("Aktiviteler","Bağışlar"),filter){filter=it}
                            if(filter==0) {
                                if(s.mine().isEmpty()) Note("İlk aktiviten burada görünecek.")
                                s.mine().forEach { SummaryCard(s,it) }
                                if(s.user==0) Panel { Title("+ 20 puan"); Note("Önceki günler · Serbest başlangıç puanı") }
                            } else {
                                if(s.contributions().isEmpty()) Note("Henüz bağış yapmadın.")
                                s.contributions().forEach { g -> Panel {
                                    val p=s.periods.first { it.charity==g.charity && it.number==g.period }
                                    Title(charities[g.charity])
                                    Text("${g.points} puan · "+stages[p.stage],fontWeight=Bold)
                                    Note("${g.restricted} ayrılmış · ${g.extra} serbest")
                                    Note(whenDay(g.day)+" · ${g.period}. dönem")
                                    if(p.stage==4) Action("Sonucu gör",false){go("inbox")}
                                } }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
    if(dialog!="") AlertDialog(onDismissRequest={dialog=""},title={Text(when(dialog){
        "reset" -> scenes[scene]+" yüklensin mi?"
        "leave" -> "Etkinlikten ayrıl?"
        "cancel" -> "Etkinliği iptal et?"
        else -> "Oturumdan çık?"
    })},text={Text(when(dialog){
        "reset" -> "Tüm yerel denemeler sıfırlanacak."
        "discard" -> "Bitirmediğin oturum kaydedilmeyecek."
        else -> "Kazanılan puanlar korunur. Bu işlem geri alınamaz."
    })},confirmButton={TextButton({
        when(dialog) {
            "reset" -> {model.save(Demo().apply{fill(scene)});filter=0}
            "leave" -> {s.leave(selected);refresh()}
            "cancel" -> {s.cancel(selected);refresh()}
            else -> {s.discard();refresh()}
        }
        dialog=""; go("",0)
    }) {Text("Onayla")}},dismissButton={TextButton({dialog=""}){Text("Vazgeç")}})
}
