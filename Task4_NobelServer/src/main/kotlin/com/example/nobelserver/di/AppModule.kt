package com.example.nobelserver.di

import com.example.nobelserver.data.InMemoryPrizeRepository
import com.example.nobelserver.data.InMemoryUserRepository
import com.example.nobelserver.domain.usecase.AuthenticateUseCase
import com.example.nobelserver.domain.usecase.GetAllPrizesUseCase
import com.example.nobelserver.domain.usecase.GetLaureatesUseCase
import com.example.nobelserver.domain.usecase.GetPrizeUseCase
import com.example.nobelserver.security.JwtConfig
import com.example.nobelserver.security.JwtSettings
import io.ktor.server.application.*

class AppModule(env: ApplicationEnvironment) {
    private val prizeRepo = InMemoryPrizeRepository()
    private val userRepo = InMemoryUserRepository()

    val jwt = JwtConfig(
        JwtSettings(
            secret = env.config.property("jwt.secret").getString(),
            issuer = env.config.property("jwt.issuer").getString(),
            audience = env.config.property("jwt.audience").getString(),
            realm = env.config.property("jwt.realm").getString(),
            expirationMinutes = env.config.property("jwt.expirationMinutes").getString().toLong()
        )
    )

    val getAllPrizes = GetAllPrizesUseCase(prizeRepo)
    val getPrize = GetPrizeUseCase(prizeRepo)
    val getLaureates = GetLaureatesUseCase(prizeRepo)
    val authenticate = AuthenticateUseCase(userRepo) { raw, hash -> raw == hash }
}
