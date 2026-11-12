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
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.library.data.GameRepository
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

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
    private val saveSync: SaveSync,
    private val coordinator: LaunchCoordinator,
    tracker: ImportTracker,
) : ViewModel() {

    val games: StateFlow<List<GameEntity>> =
        repo.games.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<GameEntity>())

    val progress = tracker.state
    val message = MutableStateFlow<String?>(null)

    private val trackerRef = tracker

    fun onFolderPicked(uri: Uri) {
        viewModelScope.launch {
            val n = withContext(Dispatchers.IO) { repo.addRoot(uri) }
            message.value = if (n == 0) "No Ren'Py game found (needs a game/ folder)" else "Found $n game(s)"
        }
    }

    fun import(game: GameEntity) {
        trackerRef.clear(game.id)
        GameImportService.start(ctx, GameImportService.ACTION_IMPORT, game.id)
    }

    fun syncSaves(game: GameEntity) {
        GameImportService.start(ctx, GameImportService.ACTION_SYNC_SAVES, game.id)
        message.value = "Syncing saves to the game folder…"
    }

    fun setRuntime(game: GameEntity, major: Int) {
        viewModelScope.launch { repo.setRuntimeOverride(game.id, major) }
    }

    fun remove(game: GameEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { saveSync.syncBack(game) }
            repo.remove(game.id)
        }
    }

    fun play(game: GameEntity, start: (Intent) -> Unit) {
        viewModelScope.launch {
            try {
                val intent = withContext(Dispatchers.IO) { coordinator.prepare(game) }
                start(intent)
            } catch (e: Exception) {
                message.value = e.message ?: "Cannot start game"
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
