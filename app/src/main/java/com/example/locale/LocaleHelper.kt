package com.example.locale

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.example.model.AppLanguage
import java.util.Locale

object LocaleHelper {
  private const val PREFS_NAME = "rec_cap_locale"
  private const val KEY_LANGUAGE_TAG = "language_tag"

  fun getSavedLanguageTag(context: Context): String {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_LANGUAGE_TAG, "") ?: ""
  }

  fun saveAndApplyLanguage(context: Context, language: AppLanguage): Boolean {
    val previous = getSavedLanguageTag(context)
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_LANGUAGE_TAG, language.tag)
      .apply()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val localeManager = context.getSystemService(LocaleManager::class.java)
      val list =
        if (language.tag.isBlank()) LocaleList.getEmptyLocaleList()
        else LocaleList.forLanguageTags(language.tag)
      localeManager?.applicationLocales = list
    }
    return previous != language.tag
  }

  fun wrapContext(base: Context): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      return base
    }
    val tag = getSavedLanguageTag(base)
    if (tag.isBlank()) return base
    val locale = Locale.forLanguageTag(tag)
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
  }
}
