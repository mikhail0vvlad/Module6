package com.example.photocatalog.di

import com.example.photocatalog.data.remote.PicsumApi
import com.example.photocatalog.data.repository.PhotoRepositoryImpl
import com.example.photocatalog.domain.repository.PhotoRepository
import com.example.photocatalog.domain.usecase.GetPhotosUseCase
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer {
    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://picsum.photos/")
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api: PicsumApi = retrofit.create(PicsumApi::class.java)

    val photoRepository: PhotoRepository = PhotoRepositoryImpl(api)
    val getPhotosUseCase: GetPhotosUseCase = GetPhotosUseCase(photoRepository)
}
