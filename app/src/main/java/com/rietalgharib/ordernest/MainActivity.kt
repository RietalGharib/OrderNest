package com.rietalgharib.ordernest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val OrderNestColors = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF006B60),
    secondary = Color(0xFF52665F),
    tertiary = Color(0xFF9C4237),
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFF7F5EF),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OrderNestApp() }
    }
}

@Composable
fun OrderNestApp() {
    MaterialTheme(colorScheme = OrderNestColors) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("OrderNest", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Your orders, customers, and progress in one calm place.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrderNestPreview() {
    OrderNestApp()
}
