package com.example.nobelserver.domain.usecase

import com.example.nobelserver.domain.model.AppUser
import com.example.nobelserver.domain.model.Laureate
import com.example.nobelserver.domain.model.NobelPrize
import com.example.nobelserver.domain.repository.PrizeRepository
import com.example.nobelserver.domain.repository.UserRepository

class GetAllPrizesUseCase(private val repo: PrizeRepository) {
    suspend operator fun invoke(): List<NobelPrize> = repo.all()
}

class GetPrizeUseCase(private val repo: PrizeRepository) {
    suspend operator fun invoke(year: Int, category: String): NobelPrize? =
        repo.byYearAndCategory(year, category)
}

class GetLaureatesUseCase(private val repo: PrizeRepository) {
    suspend operator fun invoke(year: Int, category: String): List<Laureate> =
        repo.laureatesFor(year, category)
}

class AuthenticateUseCase(
    private val users: UserRepository,
    private val verify: (raw: String, hash: String) -> Boolean
) {
    suspend operator fun invoke(username: String, password: String): AppUser? {
        val user = users.findByUsername(username) ?: return null
        return if (verify(password, user.passwordHash)) user else null
    }
}
