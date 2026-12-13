package com.teatro.sonidos.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.teatro.sonidos.MainViewModel
import com.teatro.sonidos.Play
import com.teatro.sonidos.Sound
import kotlin.math.roundToInt

@Composable
fun SoundsTab(vm: MainViewModel, play: Play, onAddSounds: () -> Unit, onGoTo: (Int) -> Unit) {
    var inOrder by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Sound?>(null) }
    var deleting by remember { mutableStateOf<Sound?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !inOrder, onClick = { inOrder = false }, label = { Text("Todos") })
            FilterChip(selected = inOrder, onClick = { inOrder = true }, label = { Text("Orden de la obra") })
            Spacer(Modifier.weight(1f))
            Button(onClick = onAddSounds) {
                Icon(Icons.Default.Add, null)
                Text("Audio")
            }
        }

        if (inOrder) {
            if (play.cues.isEmpty()) Text("Todavía no hay sonidos marcados en el guion.", Modifier.padding(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(play.cues, key = { _, cue -> cue.id }) { index, cue ->
                    val sound = play.sounds.firstOrNull { it.id == cue.soundId }
                    if (sound != null) {
                        Card(onClick = { onGoTo(cue.start) }, modifier = Modifier.fillMaxWidth()) {
                            ListItem(
                                headlineContent = { Text("${index + 1}. ${sound.name}") },
                                supportingContent = { Text("«${cue.text}»", maxLines = 2) },
                                trailingContent = {
                                    Row {
                                        ReverseButton(vm, play.id, sound)
                                        PlayButton(vm, sound)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        } else {
            if (play.sounds.isEmpty()) Text("Carga tus efectos con el botón «Audio».", Modifier.padding(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(play.sounds, key = { it.id }) { sound ->
                    val cues = play.cues.filter { it.soundId == sound.id }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlayButton(vm, sound)
                                Text(
                                    sound.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                )
                                IconToggleButton(
                                    checked = sound.loop,
                                    onCheckedChange = { vm.setLoop(play.id, sound.id, it) },
                                ) { Icon(Icons.Default.Loop, "Repetir en bucle") }
                                IconButton(onClick = { renaming = sound }) { Icon(Icons.Default.Edit, "Renombrar") }
                                IconButton(onClick = { deleting = sound }) { Icon(Icons.Default.Delete, "Eliminar") }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    "Volumen",
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                                Slider(
                                    value = sound.volume,
                                    onValueChange = { vm.setVolume(play.id, sound.id, it) },
                                    onValueChangeFinished = { vm.saveVolume() },
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "${(sound.volume * 100).roundToInt()}%",
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(52.dp),
                                )
                            }
                            ReverseButton(vm, play.id, sound)
                            if (cues.isEmpty()) {
                                Text(
                                    "Sin usar en el guion",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            }
                            cues.forEach { cue ->
                                TextButton(onClick = { onGoTo(cue.start) }) {
                                    Text("Ir a «${cue.text.take(60)}»", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renaming?.let { sound ->
        TextDialog("Nombre del sonido", sound.name, "Guardar", { renaming = null }) {
            vm.renameSound(play.id, sound.id, it)
        }
    }
    deleting?.let { sound ->
        ConfirmDialog(
            "Eliminar «${sound.name}»",
            "También se quitarán sus marcas en el guion.",
            { deleting = null },
        ) { vm.deleteSound(play.id, sound) }
    }
}

@Composable
private fun ReverseButton(vm: MainViewModel, playId: String, sound: Sound) {
    val playing = vm.player.isPlaying(sound.id, reversed = true)
    TextButton(onClick = { vm.toggleReversed(playId, sound) }) {
        Icon(if (playing) Icons.Default.Stop else Icons.Default.FastRewind, null)
        Text(if (playing) " Detener" else " Al revés")
    }
}

@Composable
private fun PlayButton(vm: MainViewModel, sound: Sound) {
    val playing = vm.player.isPlaying(sound.id)
    FilledTonalIconButton(onClick = { vm.togglePlayback(sound) }) {
        Icon(
            if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
            if (playing) "Detener" else "Reproducir",
        )
    }
}
