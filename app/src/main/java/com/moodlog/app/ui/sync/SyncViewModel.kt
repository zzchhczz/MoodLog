package com.moodlog.app.ui.sync

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.sync.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Индикатор «идёт синхронизация» для шапки приложения. */
@HiltViewModel
class SyncIndicatorViewModel @Inject constructor(engine: SyncEngine) : ViewModel() {
    val running: StateFlow<Boolean> = engine.running
}

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val prefs: SyncPrefs,
    private val engine: SyncEngine,
    private val scheduler: SyncScheduler,
) : ViewModel() {
    var draft by mutableStateOf(SyncConfig())
        private set
    var loaded by mutableStateOf(false)
        private set
    private var saved by mutableStateOf(SyncConfig())
    val dirty: Boolean get() = loaded && draft != saved

    var testing by mutableStateOf(false)
        private set
    var testResult by mutableStateOf<Pair<Boolean, String>?>(null)
        private set

    val running: StateFlow<Boolean> = engine.running
    val status: StateFlow<SyncStatus> = prefs.status

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val c = prefs.read()
            prefs.refreshStatus()
            saved = c; draft = c; loaded = true
        }
    }

    fun update(f: (SyncConfig) -> SyncConfig) { draft = f(draft); testResult = null }

    /** Смена протокола: порт по умолчанию меняется, только если пользователь не вводил свой. */
    fun setProtocol(p: SyncProtocol) = update {
        it.copy(protocol = p, port = if (it.port == it.protocol.defaultPort || it.port == 0) p.defaultPort else it.port)
    }

    fun save() {
        val c = draft
        viewModelScope.launch {
            withContext(Dispatchers.IO) { prefs.save(c); scheduler.applyPeriodic(c) }
            saved = c
        }
    }

    fun test() {
        val c = draft
        viewModelScope.launch { testing = true; testResult = engine.test(c); testing = false }
    }

    /** Сохраняет настройки и запускает синхронизацию (в области приложения, не отменяется при выходе с экрана). */
    fun syncNow(mode: SyncMode) {
        val c = draft
        viewModelScope.launch {
            withContext(Dispatchers.IO) { prefs.save(c); scheduler.applyPeriodic(c) }
            saved = c
            engine.syncAsync(mode)
        }
    }

    fun forgetHostKey() {
        val c = draft
        viewModelScope.launch { withContext(Dispatchers.IO) { prefs.forgetHostKey(c.host.trim(), c.port) } }
    }
}
