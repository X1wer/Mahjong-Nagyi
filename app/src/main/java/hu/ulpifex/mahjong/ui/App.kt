package hu.ulpifex.mahjong.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MahjongApp(vm: AppViewModel = viewModel()) {
    val palette = Palettes.of(vm.settings.background)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = palette.isLight
                isAppearanceLightNavigationBars = palette.isLight
            }
        }
    }

    // The texts are already large; a very large system font size would push them out of the buttons.
    val density = LocalDensity.current
    val capped = remember(density) { Density(density.density, density.fontScale.coerceAtMost(1.3f)) }

    BackHandler(enabled = vm.screen != Screen.HOME) { vm.back() }
    // Declared later, so it comes first: Back closes the locked-level panel (that answers "no").
    BackHandler(enabled = vm.access != null) { vm.dismissAccess() }

    CompositionLocalProvider(LocalDensity provides capped) {
        MahjongTheme(palette) {
            Box(Modifier.fillMaxSize().background(palette.background)) {
                when (vm.screen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.LEVELS -> LevelsScreen(vm)
                    Screen.GAME -> GameScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                    Screen.HELP -> HelpScreen(vm)
                }
                vm.access?.let { AccessPanel(vm, it) }
            }
        }
    }
}
