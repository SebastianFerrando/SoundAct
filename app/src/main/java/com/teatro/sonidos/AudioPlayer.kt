package com.teatro.sonidos

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.mutableStateMapOf
import java.io.File

/** Permite varios sonidos a la vez (por ejemplo, lluvia de fondo y un trueno). */
class AudioPlayer {
    private val players = mutableStateMapOf<String, MediaPlayer>()

    fun isPlaying(soundId: String) = players.containsKey(soundId)

    val anyPlaying: Boolean get() = players.isNotEmpty()

    /** Reproduce, o detiene si ya estaba sonando. Devuelve false si el archivo falla. */
    fun toggle(sound: Sound, file: File): Boolean {
        if (isPlaying(sound.id)) {
            stop(sound.id)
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
            player.setOnCompletionListener { stop(sound.id) }
            player.setOnErrorListener { _, _, _ -> stop(sound.id); true }
            player.prepare()
            player.start()
            players[sound.id] = player
            true
        } catch (e: Exception) {
            player.release()
            false
        }
    }

    fun setLoop(soundId: String, loop: Boolean) {
        players[soundId]?.isLooping = loop
    }

    fun stop(soundId: String) {
        players.remove(soundId)?.release()
    }

    fun stopAll() {
        players.keys.toList().forEach { stop(it) }
    }
}
