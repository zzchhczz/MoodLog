package com.moodlog.app.util

import android.content.Context
import com.moodlog.app.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatTime(hour: Int, minute: Int): String =
    if (com.moodlog.app.domain.UiPrefs.is24h) String.format(Locale.ROOT, "%02d:%02d", hour, minute)
    else String.format(Locale.ROOT, "%d:%02d %s", if (hour % 12 == 0) 12 else hour % 12, minute, if (hour < 12) "AM" else "PM")
fun formatMinuteOfDay(m: Int): String = formatTime(m / 60, m % 60)
fun formatDuration(seconds: Int): String = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)

/** «Сегодня, 2 декабря» / «Today, December 2» / «пн, 30 ноября». Шаблоны дат подбираются под язык интерфейса. */
fun dayLabel(context: Context, epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    val loc = AppLocale.current()
    val dm = date.format(formatter("MMMMd", loc))
    return when (epochDay - today.toEpochDay()) {
        0L -> context.getString(R.string.today_fmt, dm)
        -1L -> context.getString(R.string.yesterday_fmt, dm)
        else -> date.format(formatter(if (date.year == today.year) "EEEMMMMd" else "EEEMMMMdy", loc))
    }
}

/** Шаблон даты по «скелету» для конкретной локали (ru: «d MMMM», en: «MMMM d»). */
private fun formatter(skeleton: String, loc: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(loc, skeleton), loc)

private fun String.cap() = replaceFirstChar { it.uppercase(AppLocale.current()) }

/** «Декабрь 2026» / «December 2026». */
fun monthTitle(ym: java.time.YearMonth): String = ym.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale.current())).cap()
/** «Дек» / «Dec» для сетки выбора месяца. */
fun monthShort(m: java.time.Month): String = m.getDisplayName(java.time.format.TextStyle.SHORT_STANDALONE, AppLocale.current()).trimEnd('.').cap()
/** «Я», «Ф» / «J», «F» для осей графиков. */
fun monthNarrow(m: java.time.Month): String = m.getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, AppLocale.current()).cap()
/** «Пн» / «Mon». */
fun weekdayShort(d: java.time.DayOfWeek): String = d.getDisplayName(java.time.format.TextStyle.SHORT, AppLocale.current()).cap()
/** «2 дек» / «Dec 2». */
fun dayMonthShort(d: LocalDate): String = d.format(formatter("MMMd", AppLocale.current())).replace(".", "")
