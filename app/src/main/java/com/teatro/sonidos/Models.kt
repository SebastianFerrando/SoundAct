package com.teatro.sonidos

/** Un archivo de audio cargado en una obra. */
data class Sound(
    val id: String,
    val name: String,
    val fileName: String,
    val loop: Boolean = false,
    val volume: Float = 1f,
)

/** Un sonido asociado a un trozo del guion (posiciones dentro del texto completo). */
data class Cue(
    val id: String,
    val soundId: String,
    val start: Int,
    val end: Int,
    val text: String,
    val color: Int = 0,
)

data class Play(
    val id: String,
    val title: String,
    val script: String = "",
    val sounds: List<Sound> = emptyList(),
    val cues: List<Cue> = emptyList(),
)

/**
 * Al reemplazar o editar el guion, busca cada texto marcado en el nuevo guion
 * (la aparición más cercana a su posición anterior). Los que ya no existen se descartan.
 */
fun relocateCues(cues: List<Cue>, newScript: String): List<Cue> = cues.mapNotNull { cue ->
    var best = -1
    var from = newScript.indexOf(cue.text)
    while (from >= 0) {
        if (best < 0 || kotlin.math.abs(from - cue.start) < kotlin.math.abs(best - cue.start)) {
            best = from
        }
        from = newScript.indexOf(cue.text, from + 1)
    }
    if (best < 0) null else cue.copy(start = best, end = best + cue.text.length)
}
