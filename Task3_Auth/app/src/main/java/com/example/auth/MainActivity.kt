package com.example.auth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.presentation.login.LoginScreen
import com.example.auth.presentation.users.UserDetailScreen
import com.example.auth.presentation.users.UsersListScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val c = (application as AuthApp).container
        val startToken = runBlocking { c.tokenStore.tokenFlow.first() }
        val start = if (startToken.isNullOrBlank()) "login" else "users"

        setContent {
            MaterialTheme {
                Surface {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = start) {
                        composable("login") {
                            LoginScreen(
                                loginUseCase = c.loginUseCase,
                                onLoggedIn = {
                                    nav.navigate("users") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("users") {
                            UsersListScreen(
                                getUsers = c.getUsersUseCase,
                                onUserClick = { id -> nav.navigate("user/$id") }
                            )
                        }
                        composable("user/{id}") { entry ->
                            val id = entry.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                            UserDetailScreen(
                                id = id,
                                getById = c.getUserByIdUseCase,
                                logoutUseCase = c.logoutUseCase,
                                onBack = { nav.popBackStack() },
                                onLoggedOut = {
                                    nav.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
