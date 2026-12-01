package com.TallerJC.motogest.data.local.preferences

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguageMode {
    SYSTEM,
    SPANISH,
    ENGLISH
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val languageMode: AppLanguageMode = AppLanguageMode.SYSTEM
)

interface AppPreferencesManager {
    val preferencias: StateFlow<AppPreferences>
    fun actualizarTema(tema: AppThemeMode)
    fun actualizarIdioma(idioma: AppLanguageMode)
}

class SharedPreferencesAppPreferencesManager(context: Context) : AppPreferencesManager {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferencias = MutableStateFlow(leerPreferencias())
    override val preferencias: StateFlow<AppPreferences> = _preferencias.asStateFlow()

    override fun actualizarTema(tema: AppThemeMode) {
        prefs.edit(commit = true) { putString(KEY_THEME_MODE, tema.name) }
        _preferencias.value = _preferencias.value.copy(themeMode = tema)
    }

    override fun actualizarIdioma(idioma: AppLanguageMode) {
        // Commit sincrono antes de recrear la Activity para leer el idioma nuevo al instante
        prefs.edit(commit = true) { putString(KEY_LANGUAGE_MODE, idioma.name) }
        _preferencias.value = _preferencias.value.copy(languageMode = idioma)
    }

    private fun leerPreferencias(): AppPreferences {
        val tema = parseEnum(prefs.getString(KEY_THEME_MODE, null), AppThemeMode.SYSTEM)
        val idioma = parseEnum(prefs.getString(KEY_LANGUAGE_MODE, null), AppLanguageMode.SYSTEM)
        return AppPreferences(themeMode = tema, languageMode = idioma)
    }

    companion object {
        private const val PREFS_NAME = "motogest_app_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE_MODE = "language_mode"

        fun leerIdiomaGuardado(context: Context): AppLanguageMode {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return parseEnum(prefs.getString(KEY_LANGUAGE_MODE, null), AppLanguageMode.SYSTEM)
        }

        private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
            if (raw.isNullOrBlank()) return fallback
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
        }
    }
}
