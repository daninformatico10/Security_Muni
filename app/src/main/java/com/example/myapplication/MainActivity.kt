package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.LoginScreen
import com.example.myapplication.ui.Navegacion
import com.example.myapplication.ui.RegistroScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.LoginViewModel

/**
 * Actividad principal que inicializa la interfaz Jetpack Compose de `Security_Muni`.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                SegurAppApp()
            }
        }
    }
}

/**
 * Grafo de navegación raíz de `Security_Muni` ([NavHost]).
 *
 * Orquesta las transiciones entre [LoginScreen] (`"login"`), [RegistroScreen] (`"registro"`)
 * y el panel principal [Navegacion] (`"casos"`).
 */
@Composable
fun SegurAppApp(
    loginViewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
) {
    val navController = rememberNavController()
    val loginState by loginViewModel.uiState.collectAsState()

    LaunchedEffect(loginState.isLoginSuccessful) {
        if (loginState.isLoginSuccessful) {
            navController.navigate("casos") {
                popUpTo("login") { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (loginState.isLoginSuccessful) "casos" else "login"
    ) {
        composable("login") {
            LoginScreen(
                viewModel = loginViewModel,
                onRegisterClick = { navController.navigate("registro") }
            )
        }
        composable("registro") {
            RegistroScreen(
                onBackToLogin = { navController.popBackStack() }
            )
        }
        composable("casos") {
            Navegacion(
                usuarioActivo = loginState.loggedInUsername,
                onLogout = {
                    loginViewModel.logout()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
