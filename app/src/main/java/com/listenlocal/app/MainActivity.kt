package com.listenlocal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.listenlocal.app.ui.ListenApp
import com.listenlocal.app.ui.theme.ListenTheme
import com.listenlocal.app.ui.theme.shouldUseDarkTheme
import com.listenlocal.app.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
            val themePalette by appViewModel.themePalette.collectAsStateWithLifecycle()
            val darkTheme = shouldUseDarkTheme(themeMode)
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            ListenTheme(themeMode = themeMode, palette = themePalette) {
                ListenApp(appViewModel = appViewModel)
            }
        }
    }
}
