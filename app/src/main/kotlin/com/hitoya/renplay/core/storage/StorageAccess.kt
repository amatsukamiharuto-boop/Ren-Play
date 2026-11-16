package com.hitoya.renplay.core.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Akses langsung ke folder game (tanpa impor), seperti JoiPlay: butuh izin "akses semua file".
 * Folder yang dipilih lewat pemilih SAF diubah menjadi path file biasa.
 */
object StorageAccess {

    fun hasAccess(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

    /** Android 11+: halaman "Izinkan akses semua file" khusus aplikasi ini. */
    fun settingsIntent(ctx: Context): Intent =
        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val legacyPermissions = arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)

    /** content://...externalstorage.documents/tree/primary:Games  ->  /storage/emulated/0/Games */
    fun uriToPath(uri: Uri): File? {
        val docId = try {
            DocumentsContract.getTreeDocumentId(uri)
        } catch (e: Exception) {
            return null
        }
        val file = when {
            docId.startsWith("raw:") -> File(docId.removePrefix("raw:"))
            ":" in docId -> {
                val volume = docId.substringBefore(':')
                val rel = docId.substringAfter(':')
                val base = if (volume.equals("primary", ignoreCase = true)) {
                    Environment.getExternalStorageDirectory()
                } else {
                    File("/storage/$volume")
                }
                if (rel.isEmpty()) base else File(base, rel)
            }
            else -> return null
        }
        return file.takeIf { it.isDirectory }
    }
}
