package com.teatro.sonidos.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teatro.sonidos.*

// ===== COLORES DE RESALTADO =====
// Para cambiar un color edita el número que va después de 0xFF.
// Agrega los nuevos al final, para no alterar las marcas ya guardadas.
private val MarkColors = listOf(
    Color(0xFF6B5A14), // Amarillo
    Color(0xFF285436), // Verde
    Color(0xFF1F4A73), // Azul
    Color(0xFF6E2F4E), // Rosado
    Color(0xFF4A3670), // Morado
    Color(0xFF7A3D17), // Naranja
)

private fun markColor(index: Int) = MarkColors.getOrElse(index) { MarkColors.first() }

/** Fila de círculos para elegir color; el elegido tiene borde claro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPicker(current: Int, onPick: (Int) -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkColors.forEachIndexed { index, color ->
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (index == current) 3.dp else 1.dp,
                        color = if (index == current) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                    .clickable { onPick(index) }
            )
        }
    }
}

/** Una línea del guion y su posición dentro del texto completo. */
private data class Line(val start: Int, val text: String) {
    val end get() = start + text.length
}

private fun splitLines(script: String): List<Line> {
    var offset = 0
    return script.split('\n').map { text ->
        Line(offset, text).also { offset += text.length + 1 }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptTab(
    vm: MainViewModel,
    play: Play,
    onAddSounds: () -> Unit,
    jumpTo: Int?,
    onJumped: () -> Unit,
) {
    val lines = remember(play.script) { splitLines(play.script) }
    val listState = rememberLazyListState()
    var fontSize by remember { mutableIntStateOf(18) }
    var editing by remember { mutableStateOf(false) }
    // Último color usado.
    var markIndex by remember { mutableIntStateOf(0) }
    // Texto marcado con el dedo: (inicio, fin) dentro del guion completo.
    var selected by remember(play.script) { mutableStateOf<TextRange?>(null) }
    // Rango para el que está abierto el menú de sonidos.
    var menuFor by remember(play.script) { mutableStateOf<TextRange?>(null) }

    val pickScript = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importScript(play.id, uri)
    }
    val loadScript = {
        pickScript.launch(
            arrayOf(
                "text/plain",
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            )
        )
    }

    LaunchedEffect(jumpTo, lines) {
        if (jumpTo != null) {
            val index = lines.indexOfLast { it.start <= jumpTo }
            if (index >= 0) listState.scrollToItem(index)
            onJumped()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = loadScript) {
                Icon(Icons.Default.UploadFile, null)
                Text(if (play.script.isEmpty()) " Cargar guion" else " Cambiar")
            }
            TextButton(onClick = { editing = true }) {
                Icon(Icons.Default.Edit, null)
                Text(if (play.script.isEmpty()) " Escribir o pegar" else " Editar")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { if (fontSize > 12) fontSize -= 2 }) {
                Icon(Icons.Default.TextDecrease, "Letra más pequeña")
            }
            IconButton(onClick = { if (fontSize < 32) fontSize += 2 }) {
                Icon(Icons.Default.TextIncrease, "Letra más grande")
            }
        }

        if (play.script.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
                Text("Carga el guion (TXT, Word .docx o PDF) o pega el texto.")
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (play.script.isNotEmpty()) {
                itemsIndexed(lines) { _, line ->
                    if (line.text.isBlank()) {
                        Spacer(Modifier.height(12.dp))
                    } else {
                        ScriptLine(
                            vm = vm,
                            play = play,
                            line = line,
                            fontSize = fontSize,
                            selected = selected,
                            onSelect = { selected = it },
                            onAddToLine = { menuFor = TextRange(line.start, line.end) },
                        )
                    }
                }
            }
        }

        selected?.let { range ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "«${play.script.substring(range.min, range.max)}»",
                        maxLines = 2,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Button(onClick = { menuFor = range }) {
                        Icon(Icons.Default.MusicNote, null)
                        Text("Asociar sonido")
                    }
                }
            }
        }
    }

    menuFor?.let { range ->
        ModalBottomSheet(onDismissRequest = { menuFor = null }) {
            Text(
                "Color y sonido",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            ColorPicker(markIndex) { markIndex = it }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                itemsIndexed(play.sounds) { _, sound ->
                    ListItem(
                        headlineContent = { Text(sound.name) },
                        leadingContent = {
                            IconButton(onClick = { vm.togglePlayback(sound) }) {
                                Icon(
                                    if (vm.player.isPlaying(sound.id)) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    "Escuchar",
                                )
                            }
                        },
                        trailingContent = {
                            FilledTonalButton(onClick = {
                                vm.addCue(play.id, sound.id, range.min, range.max, markIndex)
                                vm.player.stop(sound.id)
                                menuFor = null
                                selected = null
                            }) { Text("Elegir") }
                        },
                    )
                }
            }
            TextButton(onClick = onAddSounds, modifier = Modifier.padding(12.dp)) {
                Icon(Icons.Default.Add, null)
                Text(" Cargar audio nuevo")
            }
        }
    }

    if (editing) {
        TextDialog("Guion", play.script, "Guardar", { editing = false }, multiline = true) {
            vm.setScript(play.id, ScriptImporter.clean(it))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptLine(
    vm: MainViewModel,
    play: Play,
    line: Line,
    fontSize: Int,
    selected: TextRange?,
    onSelect: (TextRange?) -> Unit,
    onAddToLine: () -> Unit,
) {
    // Marcas que tocan esta línea; el botón se muestra solo en la línea donde empiezan.
    val touching = play.cues.filter { it.start < line.end && it.end > line.start }
    val startingHere = play.cues.filter { it.start >= line.start && it.start <= line.end }
    val mine = selected?.takeIf { it.min >= line.start && it.max <= line.end }
    val highlightText = MaterialTheme.colorScheme.onSurface
    // Marca cuyo menú de color está abierto.
    var coloring by remember { mutableStateOf<String?>(null) }

    val marks = VisualTransformation { original ->
        val builder = AnnotatedString.Builder(original)
        touching.forEach { cue ->
            val from = (cue.start - line.start).coerceIn(0, original.length)
            val to = (cue.end - line.start).coerceIn(0, original.length)
            builder.addStyle(SpanStyle(background = markColor(cue.color), color = highlightText), from, to)
        }
        TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            BasicTextField(
                value = TextFieldValue(
                    text = line.text,
                    selection = mine?.let { TextRange(it.start - line.start, it.end - line.start) }
                        ?: TextRange.Zero,
                ),
                onValueChange = { value ->
                    val range = value.selection
                    if (!range.collapsed) {
                        onSelect(TextRange(line.start + range.min, line.start + range.max))
                    } else if (mine != null) {
                        onSelect(null)
                    }
                },
                readOnly = true,
                visualTransformation = marks,
                cursorBrush = SolidColor(Color.Transparent),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 1.5f).sp,
                ),
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            )
            IconButton(onClick = onAddToLine) {
                Icon(
                    Icons.Default.MusicNote,
                    "Asociar sonido a esta línea",
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
        if (startingHere.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                startingHere.forEach { cue ->
                    val sound = play.sounds.firstOrNull { it.id == cue.soundId } ?: return@forEach
                    val playing = vm.player.isPlaying(sound.id)
                    InputChip(
                        selected = playing,
                        onClick = { vm.togglePlayback(sound) },
                        label = { Text(sound.name) },
                        leadingIcon = { Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box {
                                    // Círculo con el color actual: tócalo para cambiarlo.
                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(markColor(cue.color))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            .clickable { coloring = cue.id }
                                    )
                                    DropdownMenu(
                                        expanded = coloring == cue.id,
                                        onDismissRequest = { coloring = null },
                                    ) {
                                        Box(Modifier.width(196.dp)) {
                                            ColorPicker(cue.color) {
                                                vm.setCueColor(play.id, cue.id, it)
                                                coloring = null
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = { vm.removeCue(play.id, cue.id) },
                                    modifier = Modifier.size(24.dp),
                                ) { Icon(Icons.Default.Close, "Quitar marca") }
                            }
                        },
                    )
                }
            }
        }
    }
}
