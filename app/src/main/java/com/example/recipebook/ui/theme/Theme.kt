// Интерфейс: Jetpack Compose, Material Design 3. Тема переключается настройкой из DataStore.

package com.example.recipebook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.recipebook.data.model.ThemeMode

data class AppColors(
    val ambientTop: Color,
    val ambientMid: Color,
    val ambientBottom: Color,
    val blobGreen: Color,
    val blobWarm: Color,
    val paper: Color,
    val paperSolid: Color,
    val glassTint: Color,
    val glassDense: Color,
    val rim: Color,
    val photoGlass: Color
)

private val LightAppColors = AppColors(
    ambientTop = LightAmbientTop,
    ambientMid = LightAmbientMid,
    ambientBottom = LightAmbientBottom,
    blobGreen = LightBlobGreen.copy(alpha = 0.55f),
    blobWarm = LightBlobWarm.copy(alpha = 0.55f),
    paper = LightPaper,
    paperSolid = LightPaperSolid,
    glassTint = Color.White.copy(alpha = 0.30f),
    glassDense = Color(0xF2FBFAF4),
    rim = Color.White,
    photoGlass = Color.Black.copy(alpha = 0.28f)
)

private val DarkAppColors = AppColors(
    ambientTop = DarkAmbientTop,
    ambientMid = DarkAmbientMid,
    ambientBottom = DarkAmbientBottom,
    blobGreen = DarkBlobGreen.copy(alpha = 0.38f),
    blobWarm = DarkBlobWarm.copy(alpha = 0.26f),
    paper = DarkPaper,
    paperSolid = DarkPaperSolid,
    glassTint = Color.White.copy(alpha = 0.08f),
    glassDense = Color(0xF01B2A22),
    rim = Color.White.copy(alpha = 0.7f),
    photoGlass = Color.Black.copy(alpha = 0.34f)
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightAmbientMid,
    onBackground = LightInk,
    surface = LightAmbientMid,
    onSurface = LightInk,
    surfaceVariant = LightPaperSolid,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightPaperSolid,
    surfaceContainer = LightPaperSolid,
    surfaceContainerHigh = LightPaperSolid,
    surfaceContainerHighest = LightPrimaryContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF3B2A00),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF4A0E04),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkAmbientMid,
    onBackground = DarkInk,
    surface = DarkAmbientMid,
    onSurface = DarkInk,
    surfaceVariant = DarkPaperSolid,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkAmbientTop,
    surfaceContainerLow = DarkPaperSolid,
    surfaceContainer = DarkPaperSolid,
    surfaceContainerHigh = DarkPaperSolid,
    surfaceContainerHighest = DarkPrimaryContainer
)

private val Rounded = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalDark = staticCompositionLocalOf { false }
val LocalMatte = staticCompositionLocalOf { false }
val LocalAppColors = staticCompositionLocalOf { LightAppColors }

val appColors: AppColors
    @Composable get() = LocalAppColors.current

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun RecipeBookTheme(
    darkTheme: Boolean,
    matte: Boolean,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalDark provides darkTheme,
        LocalMatte provides matte,
        LocalAppColors provides (if (darkTheme) DarkAppColors else LightAppColors)
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = RecipeTypography,
            shapes = Rounded
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                content = content
            )
        }
    }
}
