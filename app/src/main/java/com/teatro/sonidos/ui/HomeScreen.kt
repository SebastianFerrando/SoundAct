package com.teatro.sonidos.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.teatro.sonidos.MainViewModel
import com.teatro.sonidos.Play

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MainViewModel) {
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Play?>(null) }
    var deleting by remember { mutableStateOf<Play?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mis obras") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Nueva obra") },
            )
        },
    ) { padding ->
        if (vm.plays.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), Alignment.Center) {
                Text("Aún no tienes obras.\nToca «Nueva obra» para comenzar.", textAlign = TextAlign.Center)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(vm.plays, key = { it.id }) { play ->
                Card(onClick = { vm.open(play.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TheaterComedy, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(play.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${play.sounds.size} sonidos · ${play.cues.size} marcas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { renaming = play }) { Icon(Icons.Default.Edit, "Cambiar título") }
                        IconButton(onClick = { deleting = play }) { Icon(Icons.Default.Delete, "Eliminar obra") }
                    }
                }
            }
        }
    }

    if (creating) {
        TextDialog("Título de la obra", "", "Crear", { creating = false }) { vm.createPlay(it) }
    }
    renaming?.let { play ->
        TextDialog("Cambiar título", play.title, "Guardar", { renaming = null }) { vm.renamePlay(play.id, it) }
    }
    deleting?.let { play ->
        ConfirmDialog(
            "Eliminar «${play.title}»",
            "Se borrarán el guion, los sonidos y las marcas de esta obra.",
            { deleting = null },
        ) { vm.deletePlay(play) }
    }
}
