package hu.ulpifex.mahjong.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import hu.ulpifex.mahjong.data.Background

/** Every colour of a screen: strong contrasts for weak eyes. */
data class Palette(
    val isLight: Boolean,
    val background: Color,
    val bar: Color,
    val text: Color,
    val dimText: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondaryBorder: Color,
    val tileFace: Color,
    val tileSide: Color,
    /** Face of a tile that cannot be taken yet: greyer, but the picture keeps its full contrast. */
    val blockedFace: Color,
    val blockedSide: Color,
    val select: Color,
    val hint: Color,
    val done: Color,
    val onDone: Color,
    val locked: Color,
)

object Palettes {
    private val common = Palette(
        isLight = false,
        background = Color(0xFF0F5132),
        bar = Color(0xFF0A3B24),
        text = Color.White,
        dimText = Color(0xFFDCEFE3),
        primary = Color(0xFFFFD54F),
        onPrimary = Color(0xFF1B1B1B),
        secondaryBorder = Color.White,
        tileFace = Color(0xFFFFFDF4),
        tileSide = Color(0xFFC9B48A),
        blockedFace = Color(0xFFC4BBA8),
        blockedSide = Color(0xFF948670),
        select = Color(0xFFFFEB3B),
        hint = Color(0xFF00E5FF),
        done = Color(0xFF66BB6A),
        onDone = Color(0xFF0B2E13),
        locked = Color(0xFF3E6B55),
    )

    val green = common

    val dark = common.copy(
        background = Color(0xFF121212),
        bar = Color(0xFF000000),
        dimText = Color(0xFFE0E0E0),
        locked = Color(0xFF424242),
    )

    val light = common.copy(
        isLight = true,
        background = Color(0xFFEFE6D2),
        bar = Color(0xFFDCCFB4),
        text = Color(0xFF1B1B1B),
        dimText = Color(0xFF3A3A3A),
        primary = Color(0xFF1A3D7C),
        onPrimary = Color.White,
        secondaryBorder = Color(0xFF1B1B1B),
        tileFace = Color.White,
        blockedFace = Color(0xFFC9BFAB),
        select = Color(0xFFFF6D00),
        hint = Color(0xFF0057FF),
        done = Color(0xFF2E7D32),
        onDone = Color.White,
        locked = Color(0xFFC4B89F),
    )

    fun of(background: Background) = when (background) {
        Background.GREEN -> green
        Background.DARK -> dark
        Background.LIGHT -> light
    }
}

val LocalPalette = staticCompositionLocalOf { Palettes.green }

@Composable
fun MahjongTheme(palette: Palette, content: @Composable () -> Unit) {
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.background,
            onSurface = palette.text,
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.background,
            onSurface = palette.text,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
