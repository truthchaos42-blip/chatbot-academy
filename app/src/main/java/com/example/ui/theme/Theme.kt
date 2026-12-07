package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(
    val wireValue: String,
    val label: String,
    val isDark: Boolean
) {
    LIGHT("light", "Light", false),
    DARK("dark", "Dark", true),
    CYBERPUNK("cyberpunk", "Cyberpunk", true);

    companion object {
        fun fromWire(value: String?): AppThemeMode =
            entries.firstOrNull { it.wireValue == value } ?: LIGHT
    }
}

@Immutable
data class AcademyExtendedColors(
    val ruleAccent: Color,
    val ruleContainer: Color,
    val onRuleContainer: Color,
    val llmAccent: Color,
    val onLlmAccent: Color,
    val llmContainer: Color,
    val onLlmContainer: Color,
    val toolAccent: Color,
    val toolContainer: Color,
    val onToolContainer: Color,
    val brandGradientStart: Color,
    val brandGradientEnd: Color,
    val brandOnGradient: Color,
    val codeBackground: Color,
    val codeText: Color,
    val tokenPalette: List<Pair<Color, Color>>
)

val LightAcademyColors = AcademyExtendedColors(
    ruleAccent = AmberAccent,
    ruleContainer = AmberContainer,
    onRuleContainer = AmberOnContainer,
    llmAccent = CobaltPrimary,
    onLlmAccent = Color.White,
    llmContainer = CobaltContainer,
    onLlmContainer = CobaltOnContainer,
    toolAccent = EmeraldAccent,
    toolContainer = EmeraldContainer,
    onToolContainer = EmeraldOnContainer,
    brandGradientStart = CobaltPrimary,
    brandGradientEnd = Color(0xFF3730A3),
    brandOnGradient = Color.White,
    codeBackground = CodeBlockBackground,
    codeText = CodeBlockText,
    tokenPalette = listOf(
        Color(0xFFEFF6FF) to Color(0xFF1E3A8A),
        Color(0xFFD1FAE5) to Color(0xFF065F46),
        Color(0xFFFEF3C7) to Color(0xFF92400E),
        Color(0xFFFCE7F3) to Color(0xFF9D174D),
        Color(0xFFE0F2FE) to Color(0xFF075985)
    )
)

val DarkAcademyColors = AcademyExtendedColors(
    ruleAccent = AmberLightDarkTheme,
    ruleContainer = AmberContainerDark,
    onRuleContainer = Color(0xFFFDE68A),
    llmAccent = CobaltLightDarkTheme,
    onLlmAccent = Color(0xFF0B1120),
    llmContainer = CobaltContainerDark,
    onLlmContainer = Color(0xFFDBEAFE),
    toolAccent = EmeraldLightDarkTheme,
    toolContainer = EmeraldContainerDark,
    onToolContainer = Color(0xFFA7F3D0),
    brandGradientStart = CobaltPrimary,
    brandGradientEnd = Color(0xFF4F46E5),
    brandOnGradient = Color.White,
    codeBackground = Color(0xFF060A14),
    codeText = Color(0xFFE2E8F0),
    tokenPalette = listOf(
        Color(0xFF1E3A8A) to Color(0xFFDBEAFE),
        Color(0xFF064E3B) to Color(0xFFA7F3D0),
        Color(0xFF78350F) to Color(0xFFFDE68A),
        Color(0xFF831843) to Color(0xFFFBCFE8),
        Color(0xFF0C4A6E) to Color(0xFFBAE6FD)
    )
)

val CyberpunkAcademyColors = AcademyExtendedColors(
    ruleAccent = CyberMagenta,
    ruleContainer = CyberMagentaContainer,
    onRuleContainer = CyberOnMagentaContainer,
    llmAccent = CyberCyan,
    onLlmAccent = CyberOnCyan,
    llmContainer = CyberCyanContainer,
    onLlmContainer = CyberOnCyanContainer,
    toolAccent = CyberLime,
    toolContainer = CyberLimeContainer,
    onToolContainer = CyberOnLimeContainer,
    brandGradientStart = CyberMagenta,
    brandGradientEnd = CyberCyan,
    brandOnGradient = Color(0xFF080412),
    codeBackground = CyberCodeBackground,
    codeText = CyberCodeText,
    tokenPalette = listOf(
        Color(0xFF063244) to Color(0xFF00F0FF),
        Color(0xFF4C0D2E) to Color(0xFFFF5CA8),
        Color(0xFF0E3B10) to Color(0xFF7CFF66),
        Color(0xFF35145C) to Color(0xFFD8B4FE),
        Color(0xFF452806) to Color(0xFFFDE047)
    )
)

val LocalAcademyColors = staticCompositionLocalOf { LightAcademyColors }

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = AmberAccent,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnContainer,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer,
    background = LabIvoryBackground,
    onBackground = InkPrimary,
    surface = LabSurface,
    onSurface = InkPrimary,
    surfaceVariant = LabSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = LabSurfaceContainer,
    outline = LabOutline,
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = CobaltLightDarkTheme,
    onPrimary = Color(0xFF0B1120),
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AmberLightDarkTheme,
    onSecondary = Color(0xFF0B1120),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = EmeraldLightDarkTheme,
    onTertiary = Color(0xFF0B1120),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = CrimsonLightDarkTheme,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = NightBackground,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLow = Color(0xFF172033),
    outline = NightOutline,
    outlineVariant = Color(0xFF273549)
)

private val CyberpunkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = CyberOnCyan,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberOnCyanContainer,
    secondary = CyberMagenta,
    onSecondary = CyberOnMagenta,
    secondaryContainer = CyberMagentaContainer,
    onSecondaryContainer = CyberOnMagentaContainer,
    tertiary = CyberLime,
    onTertiary = CyberOnLime,
    tertiaryContainer = CyberLimeContainer,
    onTertiaryContainer = CyberOnLimeContainer,
    error = CyberError,
    onError = Color(0xFF2B050F),
    errorContainer = CyberErrorContainer,
    onErrorContainer = CyberOnErrorContainer,
    background = CyberBackground,
    onBackground = CyberTextPrimary,
    surface = CyberSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceVariant,
    onSurfaceVariant = CyberTextSecondary,
    surfaceContainerLow = CyberSurfaceContainer,
    outline = CyberOutline,
    outlineVariant = CyberOutlineVariant
)

val AcademyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val CyberpunkShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

object AcademyTheme {
    val colors: AcademyExtendedColors
        @Composable get() = LocalAcademyColors.current
}

@Composable
fun ChatbotAcademyTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.CYBERPUNK -> CyberpunkColorScheme
    }
    val extendedColors = when (themeMode) {
        AppThemeMode.LIGHT -> LightAcademyColors
        AppThemeMode.DARK -> DarkAcademyColors
        AppThemeMode.CYBERPUNK -> CyberpunkAcademyColors
    }
    val shapes = if (themeMode == AppThemeMode.CYBERPUNK) CyberpunkShapes else AcademyShapes

    CompositionLocalProvider(LocalAcademyColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}
