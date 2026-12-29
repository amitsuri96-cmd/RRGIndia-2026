package com.rrgindia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rrgindia.app.ui.RrgViewModel
import com.rrgindia.app.ui.screens.RrgMainScreen
import com.rrgindia.app.ui.theme.RrgIndiaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RrgViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            RrgIndiaTheme(darkTheme = state.darkMode) {
                RrgMainScreen(viewModel = viewModel)
            }
        }
    }
}
