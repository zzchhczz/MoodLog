package com.moodlog.app.data

import android.content.Context
import com.moodlog.app.R
import com.moodlog.app.data.db.ActivityDao
import com.moodlog.app.data.db.MoodLevelDao
import com.moodlog.app.data.db.NoteTemplateDao
import com.moodlog.app.data.repo.TemplateRepository
import com.moodlog.app.domain.ActivitySets
import com.moodlog.app.domain.SeedIds
import com.moodlog.app.util.AppLocale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Стартовые настроения, занятия и шаблоны заносятся в БД на языке момента первого запуска. При смене языка
 * переводим те из них, которые пользователь НЕ переименовывал (название совпадает с одним из встроенных переводов).
 * `updatedAt` и `deviceId` не трогаем: это локальная подстройка отображения, она не должна расходиться по синхронизации.
 */
@Singleton
class SeedLocalizer @Inject constructor(
    private val moods: MoodLevelDao,
    private val activities: ActivityDao,
    private val templates: NoteTemplateDao,
    private val templateRepo: TemplateRepository,
) {
    private fun variants(ctx: Context, res: Int): Set<String> = AppLocale.supported.map { AppLocale.forLanguage(ctx, it).getString(res) }.toSet()

    suspend fun relocalize(ctx: Context) {
        runCatching {
            val moodNames = mapOf(5 to R.string.mood_super, 4 to R.string.mood_good, 3 to R.string.mood_soso, 2 to R.string.mood_bad, 1 to R.string.mood_awful)
            val byUuid = moodNames.mapKeys { SeedIds.uuid("mood:${it.key}") }
            moods.updateAll(moods.getAllIncludingDeleted().mapNotNull { m ->
                val res = byUuid[m.uuid] ?: return@mapNotNull null
                val want = ctx.getString(res)
                if (m.name != want && m.name in variants(ctx, res)) m.copy(name = want) else null
            })

            val actNames = ActivitySets.all.flatMap { it.items }.distinctBy { it.key }.associate { SeedIds.uuid("activity:${it.key}") to it.nameRes }
            activities.updateAll(activities.getAllIncludingDeleted().mapNotNull { a ->
                val res = actNames[a.uuid] ?: return@mapNotNull null
                val want = ctx.getString(res)
                if (a.name != want && a.name in variants(ctx, res)) a.copy(name = want) else null
            })

            val tplRes = templateRepo.defaults.associate { (key, r) -> SeedIds.uuid("template:$key") to r }
            templates.updateAll(templates.getAllIncludingDeleted().mapNotNull { t ->
                val (titleRes, bodyRes) = tplRes[t.uuid] ?: return@mapNotNull null
                // Заголовок и текст шаблона меняем независимо: правка одного не мешает переводу другого.
                val title = ctx.getString(titleRes).takeIf { t.title != it && t.title in variants(ctx, titleRes) } ?: t.title
                val body = ctx.getString(bodyRes).takeIf { t.body != it && t.body in variants(ctx, bodyRes) } ?: t.body
                if (title != t.title || body != t.body) t.copy(title = title, body = body) else null
            })
        }
    }
}
