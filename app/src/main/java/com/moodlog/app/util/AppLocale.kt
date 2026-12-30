package com.moodlog.app.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Язык интерфейса приложения. Источник правды — AppCompatDelegate (на Android 13+ это системная настройка
 * «Язык приложения», на старых версиях AppCompat сам хранит выбор). "" = язык системы.
 * Поддерживаются ровно те языки, для которых есть values-xx/strings.xml: ru и en (остальные получают английский).
 */
object AppLocale {
    const val SYSTEM = "system"
    val supported = listOf("ru", "en")
    private const val PREFS = "moodlog_locale"

    /** Выбранный язык: "ru" | "en" | "system". */
    fun currentSetting(): String {
        val l = AppCompatDelegate.getApplicationLocales()
        return if (l.isEmpty) SYSTEM else l[0]?.language?.takeIf { it in supported } ?: SYSTEM
    }

    /** Локаль для форматирования дат/месяцев. */
    fun current(): Locale = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()

    /** Применить язык; активити пересоздаётся само. Запоминаем и для фоновых задач (уведомления). */
    fun apply(ctx: Context, setting: String) {
        val tags = if (setting in supported) setting else ""
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", tags).apply()
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != tags) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
        }
    }

    /** Тег языка для фона (получатель уведомлений, сиды): "" = система. */
    private fun backgroundTag(ctx: Context): String {
        if (Build.VERSION.SDK_INT >= 33) {
            val l = ctx.getSystemService(LocaleManager::class.java).applicationLocales
            return if (l.isEmpty) "" else l[0].language
        }
        return ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", "") ?: ""
    }

    /** Контекст с нужным языком — для мест, где нет активити (BroadcastReceiver, Application, репозитории). */
    fun localized(ctx: Context): Context {
        val tag = backgroundTag(ctx)
        if (tag !in supported) return ctx
        return forLanguage(ctx, tag)
    }

    fun forLanguage(ctx: Context, lang: String): Context {
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(Locale.forLanguageTag(lang))
        return ctx.createConfigurationContext(cfg)
    }
}
