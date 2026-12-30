package com.moodlog.app.ui.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.db.*
import com.moodlog.app.data.repo.*
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.state(vm: ViewModel) = stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

@HiltViewModel
class MoodsEditViewModel @Inject constructor(private val repo: MoodEditRepository) : ViewModel() {
    val moods = repo.moods.state(this)
    fun rename(m: MoodLevelEntity, n: String) = viewModelScope.launch { repo.rename(m, n) }
    fun emoji(m: MoodLevelEntity, e: String?) = viewModelScope.launch { repo.setEmoji(m, e) }
    fun color(m: MoodLevelEntity, c: Int) = viewModelScope.launch { repo.setColor(m, c) }
    fun move(m: MoodLevelEntity, d: Int) = viewModelScope.launch { repo.move(m, d) }
    fun add(n: String) = viewModelScope.launch { repo.add(n) }
    fun delete(m: MoodLevelEntity) = viewModelScope.launch { repo.delete(m) }
    fun applyColors(c: List<Int>) = viewModelScope.launch { repo.applyColors(c) }
    fun setColors(c: List<Int>) = viewModelScope.launch { repo.setColors(c) }
}

@HiltViewModel
class ActivitiesEditViewModel @Inject constructor(private val repo: ActivityEditRepository) : ViewModel() {
    val activities = repo.byPosition.state(this)
    fun add(n: String, icon: String, g: String?) = viewModelScope.launch { repo.add(n, icon, g) }
    fun rename(a: ActivityEntity, n: String) = viewModelScope.launch { repo.rename(a, n) }
    fun icon(a: ActivityEntity, k: String) = viewModelScope.launch { repo.setIcon(a, k) }
    fun group(a: ActivityEntity, g: String?) = viewModelScope.launch { repo.setGroup(a, g) }
    fun favorite(a: ActivityEntity) = viewModelScope.launch { repo.toggleFavorite(a) }
    fun delete(a: ActivityEntity) = viewModelScope.launch { repo.delete(a) }
    fun move(from: Int, to: Int) = viewModelScope.launch {
        repo.reorder(activities.value.toMutableList().apply { add(to, removeAt(from)) })
    }
}

@HiltViewModel
class TemplatesViewModel @Inject constructor(private val repo: TemplateRepository) : ViewModel() {
    val templates = repo.templates.state(this)
    fun add(t: String, b: String) = viewModelScope.launch { repo.add(t, b) }
    fun update(x: NoteTemplateEntity, t: String, b: String) = viewModelScope.launch { repo.update(x, t, b) }
    fun delete(x: NoteTemplateEntity) = viewModelScope.launch { repo.delete(x) }
    fun move(from: Int, to: Int) = viewModelScope.launch {
        repo.reorder(templates.value.toMutableList().apply { add(to, removeAt(from)) })
    }
}

@HiltViewModel
class RemindersViewModel @Inject constructor(private val repo: ReminderRepository, val scheduler: ReminderScheduler) : ViewModel() {
    val reminders = repo.reminders.state(this)
    fun add(h: Int, m: Int, days: Int) = viewModelScope.launch { repo.add(h, m, days) }
    fun edit(r: ReminderEntity, f: (ReminderEntity) -> ReminderEntity) = viewModelScope.launch { repo.update(r, f) }
    fun delete(r: ReminderEntity) = viewModelScope.launch { repo.delete(r) }
}
