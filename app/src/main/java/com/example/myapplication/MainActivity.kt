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
import com.example.myapplication.ui.CasosScreen
import com.example.myapplication.ui.LoginScreen
import com.example.myapplication.ui.UsuarioFormScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.viewmodel.LoginViewModel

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
 * Flujo principal de la aplicación SegurApp con controlador de navegación [NavHost]:
 * Gestiona la navegación entre [LoginScreen], [UsuarioFormScreen] y [CasosScreen].
 */
@Composable
fun SegurAppApp(
    loginViewModel: LoginViewModel = viewModel()
) {
    val navController = rememberNavController()
    val loginState by loginViewModel.uiState.collectAsState()

    // Sincroniza el estado de autenticación con la pila de navegación de NavHost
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
            UsuarioFormScreen(
                onBackToLogin = { navController.popBackStack() }
            )
        }
        composable("casos") {
            CasosScreen(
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
