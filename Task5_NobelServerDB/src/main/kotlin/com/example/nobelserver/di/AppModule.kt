package com.example.nobelserver.di

import com.example.nobelserver.data.database.DatabaseFactory
import com.example.nobelserver.data.database.DbConfig
import com.example.nobelserver.data.repository.FavoriteRepositoryImpl
import com.example.nobelserver.data.repository.PrizeRepositoryImpl
import com.example.nobelserver.data.repository.UserRepositoryImpl
import com.example.nobelserver.domain.usecase.AddFavoriteUseCase
import com.example.nobelserver.domain.usecase.AuthenticateUseCase
import com.example.nobelserver.domain.usecase.GetAllPrizesUseCase
import com.example.nobelserver.domain.usecase.GetFavoritesUseCase
import com.example.nobelserver.domain.usecase.GetProfileUseCase
import com.example.nobelserver.domain.usecase.RemoveFavoriteUseCase
import com.example.nobelserver.security.JwtConfig
import com.example.nobelserver.security.JwtSettings
import com.example.nobelserver.security.PasswordHasher
import io.ktor.server.application.*
import kotlinx.coroutines.runBlocking

class AppModule(env: ApplicationEnvironment) {
    init {
        val cfg = DbConfig(
            jdbcUrl = env.config.property("db.jdbcUrl").getString(),
            user = env.config.property("db.user").getString(),
            password = env.config.property("db.password").getString(),
            maxPoolSize = env.config.property("db.maxPoolSize").getString().toInt()
        )
        DatabaseFactory.init(cfg)
    }

    private val userRepo = UserRepositoryImpl()
    private val prizeRepo = PrizeRepositoryImpl()
    private val favoriteRepo = FavoriteRepositoryImpl()

    init {
        runBlocking {
            userRepo.ensureSeed()
            prizeRepo.ensureSeed()
        }
    }

    val jwt = JwtConfig(
        JwtSettings(
            secret = env.config.property("jwt.secret").getString(),
            issuer = env.config.property("jwt.issuer").getString(),
            audience = env.config.property("jwt.audience").getString(),
            realm = env.config.property("jwt.realm").getString(),
            expirationMinutes = env.config.property("jwt.expirationMinutes").getString().toLong()
        )
    )

    val authenticate = AuthenticateUseCase(userRepo) { raw, hash -> PasswordHasher.verify(raw, hash) }
    val getAllPrizes = GetAllPrizesUseCase(prizeRepo)
    val getProfile = GetProfileUseCase(userRepo)
    val getFavorites = GetFavoritesUseCase(favoriteRepo)
    val addFavorite = AddFavoriteUseCase(favoriteRepo)
    val removeFavorite = RemoveFavoriteUseCase(favoriteRepo)
}
