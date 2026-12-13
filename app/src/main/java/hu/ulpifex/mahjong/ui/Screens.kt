package hu.ulpifex.mahjong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ulpifex.mahjong.R
import hu.ulpifex.mahjong.data.Background
import hu.ulpifex.mahjong.data.TileSet
import hu.ulpifex.mahjong.game.Levels

/** Three sample pictures of each tile set, for the home and settings screens. */
private fun sampleFaces(set: TileSet) = when (set) {
    TileSet.PICTURES -> listOf(0, 1, 2)
    TileSet.CLASSIC -> listOf(21, 0, 17)
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            sampleFaces(vm.settings.tileSet).forEach { face ->
                TileImage(vm.settings.tileSet, face, Modifier.size(width = 76.dp, height = 100.dp))
            }
        }
        Text(stringResource(R.string.app_name), color = p.text, fontSize = 52.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        BigButton(
            text = stringResource(if (vm.hasGameInProgress) R.string.continue_game else R.string.play),
            subtitle = stringResource(R.string.level_n, vm.nextLevel),
            onClick = vm::continueGame,
            icon = Icons.Filled.PlayArrow,
            minHeight = 112.dp,
        )
        BigButton(stringResource(R.string.levels), { vm.open(Screen.LEVELS) }, primary = false,
            icon = Icons.AutoMirrored.Filled.List)
        BigButton(stringResource(R.string.settings), { vm.open(Screen.SETTINGS) }, primary = false,
            icon = Icons.Filled.Settings)
        BigButton(stringResource(R.string.help), { vm.open(Screen.HELP) }, primary = false, icon = Icons.Filled.Info)
    }
}

@Composable
fun LevelsScreen(vm: AppViewModel) {
    val count = maxOf(Levels.craftedCount, vm.unlocked)
    val state = rememberLazyGridState(initialFirstVisibleItemIndex = (vm.nextLevel - 7).coerceAtLeast(0))
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.levels), vm::back)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = state,
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(count) { i ->
                val level = i + 1
                LevelCell(
                    level = level,
                    unlocked = level <= vm.unlocked,
                    done = level in vm.completed,
                    current = level == vm.nextLevel,
                    onClick = { vm.playLevel(level) },
                )
            }
        }
    }
}

@Composable
private fun LevelCell(level: Int, unlocked: Boolean, done: Boolean, current: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val background = when {
        done -> p.done
        unlocked -> p.primary
        else -> p.locked
    }
    val foreground = when {
        done -> p.onDone
        unlocked -> p.onPrimary
        else -> p.text.copy(alpha = 0.65f)
    }
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(if (current) 5.dp else 0.dp, if (current) p.text else Color.Transparent, shape)
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick),
    ) {
        Text(
            level.toString(),
            color = foreground,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
        )
        if (done) {
            Icon(
                Icons.Filled.Check, stringResource(R.string.level_done), tint = foreground,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp),
            )
        }
        if (!unlocked) {
            Icon(
                Icons.Filled.Lock, stringResource(R.string.level_locked), tint = foreground,
                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp).size(24.dp),
            )
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s = vm.settings
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.settings), vm::back)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SectionTitle(stringResource(R.string.tileset_title))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TileSetChoice(
                    TileSet.PICTURES, stringResource(R.string.tileset_pictures), s.tileSet == TileSet.PICTURES,
                    { vm.updateSettings(s.copy(tileSet = TileSet.PICTURES)) }, Modifier.weight(1f),
                )
                TileSetChoice(
                    TileSet.CLASSIC, stringResource(R.string.tileset_classic), s.tileSet == TileSet.CLASSIC,
                    { vm.updateSettings(s.copy(tileSet = TileSet.CLASSIC)) }, Modifier.weight(1f),
                )
            }
            ToggleRow(stringResource(R.string.highlight_title), stringResource(R.string.highlight_desc), s.highlightFree) {
                vm.updateSettings(s.copy(highlightFree = it))
            }
            ToggleRow(stringResource(R.string.easy_title), stringResource(R.string.easy_desc), s.easyRules) {
                vm.updateSettings(s.copy(easyRules = it))
            }
            ToggleRow(stringResource(R.string.sound_title), null, s.sound) { vm.updateSettings(s.copy(sound = it)) }
            ToggleRow(stringResource(R.string.vibration_title), null, s.vibration) {
                vm.updateSettings(s.copy(vibration = it))
            }
            SectionTitle(stringResource(R.string.background_title))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Background.entries.forEach { bg ->
                    BackgroundChoice(bg, s.background == bg, { vm.updateSettings(s.copy(background = bg)) }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = LocalPalette.current.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun TileSetChoice(set: TileSet, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(if (selected) 6.dp else 2.dp, if (selected) p.select else p.secondaryBorder, shape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                sampleFaces(set).forEach { face -> TileImage(set, face, Modifier.size(width = 46.dp, height = 60.dp)) }
            }
            Text(label, color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        if (selected) {
            // A tick in the corner, so the word itself keeps the whole width.
            Icon(
                Icons.Filled.Check, null, tint = Ink,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(p.select)
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(shape)
            .border(2.dp, p.secondaryBorder, shape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (description != null) {
                Text(description, color = p.dimText, fontSize = 19.sp, lineHeight = 24.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.scale(1.35f).padding(horizontal = 8.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onPrimary,
                checkedTrackColor = p.primary,
                checkedBorderColor = p.secondaryBorder,
                uncheckedThumbColor = p.text,
                uncheckedTrackColor = p.bar,
                uncheckedBorderColor = p.secondaryBorder,
            ),
        )
    }
}

@Composable
private fun BackgroundChoice(bg: Background, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val sample = Palettes.of(bg)
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(76.dp)
            .clip(shape)
            .background(sample.background)
            .border(if (selected) 6.dp else 2.dp, if (selected) p.select else p.secondaryBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) Icon(Icons.Filled.Check, null, tint = sample.text, modifier = Modifier.size(24.dp))
            Text(
                stringResource(
                    when (bg) {
                        Background.GREEN -> R.string.bg_green
                        Background.DARK -> R.string.bg_dark
                        Background.LIGHT -> R.string.bg_light
                    }
                ),
                color = sample.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun HelpScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val set = vm.settings.tileSet
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.help), vm::back)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HelpText(R.string.help_1)
            HelpText(R.string.help_2)
            HelpText(R.string.help_3)
            HelpText(R.string.help_example)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                listOf(false, true, false).forEachIndexed { i, blocked ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TileImage(set, sampleFaces(set)[i], Modifier.size(width = 92.dp, height = 120.dp), blocked = blocked)
                        Text(
                            stringResource(if (blocked) R.string.blocked_label else R.string.free_label),
                            color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            HelpText(R.string.help_4)
            HelpText(R.string.help_5)
            HelpText(R.string.help_6)
            HelpText(R.string.help_7)
        }
    }
}

@Composable
private fun HelpText(id: Int) {
    Text(stringResource(id), color = LocalPalette.current.text, fontSize = 24.sp, lineHeight = 32.sp)
}
