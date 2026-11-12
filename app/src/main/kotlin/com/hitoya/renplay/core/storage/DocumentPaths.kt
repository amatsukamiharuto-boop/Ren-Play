package com.hitoya.renplay.core.storage

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.hitoya.renplay.feature.library.data.GameEntity
import java.security.MessageDigest

object GameIds {
    fun of(rootUri: String, relPath: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest("$rootUri|$relPath".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
}

/** Menelusuri path relatif ("game/options.rpy") dari sebuah DocumentFile. */
fun DocumentFile.child(path: String): DocumentFile? {
    var cur: DocumentFile = this
    for (part in path.split('/').filter { it.isNotBlank() }) {
        cur = cur.findFile(part) ?: return null
    }
    return cur
}

/** Folder game asli yang dipilih user lewat SAF. */
fun resolveGameRoot(ctx: Context, game: GameEntity): DocumentFile? {
    val root = DocumentFile.fromTreeUri(ctx, Uri.parse(game.rootUri)) ?: return null
    return root.child(game.relPath)?.takeIf { it.exists() }
}
