package dev.binarybrains.rota

import android.app.Application
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import java.io.*
import java.text.SimpleDateFormat
import java.util.*

val charities = listOf("Yeşil Adım Derneği", "Umut Kitaplığı Vakfı")
val sports = listOf("Yürüyüş","Koşu","Bisiklet","Adım")
val sources = listOf("Telefon", "Huawei Watch 5", "Elle beyan")
val roles = listOf("Ayşe","Mert","Anadolu Enerji") + charities
fun whenDay(day: Int): String = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("tr-TR"))
    .format(GregorianCalendar(2026,5,15 + day,12,0).time)
fun pts(units: Long) = km(units) + " puan"

data class Route(val title: String, val charity: Int, val sport: Int, val goal: Long,
    val start: Int, val end: Int, val personal: Boolean=false, val onsite: Boolean=false,
    val location: String="", val owner: Int = -1, var canceled: Boolean=false) : Serializable
data class Workout(val user: Int, val id: Int, val day: Int, val route: Int?, val sport: Int,
    val source: Int, val distance: Long, var paused: Boolean=false) : Serializable
data class Summary(val w: Workout, val counted: Long, val units: Long, var pending: Boolean,
    var matched: Boolean=false, var review: Boolean=false) : Serializable
data class Gift(val user: Int,val charity: Int,val period: Int,val restricted: Long,
    val extra: Long,val day: Int) : Serializable {
    val points get() = restricted + extra
}
data class Period(val charity: Int, val number: Int, var stage: Int=0, var closed: Int=0) : Serializable
val stages = listOf("Bekliyor","Teyit bekliyor","İncelemede","Doğrulandı","Yayımlandı")

/** Local synthetic clock. Workout identity and allocation stay fixed during offline delivery. */
class Demo : Serializable, Cloneable {
    fun refreshed() = super.clone() as Demo
    var user = 0
    var day = 0
    var online = true
    var sample = 3000L
    var failNext = false
    val tracking = booleanArrayOf(true,true)
    val research = booleanArrayOf(false,false)
    val streak = intArrayOf(4,2)
    val frozen = mutableSetOf<Pair<Int,Int>>()
    val routes = mutableListOf(
        Route("Burdur Gölü için 5 km",0,1,5000,0,29,location="Burdur Gölü sahili"),
        Route("Kitap için pedal",1,2,30000,0,14),
        Route("30 günde 100 km",0,0,100000,0,29),
        Route("Kıyıda sabah koşusu",0,1,5000,1,1,onsite=true,location="İskele girişi")
    )
    private val joined = mutableSetOf<Pair<Int,Int>>()
    private val stopped = mutableMapOf<Pair<Int,Int>,String>()
    private val workouts = mutableListOf<Workout>()
    private val history = mutableListOf<Summary>()
    private val gifts = mutableListOf<Gift>()
    val periods = mutableListOf(Period(0,1),Period(1,1))
    val read = mutableSetOf<Triple<Int,Int,Int>>()
    private var sequence = 0

    fun visible(i: Int) = !routes[i].personal || routes[i].owner == user
    fun member(i: Int) = (user to i) in joined
    fun mine() = history.filter { it.w.user == user }
    fun progress(i: Int) = mine().filter { it.w.route==i }.sumOf { it.counted }
    fun status(i: Int): String {
        val e=routes[i]
        if (member(i) && progress(i)>=e.goal) return "Tamamlandı"
        stopped[user to i]?.let { return it }
        return when {
            e.canceled -> "İptal edildi"
            day>e.end -> if(member(i)) "Yarım kaldı" else "Sona erdi"
            day<e.start -> "Planlandı"
            member(i) -> "Aktif"
            else -> "Katılıma açık"
        }
    }
    fun active() = routes.indices.firstOrNull { status(it)=="Aktif" }
    private fun conflicts(e: Route) = routes.indices.any {
        member(it) && status(it) in listOf("Aktif","Planlandı") &&
            e.start<=routes[it].end && e.end>=routes[it].start
    }
    fun join(i: Int): Boolean {
        val e=routes.getOrNull(i) ?: return false
        if (!visible(i)||member(i)||e.canceled||day>e.end||conflicts(e)||session()!=null) return false
        joined.add(user to i)
        if (day>=e.start) frozen.add(user to day)
        return true
    }
    fun create(e: Route): Boolean {
        if (e.title.isBlank()||e.charity !in 0..1||e.sport !in 0..2||e.goal !in 1..200000 ||
            e.start<day||e.end<e.start||e.owner!=user||e.onsite && e.location.isBlank()||
            conflicts(e)||session()!=null) return false
        routes.add(e)
        return join(routes.lastIndex)
    }
    fun leave(i: Int) {
        if (member(i) && session()==null && status(i) in listOf("Aktif","Planlandı"))
            stopped[user to i]=if (progress(i)>0) "Yarım kaldı" else "Ayrıldın"
    }
    fun cancel(i: Int) {
        if(routes[i].owner==user && workouts.none{it.route==i}) routes[i].canceled=true
    }
    fun session() = workouts.find { it.user==user }
    fun start(sport: Int, source: Int, distance: Long): Boolean {
        val i=active()
        if (session()!=null || sport !in 0..3 || source !in 0..2 || distance !in 1..200000) return false
        if (source==2 && (i==null || routes[i].sport!=sport) || source!=2 && !tracking[user]) return false
        if (sport==3 && i!=null) return false
        workouts.add(Workout(user,++sequence,day,i,sport,source,distance))
        return true
    }
    fun pause() { session()?.let { it.paused=!it.paused } }
    fun discard() { workouts.removeAll { it.user==user } }
    fun daily(at: Int=day, pending: Boolean=false) = mine().filter {
        it.w.route==null && it.w.day==at && (pending || !it.pending)
    }.sumOf { it.units }

