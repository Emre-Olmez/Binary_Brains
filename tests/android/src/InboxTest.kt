package dev.binarybrains

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 37])
class InboxTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val name = "isolated.db"
    private val contracts = File(requireNotNull(System.getProperty("contracts")))
    private val raw = File(contracts, "watch/examples/activity-v1.json").readText()
    private fun fields(json: String) = JSONObject(json).let { o -> o.keys().asSequence().associateWith(o::get) }
    // A separate connection only sees committed rows.
    private fun committedRows() = SQLiteDatabase.openDatabase(
        context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE
    ).use { other ->
        other.rawQuery("SELECT COUNT(*) FROM inbox", null).use { it.moveToFirst(); it.getInt(0) }
    }
    private fun open() = Room.databaseBuilder(context, InboxDb::class.java, name)
        .allowMainThreadQueries().build()
    private var db = open()

    @After fun clean() {
        db.close()
        context.deleteDatabase(name)
    }

    @Test fun offlineRetryAfterReopen(): Unit = runBlocking {
        // X injects two actual deliveries and receives the resulting ACK via a throwaway volume.
        val directory = File("/p0")
        val external = File(directory, "first.json").isFile
        val first = if (external) File(directory, "first.json").readText() else raw
        val retry = if (external) File(directory, "retry.json").readText() else raw
        val ack = db.inbox().receive("a", first)
        assertEquals(1, committedRows())
        assertEquals(fields(File(contracts, "watch/examples/ack-v1.json").readText()), fields(ack.json()))
        val item = db.inbox().pending("a").single()
        assertEquals(3000, item.distanceMeters)
        assertEquals(1200, item.durationSeconds)
        assertEquals("session-037", item.sessionId)
        assertEquals(1, item.revision)
        assertEquals(decodeActivity("a", raw), item)
        val cut = runCatching { db.inbox().sync("a", FakeServer(connected = false)) }
        assertTrue(cut.exceptionOrNull() is IOException)
        assertEquals(listOf(item), db.inbox().pending("a"))
        db.close()
        db = open()
        // Confirm durability independently of the retry potentially re-inserting a lost row.
        assertEquals(listOf(item), db.inbox().pending("a"))
        val second = db.inbox().receive("a", retry)
        assertEquals(ack, second)
        assertEquals(listOf(item), db.inbox().pending("a"))
        if (external) File(directory, "stored.json").writeText(second.json())
    }

    @Test fun failedWriteCannotIssueAck(): Unit = runBlocking {
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER stop BEFORE INSERT ON inbox BEGIN SELECT RAISE(ABORT, 'stop'); END"
        )
        var ack: Stored? = null
        val failed = runCatching { ack = db.inbox().receive("a", raw) }
        assertTrue(failed.isFailure)
        assertNull(ack)
        assertEquals(0, committedRows())
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER stop")
        db.close()
        db = open()
        assertTrue(db.inbox().pending("a").isEmpty())
        // The watch had no ACK, so its retry must recover the activity.
        assertEquals(1, db.inbox().receive("a", raw).revision)
        assertEquals(1, committedRows())
    }

    @Test fun olderResponseCannotRemoveNewerRevisionOrCrossAccounts(): Unit = runBlocking {
        val dao = db.inbox()
        dao.receive("a", raw)
        val old = dao.pending("a").single()
        val revisionTwo = JSONObject(raw).put("revision", 2).toString()
        dao.receive("a", revisionTwo)
        dao.receive("b", raw)
        dao.receive("a", JSONObject(raw).put("sessionId", "session-038").toString())
        assertEquals(1, dao.markSynced("a", old.sessionId, old.revision))
        assertEquals(listOf("session-037" to 2, "session-038" to 1), dao.pending("a").map { it.sessionId to it.revision })
        assertEquals(1, dao.pending("b").single().revision)
        dao.sync("a", FakeServer(connected = true))
        dao.receive("a", revisionTwo)
        assertTrue(dao.pending("a").isEmpty())
        assertEquals(1, dao.pending("b").size)
    }

    @Test fun conflictingContentAndMalformedInputHaveNoAck(): Unit = runBlocking {
        val dao = db.inbox()
        dao.receive("a", raw)
        for (bad in listOf(
            JSONObject(raw).put("distanceMeters", 2999).toString(),
            JSONObject(raw).put("revision", 0).toString(),
            JSONObject(raw).put("schemaVersion", 2).toString(),
            JSONObject(raw).put("startedAt", "2026-12-01T09:00:00Z\n").toString(),
            "\uFEFF" + raw,
            raw.replaceFirst(",", ";"),
            raw.replace("\"demo\"", "\"\\demo\"")
        )) {
            assertTrue(runCatching { dao.receive("a", bad) }.isFailure)
        }
        assertEquals(3000, dao.pending("a").single().distanceMeters)
    }

    @Test fun serverMustConfirmTheSameActivity(): Unit = runBlocking {
        val dao = db.inbox()
        dao.receive("a", raw)
        val before = dao.pending("a")
        val http = File(contracts, "http/examples")
        val replies = listOf(401, 403).map { Reply(it, File(http, "organization-$it.json").readText()) } +
            Reply(200, Stored("session-037", 2).json()) + Reply(200, Stored("other", 1).json())
        for (reply in replies) {
            assertTrue(runCatching { dao.sync("a") { reply } }.isFailure)
            assertEquals(before, dao.pending("a"))
        }
        var sent = ""
        val server = FakeServer(connected = true)
        dao.sync("a") { body -> sent = body; server.send(body) }
        assertEquals(fields(File(http, "activity-v1.json").readText()), fields(sent))
        assertTrue(dao.pending("a").isEmpty())
    }

    @Test fun bundledWatchSampleMatchesTheContract() {
        val bundled = context.resources.openRawResource(R.raw.activity_v1).bufferedReader().use { it.readText() }
        assertEquals(fields(raw), fields(bundled))
    }
}
