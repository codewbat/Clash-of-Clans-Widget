package com.example.cocwidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.cocwidget.ui.AddUpgradeScreen
import com.example.cocwidget.ui.BuilderViewModel
import com.example.cocwidget.ui.MainScreen
import com.example.cocwidget.ui.UpgradeTrackerScreen
import com.example.cocwidget.ui.theme.CocWidgetTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: BuilderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("CocWidgetDebug", "MainActivity: onCreate started")
        setContent {
            // Hoisted Theme State
            var isDarkTheme by remember { mutableStateOf(false) } // Default to Light

            CocWidgetTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    
                    NavHost(navController = navController, startDestination = "main") {
                        composable("main") {
                            android.util.Log.d("CocWidgetDebug", "MainActivity: Composing 'main' route")
                            // Pass theme state and toggle callback
                             UpgradeTrackerScreen(
                                 viewModel = viewModel,
                                 isDarkTheme = isDarkTheme,
                                 onToggleTheme = { isDarkTheme = !isDarkTheme }
                             )
                        }
                        composable("add_upgrade") {
                            AddUpgradeScreen(
                                onAddUpgrade = { upgrade ->
                                    viewModel.addUpgrade(upgrade)
                                    navController.popBackStack()
                                },
                                onImportJson = { json ->
                                    viewModel.importJson(json)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}