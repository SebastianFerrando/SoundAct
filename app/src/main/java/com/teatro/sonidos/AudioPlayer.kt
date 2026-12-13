package com.teatro.sonidos

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.mutableStateMapOf
import java.io.File

/** Permite varios sonidos a la vez (por ejemplo, lluvia de fondo y un trueno). */
class AudioPlayer {
    private val players = mutableStateMapOf<String, MediaPlayer>()

    private fun key(soundId: String, reversed: Boolean) = if (reversed) "$soundId:reves" else soundId

    fun isPlaying(soundId: String, reversed: Boolean = false) =
        players.containsKey(key(soundId, reversed))

    val anyPlaying: Boolean get() = players.isNotEmpty()

    /** Reproduce, o detiene si ya estaba sonando. Devuelve false si el archivo falla. */
    fun toggle(sound: Sound, file: File, reversed: Boolean = false): Boolean {
        val key = key(sound.id, reversed)
        if (players.containsKey(key)) {
            release(key)
            return true
        }
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.isLooping = sound.loop
            player.setVolume(sound.volume, sound.volume)
            player.setOnCompletionListener { release(key) }
            player.setOnErrorListener { _, _, _ -> release(key); true }
            player.prepare()
            player.start()
            players[key] = player
            true
        } catch (e: Exception) {
            player.release()
            false
        }
    }

    fun setLoop(soundId: String, loop: Boolean) {
        players[key(soundId, false)]?.isLooping = loop
        players[key(soundId, true)]?.isLooping = loop
    }

    fun setVolume(soundId: String, volume: Float) {
        players[key(soundId, false)]?.setVolume(volume, volume)
        players[key(soundId, true)]?.setVolume(volume, volume)
    }

    private fun release(key: String) {
        players.remove(key)?.release()
    }

    /** Detiene el sonido, tanto normal como al revés. */
    fun stop(soundId: String) {
        release(key(soundId, false))
        release(key(soundId, true))
    }

    fun stopAll() {
        players.keys.toList().forEach { release(it) }
    }
}
