package com.hitoya.renplay.feature.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitoya.renplay.core.storage.GameImportService
import com.hitoya.renplay.core.storage.ImportTracker
import com.hitoya.renplay.core.storage.SaveSync
import com.hitoya.renplay.feature.launcher.LaunchCoordinator
import com.hitoya.renplay.feature.launcher.LaunchException
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.library.data.GameRepository
import com.hitoya.renplay.feature.settings.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
    data object Syncing : UiMessage
    data object NeedImport : UiMessage
    data object Unsupported7 : UiMessage
    data class Error(val text: String) : UiMessage
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
    private val saveSync: SaveSync,
    private val coordinator: LaunchCoordinator,
    private val settingsStore: SettingsStore,
    private val tracker: ImportTracker,
) : ViewModel() {

    val games: StateFlow<List<GameEntity>> =
        repo.games.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<GameEntity>())

    val progress = tracker.state
    val message = MutableStateFlow<UiMessage?>(null)

    fun onFolderPicked(uri: Uri) {
        viewModelScope.launch {
            val n = withContext(Dispatchers.IO) { repo.addRoot(uri) }
            message.value = if (n == 0) UiMessage.NoGame else UiMessage.Found(n)
        }
    }

    fun import(game: GameEntity) {
        tracker.clear(game.id)
        GameImportService.start(ctx, GameImportService.ACTION_IMPORT, game.id)
    }

    fun syncSaves(game: GameEntity) {
        GameImportService.start(ctx, GameImportService.ACTION_SYNC_SAVES, game.id)
        message.value = UiMessage.Syncing
    }

    fun setRuntime(game: GameEntity, major: Int) {
        viewModelScope.launch { repo.setRuntimeOverride(game.id, major) }
    }

    fun remove(game: GameEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (settingsStore.settings.value.saveSync) runCatching { saveSync.syncBack(game) }
            repo.remove(game.id)
        }
    }

    fun play(game: GameEntity, start: (Intent) -> Unit) {
        viewModelScope.launch {
            try {
                val intent = withContext(Dispatchers.IO) { coordinator.prepare(game) }
                start(intent)
            } catch (e: LaunchException) {
                message.value = when (e.kind) {
                    LaunchException.Kind.NEED_IMPORT -> UiMessage.NeedImport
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
