package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.ScriptureFont
import java.io.File

fun ScriptureFont.toFontFamily(): FontFamily = when (this) {
    ScriptureFont.NOTO_SERIF_TAMIL -> NotoSerifTamilFont
    ScriptureFont.NOTO_SANS_TAMIL -> NotoSansTamilFont
    ScriptureFont.LORA -> LoraFont
    ScriptureFont.PLAYFAIR -> PlayfairDisplayFont
}

fun resolveScriptureFontFamily(settings: AppSettings): FontFamily {
    val path = settings.customFontPath
    if (!path.isNullOrBlank()) {
        val file = File(path)
        if (file.exists() && file.canRead()) {
            val loaded = runCatching { FontFamily(Font(file)) }.getOrNull()
            if (loaded != null) return loaded
        }
    }
    return settings.scriptureFont.toFontFamily()
}

@Composable
fun TamilBibleTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    accentPalette: AccentPalette = AccentPalette.ROYAL,
    content: @Composable () -> Unit
) {
    val accentPrimary = Color(accentPalette.primaryHex)

    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPrimary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF0B2358),
            secondary = Color(0xFF0F8B6D),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFD8F3EA),
            onSecondaryContainer = Color(0xFF063B2E),
            tertiary = Color(0xFFC23B2B),
            background = Color(0xFFF3F6FB),
            onBackground = Color(0xFF141C2B),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF141C2B),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFF8FAFE),
            surfaceContainerHigh = Color(0xFFEAEEF8),
            surfaceVariant = Color(0xFFE5EAF4),
            onSurfaceVariant = Color(0xFF536076),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )

        AppThemeMode.SEPIA -> lightColorScheme(
            primary = Color(0xFF8C5320),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEEDBC4),
            onPrimaryContainer = Color(0xFF361C06),
            secondary = Color(0xFF4A6B53),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCE8DF),
            onSecondaryContainer = Color(0xFF15291A),
            tertiary = Color(0xFF9E3B33),
            background = Color(0xFFF4EBD9),
            onBackground = Color(0xFF2B2016),
            surface = Color(0xFFFAF3E4),
            onSurface = Color(0xFF2B2016),
            surfaceContainerLow = Color(0xFFFAF3E4),
            surfaceContainer = Color(0xFFF3E8D4),
            surfaceContainerHigh = Color(0xFFE8DAC0),
            surfaceVariant = Color(0xFFE6D7BC),
            onSurfaceVariant = Color(0xFF5F4E3E),
            outline = Color(0xFFCBB89D),
            outlineVariant = Color(0xFFDDD0B8)
        )

        AppThemeMode.DARK -> darkColorScheme(
            primary = when (accentPalette) {
                AccentPalette.ROYAL -> Color(0xFF6B9EFF)
                AccentPalette.EMERALD -> Color(0xFF34D399)
                AccentPalette.SUNSET -> Color(0xFFFBBF24)
                AccentPalette.AMETHYST -> Color(0xFFA78BFA)
            },
            onPrimary = Color(0xFF0A1428),
            primaryContainer = accentPrimary.copy(alpha = 0.28f),
            onPrimaryContainer = Color(0xFFEAF1FF),
            secondary = Color(0xFF34D399),
            onSecondary = Color(0xFF03261B),
            secondaryContainer = Color(0xFF11382D),
            onSecondaryContainer = Color(0xFFC7F5E6),
            tertiary = Color(0xFFFF7B72),
            background = Color(0xFF0C1220),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF131C30),
            onSurface = Color(0xFFF1F5F9),
            surfaceContainerLow = Color(0xFF131C30),
            surfaceContainer = Color(0xFF18233B),
            surfaceContainerHigh = Color(0xFF212F4E),
            surfaceVariant = Color(0xFF1F2B47),
            onSurfaceVariant = Color(0xFF9FB0CB),
            outline = Color(0xFF33415C),
            outlineVariant = Color(0xFF24324D)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BibleTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp)
        ),
        content = content
    )
}
