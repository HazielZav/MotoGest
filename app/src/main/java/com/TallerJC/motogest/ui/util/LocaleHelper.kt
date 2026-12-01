package com.TallerJC.motogest.ui.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import com.TallerJC.motogest.data.local.preferences.AppLanguageMode
import java.util.Locale

object LocaleHelper {

    fun resolverLocale(languageMode: AppLanguageMode, systemLocale: Locale): Locale {
        return when (languageMode) {
            AppLanguageMode.SYSTEM -> systemLocale
            AppLanguageMode.SPANISH -> Locale.forLanguageTag("es-MX")
            AppLanguageMode.ENGLISH -> Locale.forLanguageTag("en-US")
        }
    }

    fun aplicarIdiomaEnContexto(base: Context, languageMode: AppLanguageMode): Context {
        val systemLocale = Resources.getSystem().configuration.locales.get(0) ?: Locale.getDefault()
        val targetLocale = resolverLocale(languageMode, systemLocale)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
        return base.createConfigurationContext(config)
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
