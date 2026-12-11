package com.voc2048.neiloumei.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

import com.voc2048.neiloumei.core.i18n.I18n

data class AppThemePalette(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val card: Color,
) {
    val isDark: Boolean get() = background.luminance() < 0.20f
    val onPrimary: Color get() = if (primary.luminance() < 0.24f) Color(0xFFFFFBF5) else Color(0xFF1F1812)
    val onSecondary: Color get() = if (secondary.luminance() < 0.24f) Color(0xFFFFFBF5) else Color(0xFF1F1812)
    val onBackground: Color get() = if (isDark) Color(0xFFF5EFE8) else Color(0xFF1F1812)
    val onCard: Color get() = if (card.luminance() < 0.20f) Color(0xFFF5EFE8) else Color(0xFF1F1812)
    val mutedOnCard: Color get() = if (card.luminance() < 0.20f) Color(0xFFD9D0C7) else Color(0xFF5A4636)
    val borderColor: Color get() = secondary.copy(alpha = 0.72f)

    fun localizedName(langCode: String): String {
        val key = "theme.$id"
        val translated = I18n.t(key, langCode)
        return if (translated == key) name else translated
    }

    fun toColorScheme(): ColorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary,
            onPrimaryContainer = onPrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondary,
            onSecondaryContainer = onSecondary,
            background = background,
            onBackground = onBackground,
            surface = card,
            onSurface = onCard,
            surfaceVariant = background,
            onSurfaceVariant = mutedOnCard,
            surfaceContainer = card,
            surfaceContainerHigh = card,
            surfaceContainerHighest = card,
            surfaceContainerLow = background,
            surfaceContainerLowest = background,
            outline = borderColor,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary,
            onPrimaryContainer = onPrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondary,
            onSecondaryContainer = onSecondary,
            background = background,
            onBackground = onBackground,
            surface = card,
            onSurface = onCard,
            surfaceVariant = background,
            onSurfaceVariant = mutedOnCard,
            surfaceContainer = card,
            surfaceContainerHigh = card,
            surfaceContainerHighest = card,
            surfaceContainerLow = background,
            surfaceContainerLowest = background,
            outline = borderColor,
        )
    }
}

internal val LocalAppTheme = compositionLocalOf { AppThemeRegistry.presets.first() }

internal object AppThemeRegistry {
    const val CUSTOM_THEME_ID = "custom"

    val presets: List<AppThemePalette> = listOf(
        AppThemePalette(
            id = "tea_light",
            name = "暖茶淺色",
            primary = Color(0xFF9E531A),
            secondary = Color(0xFFD4BEA7),
            background = Color(0xFFF6EFE6),
            card = Color(0xFFFFFDF9),
        ),
        AppThemePalette(
            id = "tea_dark",
            name = "暖茶深色",
            primary = Color(0xFFD4884A),
            secondary = Color(0xFF5C4738),
            background = Color(0xFF1E1712),
            card = Color(0xFF2B221B),
        ),
        AppThemePalette(
            id = "crimson_sunset",
            name = "赤焰落日",
            primary = Color(0xFFE35252),
            secondary = Color(0xFFEC5F4A),
            background = Color(0xFFFC9E42),
            card = Color(0xFFFB7B52),
        ),
        AppThemePalette(
            id = "azure_breeze",
            name = "晴空海韻",
            primary = Color(0xFF304B8E),
            secondary = Color(0xFF4688BD),
            background = Color(0xFFF0EFE0),
            card = Color(0xFF83D7EA),
        ),
        AppThemePalette(
            id = "pine_shadow",
            name = "深林松影",
            primary = Color(0xFF2A835F),
            secondary = Color(0xFF8BBB92),
            background = Color(0xFF092328),
            card = Color(0xFF12544F),
        ),
        AppThemePalette(
            id = "twilight_iris",
            name = "暮紫櫻霧",
            primary = Color(0xFF403D88),
            secondary = Color(0xFFAF719D),
            background = Color(0xFFF8B2B2),
            card = Color(0xFF8B639B),
        ),
        AppThemePalette(
            id = "matcha_bamboo",
            name = "抹茶竹林",
            primary = Color(0xFF3B7A57),
            secondary = Color(0xFF7FB685),
            background = Color(0xFFF1F7ED),
            card = Color(0xFFFFFFFF),
        ),
        AppThemePalette(
            id = "honey_cream",
            name = "蜂蜜奶油",
            primary = Color(0xFFC68B2C),
            secondary = Color(0xFFE5B95C),
            background = Color(0xFFFFF9E8),
            card = Color(0xFFFFFFFF),
        ),
        AppThemePalette(
            id = "midnight_star",
            name = "午夜星空",
            primary = Color(0xFF7AA2F7),
            secondary = Color(0xFF565F89),
            background = Color(0xFF1A1B26),
            card = Color(0xFF24283B),
        ),
        AppThemePalette(
            id = "sakura_latte",
            name = "櫻花拿鐵",
            primary = Color(0xFFC95D78),
            secondary = Color(0xFFE6A4B4),
            background = Color(0xFFFDF4F5),
            card = Color(0xFFFFFFFF),
        ),
    )

    fun resolve(
        themeId: String,
        customPrimaryHex: Long,
        customSecondaryHex: Long,
        customBackgroundHex: Long,
        customCardHex: Long,
    ): AppThemePalette {
        if (themeId == CUSTOM_THEME_ID) {
            return AppThemePalette(
                id = CUSTOM_THEME_ID,
                name = "自訂主題",
                primary = Color(customPrimaryHex),
                secondary = Color(customSecondaryHex),
                background = Color(customBackgroundHex),
                card = Color(customCardHex),
            )
        }
        return presets.firstOrNull { it.id == themeId } ?: presets.first()
    }
}
