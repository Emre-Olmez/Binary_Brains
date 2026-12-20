package dev.binarybrains.rota

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

data class Screen(
    val account: String,
    val dashboard: Dashboard? = null,
    val busy: Boolean = false,
    val pending: Command? = null,
    val notice: String? = null,
    val offline: Boolean = false,
)

class RotaModel(app: Application) : AndroidViewModel(app) {
    private val api = RotaApi()
    private val store = app.getSharedPreferences("rota_demo", 0)
    private fun load(account: String) = Screen(
        account, pending = store.getString(account, null)?.let(Command::restore)
    )
    private val mutable = MutableStateFlow(load(store.getString("actor", null) ?: "user-ayse"))
    val state = mutable.asStateFlow()

    fun switchAccount() {
        if (state.value.busy) return
        val next = if (state.value.account == "user-ayse") "user-mert" else "user-ayse"
        store.edit().putString("actor", next).apply()
        mutable.value = load(next)
        refresh()
    }

    fun refresh() = run(null)

    fun submit(command: Command) {
        if (state.value.pending?.let { it != command } == true) return
        run(command)
    }

    private fun run(command: Command?) {
        val before = state.value
        if (before.busy) return
        mutable.value = before.copy(busy = true, notice = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                var pending = before.pending
                var message: String? = null
                val account = before.account
                try {
                    if (command != null) {
                        // Commit before sending, so even process death keeps the original retry key.
                        pending = command
                        if (!store.edit().putString(account, command.encode()).commit()) throw IOException()
                        try {
                            message = api.send(account, command)
                        } catch (failure: Rejected) {
                            message = failure.reason
                        }
                        if (!store.edit().remove(account).commit()) throw IOException()
                        pending = null
                    }
                    Screen(account, api.view(account), pending = pending, notice = message)
                } catch (_: IOException) {
                    before.copy(offline = true, pending = pending, notice = message)
                } catch (_: JSONException) {
                    before.copy(offline = true, pending = pending, notice = "Sunucu yanıtı okunamadı.")
                }
            }
            mutable.value = result
        }
    }
}
