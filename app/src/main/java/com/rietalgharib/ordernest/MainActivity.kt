package com.rietalgharib.ordernest

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rietalgharib.ordernest.ui.OrderNestRoot
import com.rietalgharib.ordernest.ui.theme.OrderNestTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocalePreferences.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrderNestTheme {
                OrderNestRoot(
                    onLanguageChange = { language ->
                        LocalePreferences.setLanguage(this, language)
                        recreate()
                    },
                )
            }
        }
    }
}
