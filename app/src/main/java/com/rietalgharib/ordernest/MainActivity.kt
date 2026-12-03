package com.rietalgharib.ordernest

import android.content.Context
import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.rietalgharib.ordernest.ui.OrderNestRoot
import com.rietalgharib.ordernest.ui.SharedImportViewModel
import com.rietalgharib.ordernest.ui.theme.OrderNestTheme

class MainActivity : ComponentActivity() {
    private val sharedImportViewModel: SharedImportViewModel by viewModels()
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocalePreferences.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) acceptSharedText(intent)
        enableEdgeToEdge()
        setContent {
            var themeMode by remember { mutableStateOf(LocalePreferences.themeMode(this)) }
            val darkTheme = when (themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            OrderNestTheme(darkTheme = darkTheme) {
                OrderNestRoot(
                    onLanguageChange = { language ->
                        LocalePreferences.setLanguage(this, language)
                        recreate()
                    },
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        LocalePreferences.setThemeMode(this, mode)
                        themeMode = mode
                    },
                    sharedImportViewModel = sharedImportViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptSharedText(intent)
    }

    private fun acceptSharedText(intent: Intent?) {
        if (intent == null) return
        sharedImportViewModel.offer(intent.action, intent.type, intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.action = null
    }
}
