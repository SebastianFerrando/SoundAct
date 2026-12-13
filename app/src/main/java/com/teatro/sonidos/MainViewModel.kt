package com.teatro.sonidos

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = Repository(app)
    val player = AudioPlayer()
    val plays = mutableStateListOf<Play>().apply { addAll(repository.load()) }

    var openPlayId by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    val openPlay: Play? get() = plays.firstOrNull { it.id == openPlayId }

    private fun message(text: String) =
        Toast.makeText(getApplication(), text, Toast.LENGTH_LONG).show()

    private fun persist() {
        try {
            repository.save(plays.toList())
        } catch (e: Exception) {
            message("No se pudo guardar: ${e.message}")
        }
    }

    private fun modify(playId: String, change: (Play) -> Play) {
        val index = plays.indexOfFirst { it.id == playId }
        if (index < 0) return
        plays[index] = change(plays[index])
        persist()
    }

    // ----- Obras -----

    fun createPlay(title: String) {
        val play = Play(newId(), title.trim())
        plays.add(play)
        persist()
        openPlayId = play.id
    }

    fun open(playId: String) {
        openPlayId = playId
    }

    fun close() {
        player.stopAll()
        openPlayId = null
    }

    fun renamePlay(playId: String, title: String) = modify(playId) { it.copy(title = title.trim()) }

    fun deletePlay(play: Play) {
        play.sounds.forEach {
            player.stop(it.id)
            repository.deleteAudio(it)
        }
        plays.removeAll { it.id == play.id }
        persist()
    }

    // ----- Guion -----

    fun setScript(playId: String, script: String) {
        var lost = 0
        modify(playId) {
            val cues = relocateCues(it.cues, script)
            lost = it.cues.size - cues.size
            it.copy(script = script, cues = cues)
        }
        if (lost > 0) message("$lost marca(s) se quitaron porque su texto ya no está en el guion.")
    }

    fun importScript(playId: String, uri: Uri) {
        viewModelScope.launch {
            loading = true
            try {
                val text = withContext(Dispatchers.IO) { ScriptImporter.read(getApplication(), uri) }
                if (text.isBlank()) {
                    message("El archivo no tiene texto. Si es un PDF escaneado, no se puede leer.")
                } else {
                    setScript(playId, text)
                }
            } catch (e: Exception) {
                message("No se pudo cargar el guion: ${e.message}")
            }
            loading = false
        }
    }

    // ----- Sonidos -----

    fun importSounds(playId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            loading = true
            var failed = 0
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    try {
                        repository.importSound(uri)
                    } catch (e: Exception) {
                        failed++
                        null
                    }
                }
            }
            modify(playId) { it.copy(sounds = it.sounds + added) }
            if (failed > 0) message("$failed archivo(s) no se pudieron cargar.")
            loading = false
        }
    }

    fun togglePlayback(sound: Sound) {
        if (!player.toggle(sound, repository.audioFile(sound))) {
            message("No se puede reproducir «${sound.name}».")
        }
    }

    // Sonidos cuya copia al revés se está creando.
    private val preparing = mutableSetOf<String>()

    fun toggleReversed(playId: String, sound: Sound) {
        val file = repository.reversedFile(sound)
        if (player.isPlaying(sound.id, true) || file.exists()) {
            if (!player.toggle(sound, file, reversed = true)) {
                file.delete()
                message("No se puede reproducir «${sound.name}» al revés.")
            }
            return
        }
        if (!preparing.add(sound.id)) return
        viewModelScope.launch {
            loading = true
            try {
                withContext(Dispatchers.IO) { AudioReverser.reverse(repository.audioFile(sound), file) }
                // Mientras se preparaba se pudo eliminar el sonido o salir de la obra.
                val current = openPlay?.takeIf { it.id == playId }?.sounds?.firstOrNull { it.id == sound.id }
                if (current != null) player.toggle(current, file, reversed = true)
            } catch (e: Exception) {
                message("No se pudo invertir «${sound.name}»: ${e.message}")
            } catch (e: OutOfMemoryError) {
                message("No hay memoria suficiente para invertir «${sound.name}».")
            }
            preparing.remove(sound.id)
            loading = false
        }
    }

    /** Cambia el volumen al instante; se guarda al soltar el control con saveVolume(). */
    fun setVolume(playId: String, soundId: String, volume: Float) {
        val index = plays.indexOfFirst { it.id == playId }
        if (index < 0) return
        player.setVolume(soundId, volume)
        plays[index] = plays[index].copy(
            sounds = plays[index].sounds.map { if (it.id == soundId) it.copy(volume = volume) else it }
        )
    }

    fun saveVolume() = persist()

    fun renameSound(playId: String, soundId: String, name: String) = modify(playId) { play ->
        play.copy(sounds = play.sounds.map { if (it.id == soundId) it.copy(name = name.trim()) else it })
    }

    fun setLoop(playId: String, soundId: String, loop: Boolean) {
        player.setLoop(soundId, loop)
        modify(playId) { play ->
            play.copy(sounds = play.sounds.map { if (it.id == soundId) it.copy(loop = loop) else it })
        }
    }

    fun deleteSound(playId: String, sound: Sound) {
        player.stop(sound.id)
        repository.deleteAudio(sound)
        modify(playId) { play ->
            play.copy(
                sounds = play.sounds.filterNot { it.id == sound.id },
                cues = play.cues.filterNot { it.soundId == sound.id },
            )
        }
    }

    // ----- Marcas en el guion -----

    fun addCue(playId: String, soundId: String, start: Int, end: Int, color: Int) = modify(playId) { play ->
        val existing = play.cues.firstOrNull { it.soundId == soundId && it.start == start && it.end == end }
        if (existing != null) {
            // Ya estaba marcado: solo se cambia el color.
            play.copy(cues = play.cues.map { if (it.id == existing.id) it.copy(color = color) else it })
        } else if (start < 0 || end > play.script.length || start >= end) {
            play
        } else {
            val cue = Cue(newId(), soundId, start, end, play.script.substring(start, end), color)
            play.copy(cues = (play.cues + cue).sortedBy { it.start })
        }
    }

    fun setCueColor(playId: String, cueId: String, color: Int) = modify(playId) { play ->
        play.copy(cues = play.cues.map { if (it.id == cueId) it.copy(color = color) else it })
    }

    fun removeCue(playId: String, cueId: String) = modify(playId) { play ->
        play.copy(cues = play.cues.filterNot { it.id == cueId })
    }

    override fun onCleared() {
        player.stopAll()
    }
}
