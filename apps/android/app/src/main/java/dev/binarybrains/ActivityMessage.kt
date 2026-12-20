package dev.binarybrains

import android.util.JsonReader
import android.util.JsonToken
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// JsonReader tolerates these even in strict mode. The watch contract does not.
private val notJson = Regex("^\uFEFF|;|\\\\[^\"\\\\/bfnrtu]")
private val identifier = Regex("[a-zA-Z0-9][a-zA-Z0-9_-]{0,63}")

internal fun decodeActivity(account: String, raw: String): Delivery {
    require(account.isNotBlank())
    require(!notJson.containsMatchIn(raw))
    val fields = mutableMapOf<String, Any>()
    JsonReader(StringReader(raw)).use { input ->
        input.beginObject()
        while (input.hasNext()) {
            val name = input.nextName()
            require(name !in fields)
            fields[name] = when (input.peek()) {
                JsonToken.STRING -> input.nextString()
                JsonToken.NUMBER -> input.nextString().toInt()
                else -> throw IllegalArgumentException("Unexpected JSON value")
            }
        }
        input.endObject()
        require(input.peek() == JsonToken.END_DOCUMENT)
    }
    fun id(name: String) = (fields.getValue(name) as String).also { require(identifier.matches(it)) }
    val time = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }
    fun utc(name: String) = (fields.getValue(name) as String).also {
        require(it.length == 20 && time.format(requireNotNull(time.parse(it))) == it)
    }
    require(fields.size == 11 && fields["schemaVersion"] == 1)
    val item = Delivery(
        account, id("sessionId"), fields.getValue("revision") as Int, id("source"), id("sport"),
        utc("startedAt"), utc("endedAt"), fields.getValue("distanceMeters") as Int,
        fields.getValue("durationSeconds") as Int, id("eventId"), id("ngoId")
    )
    require(item.source in setOf("watch", "demo"))
    require(item.sport in setOf("running", "walking", "cycling"))
    require(item.revision > 0 && item.distanceMeters >= 0 && item.durationSeconds > 0)
    val elapsed = requireNotNull(time.parse(item.endedAt)).time - requireNotNull(time.parse(item.startedAt)).time
    require(elapsed >= 1000L * item.durationSeconds)
    return item
}
