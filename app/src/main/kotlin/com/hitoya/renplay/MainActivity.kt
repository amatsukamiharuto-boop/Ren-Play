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
import com.hitoya.renplay.feature.settings.SettingsStore
import com.hitoya.renplay.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var coordinator: LaunchCoordinator
    @Inject lateinit var settingsStore: SettingsStore

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* opsional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { AppRoot() }
    }

    override fun onStart() {
        super.onStart()
        // Kembali dari game: salin save ke folder game asli (hanya jika fitur penyimpanan aktif).
        val pending = coordinator.consumePendingSync() ?: return
        if (settingsStore.settings.value.saveSync) {
            GameImportService.start(this, GameImportService.ACTION_SYNC_SAVES, pending)
        }
    }
}
