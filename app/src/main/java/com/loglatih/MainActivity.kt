package com.loglatih

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loglatih.ui.navigation.AppRoot
import com.loglatih.ui.theme.LogLatihTheme
import com.loglatih.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val st by vm.state.collectAsState()
            LogLatihTheme(st.settings.tema) { AppRoot(vm, st) }
        }
    }
}
