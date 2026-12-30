package com.moodlog.app.domain

import com.moodlog.app.data.db.ActivityEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Запись дня вместе с настроением (из БД, с актуальным цветом палитры) и занятиями. */
data class DayRecord(
    val entryId: Long,
    val epochDay: Long,
    val minuteOfDay: Int,
    val moodId: Long,
    val level: Int, // 5 = супер ... 1 = ужасно
    val color: Int,
    val moodName: String,
    val note: String,
    val photoUris: List<String>,
    val audioUri: String?,
    val activities: List<ActivityEntity>,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}

/** Чем перекрашен календарь (выбирается на экране «Выбрать элемент»). */
sealed interface CalendarFilter {
    data object Emoji : CalendarFilter
    data object DayMood : CalendarFilter
    data object Average : CalendarFilter
    data object Photo : CalendarFilter
    /** Конкретное настроение (по id): при 6–7 уровнях `level` повторяется, поэтому сравнивать по level нельзя. */
    data class Mood(val moodId: Long) : CalendarFilter
    data class Activity(val id: Long) : CalendarFilter
    /** Трекер (kind из MetricKind): показывает дни, где есть значение. */
    data class Metric(val kind: String) : CalendarFilter
}

fun CalendarFilter.Mood.matches(r: DayRecord): Boolean = r.moodId == moodId

data class ActivityEffect(val activity: ActivityEntity, val avg: Double, val diff: Double, val count: Int)
data class MonthAvg(val month: YearMonth, val avg: Double)
data class WeekdayEffect(val day: DayOfWeek, val diff: Double)

data class Insights(
    val enough: Boolean,
    val overall: Double,
    val weekdayLow: WeekdayEffect?,
    val weekdayHigh: WeekdayEffect?,
    val good: List<ActivityEffect>,
    val bad: List<ActivityEffect>,
    val currentStreak: Int,
    val bestStreak: Int,
    val bestMonth: MonthAvg?,
    val worstMonth: MonthAvg?,
)

/** Чистые вычисления статистики (без ИИ, только арифметика по записям). */
object StatsCalc {
    fun average(r: List<DayRecord>): Double? = if (r.isEmpty()) null else r.sumOf { it.level }.toDouble() / r.size

    /** (текущая серия, лучшая серия) по дням с записями; текущая жива, если запись сегодня или вчера. */
    fun streaks(days: Set<Long>, today: Long): Pair<Int, Int> {
        var cur = 0
        var d = if (today in days) today else today - 1
        while (d in days) { cur++; d-- }
        var best = 0
        var run = 0
        var prev = Long.MIN_VALUE
        for (x in days.sorted()) {
            run = if (x == prev + 1) run + 1 else 1
            if (run > best) best = run
            prev = x
        }
        return cur to best
    }

    fun insights(r: List<DayRecord>, today: Long): Insights {
        val overall = average(r) ?: 0.0
        val (cur, best) = streaks(r.map { it.epochDay }.toSet(), today)
        if (r.size < 7) return Insights(false, overall, null, null, emptyList(), emptyList(), cur, best, null, null)

        val byDow = r.groupBy { it.date.dayOfWeek }.filter { it.value.size >= 2 }
            .map { (d, list) -> WeekdayEffect(d, (average(list) ?: overall) - overall) }
        val low = byDow.minByOrNull { it.diff }?.takeIf { it.diff <= -0.2 }
        val high = byDow.maxByOrNull { it.diff }?.takeIf { it.diff >= 0.2 }

        val effects = r.flatMap { rec -> rec.activities.map { a -> a to rec.level } }
            .groupBy { it.first.id }
            .mapNotNull { (_, list) ->
                if (list.size < 3) null
                else {
                    val avg = list.sumOf { it.second }.toDouble() / list.size
                    ActivityEffect(list.first().first, avg, avg - overall, list.size)
                }
            }
        val good = effects.filter { it.diff >= 0.2 }.sortedByDescending { it.diff }.take(3)
        val bad = effects.filter { it.diff <= -0.2 }.sortedBy { it.diff }.take(3)

        val months = r.groupBy { YearMonth.from(it.date) }.filter { it.value.size >= 3 }
            .map { (m, list) -> MonthAvg(m, average(list) ?: overall) }
        val bestM = if (months.size >= 2) months.maxByOrNull { it.avg } else null
        val worstM = if (months.size >= 2) months.minByOrNull { it.avg } else null
        return Insights(true, overall, low, high, good, bad, cur, best, bestM, worstM)
    }
}
