package com.example.nobelclient.di

import android.content.Context
import com.example.nobelclient.data.local.TokenStore
import com.example.nobelclient.data.remote.NobelServerApi
import com.example.nobelclient.data.repository.AuthRepositoryImpl
import com.example.nobelclient.data.repository.FavoriteRepositoryImpl
import com.example.nobelclient.data.repository.PrizeRepositoryImpl
import com.example.nobelclient.domain.*
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class AppContainer(appContext: Context) {
    companion object {
        // 10.0.2.2 — хост-машина из Android-эмулятора; замените на IP вашего сервера при необходимости
        const val BASE_URL = "http://10.0.2.2:8080"
    }

    val tokenStore = TokenStore(appContext)

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; isLenient = true })
        }
        install(Logging) {
            level = LogLevel.INFO
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 15_000
        }
    }

    private val api = NobelServerApi(client, BASE_URL)

    val authRepository: AuthRepository = AuthRepositoryImpl(api, tokenStore)
    val prizeRepository: PrizeRepository = PrizeRepositoryImpl(api)
    val favoriteRepository: FavoriteRepository = FavoriteRepositoryImpl(api, tokenStore)

    val loginUseCase = LoginUseCase(authRepository)
    val logoutUseCase = LogoutUseCase(authRepository)
    val getPrizesUseCase = GetPrizesUseCase(prizeRepository)
    val getFavoritesUseCase = GetFavoritesUseCase(favoriteRepository)
    val toggleFavoriteUseCase = ToggleFavoriteUseCase(favoriteRepository)
}
