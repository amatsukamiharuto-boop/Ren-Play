package com.hitoya.renplay.feature.library

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitoya.renplay.core.storage.StorageAccess
import com.hitoya.renplay.feature.launcher.LaunchCoordinator
import com.hitoya.renplay.feature.launcher.LaunchException
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.library.data.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Pesan UI tanpa teks; diterjemahkan ke bahasa terpilih oleh Str.render. */
sealed interface UiMessage {
    data class Found(val n: Int) : UiMessage
    data object NoGame : UiMessage
    data object NeedStorage : UiMessage
    data object BadFolder : UiMessage
    data object FolderMissing : UiMessage
    data object Unsupported7 : UiMessage
    data class Error(val text: String) : UiMessage
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repo: GameRepository,
    private val coordinator: LaunchCoordinator,
) : ViewModel() {

    val games: StateFlow<List<GameEntity>> =
        repo.games.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<GameEntity>())

    val message = MutableStateFlow<UiMessage?>(null)

    /** Folder dari pemilih SAF -> path biasa -> dipindai. Game dimainkan langsung dari sana. */
    fun onFolderPicked(uri: Uri) {
        viewModelScope.launch {
            val root = StorageAccess.uriToPath(uri)
            if (root == null) {
                message.value = UiMessage.BadFolder
                return@launch
            }
            val n = withContext(Dispatchers.IO) { repo.addRoot(root) }
            message.value = if (n == 0) UiMessage.NoGame else UiMessage.Found(n)
        }
    }

    fun setRuntime(game: GameEntity, major: Int) {
        viewModelScope.launch { repo.setRuntimeOverride(game.id, major) }
    }

    fun remove(game: GameEntity) {
        viewModelScope.launch(Dispatchers.IO) { repo.remove(game.id) }
    }

    fun play(game: GameEntity, start: (Intent) -> Unit) {
        viewModelScope.launch {
            try {
                val intent = withContext(Dispatchers.IO) { coordinator.prepare(game) }
                start(intent)
            } catch (e: LaunchException) {
                message.value = when (e.kind) {
                    LaunchException.Kind.NEED_STORAGE -> UiMessage.NeedStorage
                    LaunchException.Kind.FOLDER_MISSING -> UiMessage.FolderMissing
                    LaunchException.Kind.UNSUPPORTED_7 -> UiMessage.Unsupported7
                }
            } catch (e: Exception) {
                message.value = UiMessage.Error(e.message ?: "Error")
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
