package com.rietalgharib.ordernest.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Purple700,
    onPrimary = Color.White,
    primaryContainer = Lavender100,
    onPrimaryContainer = Purple900,
    secondary = Emerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = Color(0xFF214B3B),
    tertiary = Amber,
    tertiaryContainer = AmberSoft,
    background = WarmCanvas,
    onBackground = Ink,
    surface = WarmSurface,
    onSurface = Ink,
    surfaceVariant = NeutralSoft,
    onSurfaceVariant = Slate,
    outline = Border,
    outlineVariant = Color(0xFFF0EDEF),
    error = Rose,
    errorContainer = RoseSoft,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD2AFDF),
    onPrimary = Color(0xFF2B1437),
    primaryContainer = Color(0xFF442653),
    onPrimaryContainer = Color(0xFFF0DDF6),
    secondary = Color(0xFF8FC6AA),
    onSecondary = Color(0xFF123727),
    secondaryContainer = Color(0xFF29483A),
    onSecondaryContainer = Color(0xFFC4E7D3),
    tertiary = Color(0xFFD8B27C),
    onTertiary = Color(0xFF442B0B),
    tertiaryContainer = Color(0xFF503B20),
    onTertiaryContainer = Color(0xFFF5DDB7),
    background = Color(0xFF181719),
    onBackground = Color(0xFFF0EDEF),
    surface = Color(0xFF222023),
    onSurface = Color(0xFFF0EDEF),
    surfaceVariant = Color(0xFF302D31),
    onSurfaceVariant = Color(0xFFBDB6BF),
    outline = Color(0xFF514B52),
    outlineVariant = Color(0xFF39353A),
    error = Color(0xFFFFB2BC),
    errorContainer = Color(0xFF5D2931),
)

private val OrderNestTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.45).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 29.sp, lineHeight = 35.sp, letterSpacing = (-0.25).sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 29.sp, letterSpacing = (-0.15).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp),
)

private val OrderNestShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
)

@Composable
fun OrderNestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        window.statusBarColor = colors.background.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = OrderNestTypography,
        shapes = OrderNestShapes,
        content = content,
    )
}
