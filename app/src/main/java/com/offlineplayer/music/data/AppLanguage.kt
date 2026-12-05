package com.offlineplayer.music.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Язык интерфейса: системный (пустая строка), «ru» или «en».
 * Android 13+ хранит выбор сам (и показывает его в системных настройках приложения);
 * на старых версиях выбор хранится здесь, а контекст подменяется в [wrap].
 */
object AppLanguage {

    const val System = ""
    val Supported = listOf("ru", "en")

    private const val Prefs = "app_language"
    private const val Key = "tag"

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) System else locales[0].language
        } else {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).getString(Key, System) ?: System
        }

    /** Меняет язык и перезапускает экран, чтобы все тексты перерисовались. */
    fun set(activity: Activity, tag: String) {
        if (tag == current(activity)) return
        if (Build.VERSION.SDK_INT >= 33) {
            // Система сама сохранит выбор и пересоздаст экран.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == System) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit().putString(Key, tag).commit()
            activity.recreate()
        }
    }

    /** Контекст с выбранным языком; на Android 13+ система делает это сама. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = current(base)
        if (tag == System) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
