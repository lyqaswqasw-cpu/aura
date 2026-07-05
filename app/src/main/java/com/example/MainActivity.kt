package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.MainAppScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AuthState
import com.example.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val authViewModel: AuthViewModel = viewModel()
        val authState by authViewModel.authState.collectAsState()

        Box(modifier = Modifier.fillMaxSize()) {
          Crossfade(targetState = authState, label = "auth_screen_switch") { state ->
            when (state) {
              is AuthState.Authenticated -> {
                MainAppScreen(
                  currentUser = state.user,
                  authViewModel = authViewModel,
                  modifier = Modifier.fillMaxSize()
                )
              }
              is AuthState.Loading -> {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center
                ) {
                  CircularProgressIndicator(color = ElectricIndigo)
                }
              }
              else -> {
                OnboardingScreen(
                  viewModel = authViewModel,
                  modifier = Modifier.fillMaxSize()
                )
              }
            }
          }
        }
      }
    }
  }
}
