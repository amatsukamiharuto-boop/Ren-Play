package com.hitoya.renplay.feature.library

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.onboarding.Tip
import com.hitoya.renplay.ui.i18n.LocalOnb
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.i18n.Str
import com.hitoya.renplay.ui.theme.Neon
import java.io.File

/** Tab Pustaka. FAB "Tambah folder" dan snackbar dipasang oleh AppRoot. */
@Composable
fun LibraryScreen(vm: LibraryViewModel) {
    val ctx = LocalContext.current
    val s = LocalStr.current
    val games by vm.games.collectAsState()
    var toRemove by remember { mutableStateOf<GameEntity?>(null) }
    // Ikon bisa muncul setelah game dijalankan (diekspor hook): muat ulang saat kembali ke layar ini.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("REN'PLAY", color = Neon.Cyan, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Text(s.byDev, color = Neon.Dim, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))

        if (games.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(s.emptyLibrary, color = Neon.Dim)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(games, key = { it.id }) { g ->
                    GameCard(
                        s = s,
                        game = g,
                        tick = tick,
                        onPlay = { vm.play(g) { intent -> ctx.startActivity(intent) } },
                        onRuntime = { vm.setRuntime(g, it) },
                        onRemove = { toRemove = g },
                    )
                }
            }
        }
    }

    toRemove?.let { g ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text(s.removeTitle(g.title)) },
            text = { Text(s.removeBody) },
            confirmButton = { TextButton(onClick = { vm.remove(g); toRemove = null }) { Text(s.remove) } },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text(s.cancel) } },
        )
    }
}

/** Memuat ikon kecil (sampling) dari file; null bila belum ada. */
private fun loadThumb(path: String?): ImageBitmap? {
    if (path == null) return null
    val f = File(path)
    if (!f.isFile || f.length() == 0L) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun GameCard(
    s: Str,
    game: GameEntity,
    tick: Int,
    onPlay: () -> Unit,
    onRuntime: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val o = LocalOnb.current
    var menu by remember { mutableStateOf(false) }
    val thumb = remember(game.thumbPath, tick) { loadThumb(game.thumbPath) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Neon.Surface),
        border = BorderStroke(1.dp, Neon.Outline),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Neon.SurfaceHi)) {
                    if (thumb != null) {
                        Image(bitmap = thumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text(
                            game.title.take(1).uppercase(),
                            color = Neon.Cyan, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(game.title, color = Neon.Text, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    val sub = buildString {
                        game.version?.let { append("v$it  •  ") }
                        append("Ren'Py ${game.effectiveMajor}.x")
                        if (game.runtimeOverride != 0) append(s.manualSuffix)
                    }
                    Text(sub, color = Neon.Dim, fontSize = 12.sp)
                    Text(game.path, color = Neon.Dim, fontSize = 10.sp, maxLines = 1)
                }
                Box {
                    Tip(o.tipMore) {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = o.tipMore, tint = Neon.Dim) }
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(s.runtimeAuto) }, onClick = { menu = false; onRuntime(0) })
                        DropdownMenuItem(text = { Text(s.runtime7) }, onClick = { menu = false; onRuntime(7) })
                        DropdownMenuItem(text = { Text(s.runtime8) }, onClick = { menu = false; onRuntime(8) })
                        DropdownMenuItem(text = { Text(s.remove) }, onClick = { menu = false; onRemove() })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onPlay, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.play)
            }
        }
    }
}
