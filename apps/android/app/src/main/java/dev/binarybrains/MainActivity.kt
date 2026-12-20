package dev.binarybrains

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val screen = viewModel<DemoViewModel>()
            val rows by screen.rows.collectAsStateWithLifecycle(emptyList())
            val notice by screen.notice.collectAsStateWithLifecycle()
            val connected by screen.connected.collectAsStateWithLifecycle()
            MaterialTheme {
                Scaffold { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("Binary Brains · Demo", style = MaterialTheme.typography.headlineSmall)
                        Text("Bugün", Modifier.semantics { heading() }, style = MaterialTheme.typography.displayMedium)
                        Text("Saat simülasyonu · Çevrimdışı kuyruk")
                        Button(onClick = screen::deliver) { Text("Aynı koşu özetini gönder") }
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(connected, role = Role.Switch, onValueChange = screen::connect),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sahte sunucu bağlantısı", Modifier.weight(1f))
                            Switch(checked = connected, onCheckedChange = null)
                        }
                        Text(notice, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        Text("Kayıtlar", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                        if (rows.isEmpty()) Text("Henüz kayıt yok.")
                        for (row in rows) {
                            val status = if (row.synced) "Eşitlendi" else "Bekliyor"
                            Text("Örnek koşu · Revizyon ${row.revision} · ${row.distanceMeters} m · ${row.durationSeconds} sn · $status")
                        }
                        Button(onClick = screen::sync, enabled = rows.any { !it.synced }) {
                            Text("Sahte API ile eşitle")
                        }
                    }
                }
            }
        }
    }
}

class DemoViewModel(application: Application) : AndroidViewModel(application) {
    private val db = Room.databaseBuilder(application, InboxDb::class.java, "demo.db").build()
    private val account = "demo-participant"
    private val watch = application.resources.openRawResource(R.raw.activity_v1).bufferedReader().use { it.readText() }
    val rows = db.inbox().observe(account)
    // Starts disconnected, so a restart never syncs without an explicit choice.
    val connected = MutableStateFlow(false)
    private val server = FakeServer()
    val notice = MutableStateFlow("İkinci gönderim yeni kayıt açmaz.")

    fun connect(value: Boolean) {
        server.connected = value
        connected.value = value
    }

    fun deliver() = perform {
        val ack = db.inbox().receive(account, watch)
        "Saat özeti kaydedildi · Revizyon ${ack.revision}"
    }

    fun sync() = perform {
        db.inbox().sync(account, server)
        "Demo eşitlemesi tamamlandı."
    }

    private fun perform(action: suspend () -> String) {
        viewModelScope.launch {
            notice.value = try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                "Sunucuya ulaşılamadı. Kayıt bekliyor."
            } catch (_: Exception) {
                "İşlem doğrulanamadı. Tekrar deneyin."
            }
        }
    }

    override fun onCleared() = db.close()
}
