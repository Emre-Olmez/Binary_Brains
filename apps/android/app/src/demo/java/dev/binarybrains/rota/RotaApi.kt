package dev.binarybrains.rota

import java.io.IOException
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

fun metres(input: String): Long? {
    val value = input.trim().replace(',', '.')
    if (!Regex("""[0-9]{1,3}(\.[0-9]{1,3})?""").matches(value)) return null
    return value.toBigDecimal().movePointRight(3).longValueExact().takeIf { it in 1..200000 }
}

private fun decimal(value: Long, scale: Int) =
    BigDecimal.valueOf(value, scale).stripTrailingZeros().toPlainString().replace('.', ',')

fun km(value: Long) = decimal(value, 3)
fun tl(value: Long) = decimal(value, 2) + " TL"

data class Event(
    val id: String, val title: String, val ngo: String, val description: String,
    val sport: String, val place: String, val end: String, val rate: Long,
    val sponsors: List<String>, val participants: Int, val goal: Long,
    val joined: Boolean, val progress: Long, val earned: Long, val given: Long,
) {
    val available get() = earned - given
}

data class Entry(val title: String, val detail: String, val at: String, val points: Long, val donated: Boolean)
data class Dashboard(val name: String, val events: List<Event>, val history: List<Entry>)

private fun JSONArray.rows() = List(length()) { getJSONObject(it) }

fun parseView(json: String): Dashboard {
    val data = JSONObject(json)
    val actor = data.getJSONObject("actor")
    if (actor.getString("role") != "user") throw IOException()
    val events = data.getJSONArray("events").rows().map { row ->
        val card = row.getJSONObject("card")
        Event(
            card.getString("id"), card.getString("title"), card.getJSONObject("ngo").getString("name"),
            card.getString("description"), card.getString("sport"), card.getString("location"),
            card.getString("endsOn").split("-").reversed().joinToString("."),
            card.getLong("pointsPerKm"), card.getJSONArray("sponsors").rows().map { it.getString("name") },
            card.getInt("participants"), card.getLong("goalMetres"), row.getBoolean("joined"),
            row.getLong("progressMetres"), row.getLong("earned"), row.getLong("given")
        )
    }
    val activities = data.getJSONArray("activities").rows().map {
        Entry(it.getString("event"), km(it.getLong("metres")) + " km  ·  Etkinlik kaydı",
            it.getString("at"), it.getLong("points"), false)
    }
    val donations = data.getJSONArray("donations").rows().map {
        Entry(it.getString("event"), it.getString("ngo") + "  ·  " + tl(it.getLong("amountKurus")),
            it.getString("at"), it.getLong("points"), true)
    }
    return Dashboard(actor.getString("name"), events, (activities + donations).sortedByDescending { it.at })
}

@ConsistentCopyVisibility
data class Command private constructor(val path: String, val body: String, val key: String) {
    fun encode() = JSONArray(listOf(path, body, key)).toString()

    companion object {
        fun restore(text: String) = JSONArray(text).let {
            Command(it.getString(0), it.getString(1), it.getString(2))
        }
        private fun create(id: String, action: String, body: String) =
            Command("/events/$id/$action", body, UUID.randomUUID().toString())
        fun join(id: String) = create(id, "join", "{}")
        fun activity(id: String, metres: Long) = create(id, "activities",
            """{"km":${BigDecimal.valueOf(metres, 3).toPlainString()}}""")
        fun donation(id: String, points: Long) = create(id, "donations", """{"points":$points}""")
    }
}

class Rejected(val reason: String) : IOException()

class RotaApi(private val base: String = "http://127.0.0.1:8090/api") {
    fun view(account: String) = parseView(request(account, null))

    fun send(account: String, command: Command): String {
        val reply = JSONObject(request(account, command))
        return when {
            reply.has("joined") -> "Etkinliğe katıldın."
            reply.has("ngo") -> "${reply.getLong("points")} puan bağışladın."
            else -> "Aktivite kaydedildi. +${reply.getLong("points")} puan"
        }
    }

    private fun request(account: String, command: Command?): String {
        val connection = URL(base + (command?.path ?: "/view")).openConnection() as HttpURLConnection
        try {
            with(connection) {
                connectTimeout = 4000
                readTimeout = 6000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("X-Demo-Actor", account)
                if (command != null) {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Idempotency-Key", command.key)
                    val bytes = command.body.toByteArray()
                    setFixedLengthStreamingMode(bytes.size)
                    outputStream.use { it.write(bytes) }
                }
                val code = responseCode
                if (code in 400..499) {
                    val message = errorStream?.bufferedReader()?.use { it.readText() }
                    throw Rejected(message?.let { JSONObject(it).optString("error") }
                        ?: "İstek reddedildi. Etkinliği yenile.")
                }
                if (code !in 200..299) throw IOException()
                return inputStream.bufferedReader().use { it.readText() }
            }
        } finally {
            connection.disconnect()
        }
    }
}
