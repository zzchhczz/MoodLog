package com.moodlog.app.domain

import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.data.db.DayMetricEntity
import com.moodlog.app.data.db.GoalEntity
import com.moodlog.app.data.db.ImportantDayEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Виды метрик дня (DayMetricEntity.kind). */
object MetricKind {
    const val SLEEP = "sleep"       // часы
    const val WATER = "water"       // стаканы
    const val STEPS = "steps"       // шаги
    const val WEIGHT = "weight"     // кг
    const val ENERGY = "energy"     // 1..5
    const val ANXIETY = "anxiety"   // 1..5
    const val BREATH = "breath"     // минуты дыхательных практик за день
    const val GRATITUDE = "gratitude" // text
    const val PART_MORNING = "part_morning" // text = uuid настроения
    const val PART_DAY = "part_day"
    const val PART_EVENING = "part_evening"
    val numeric = listOf(SLEEP, WATER, STEPS, WEIGHT, ENERGY, ANXIETY)
    val parts = listOf(PART_MORNING, PART_DAY, PART_EVENING)
}

/** Готовые цели. */
data class GoalTemplate(val key: String, val days: Int, val colorArgb: Int)

object GoalTemplates {
    const val CUSTOM = "custom"
    val all = listOf(
        GoalTemplate("growth", 30, 0xFF7E57C2.toInt()),
        GoalTemplate("stress", 21, 0xFF26A69A.toInt()),
        GoalTemplate("habits", 30, 0xFFEF5350.toInt()),
        GoalTemplate("couple", 21, 0xFFEC407A.toInt()),
        GoalTemplate("family", 21, 0xFFFFA726.toInt()),
    )
    fun byKey(k: String) = all.firstOrNull { it.key == k }
}

data class ImportantCategory(val key: String, val colorArgb: Int, val yearlyDefault: Boolean)

object ImportantCategories {
    val all = listOf(
        ImportantCategory("birthday", 0xFFEC407A.toInt(), true),
        ImportantCategory("relationship", 0xFFEF5350.toInt(), true),
        ImportantCategory("family", 0xFFFFA726.toInt(), true),
        ImportantCategory("travel", 0xFF29B6F6.toInt(), false),
        ImportantCategory("home", 0xFF8D6E63.toInt(), false),
        ImportantCategory("work", 0xFF5C6BC0.toInt(), false),
        ImportantCategory("education", 0xFF66BB6A.toInt(), false),
        ImportantCategory("custom", 0xFF9E9E9E.toInt(), false),
    )
    fun byKey(k: String) = all.firstOrNull { it.key == k } ?: all.last()
}

// ---------- Цели ----------

fun GoalEntity.checkedSet(): Set<Long> = checkedDays.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()
fun GoalEntity.progress(): Float = if (targetDays <= 0) 0f else (checkedSet().size.toFloat() / targetDays).coerceIn(0f, 1f)
fun GoalEntity.isDone(): Boolean = checkedSet().size >= targetDays

// ---------- Важные дни ----------

/** Ближайшая дата события (для ежегодных — в этом или следующем году). */
fun ImportantDayEntity.nextDate(today: LocalDate): LocalDate {
    val d = LocalDate.ofEpochDay(epochDay)
    if (!yearly) return d
    var y = today.year
    fun at(year: Int): LocalDate = if (d.monthValue == 2 && d.dayOfMonth == 29 && !java.time.Year.isLeap(year.toLong())) LocalDate.of(year, 2, 28) else LocalDate.of(year, d.monthValue, d.dayOfMonth)
    var n = at(y)
    if (n.isBefore(today)) n = at(++y)
    return n
}

/** Дней до события: >0 впереди, 0 сегодня, <0 прошло (только для неповторяющихся). */
fun ImportantDayEntity.daysLeft(today: LocalDate): Long = nextDate(today).toEpochDay() - today.toEpochDay()

// ---------- Недельный отчёт ----------

data class WeekReport(
    val start: LocalDate,
    val count: Int,
    val avg: Double?,
    val prevAvg: Double?,
    val levels: List<Int?>,          // 7 дней, уровень 1..5 или null
    val colors: List<Int?>,          // цвета дней
    val bestDays: List<LocalDate>,   // дни с максимальным уровнем
    val topActivities: List<Pair<ActivityEntity, Int>>,
)

object Analytics {
    fun weekStart(date: LocalDate, firstDay: Int): LocalDate {
        val lead = (date.dayOfWeek.value - firstDay + 7) % 7
        return date.minusDays(lead.toLong())
    }

    fun weekReport(all: List<DayRecord>, start: LocalDate): WeekReport {
        val from = start.toEpochDay()
        val week = all.filter { it.epochDay in from..from + 6 }
        val prev = all.filter { it.epochDay in from - 7..from - 1 }
        val byDay = week.associateBy { it.epochDay }
        val best = week.maxOfOrNull { it.level }
        return WeekReport(
            start = start, count = week.size, avg = StatsCalc.average(week), prevAvg = StatsCalc.average(prev),
            levels = (0..6).map { byDay[from + it]?.level }, colors = (0..6).map { byDay[from + it]?.color },
            bestDays = if (best == null) emptyList() else week.filter { it.level == best }.sortedBy { it.epochDay }.map { it.date },
            topActivities = week.flatMap { it.activities }.groupBy { it.id }
                .map { (_, l) -> l.first() to l.size }.sortedWith(compareByDescending<Pair<ActivityEntity, Int>> { it.second }.thenBy { it.first.name }).take(5),
        )
    }

