package com.hitoya.renplay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.hitoya.renplay.core.storage.StoragePaths
import com.hitoya.renplay.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var paths: StoragePaths

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Sekali saja: hapus salinan game versi lama (mode impor) agar penyimpanan kembali lega.
        lifecycleScope.launch(Dispatchers.IO) { paths.deleteLegacyCopies() }
        setContent { AppRoot() }
    }
}
