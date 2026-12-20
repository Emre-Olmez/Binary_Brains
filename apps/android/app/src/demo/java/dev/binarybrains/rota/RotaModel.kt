package dev.binarybrains.rota

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** In-memory, synthetic data. A new process always starts at the first visit. */
class LocalDemo : ViewModel() {
    var account by mutableIntStateOf(0)
    val name get() = if (account == 0) "Ayşe" else "Mert"
    var scene by mutableIntStateOf(0)
        private set
    var failNext by mutableStateOf(false)
    private data class Change(val owner: Int, val id: String, val entry: Entry, val counted: Long)
    private val changes = mutableStateListOf<Change>()
    private val joins = mutableStateListOf<Pair<Int, String>>()
    private val fixtures = listOf(
        Event("event-a", "Burdur Gölü için 5 km", "Yeşil Adım Derneği",
            "Göl kıyısının temizliğine ve fidan dikimine destek ol.", "running",
            "Burdur Gölü sahili", "14 Tem 2026", 10, listOf("Anadolu Enerji A.Ş."),
            0, 5000, false, 0, 0, 0),
        Event("event-b", "Kitap için pedal", "Umut Kitaplığı Vakfı",
            "Köy okullarına kitap ulaştırmak için pedal çevir.", "cycling",
            "Uzaktan katılım", "29 Haz 2026", 5, emptyList(), 0, 30000, false, 0, 0, 0)
    )

    fun load(index: Int) {
        account = 0
        scene = index
        changes.clear()
        joins.clear()
        failNext = false
        if (index in 1..3) {
            val id = if (index == 3) "event-b" else "event-a"
            join(id)
            record(id, if (index == 3) 4000 else 3000)
            if (index == 2) give(id, 30)
        }
    }

    fun events(): List<Event> = if (scene == 4) emptyList() else fixtures.map { e ->
        val logs = changes.filter { it.owner == account && it.id == e.id }
        e.copy(joined = (account to e.id) in joins, participants = joins.count { it.second == e.id },
            progress = logs.sumOf { it.counted },
            earned = logs.sumOf { if (it.entry.donated) 0L else it.entry.points },
            given = logs.sumOf { if (it.entry.donated) it.entry.points else 0L })
    }

    fun used(id: String): Long = (if (id == "event-a") 9700L else 0L) +
        changes.filter { it.id == id && it.entry.donated }.sumOf { it.entry.points * 10 }

    fun canFund(id: String, points: Long) = id == "event-a" && points in 1..((50000L - used(id)) / 10)
    fun history() = changes.filter { it.owner == account }.map { it.entry }.reversed()
    private fun time() = "15 Haz 2026  ·  09:" + changes.size.toString().padStart(2, '0')

    fun join(id: String) {
        if (events().any { it.id == id && !it.joined }) joins.add(account to id)
    }

    fun record(id: String, distance: Long): Long {
        val event = events().first { it.id == id }
        require(event.joined && distance in 1..200000)
        val counted = minOf(event.goal - event.progress, distance)
        require(counted > 0)
        val points = counted * event.rate / 1000
        val detail = "Elle kayıt · ${km(distance)} km\nHedefe sayılan · ${km(counted)} km"
        changes.add(Change(account, id, Entry(event.title, detail, time(), points, false), counted))
        return points
    }

    fun give(id: String, points: Long): Boolean {
        val event = events().first { it.id == id }
        if (!event.joined || points !in 1..event.available || !canFund(id, points)) return false
        val entry = Entry(event.title, event.ngo + " · " + tl(points * 10), time(), points, true)
        changes.add(Change(account, id, entry, 0))
        return true
    }
}
