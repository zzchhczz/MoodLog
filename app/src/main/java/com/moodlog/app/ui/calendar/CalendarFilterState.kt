package com.moodlog.app.ui.calendar

import com.moodlog.app.domain.CalendarFilter
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** Общее (в памяти) состояние календаря: показанный месяц и выбранный элемент-фильтр. Делят «Календарь» и «Выбрать элемент». */
@Singleton
class CalendarFilterState @Inject constructor() {
    val month = MutableStateFlow(YearMonth.now())
    val filter = MutableStateFlow<CalendarFilter>(CalendarFilter.Emoji)
}
