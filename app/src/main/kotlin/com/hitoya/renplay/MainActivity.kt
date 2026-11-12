package com.hitoya.renplay

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.hitoya.renplay.core.storage.GameImportService
import com.hitoya.renplay.feature.launcher.LaunchCoordinator
import com.hitoya.renplay.feature.library.LibraryScreen
import com.hitoya.renplay.ui.theme.RenPlayTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var coordinator: LaunchCoordinator

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { RenPlayTheme { LibraryScreen() } }
    }

    override fun onStart() {
        super.onStart()
        // Kembali dari game: salin save dari salinan kerja ke folder game asli.
        coordinator.consumePendingSync()?.let {
            GameImportService.start(this, GameImportService.ACTION_SYNC_SAVES, it)
        }
    }
}
