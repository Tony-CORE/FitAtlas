package com.fitatlas.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.ThemeMode
import com.fitatlas.app.ui.AppRoot
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.theme.FitAtlasTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels {
        AppViewModel.Factory((application as FitAtlasApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val profile by vm.profile.collectAsStateWithLifecycle()
            val dark = when (profile.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            FitAtlasTheme(darkTheme = dark) {
                AppRoot(vm)
            }
        }
    }
}
