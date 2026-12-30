package com.rafay.rafayai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rafay.rafayai.data.SettingsRepository
import com.rafay.rafayai.ui.screens.ChatScreen
import com.rafay.rafayai.ui.screens.SettingsScreen
import com.rafay.rafayai.ui.theme.RafayAITheme
import com.rafay.rafayai.viewmodel.ChatViewModel
import com.rafay.rafayai.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = SettingsRepository(applicationContext)
        setContent {
            RafayAITheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNav(repo)
                }
            }
        }
    }
}

@Composable
fun AppNav(repo: SettingsRepository) {
    val navController = rememberNavController()
    val settingsVm: SettingsViewModel = viewModel(factory = simpleFactory { SettingsViewModel(repo) })
    val chatVm: ChatViewModel = viewModel(factory = simpleFactory { ChatViewModel(repo) })

    NavHost(navController = navController, startDestination = "chat") {
        composable("chat") {
            ChatScreen(
                viewModel = chatVm,
                onOpenSettings = { navController.navigate("settings") }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = settingsVm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

fun <T : ViewModel> simpleFactory(create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }
