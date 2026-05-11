package com.example.photocatalog.presentation.detail

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.photocatalog.domain.model.Photo
import com.example.photocatalog.domain.repository.PhotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

sealed interface PhotoDetailUiState {
    data object Loading : PhotoDetailUiState
    data class Success(val photo: Photo) : PhotoDetailUiState
    data class Error(val message: String) : PhotoDetailUiState
}

class PhotoDetailViewModel(
    private val repo: PhotoRepository,
    private val photoId: String
) : ViewModel() {
    var state by mutableStateOf<PhotoDetailUiState>(PhotoDetailUiState.Loading)
        private set

    init { load() }

    fun load() {
        state = PhotoDetailUiState.Loading
        viewModelScope.launch {
            state = try {
                val p = repo.getPhotoById(photoId) ?: error("Not found")
                PhotoDetailUiState.Success(p)
            } catch (t: Throwable) {
                PhotoDetailUiState.Error(t.message ?: "Unknown error")
            }
        }
    }

    companion object {
        fun factory(repo: PhotoRepository, photoId: String) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PhotoDetailViewModel(repo, photoId) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailScreen(
    photoId: String,
    repo: PhotoRepository,
    onBack: () -> Unit
) {
    val vm: PhotoDetailViewModel = viewModel(
        factory = PhotoDetailViewModel.factory(repo, photoId),
        key = "detail_$photoId"
    )
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingUrl by remember { mutableStateOf<String?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri: Uri? ->
        val url = pendingUrl ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    ctx.contentResolver.openOutputStream(uri).use { out ->
                        URL(url).openStream().use { input ->
                            input.copyTo(out!!)
                        }
                    }
                }
                Toast.makeText(ctx, "Сохранено", Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                Toast.makeText(ctx, "Ошибка: ${t.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Детали") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = vm.state) {
                PhotoDetailUiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                is PhotoDetailUiState.Error -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ошибка: ${s.message}")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.load() }) { Text("Повторить") }
                }
                is PhotoDetailUiState.Success -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    AsyncImage(
                        model = s.photo.downloadUrl,
                        contentDescription = s.photo.author,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Автор: ${s.photo.author}", style = MaterialTheme.typography.titleMedium)
                    Text("Размер: ${s.photo.width} × ${s.photo.height}")
                    Text("URL: ${s.photo.url}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            pendingUrl = s.photo.downloadUrl
                            createDoc.launch("photo_${s.photo.id}.jpg")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Скачать фото") }
                }
            }
        }
    }
}
