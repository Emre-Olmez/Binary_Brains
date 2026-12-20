package dev.binarybrains

import java.io.IOException
import org.json.JSONObject

data class Reply(val status: Int, val body: String)

fun interface HttpSource {
    /** Throws [IOException] when the server cannot be reached. */
    suspend fun send(body: String): Reply
}

/** Rows stay pending unless the server confirms the same session and revision. */
suspend fun Inbox.sync(account: String, server: HttpSource) {
    for (item in pending(account)) {
        val reply = server.send(item.json())
        check(reply.status == 200) { "HTTP ${reply.status}" }
        val receipt = JSONObject(reply.body)
        check(receipt.getString("sessionId") == item.sessionId && receipt.getInt("revision") == item.revision)
        markSynced(account, item.sessionId, item.revision)
    }
}

/**
 * In-process stand-in, no network access and no reward.
 * HTTP v1 has no activity upload yet, so this receipt is a temporary P0 stub.
 */
class FakeServer(@Volatile var connected: Boolean = false) : HttpSource {
    override suspend fun send(body: String): Reply {
        if (!connected) throw IOException("Fake server disconnected")
        val item = decodeActivity("server", body)
        return Reply(200, Stored(item.sessionId, item.revision).json())
    }
}