    fun finish(): Summary? {
        val w=session() ?: return null
        discard()
        val e=w.route?.let { routes[it] }
        val counted=when {
            e==null -> w.distance
            e.sport!=w.sport || e.canceled -> 0L
            else -> minOf(w.distance, e.goal-progress(requireNotNull(w.route)))
        }
        val raw=counted * if(w.sport==2) 5L else 10L
        val units=if(e==null) minOf(raw,100000L-daily(day,true)) else raw
        val row=Summary(w,counted,units,!online)
        history.add(0,row)
        if(e?.onsite==true && counted>0) stopped[user to requireNotNull(w.route)]="Yarım kaldı"
        return row
    }
    fun sync() {
        if(online) mine().forEach { it.pending=false }
    }
    // A second simulated source references the original session, never a new award.
    fun replay(ambiguous: Boolean) {
        mine().firstOrNull()?.let { it.review=ambiguous; it.matched=!ambiguous }
    }
    fun nextDay() {
        if (workouts.isNotEmpty()) return
        for (who in 0..1) {
            val score=history.filter{it.w.user==who && it.w.day==day && it.w.route==null}.sumOf { it.units }
            if((who to day) !in frozen) streak[who]=if(score>=50000) streak[who]+1 else 0
        }
        day++
        joined.forEach { (who,i) ->
            val e=routes[i]
            if(day in e.start..e.end && !e.canceled && (who to i) !in stopped &&
                history.filter{it.w.user==who && it.w.route==i}.sumOf{it.counted}<e.goal) frozen.add(who to day)
        }
    }
    fun contributions() = gifts.filter { it.user==user }
    fun free() = (if(user==0) 20000L else 0L) + mine().filter { !it.pending && it.w.route==null }
        .sumOf { it.units } - contributions().sumOf { it.extra }*1000
    fun bound(c: Int) = mine().filter { !it.pending && it.w.route?.let { i->routes[i].charity }==c }
        .sumOf { it.units } - contributions().filter { it.charity==c }.sumOf { it.restricted }*1000
    fun current(c: Int) = periods.last { it.charity==c }
    fun total(c: Int,n: Int=current(c).number) = (if(c==0 && n==1) 970L else 0L) +
        gifts.filter { it.charity==c && it.period==n }.sumOf { it.points }
    fun give(c: Int, restricted: Long, extra: Long, revision: Int): Boolean {
        if(!online || c !in 0..1 || revision!=contributions().size ||
            restricted !in 0..(bound(c)/1000) || extra !in 0..(free()/1000) || restricted+extra==0L) return false
        gifts.add(0,Gift(user,c,current(c).number,restricted,extra,day))
        return true
    }
    fun advance(index: Int, role: Int, short: Boolean=false): Boolean {
        val p=periods[index]
        if(!online || total(p.charity,p.number)==0L) return false
        if (p.stage==0 && role==2) {
            p.closed=day
            p.stage=1
            periods.add(Period(p.charity,p.number+1))
        } else if (role==3+p.charity && p.stage in 1..3) {
            p.stage=when {
                p.stage==3 -> 4
                short -> 2
                else -> 3
            }
        } else return false
        return true
    }
    fun share(p: Period) = contributions().filter { it.charity==p.charity && it.period==p.number }.sumOf { it.points }
    fun results() = periods.filter { it.stage==4 && share(it)>0 }
    fun unread(p: Period) = Triple(user,p.charity,p.number) !in read
    fun fill(scene: Int) {
        if(scene==5) routes.clear()
        if(scene in 1..4) {
            join(0)
            start(1,1,3000)
            finish()
            if(scene>=2) give(0,30,0,0)
            if(scene>=3) { advance(0,2); advance(0,3,scene==3) }
            if(scene==4) advance(0,3)
        }
    }
}

class LocalDemo(app: Application) : AndroidViewModel(app) {
    private val file=AtomicFile(File(app.noBackupFilesDir,"rota-demo-v2.bin"))
    var state by mutableStateOf(restore(), neverEqualPolicy())
        private set
    var failed by mutableStateOf(false)
    private fun restore(): Demo = try {
        file.openRead().use { ObjectInputStream(it).readObject() as Demo }
    } catch (_: IOException) { Demo() } catch (_: ClassNotFoundException) { Demo() }
    fun save(next: Demo=state) {
        state=next.refreshed()
        try {
            val out=file.startWrite()
            try {
                ObjectOutputStream(out).apply { writeObject(next); flush() }
                file.finishWrite(out)
                failed=false
            } catch (ex: IOException) { file.failWrite(out); throw ex }
        } catch (_: IOException) { failed=true }
    }
}
