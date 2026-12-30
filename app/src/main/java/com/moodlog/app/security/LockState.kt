package com.moodlog.app.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Состояние блокировки PIN (в памяти). По умолчанию заблокировано, пока MainActivity не узнает, что PIN не задан. */
@Singleton
class LockState @Inject constructor() {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked
    /** true перед запуском внешнего экрана (выбор файла, «Поделиться»): следующее сворачивание не блокирует. */
    @Volatile private var skipNext = false

    fun unlock() { _locked.value = false }
    fun lock() { _locked.value = true }
    fun expectReturn() { skipNext = true }
    /** Вызывается из onStop, если включена «блокировка при сворачивании». */
    fun onBackgrounded() { if (skipNext) skipNext = false else _locked.value = true }
    fun onForegrounded() { skipNext = false }
}
