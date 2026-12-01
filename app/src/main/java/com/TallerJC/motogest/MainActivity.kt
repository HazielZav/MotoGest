package com.TallerJC.motogest

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.TallerJC.motogest.data.local.preferences.AppThemeMode
import com.TallerJC.motogest.data.local.preferences.SharedPreferencesAppPreferencesManager
import com.TallerJC.motogest.ui.MotoGestApp
import com.TallerJC.motogest.ui.theme.MotoGestTheme
import com.TallerJC.motogest.ui.util.LocaleHelper

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val idiomaGuardado = SharedPreferencesAppPreferencesManager.leerIdiomaGuardado(newBase)
        super.attachBaseContext(LocaleHelper.aplicarIdiomaEnContexto(newBase, idiomaGuardado))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as MotoGestApplication).container
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val preferencias by appContainer.appPreferencesManager.preferencias.collectAsStateWithLifecycle()
            val darkTheme = when (preferencias.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            MotoGestTheme(darkTheme = darkTheme) {
                MotoGestApp(
                    appContainer = appContainer,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    heightSizeClass = windowSizeClass.heightSizeClass
                )
            }
        }
    }
}
