package com.hitoya.renplay.feature.library

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hitoya.renplay.core.storage.ImportProgress
import com.hitoya.renplay.core.storage.rememberFolderPicker
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.ui.theme.Neon

@Composable
fun LibraryScreen(vm: LibraryViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val games by vm.games.collectAsState()
    val progress by vm.progress.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val pickFolder = rememberFolderPicker { vm.onFolderPicked(it) }
    var toRemove by remember { mutableStateOf<GameEntity?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = pickFolder,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add folder") },
                containerColor = Neon.Cyan,
                contentColor = androidx.compose.ui.graphics.Color.Black,
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            Text("REN'PLAY", color = Neon.Cyan, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("by HiToYa Interactive", color = Neon.Dim, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))

            if (games.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No games yet.\nTap “Add folder” and pick a folder that contains your Ren'Py game(s).",
                        color = Neon.Dim,
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
                    items(games, key = { it.id }) { g ->
                        GameCard(
                            game = g,
                            progress = progress[g.id],
                            onPlay = { vm.play(g) { intent -> ctx.startActivity(intent) } },
                            onImport = { vm.import(g) },
                            onSync = { vm.syncSaves(g) },
                            onRuntime = { vm.setRuntime(g, it) },
                            onRemove = { toRemove = g },
                        )
                    }
                }
            }
        }
    }

    toRemove?.let { g ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove “${g.title}”?") },
            text = {
                Text(
                    "The local working copy is deleted after your saves are mirrored to " +
                        "<your game folder>/game/saves. The original folder is not touched otherwise.",
                )
            },
            confirmButton = { TextButton(onClick = { vm.remove(g); toRemove = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun GameCard(
    game: GameEntity,
    progress: ImportProgress?,
    onPlay: () -> Unit,
    onImport: () -> Unit,
    onSync: () -> Unit,
    onRuntime: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val thumb = remember(game.thumbPath) { game.thumbPath?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }

    Card(
        colors = CardDefaults.cardColors(containerColor = Neon.Surface),
        border = BorderStroke(1.dp, Neon.Outline),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(Neon.SurfaceHi)) {
                    if (thumb != null) Image(bitmap = thumb, contentDescription = null, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(game.title, color = Neon.Text, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    val sub = buildString {
                        game.version?.let { append("v$it  •  ") }
                        append(if (game.workDir == null) "Not imported" else "Ren'Py ${game.effectiveMajor}.x")
                        if (game.runtimeOverride != 0) append(" (manual)")
                    }
                    Text(sub, color = Neon.Dim, fontSize = 12.sp)
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = Neon.Dim) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Runtime: auto") }, onClick = { menu = false; onRuntime(0) })
                        DropdownMenuItem(text = { Text("Runtime: Ren'Py 7.x") }, onClick = { menu = false; onRuntime(7) })
                        DropdownMenuItem(text = { Text("Runtime: Ren'Py 8.x") }, onClick = { menu = false; onRuntime(8) })
                        if (game.workDir != null) {
                            DropdownMenuItem(text = { Text("Sync saves now") }, onClick = { menu = false; onSync() })
                        }
                        DropdownMenuItem(text = { Text("Remove") }, onClick = { menu = false; onRemove() })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            when {
                progress != null && progress.error != null -> {
                    Text(progress.error, color = Neon.Magenta, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onImport) { Text("Retry import") }
                }
                progress != null -> {
                    LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth(), color = Neon.Cyan)
                    Spacer(Modifier.height(4.dp))
                    Text("${progress.currentFile}  (${progress.copiedBytes / 1_000_000} / ${progress.totalBytes / 1_000_000} MB)", color = Neon.Dim, fontSize = 11.sp, maxLines = 1)
                }
                game.workDir == null -> Button(onClick = onImport) { Text("Import to play") }
                else -> Button(onClick = onPlay) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play")
                }
            }
        }
    }
}
