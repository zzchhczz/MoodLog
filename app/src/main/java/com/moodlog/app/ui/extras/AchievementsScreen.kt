package com.moodlog.app.ui.extras

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.domain.*
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

fun achTitleRes(t: AchType) = when (t) {
    AchType.ENTRIES -> R.string.ach_entries_t; AchType.STREAK -> R.string.ach_streak_t; AchType.PHOTOS -> R.string.ach_photos_t
    AchType.NOTES -> R.string.ach_notes_t; AchType.GRATITUDE -> R.string.ach_gratitude_t; AchType.BREATH -> R.string.ach_breath_t
    AchType.GOALS -> R.string.ach_goals_t
}
fun achDescRes(t: AchType) = when (t) {
    AchType.ENTRIES -> R.string.ach_entries_d; AchType.STREAK -> R.string.ach_streak_d; AchType.PHOTOS -> R.string.ach_photos_d
    AchType.NOTES -> R.string.ach_notes_d; AchType.GRATITUDE -> R.string.ach_gratitude_d; AchType.BREATH -> R.string.ach_breath_d
    AchType.GOALS -> R.string.ach_goals_d
}
fun achIcon(t: AchType): ImageVector = when (t) {
    AchType.ENTRIES -> Icons.Filled.EditNote; AchType.STREAK -> Icons.Filled.LocalFireDepartment; AchType.PHOTOS -> Icons.Filled.PhotoCamera
    AchType.NOTES -> Icons.Filled.Description; AchType.GRATITUDE -> Icons.Filled.Favorite; AchType.BREATH -> Icons.Filled.Air
    AchType.GOALS -> Icons.Filled.EmojiEvents
}

/** Запоминает, о каких достижениях пользователь уже знает (чтобы конфетти показывалось один раз). */
@Singleton
class AchievementTracker @Inject constructor(@ApplicationContext ctx: Context) {
    private val sp = ctx.getSharedPreferences("moodlog_achievements", Context.MODE_PRIVATE)
    val initialized: Boolean get() = sp.getBoolean("init", false)
    fun seen(): Set<String> = sp.getStringSet("seen", emptySet()) ?: emptySet()
    fun save(ids: Set<String>) { sp.edit().putBoolean("init", true).putStringSet("seen", ids.toSet()).apply() }
}

@HiltViewModel
class AchievementsViewModel @Inject constructor(diary: DiaryRepository, extras: ExtrasRepository) : ViewModel() {
    val stats: StateFlow<AchStats> = combine(diary.records, extras.metrics, extras.goals) { r, m, g ->
        Achievements.compute(r, m, g, LocalDate.now().toEpochDay())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AchStats(0, 0, 0, 0, 0, 0, 0, 0))
}

sealed interface CelebrationEvent {
    data object FirstOfDay : CelebrationEvent
    data class Unlocked(val list: List<Achievement>) : CelebrationEvent
}

/** Следит за данными и сообщает UI о праздниках: первая запись за день, новые достижения. */
@HiltViewModel
class CelebrationViewModel @Inject constructor(
    diary: DiaryRepository, extras: ExtrasRepository, private val tracker: AchievementTracker,
) : ViewModel() {
    private val _events = MutableSharedFlow<CelebrationEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<CelebrationEvent> = _events
    private var hadToday: Boolean? = null

    init {
        viewModelScope.launch {
            combine(diary.records, extras.metrics, extras.goals) { r, m, g -> Triple(r, m, g) }.collect { (r, m, g) ->
                val today = LocalDate.now().toEpochDay()
                val has = r.any { it.epochDay == today }
                val first = hadToday == false && has
                hadToday = has
                val stats = Achievements.compute(r, m, g, today)
                val unlocked = Achievements.unlocked(stats).map { it.id }.toSet()
                val seen = tracker.seen()
                val fresh = if (!tracker.initialized) emptySet() else unlocked - seen
                if (!tracker.initialized || fresh.isNotEmpty()) tracker.save(seen + unlocked)
                if (fresh.isNotEmpty()) _events.tryEmit(CelebrationEvent.Unlocked(Achievements.all.filter { it.id in fresh }))
                else if (first) _events.tryEmit(CelebrationEvent.FirstOfDay)
            }
        }
    }
}

/** Невидимый «хост»: слушает события и запускает конфетти + баннер. Ставится один раз в MoodLogNavHost. */
@Composable
fun CelebrationHost(vm: CelebrationViewModel = hiltViewModel()) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                CelebrationEvent.FirstOfDay -> Celebration.fire(ctx.getString(R.string.ach_first_day))
                is CelebrationEvent.Unlocked -> {
                    val a = e.list.last()
                    Celebration.fire(ctx.getString(R.string.ach_unlocked) + " " + ctx.getString(achTitleRes(a.type), a.threshold))
                }
            }
        }
    }
    val msg = Celebration.message
    val token = Celebration.token
    if (msg != null) {
        LaunchedEffect(token, msg) { kotlinx.coroutines.delay(3200); Celebration.clearMessage() }
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, start = 20.dp, end = 20.dp), contentAlignment = Alignment.TopCenter) {
            val c = MoodTheme.colors
            Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(c.card).padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text(msg, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
    ConfettiOverlay()
}

@Composable
fun AchievementsScreen(onBack: () -> Unit, vm: AchievementsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val s by vm.stats.collectAsStateWithLifecycle()
    val unlockedCount = Achievements.unlocked(s).size
    ScreenScaffold(stringResource(R.string.ach_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.ach_summary, unlockedCount, Achievements.all.size), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(stringResource(R.string.ach_streak_now, s.currentStreak) + "  ·  " + stringResource(R.string.ach_best_streak, s.bestStreak), color = c.textSecondary, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { unlockedCount.toFloat() / Achievements.all.size }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = c.accent, trackColor = c.textSecondary.copy(alpha = 0.2f))
        }
        Achievements.all.groupBy { it.type }.forEach { (type, list) ->
            list.forEach { a ->
                val value = s.value(type)
                val done = value >= a.threshold
                GlossyCard(Modifier.fillMaxWidth(), selected = done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(if (done) Color(0xFFFFDF6B) else c.textSecondary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(achIcon(type), null, tint = if (done) Color(0xFF5A4300) else c.textSecondary, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(stringResource(achTitleRes(type), a.threshold), color = c.textPrimary, fontWeight = FontWeight.Bold)
                            Text(stringResource(achDescRes(type), a.threshold), color = c.textSecondary, fontSize = 13.sp)
                            if (!done) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { (value.toFloat() / a.threshold).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = c.accent, trackColor = c.textSecondary.copy(alpha = 0.2f))
                            }
                        }
                        if (done) Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF85C48A))
                    }
                }
            }
        }
    }
}
