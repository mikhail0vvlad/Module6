package com.example.nobelserver.domain.repository

import com.example.nobelserver.domain.model.AppUser
import com.example.nobelserver.domain.model.Laureate
import com.example.nobelserver.domain.model.NobelPrize

interface PrizeRepository {
    suspend fun all(): List<NobelPrize>
    suspend fun byYearAndCategory(year: Int, category: String): NobelPrize?
    suspend fun laureatesFor(year: Int, category: String): List<Laureate>
}

interface UserRepository {
    suspend fun findByUsername(username: String): AppUser?
}
