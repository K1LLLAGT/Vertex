package com.vertex.terminal.platform.services.internal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.vertex.terminal.engine.pty.api.ProcessLifecycle
import com.vertex.terminal.platform.services.api.SessionManager
import com.vertex.terminal.platform.services.api.SessionState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

@AndroidEntryPoint
internal class TerminalService : Service() {

    @Inject
    internal lateinit var sessionManager: SessionManager

    @Inject
    internal lateinit var processLifecycle: ProcessLifecycle

    private val scope: CoroutineScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(0))
        processLifecycle.start()

        sessionManager.getSessions()
            .onEach { sessions ->
                val activeCount = sessions.count { it.state is SessionState.Running }
                val notificationManager = getSystemService(NotificationManager::class.java)
                notificationManager?.notify(NOTIFICATION_ID, buildNotification(activeCount))
            }
            .launchIn(scope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        processLifecycle.stop()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Vertex Sessions",
            NotificationManager.IMPORTANCE_LOW,
        )
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager?.createNotificationChannel(channel)
    }

    private fun buildNotification(activeCount: Int): Notification {
        val contentText = if (activeCount == 1) {
            "1 session active"
        } else {
            "$activeCount sessions active"
        }
        val mainActivityIntent = packageManager
            .getLaunchIntentForPackage(packageName)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP) }
        val pendingIntent = if (mainActivityIntent != null) {
            PendingIntent.getActivity(
                this,
                0,
                mainActivityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        } else {
            null
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Vertex")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.sym_def_app_icon)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private companion object {
        private const val CHANNEL_ID: String = "vertex_sessions"
        private const val NOTIFICATION_ID: Int = 1
    }
}
