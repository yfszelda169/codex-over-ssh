package com.codex.remote.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.codex.remote.domain.AppThemeMode

val CodexGreen = Color(0xFF30D158)
val CodexRed = Color(0xFFFF453A)
val CodexBlue = Color(0xFF0A84FF)
val CodexOrange = Color(0xFFFF9F0A)
val Ink = Color(0xFF1C1C1E)
val WarmBackground = Color(0xFFF2F2F7)
val Panel = Color(0xFFE9E9EF)
val Stroke = Color(0xFFC6C6C8)

val LocalConversationFontScale = staticCompositionLocalOf { 1f }

object CodexRadius {
    val small = 10.dp
    val card = 16.dp
    val panel = 22.dp
    val large = 28.dp
    val capsule = 999.dp
}

object CodexSpacing {
    val xSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val pageGutter = 16.dp
    val large = 20.dp
    val xLarge = 24.dp
    val xxLarge = 32.dp
}

object CodexSlider {
    val thumbWidth = 46.dp
    val thumbHeight = 32.dp
    val thumbCorner = 16.dp
    val pressedThumbWidth = 62.dp
    val pressedThumbHeight = 44.dp
    val pressedThumbCorner = 22.dp
    val trackHeight = 4.dp
    val touchHeight = 64.dp
    val indicatorWidth = 14.dp
    val indicatorHeight = 5.dp
    val pressedIndicatorWidth = 24.dp
    val pressedIndicatorHeight = 8.dp
}

data class UserMessageColors(
    val container: Color,
    val content: Color,
)

private val LightUserMessageColors = UserMessageColors(
    container = Color(0xFFD8D9E2),
    content = Color(0xFF1C1C1E),
)

private val DarkUserMessageColors = UserMessageColors(
    container = Color(0xFF26262A),
    content = Color(0xFFF5F5F7),
)

val LocalUserMessageColors = staticCompositionLocalOf { LightUserMessageColors }

@Composable
fun ProvideFontScale(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale * scale.coerceAtLeast(0.1f),
        ),
        content = content,
    )
}

private val LightColors = lightColorScheme(
    primary = CodexBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF003A66),
    secondary = CodexGreen,
    onSecondary = Color(0xFF00210A),
    secondaryContainer = Color(0xFFE8F8EE),
    onSecondaryContainer = Color(0xFF0E5A2A),
    tertiary = CodexOrange,
    onTertiary = Color(0xFF3A2100),
    tertiaryContainer = Color(0xFFFFF1DB),
    onTertiaryContainer = Color(0xFF4A2600),
    error = CodexRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E2),
    onErrorContainer = Color(0xFF6C0B08),
    background = WarmBackground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Panel,
    onSurfaceVariant = Color(0xFF6E6E73),
    surfaceTint = CodexBlue,
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF5F5F7),
    inversePrimary = Color(0xFF64D2FF),
    surfaceDim = Color(0xFFD1D1D6),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9F9FB),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = WarmBackground,
    outline = Stroke,
    outlineVariant = Color(0xFFE5E5EA),
    scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = CodexBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF004A68),
    onPrimaryContainer = Color(0xFFD7F3FF),
    secondary = CodexGreen,
    onSecondary = Color(0xFF00210A),
    secondaryContainer = Color(0xFF0E3B1F),
    onSecondaryContainer = Color(0xFFA8F0BF),
    tertiary = Color(0xFFFFD60A),
    onTertiary = Color(0xFF3A3000),
    tertiaryContainer = Color(0xFF4A3900),
    onTertiaryContainer = Color(0xFFFFE99A),
    error = CodexRed,
    onError = Color.White,
    errorContainer = Color(0xFF5F1210),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color.Black,
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFB8B8BD),
    surfaceTint = CodexBlue,
    inverseSurface = Color(0xFFF5F5F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    inversePrimary = Color(0xFF0A84FF),
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF2C2C2E),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF161618),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF242426),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    outline = Color(0xFF545458),
    outlineVariant = Color(0xFF38383A),
    scrim = Color.Black,
)

private val CodexTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    headlineSmall = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
)

private val CodexShapes = Shapes(
    extraSmall = RoundedCornerShape(CodexRadius.small),
    small = RoundedCornerShape(CodexRadius.card),
    medium = RoundedCornerShape(CodexRadius.panel),
    large = RoundedCornerShape(CodexRadius.large),
    extraLarge = RoundedCornerShape(CodexRadius.large),
)

val MonoText = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
)

@Composable
fun CodexRemoteTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colors = if (darkTheme) DarkColors else LightColors
    val userMessageColors = if (darkTheme) DarkUserMessageColors else LightUserMessageColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalUserMessageColors provides userMessageColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = CodexTypography,
            shapes = CodexShapes,
            content = content,
        )
    }
}
