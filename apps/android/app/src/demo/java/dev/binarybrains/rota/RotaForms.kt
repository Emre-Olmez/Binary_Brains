package dev.binarybrains.rota

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

@Composable internal fun Session(s: Demo, running: Boolean, gate: PermissionGate, target: Int,
    start: (Int)->Unit, update: ()->Unit, end: ()->Unit) {
    val route=s.active()?.let { s.routes[it] }
    val w=s.session()
    if(running && w!=null) {
        Title(if(w.paused) "Duraklatıldı" else "Aktivite sürüyor",true)
        Panel(Pine) {
            Text(sports[w.sport]+"  ·  "+sources[w.source],color=Lime)
            Text(if(w.sport==3) "5.000 adım" else km(w.distance)+" km",color=Color.White,fontWeight=Bold,fontSize=34.sp)
            Text("Simülasyon · Hazır ölçüm",color=Color.White)
        }
        TargetPanel(gate,fixedTarget(route) ?: destinations[target],w.paused)
        Note(route?.title ?: "Günlük hedef")
        Action(if(w.paused) "Sürdür" else "Duraklat"){s.pause();update()}
        Action("Bitir",false){s.finish();end()}
        return
    }
    val fixed=fixedTarget(route)
    var choice by rememberSaveable { mutableIntStateOf(if(route?.sport==2) 1 else 0) }
    var sport by rememberSaveable { mutableIntStateOf(route?.sport ?: 1) }
    var source by rememberSaveable { mutableIntStateOf(if(!s.tracking[s.user]) 2 else 0) }
    var manual by rememberSaveable { mutableStateOf("") }
    Title("Aktivite başlat",true)
    Note(route?.title ?: "Günlük hedef · Cihaz simülasyonu")
    Panel {
        Title("Kaynak")
        if(s.tracking[s.user]) Pick(sources.take(if(route==null) 2 else 3),source) {
            source=it
            if(it==2) sport=route!!.sport
        } else Note("Takip kapalı · Yalnız etkinlik için elle beyan")
        if(source!=2) {
            Title("Spor")
            Pick(sports.take(if(route==null) 4 else 3),sport){sport=it}
            if(route!=null && sport!=route.sport) Note("Bu aktivite geçmişte görünür. Etkinlik sırasında farklı spor puan kazandırmaz.")
            if(source==1) Note("Huawei Watch 5 simülatörü · Gerçek saat bağlantısı yok.")
            Note("Örnek ölçüm · "+if(sport==3) "5.000 adım" else km(s.sample)+" km")
            HorizontalDivider()
            Title("Varış noktası")
            if(fixed==null) {
                if(route?.onsite==true) Note("Buluşma · "+route.location)
                Note("Haritada görmek istediğin örnek hedefi seç.")
                Pick(destinations.map{it.name},choice){choice=it}
            } else Note(fixed.name+" · Burdur Gölü")
            Note("Yaklaşık konumun hedefe uzaklığı hesaplamak için kullanılır ve saklanmaz. OpenStreetMap yalnızca seçilen hedefi alır. Harita isteğe bağlıdır.")
            Action("Başlat") {
                if(s.start(sport,source,if(sport==3) 5000 else s.sample)) start(choice)
            }
        } else if(route!=null) {
            Note(sports[route.sport]+" · Beyanın yalnız bu etkinlikte sayılır. Cihaz ölçümünden ayrı gösterilir.")
            Field("Beyan edilen km",manual,true){manual=it}
            val distance=metres(manual)
            if(manual.isNotEmpty()&&distance==null) Note("0,001 ile 200 km arasında bir değer gir.")
            Action("Beyanı onayla",enabled=distance!=null) {
                if(s.start(route.sport,2,distance!!)) { s.finish(); end() }
            }
        }
    }
}

