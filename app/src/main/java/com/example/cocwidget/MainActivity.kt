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
import androidx.compose.runtime.SideEffect
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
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

import androidx.activity.enableEdgeToEdge

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: BuilderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        android.util.Log.d("CocWidgetDebug", "MainActivity: onCreate started")
        setContent {
            // Hoisted Theme State
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) } // Default to System Theme

            CocWidgetTheme(darkTheme = isDarkTheme) {
                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (this@MainActivity).window
                        androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDarkTheme
                        androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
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
                                buildings = viewModel.allBuildings,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}