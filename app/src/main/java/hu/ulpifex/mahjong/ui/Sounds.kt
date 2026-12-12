package hu.ulpifex.mahjong.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import hu.ulpifex.mahjong.R

/** The short sound effects, played through the media volume. */
class Sounds(context: Context) {
    enum class Effect(val resource: Int) {
        TAP(R.raw.tap),
        MATCH(R.raw.match),
        WRONG(R.raw.wrong),
        SHUFFLE(R.raw.shuffle),
        WIN(R.raw.win),
    }

    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = Effect.entries.associateWith { pool.load(context, it.resource, 1) }

    var enabled = true

    fun play(effect: Effect) {
        if (enabled) pool.play(ids.getValue(effect), 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}
