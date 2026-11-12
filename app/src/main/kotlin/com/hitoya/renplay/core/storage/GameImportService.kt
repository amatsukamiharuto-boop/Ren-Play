package com.hitoya.renplay.core.storage

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.hitoya.renplay.feature.library.data.GameRepository
import com.hitoya.renplay.feature.launcher.RuntimeDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

/** Foreground service (dataSync) untuk impor game besar dan sinkronisasi save. */
@AndroidEntryPoint
class GameImportService : Service() {

    @Inject lateinit var importer: GameImporter
    @Inject lateinit var repo: GameRepository
    @Inject lateinit var tracker: ImportTracker
    @Inject lateinit var saveSync: SaveSync

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val active = AtomicInteger(0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, NOTIF_ID, notification("Working…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        val id = intent?.getStringExtra(EXTRA_ID)
        val action = intent?.action
        if (id == null || action == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        active.incrementAndGet()
        scope.launch {
            try {
                when (action) {
                    ACTION_IMPORT -> doImport(id)
                    ACTION_SYNC_SAVES -> repo.get(id)?.let { saveSync.syncBack(it) }
                }
            } finally {
                if (active.decrementAndGet() == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun doImport(id: String) {
        val game = repo.get(id) ?: return
        tracker.update(id, ImportProgress(0, 0, "Scanning…"))
        try {
            val dest = importer.import(game) { tracker.update(id, it) }
            repo.markImported(id, dest.absolutePath, RuntimeDetector.detectMajor(dest))
            tracker.clear(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            tracker.update(id, ImportProgress(0, 0, "", error = e.message ?: "Import failed"))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(text: String): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Game import & save sync", NotificationManager.IMPORTANCE_LOW),
            )
        }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Ren'Play")
            .setContentText(text)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_IMPORT = "com.hitoya.renplay.IMPORT"
        const val ACTION_SYNC_SAVES = "com.hitoya.renplay.SYNC_SAVES"
        const val EXTRA_ID = "game_id"
        private const val CHANNEL = "import"
        private const val NOTIF_ID = 1001

        fun start(ctx: Context, action: String, gameId: String) {
            ContextCompat.startForegroundService(
                ctx,
                Intent(ctx, GameImportService::class.java).setAction(action).putExtra(EXTRA_ID, gameId),
            )
        }
    }
}
