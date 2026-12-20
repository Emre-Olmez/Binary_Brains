package dev.binarybrains

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

@Entity(tableName = "inbox", primaryKeys = ["account", "sessionId", "revision"])
data class Delivery(
    val account: String,
    val sessionId: String,
    val revision: Int,
    val source: String,
    val sport: String,
    val startedAt: String,
    val endedAt: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val eventId: String,
    val ngoId: String,
    val synced: Boolean = false,
) {
    fun json(): String = JSONObject().put("schemaVersion", 1).put("sessionId", sessionId)
        .put("revision", revision).put("source", source).put("sport", sport)
        .put("startedAt", startedAt).put("endedAt", endedAt).put("distanceMeters", distanceMeters)
        .put("durationSeconds", durationSeconds).put("eventId", eventId).put("ngoId", ngoId).toString()
}

data class Stored(val sessionId: String, val revision: Int) {
    fun json(): String = JSONObject().put("schemaVersion", 1)
        .put("sessionId", sessionId).put("revision", revision).put("status", "stored").toString()
}

@Database(entities = [Delivery::class], version = 1, exportSchema = false)
abstract class InboxDb : RoomDatabase() {
    abstract fun inbox(): Inbox
}

@Dao
abstract class Inbox {
    @Insert
    protected abstract suspend fun insert(item: Delivery)

    @Query("SELECT * FROM inbox WHERE account=:account AND sessionId=:session AND revision=:revision")
    protected abstract suspend fun find(account: String, session: String, revision: Int): Delivery?

    @Query("SELECT * FROM inbox WHERE account=:account AND NOT synced ORDER BY sessionId, revision")
    abstract suspend fun pending(account: String): List<Delivery>

    @Query("SELECT * FROM inbox WHERE account=:account ORDER BY startedAt DESC, revision DESC")
    abstract fun observe(account: String): Flow<List<Delivery>>

    @Query("UPDATE inbox SET synced=1 WHERE account=:account AND sessionId=:session AND revision=:revision AND NOT synced")
    abstract suspend fun markSynced(account: String, session: String, revision: Int): Int

    @Transaction
    protected open suspend fun persist(item: Delivery) {
        val existing = find(item.account, item.sessionId, item.revision)
        if (existing == null) insert(item)
        else require(existing.copy(synced = false) == item) { "Conflicting delivery" }
    }

    suspend fun receive(account: String, raw: String): Stored {
        val item = decodeActivity(account, raw)
        // Room returns from the transaction only after the write commits.
        persist(item)
        return Stored(item.sessionId, item.revision)
    }
}
