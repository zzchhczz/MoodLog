package com.moodlog.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.moodlog.app.MainActivity
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.EntryRepository
import com.moodlog.app.data.repo.MoodRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint { fun moods(): MoodRepository; fun entries(): EntryRepository; fun diary(): DiaryRepository }

private fun ep(ctx: Context) = EntryPointAccessors.fromApplication(ctx.applicationContext, WidgetEntryPoint::class.java)
private val MOOD_ID = ActionParameters.Key<Long>("moodId")
private val EMOJI = mapOf(5 to "😄", 4 to "🙂", 3 to "😐", 2 to "🙁", 1 to "😞")

suspend fun updateAllWidgets(ctx: Context) {
    QuickMoodWidget().updateAll(ctx); MiniCalendarWidget().updateAll(ctx)
}

class QuickMoodAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[MOOD_ID] ?: return
        ep(context).entries().setMood(LocalDate.now().toEpochDay(), id)
        updateAllWidgets(context)
    }
}

private fun openApp(ctx: Context) = actionStartActivity(android.content.ComponentName(ctx, MainActivity::class.java))

@Composable
private fun Dot(color: Int, content: String, size: Int, textSp: Int, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Image(ImageProvider(R.drawable.widget_circle), null, modifier = GlanceModifier.fillMaxSize(), colorFilter = ColorFilter.tint(ColorProvider(Color(color))))
        Text(content, style = TextStyle(fontSize = textSp.sp, color = ColorProvider(Color(0xFF222222)), textAlign = TextAlign.Center))
    }
}

class QuickMoodWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val moods: List<MoodLevelEntity> = ep(context).moods().moods.first()
        provideContent {
            Row(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_bg)).padding(8.dp).clickable(openApp(context)), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
                moods.forEach { m ->
                    Dot(m.colorArgb, m.emoji ?: EMOJI[m.level].orEmpty(), 44, 22,
                        GlanceModifier.padding(horizontal = 4.dp).clickable(actionRunCallback<QuickMoodAction>(actionParametersOf(MOOD_ID to m.id))))
                }
            }
        }
    }
}

class MiniCalendarWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val records = ep(context).diary().records.first().associateBy { it.epochDay }
        val ym = YearMonth.now(); val today = LocalDate.now()
        val lead = ym.atDay(1).dayOfWeek.value - 1
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_bg)).padding(10.dp).clickable(openApp(context)), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(ym.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault()) + " " + ym.year,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ColorProvider(Color.White)))
                Spacer(GlanceModifier.height(6.dp))
                val cells = List(lead) { null } + (1..ym.lengthOfMonth()).map { it }
                cells.chunked(7).forEach { week ->
                    Row(GlanceModifier.fillMaxWidth().defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                        (0..6).forEach { i ->
                            val d = week.getOrNull(i)
                            Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                                if (d != null) {
                                    val r = records[ym.atDay(d).toEpochDay()]
                                    val col = r?.color ?: 0x33FFFFFF
                                    Dot(col, d.toString(), 26, if (ym.atDay(d) == today) 13 else 11)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class QuickMoodReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = QuickMoodWidget() }
class MiniCalendarReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = MiniCalendarWidget() }
