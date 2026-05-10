package com.example.photocatalog.data.repository

import com.example.photocatalog.data.remote.PhotoDto
import com.example.photocatalog.data.remote.PicsumApi
import com.example.photocatalog.domain.model.Photo
import com.example.photocatalog.domain.repository.PhotoRepository

private fun PhotoDto.toDomain() = Photo(
    id = id, author = author, width = width, height = height,
    url = url, downloadUrl = downloadUrl
)

class PhotoRepositoryImpl(private val api: PicsumApi) : PhotoRepository {
    @Volatile private var cache: List<Photo> = emptyList()

    override suspend fun getPhotos(): List<Photo> {
        val photos = api.getPhotos().map { it.toDomain() }
        cache = photos
        return photos
    }

    override suspend fun getPhotoById(id: String): Photo? =
        cache.firstOrNull { it.id == id } ?: getPhotos().firstOrNull { it.id == id }
}
