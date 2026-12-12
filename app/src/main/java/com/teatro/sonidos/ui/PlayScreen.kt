package com.teatro.sonidos.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.teatro.sonidos.MainViewModel
import com.teatro.sonidos.Play

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(vm: MainViewModel, play: Play) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var jumpTo by remember { mutableStateOf<Int?>(null) }

    BackHandler { vm.close() }

    // La pantalla no se apaga mientras la obra está abierta (útil durante la función).
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val pickSounds = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        vm.importSounds(play.id, it)
    }
    val addSounds = { pickSounds.launch(arrayOf("audio/*")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(play.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { vm.close() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    if (vm.player.anyPlaying) {
                        FilledTonalButton(onClick = { vm.player.stopAll() }, Modifier.padding(end = 8.dp)) {
                            Icon(Icons.Default.Stop, null)
                            Text("Detener todo")
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) },
                    label = { Text("Guion") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.LibraryMusic, null) },
                    label = { Text("Sonidos") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (tab == 0) {
                ScriptTab(vm, play, addSounds, jumpTo) { jumpTo = null }
            } else {
                SoundsTab(vm, play, addSounds) { offset -> jumpTo = offset; tab = 0 }
            }
        }
    }
}
