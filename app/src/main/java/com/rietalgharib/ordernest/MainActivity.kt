package com.rietalgharib.ordernest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rietalgharib.ordernest.ui.OrderNestRoot
import com.rietalgharib.ordernest.ui.theme.OrderNestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrderNestTheme {
                OrderNestRoot()
            }
        }
    }
}
