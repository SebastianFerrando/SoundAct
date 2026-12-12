package com.teatro.sonidos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teatro.sonidos.ui.HomeScreen
import com.teatro.sonidos.ui.PlayScreen
import com.teatro.sonidos.ui.TeatroTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TeatroTheme {
                val vm: MainViewModel = viewModel()
                val play = vm.openPlay
                if (play == null) HomeScreen(vm) else PlayScreen(vm, play)
            }
        }
    }
}
