package com.wordbeautiful.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wordbeautiful.app.ui.screens.AuthScreen
import com.wordbeautiful.app.ui.screens.HomeScreen
import com.wordbeautiful.app.ui.screens.EditorScreen
import com.wordbeautiful.app.ui.theme.WordBeautifulTheme
import com.wordbeautiful.app.ui.components.GradientBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WordBeautifulTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GradientBackground {
                        AppNav()
                    }
                }
            }
        }
    }
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "auth") {
        composable("auth") { AuthScreen(nav) }
        composable("home") { HomeScreen(nav) }
        composable("editor/{docId}") { backStack ->
            val docId = backStack.arguments?.getString("docId") ?: "new"
            EditorScreen(nav, docId)
        }
    }
}