    /** Тепловая карта: [день недели 0=Пн..6=Вс][час 0..23] -> среднее настроение (null — нет записей) и число записей. */
    class Heat(val avg: Array<Array<Double?>>, val count: Array<IntArray>)

    fun heatmap(records: List<DayRecord>): Heat {
        val sum = Array(7) { DoubleArray(24) }
        val cnt = Array(7) { IntArray(24) }
        for (r in records) {
            val d = r.date.dayOfWeek.value - 1
            val h = (r.minuteOfDay / 60).coerceIn(0, 23)
            sum[d][h] += r.level.toDouble(); cnt[d][h]++
        }
        return Heat(Array(7) { d -> Array(24) { h -> if (cnt[d][h] == 0) null else sum[d][h] / cnt[d][h] } }, cnt)
    }

    data class MonthStat(
        val month: YearMonth, val count: Int, val avg: Double?, val best: Int?, val worst: Int?,
        val distribution: List<Int>, // индекс 0..4 = уровни 5..1
        val topActivity: Pair<ActivityEntity, Int>?,
        val photos: Int,
    )

    fun monthStat(all: List<DayRecord>, ym: YearMonth): MonthStat {
        val r = all.filter { YearMonth.from(it.date) == ym }
        return MonthStat(
            ym, r.size, StatsCalc.average(r), r.maxOfOrNull { it.level }, r.minOfOrNull { it.level },
            (5 downTo 1).map { lvl -> r.count { it.level == lvl } },
            r.flatMap { it.activities }.groupBy { it.id }.map { (_, l) -> l.first() to l.size }.maxByOrNull { it.second },
            r.count { it.photoUris.isNotEmpty() },
        )
    }

    data class Correlation(val activity: ActivityEntity, val withAvg: Double, val withoutAvg: Double, val diff: Double, val countWith: Int)

    /** «Занятие X повышает настроение на N баллов»: среднее в дни с занятием минус среднее в дни без него. */
    fun correlations(records: List<DayRecord>, minWith: Int = 3, minWithout: Int = 3): List<Correlation> {
        if (records.size < minWith + minWithout) return emptyList()
        val acts = records.flatMap { it.activities }.distinctBy { it.id }
        return acts.mapNotNull { a ->
            val with = records.filter { r -> r.activities.any { it.id == a.id } }
            val without = records.filter { r -> r.activities.none { it.id == a.id } }
            if (with.size < minWith || without.size < minWithout) null
            else {
                val w = with.sumOf { it.level }.toDouble() / with.size
                val o = without.sumOf { it.level }.toDouble() / without.size
                Correlation(a, w, o, w - o, with.size)
            }
        }.sortedByDescending { it.diff }
    }

    /** Значения метрики по дням, отсортированные по дате. */
    fun series(metrics: List<DayMetricEntity>, kind: String, fromDay: Long, toDay: Long): List<Pair<Long, Double>> =
        metrics.filter { it.kind == kind && it.epochDay in fromDay..toDay }.sortedBy { it.epochDay }.map { it.epochDay to it.value }
}

// ---------- Достижения ----------

enum class AchType { ENTRIES, STREAK, PHOTOS, NOTES, GRATITUDE, BREATH, GOALS }

data class Achievement(val type: AchType, val threshold: Int) {
    val id: String get() = "${type.name.lowercase()}_$threshold"
}

data class AchStats(
    val entries: Int, val bestStreak: Int, val currentStreak: Int, val photos: Int, val notes: Int,
    val gratitude: Int, val breath: Int, val goals: Int,
) {
    fun value(t: AchType): Int = when (t) {
        AchType.ENTRIES -> entries; AchType.STREAK -> bestStreak; AchType.PHOTOS -> photos; AchType.NOTES -> notes
        AchType.GRATITUDE -> gratitude; AchType.BREATH -> breath; AchType.GOALS -> goals
    }
}

object Achievements {
    val all: List<Achievement> =
        listOf(1, 10, 50, 100, 365).map { Achievement(AchType.ENTRIES, it) } +
            listOf(3, 7, 14, 30, 100).map { Achievement(AchType.STREAK, it) } +
            listOf(1, 10, 50).map { Achievement(AchType.PHOTOS, it) } +
            listOf(10, 50).map { Achievement(AchType.NOTES, it) } +
            listOf(7, 30).map { Achievement(AchType.GRATITUDE, it) } +
            listOf(5, 20).map { Achievement(AchType.BREATH, it) } +
            listOf(1, 3).map { Achievement(AchType.GOALS, it) }

    fun unlocked(s: AchStats): List<Achievement> = all.filter { s.value(it.type) >= it.threshold }

    fun compute(records: List<DayRecord>, metrics: List<DayMetricEntity>, goals: List<GoalEntity>, today: Long): AchStats {
        val (cur, best) = StatsCalc.streaks(records.map { it.epochDay }.toSet(), today)
        return AchStats(
            entries = records.size, bestStreak = best, currentStreak = cur,
            photos = records.count { it.photoUris.isNotEmpty() }, notes = records.count { it.note.isNotBlank() },
            gratitude = metrics.count { it.kind == MetricKind.GRATITUDE && !it.text.isNullOrBlank() },
            breath = metrics.count { it.kind == MetricKind.BREATH && it.value > 0 },
            goals = goals.count { it.isDone() },
        )
    }
}