@Composable internal fun Create(s: Demo, submit: (Route)->Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("5") }
    var place by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableIntStateOf(0) }
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var sport by rememberSaveable { mutableIntStateOf(1) }
    var charity by rememberSaveable { mutableIntStateOf(0) }
    var start by rememberSaveable { mutableIntStateOf(0) }
    var duration by rememberSaveable { mutableIntStateOf(2) }
    Title("Etkinlik oluştur",true)
    Panel {
        Field("Etkinlik adı",title){title=it}
        Pick(listOf("Topluluk","Kişisel"),scope){scope=it}
        Note(if(scope==0) "Diğer katılımcılar keşfedebilir." else "Yalnız sen görebilirsin.")
        Title("Desteklenecek STK")
        Pick(charities,charity){charity=it}
        Title("Spor ve hedef")
        Pick(sports.take(3),sport){sport=it}
        Field("Kişi başı hedef (km)",target,true){target=it}
        if(metres(target)==null) Note("0,001 ile 200 km arasında bir hedef gir.")
        Pick(listOf("Uzaktan","Yerinde"),kind){kind=it}
        if(kind==1) {
            Field("Örnek buluşma noktası",place){place=it}
            Note("Yerinde etkinlik tek oturumda tamamlanır.")
        } else Note("Hedefe birden fazla oturumda ulaşabilirsin.")
        Title("Başlangıç")
        Pick(listOf("Bugün","Yarın","7 gün sonra","30 gün sonra"),start){start=it}
        val from=s.day+listOf(0,1,7,30)[start]
        Title("Bitiş")
        val dates=listOf(0,6,29,59)
        Pick(dates.map { whenDay(from+it) },duration){duration=it}
        Note("Oluşturunca katılırsın. STK, hedef ve spor sabitlenir.")
        Action("Oluştur ve katıl",enabled=title.isNotBlank()&&metres(target)!=null&&(kind==0||place.isNotBlank())) {
            submit(Route(title.trim(),charity,sport,metres(target)!!,from,from+dates[duration],
                personal=scope==1,onsite=kind==1,location=if(kind==1) place.trim() else "",owner=s.user))
        }
    }
}

@Composable internal fun Give(s: Demo,c: Int,done: ()->Unit,update: ()->Unit) {
    val locked=s.bound(c)/1000
    val free=s.free()/1000
    val rev=remember { s.contributions().size }
    var amount by rememberSaveable { mutableStateOf(locked.toString()) }
    var include by rememberSaveable { mutableStateOf(false) }
    var extra by rememberSaveable { mutableStateOf("") }
    var review by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val a=amount.toLongOrNull() ?: -1L
    val b=if(include) extra.toLongOrNull() ?: -1L else 0L
    val ok=a in 0..locked && b in 0..free && a+b>0 && s.online
    Title(if(review) "Bağışını incele" else "Puan bağışla",true)
    Panel {
        Title(charities[c])
        if(review) {
            Text("Ayrılmış   $a puan")
            Text("Serbest   $b puan")
            Title("Toplam  ${a+b} puan",true)
            Note("Kalan serbest · "+pts(s.free()-b*1000))
            if(error!="") Text(error,color=Color(0xFF983C28))
            Action("${a+b} puan bağışla",enabled=ok) {
                if(s.failNext) { s.failNext=false; error="Kaydedilemedi. Puanların korunuyor. Tekrar dene.";update() }
                else if(s.give(c,a,b,rev)) done()
                else error="Puanların değişti. Tekrar kontrol et."
            }
            Action("Düzenle",false){ review=false;error="" }
        } else {
            if(locked>0) Field("Ayrılmış puan · en çok $locked",amount,true){amount=it}
            if(free>0) {
                SwitchRow("Serbest puan kullan",include){include=it}
                if(include) Field("Serbest puan · en çok $free",extra,true){extra=it}
                else Note("$free serbest puanın korunacak.")
            }
            if(!ok) Note("Kullanılabilir tam puanlardan en az birini seç.")
            Action("Bağışı incele",enabled=ok){review=true}
        }
    }
}

@Composable internal fun Report() {
    val allowed=(1..40).filter { it%5!=0 && it%8!=0 }
    val pace=allowed.map { 300+it*3 }.sorted()
    val seconds=(pace[(pace.size-1)/2]+pace[pace.size/2])/2
    Panel {
        Title("Örnek parkur araştırması")
        Note("40 kurgusal katılımcı · ${allowed.size} izinli cihaz ölçümü")
        Text("Medyan tempo  ${seconds/60} dk ${seconds%60} sn/km")
        Text("Tamamlama  %${allowed.count{it%3!=0}*100/allowed.size}")
        Note("Elle beyanlar ve izin vermeyenler dışarıda. Rapor sabit örneklerden üretilir.")
    }
}
