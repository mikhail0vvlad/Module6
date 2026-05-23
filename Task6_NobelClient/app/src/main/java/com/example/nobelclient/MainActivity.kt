package com.example.nobelclient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.nobelclient.di.AppContainer
import com.example.nobelclient.domain.Prize
import com.example.nobelclient.presentation.login.LoginScreen
import com.example.nobelclient.presentation.prizes.PrizeDetailScreen
import com.example.nobelclient.presentation.prizes.PrizesListScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as NobelClientApp).container
        val initialToken = runBlocking { container.tokenStore.tokenFlow.first() }
        val startDestination = if (initialToken.isNullOrBlank()) Routes.LOGIN else Routes.PRIZES
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NobelNavGraph(container = container, startDestination = startDestination)
                }
            }
        }
    }
}

object Routes {
    const val LOGIN = "login"
    const val PRIZES = "prizes"
    const val DETAIL = "detail"
}

@Composable
private fun NobelNavGraph(container: AppContainer, startDestination: String) {
    val navController = rememberNavController()
    val selectedPrize = remember { mutableStateOf<Prize?>(null) }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                loginUseCase = container.loginUseCase,
                onLoggedIn = {
                    navController.navigate(Routes.PRIZES) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.PRIZES) {
            PrizesListScreen(
                getPrizes = container.getPrizesUseCase,
                getFavorites = container.getFavoritesUseCase,
                toggleFavorite = container.toggleFavoriteUseCase,
                logout = container.logoutUseCase,
                onPrizeClick = { prize ->
                    selectedPrize.value = prize
                    navController.navigate(Routes.DETAIL)
                },
                onLoggedOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.PRIZES) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.DETAIL) {
            val prize = selectedPrize.value
            if (prize == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                PrizeDetailScreen(prize = prize, onBack = { navController.popBackStack() })
            }
        }
    }
}
