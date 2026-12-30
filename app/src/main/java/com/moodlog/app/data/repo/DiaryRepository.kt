package com.moodlog.app.data.repo

import android.content.Context
import com.moodlog.app.R
import com.moodlog.app.domain.DayRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.random.Random

/** Склейка записей + настроений + занятий для экранов «Записи», «Календарь», «Статистика». */
@Singleton
class DiaryRepository @Inject constructor(
    private val entries: EntryRepository,
    private val moodRepo: MoodRepository,
    private val activityRepo: ActivityRepository,
    @ApplicationContext private val context: Context,
) {
    /** Все живые записи, свежие сверху. */
    val records: Flow<List<DayRecord>> = combine(
        entries.observeAll(), moodRepo.moods, activityRepo.activities, entries.observeLinks(),
    ) { es, ms, acts, links ->
        val moodById = ms.associateBy { it.id }
        val actById = acts.associateBy { it.id }
        val linksByEntry = links.groupBy { it.entryId }
        es.mapNotNull { e ->
            val m = moodById[e.moodId] ?: return@mapNotNull null
            DayRecord(
                entryId = e.id, epochDay = e.epochDay, minuteOfDay = e.minuteOfDay, moodId = m.id, level = m.level,
                color = m.colorArgb, moodName = m.name, note = e.note, photoUris = e.photoUris, audioUri = e.audioUri,
                activities = linksByEntry[e.id].orEmpty().mapNotNull { actById[it.activityId] }.sortedBy { it.position },
            )
        }
    }

    /** DEBUG: ~85% дней за последние 90 дней (кроме уже занятых), с занятиями, заметками и «понедельничным» минусом. */
    suspend fun fillTestData() {
        moodRepo.ensureSeeded()
        val moods = moodRepo.moods.first().associateBy { it.level }
        val acts = activityRepo.activities.first()
        val notes = context.resources.getStringArray(R.array.test_notes)
        val rnd = Random(42)
        val today = LocalDate.now().toEpochDay()
        var drift = 3.0
        for (back in 89 downTo 0) {
            val day = today - back
            if (entries.getByDay(day)?.takeIf { !it.deleted } != null) continue
            if (back != 0 && rnd.nextInt(100) < 15) continue
            val chosen = acts.filter { rnd.nextInt(100) < 25 }.take(3)
            var score = drift + rnd.nextDouble(-1.2, 1.2)
            chosen.forEach { a ->
                when (acts.indexOf(a) % 3) { 0 -> score += 0.7; 2 -> score -= 0.6 }
            }
            if (LocalDate.ofEpochDay(day).dayOfWeek == DayOfWeek.MONDAY) score -= 0.5
            drift = (drift * 0.9 + 0.3 + rnd.nextDouble(-0.3, 0.3)).coerceIn(2.0, 4.0)
            val mood = moods[score.roundToInt().coerceIn(1, 5)] ?: continue
            val note = if (notes.isNotEmpty() && rnd.nextInt(100) < 30) notes.random(rnd) else ""
            entries.save(day, rnd.nextInt(8 * 60, 23 * 60), mood.id, note, emptyList(), null, chosen.map { it.id }.toSet())
        }
    }
}
