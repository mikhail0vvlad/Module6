package com.example.auth.di

import android.content.Context
import com.example.auth.data.local.TokenStore
import com.example.auth.data.remote.AuthInterceptor
import com.example.auth.data.remote.DummyApi
import com.example.auth.data.repository.AuthRepositoryImpl
import com.example.auth.data.repository.UserRepositoryImpl
import com.example.auth.domain.*
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(appContext: Context) {
    val tokenStore = TokenStore(appContext)

    private val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenStore))
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://dummyjson.com/")
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(DummyApi::class.java)

    val authRepository: AuthRepository = AuthRepositoryImpl(api, tokenStore)
    val userRepository: UserRepository = UserRepositoryImpl(api)

    val loginUseCase = LoginUseCase(authRepository)
    val logoutUseCase = LogoutUseCase(authRepository)
    val getUsersUseCase = GetUsersUseCase(userRepository)
    val getUserByIdUseCase = GetUserByIdUseCase(userRepository)
}
