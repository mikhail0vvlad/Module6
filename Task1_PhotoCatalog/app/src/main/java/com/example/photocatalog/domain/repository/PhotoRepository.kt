package com.example.photocatalog.domain.repository

import com.example.photocatalog.domain.model.Photo

interface PhotoRepository {
    suspend fun getPhotos(): List<Photo>
    suspend fun getPhotoById(id: String): Photo?
}
