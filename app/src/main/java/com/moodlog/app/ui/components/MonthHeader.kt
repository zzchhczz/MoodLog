package com.moodlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.monthShort
import com.moodlog.app.util.monthTitle
import java.time.Month
import java.time.YearMonth

/** ‹ ›  «Декабрь 2026» (нажатие = выбор месяца)  [trailing справа, до 96dp]. */
@Composable
fun MonthHeader(
    month: YearMonth,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = MoodTheme.colors
    Row(modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(96.dp)) {
            IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cd_prev_month), tint = c.textPrimary) }
            IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cd_next_month), tint = c.textPrimary) }
        }
        Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onPick).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(monthTitle(month), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Row(Modifier.width(96.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

/** Диалог «Выбрать месяц»: год ‹ › и сетка 3×4, кнопки ОТМЕНА / OK. */
@Composable
fun MonthPickerDialog(initial: YearMonth, onDismiss: () -> Unit, onConfirm: (YearMonth) -> Unit) {
    val c = MoodTheme.colors
    var year by remember { mutableStateOf(initial.year) }
    var month by remember { mutableStateOf(initial.month) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text(stringResource(R.string.month_pick_title), color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { year-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cd_prev_month), tint = c.textPrimary) }
                    Text(year.toString(), Modifier.weight(1f), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    IconButton(onClick = { year++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cd_next_month), tint = c.textPrimary) }
                }
                Month.entries.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { m ->
                            val sel = m == month
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) c.accent else c.textSecondary.copy(alpha = 0.15f))
                                    .clickable { month = m },
                                contentAlignment = Alignment.Center,
                            ) { Text(monthShort(m), color = if (sel) androidx.compose.ui.graphics.Color.White else c.textPrimary, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(YearMonth.of(year, month)) }) { Text(stringResource(R.string.common_ok_caps), color = c.accent, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel_caps), color = c.textSecondary) } },
    )
}
