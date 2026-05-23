package com.example.nobelclient.data.repository

import com.example.nobelclient.data.local.TokenStore
import com.example.nobelclient.data.remote.LaureateDto
import com.example.nobelclient.data.remote.NobelServerApi
import com.example.nobelclient.data.remote.PrizeDto
import com.example.nobelclient.domain.AuthRepository
import com.example.nobelclient.domain.FavoriteRepository
import com.example.nobelclient.domain.Laureate
import com.example.nobelclient.domain.Prize
import com.example.nobelclient.domain.PrizeRepository
import kotlinx.coroutines.flow.Flow

internal fun LaureateDto.toDomain() = Laureate(id, fullName, portion, motivation, portraitUrl)

internal fun PrizeDto.toDomain() = Prize(
    id, awardYear, category, fullName, motivation, detailLink,
    laureates.map { it.toDomain() }
)

class AuthRepositoryImpl(
    private val api: NobelServerApi,
    private val store: TokenStore
) : AuthRepository {
    override val tokenFlow: Flow<String?> = store.tokenFlow

    override suspend fun login(username: String, password: String) {
        val resp = api.login(username, password)
        store.saveToken(resp.token)
    }

    override suspend fun logout() = store.clear()
}

class PrizeRepositoryImpl(private val api: NobelServerApi) : PrizeRepository {
    override suspend fun getPrizes(): List<Prize> = api.getPrizes().map { it.toDomain() }
}

class FavoriteRepositoryImpl(
    private val api: NobelServerApi,
    private val store: TokenStore
) : FavoriteRepository {
    private suspend fun token(): String = store.getToken() ?: error("No token")

    override suspend fun getFavorites(): List<Prize> =
        api.getFavorites(token()).map { it.toDomain() }

    override suspend fun add(prizeId: Int) { api.addFavorite(token(), prizeId) }
    override suspend fun remove(prizeId: Int) { api.removeFavorite(token(), prizeId) }
}
