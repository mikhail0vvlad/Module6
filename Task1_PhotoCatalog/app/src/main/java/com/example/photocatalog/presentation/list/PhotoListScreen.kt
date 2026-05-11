package com.example.photocatalog.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.photocatalog.domain.model.Photo
import com.example.photocatalog.domain.usecase.GetPhotosUseCase
import kotlinx.coroutines.launch

sealed interface PhotoListUiState {
    data object Loading : PhotoListUiState
    data class Success(val photos: List<Photo>) : PhotoListUiState
    data class Error(val message: String) : PhotoListUiState
}

class PhotoListViewModel(
    private val getPhotos: GetPhotosUseCase
) : ViewModel() {
    var state by mutableStateOf<PhotoListUiState>(PhotoListUiState.Loading)
        private set

    init { load() }

    fun load() {
        state = PhotoListUiState.Loading
        viewModelScope.launch {
            state = try {
                PhotoListUiState.Success(getPhotos())
            } catch (t: Throwable) {
                PhotoListUiState.Error(t.message ?: "Unknown error")
            }
        }
    }

    companion object {
        fun factory(getPhotos: GetPhotosUseCase) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PhotoListViewModel(getPhotos) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoListScreen(
    getPhotos: GetPhotosUseCase,
    onPhotoClick: (String) -> Unit
) {
    val vm: PhotoListViewModel = viewModel(factory = PhotoListViewModel.factory(getPhotos))
    Scaffold(
        topBar = { TopAppBar(title = { Text("Фотокаталог") }) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = vm.state) {
                PhotoListUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is PhotoListUiState.Error -> ErrorView(s.message) { vm.load() }
                is PhotoListUiState.Success -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(s.photos, key = { it.id }) { p -> PhotoCard(p, onPhotoClick) }
                }
            }
        }
    }
}

@Composable
private fun PhotoCard(photo: Photo, onClick: (String) -> Unit) {
    Card(onClick = { onClick(photo.id) }) {
        Column {
            AsyncImage(
                model = photo.thumbnailUrl,
                contentDescription = photo.author,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
            Column(Modifier.padding(8.dp)) {
                Text(photo.author, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium)
                Text("${photo.width} × ${photo.height}",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Ошибка: $message", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("Повторить") }
    }
}
