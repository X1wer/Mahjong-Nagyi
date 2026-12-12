package hu.ulpifex.mahjong.game

/** A game in progress, as it is kept between two sessions. */
data class SavedGame(val level: Int, val total: Int, val tiles: List<Tile>)

/** A short text form: "1|level|total|id,x,y,z,face;id,x,y,z,face;…". */
object SaveFormat {
    private const val VERSION = "1"

    fun encode(game: SavedGame): String =
        listOf(
            VERSION,
            game.level.toString(),
            game.total.toString(),
            game.tiles.joinToString(";") { t -> "${t.id},${t.slot.x},${t.slot.y},${t.slot.z},${t.face}" },
        ).joinToString("|")

    fun decode(text: String): SavedGame? = runCatching {
        val parts = text.split('|')
        if (parts.size != 4 || parts[0] != VERSION) return null
        val tiles = if (parts[3].isEmpty()) emptyList() else parts[3].split(';').map { item ->
            val v = item.split(',').map { it.toInt() }
            require(v.size == 5)
            Tile(v[0], Slot(v[1], v[2], v[3]), v[4])
        }
        val level = parts[1].toInt()
        require(level >= 1 && tiles.isNotEmpty() && tiles.map { it.id }.distinct().size == tiles.size)
        SavedGame(level, parts[2].toInt(), tiles)
    }.getOrNull()
}
