package hu.ulpifex.mahjong.data

import android.content.Context
import androidx.core.content.edit
import hu.ulpifex.mahjong.game.SaveFormat
import hu.ulpifex.mahjong.game.SavedGame

enum class TileSet { PICTURES, CLASSIC }

enum class Background { GREEN, DARK, LIGHT }

data class Settings(
    val tileSet: TileSet = TileSet.PICTURES,
    /** Tiles that cannot be taken are shown darker. */
    val highlightFree: Boolean = true,
    /** Only a tile on top blocks; the sides do not matter. */
    val easyRules: Boolean = false,
    val background: Background = Background.GREEN,
    val sound: Boolean = true,
    val vibration: Boolean = true,
)

/** Settings, progress and the game in progress, kept in the app's own preferences. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("mahjong", Context.MODE_PRIVATE)

    fun loadSettings(): Settings {
        val defaults = Settings()
        return Settings(
            tileSet = enumOr(prefs.getString(KEY_TILE_SET, null), defaults.tileSet),
            highlightFree = prefs.getBoolean(KEY_HIGHLIGHT, defaults.highlightFree),
            easyRules = prefs.getBoolean(KEY_EASY, defaults.easyRules),
            background = enumOr(prefs.getString(KEY_BACKGROUND, null), defaults.background),
            sound = prefs.getBoolean(KEY_SOUND, defaults.sound),
            vibration = prefs.getBoolean(KEY_VIBRATION, defaults.vibration),
        )
    }

    fun saveSettings(settings: Settings) = prefs.edit {
        putString(KEY_TILE_SET, settings.tileSet.name)
        putBoolean(KEY_HIGHLIGHT, settings.highlightFree)
        putBoolean(KEY_EASY, settings.easyRules)
        putString(KEY_BACKGROUND, settings.background.name)
        putBoolean(KEY_SOUND, settings.sound)
        putBoolean(KEY_VIBRATION, settings.vibration)
    }

    /** The highest level that may be played. */
    var unlocked: Int
        get() = prefs.getInt(KEY_UNLOCKED, 1).coerceAtLeast(1)
        set(value) = prefs.edit { putInt(KEY_UNLOCKED, value) }

    var completed: Set<Int>
        get() = prefs.getString(KEY_COMPLETED, "").orEmpty()
            .split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
        set(value) = prefs.edit { putString(KEY_COMPLETED, value.sorted().joinToString(",")) }

    fun loadGame(): SavedGame? = prefs.getString(KEY_GAME, null)?.let(SaveFormat::decode)

    fun saveGame(game: SavedGame?) = prefs.edit {
        if (game == null) remove(KEY_GAME) else putString(KEY_GAME, SaveFormat.encode(game))
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        const val KEY_TILE_SET = "tileSet"
        const val KEY_HIGHLIGHT = "highlightFree"
        const val KEY_EASY = "easyRules"
        const val KEY_BACKGROUND = "background"
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATION = "vibration"
        const val KEY_UNLOCKED = "unlocked"
        const val KEY_COMPLETED = "completed"
        const val KEY_GAME = "game"
    }
}
