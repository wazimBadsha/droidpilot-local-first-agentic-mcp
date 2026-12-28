// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import dev.badhusha.droidpilot.DroidPilotApp
import dev.badhusha.droidpilot.R
import dev.badhusha.droidpilot.brand.ProductIdentity

/**
 * Foreground service hosting the real Ktor CIO DroidPilot MCP HTTP server.
 * Controlled explicitly by ACTION_START / ACTION_STOP intents from the user UI.
 */
class McpForegroundService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val runtime = (application as? DroidPilotApp)?.runtime
        when (intent?.action) {
            ACTION_STOP -> {
                runtime?.stopServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                Log.i("DroidPilot", "McpForegroundService starting MCP HTTP server")
                ensureNotificationChannel()
                val notification = buildNotification("${ProductIdentity.DEFAULT_BIND_ADDRESS}:${ProductIdentity.DEFAULT_PORT}")
                startForeground(NOTIFICATION_ID, notification)
                runtime?.startServer()
                return START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        (application as? DroidPilotApp)?.runtime?.stopServer()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_server),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(endpoint: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(ProductIdentity.PRODUCT_NAME)
            .setContentText(getString(R.string.notification_server_running, endpoint))
            .setSmallIcon(R.drawable.ic_droidpilot_mark)
            .setOngoing(true)
            .build()

    companion object {
        const val ACTION_START = "dev.badhusha.droidpilot.action.START_SERVER"
        const val ACTION_STOP = "dev.badhusha.droidpilot.action.STOP_SERVER"
        private const val CHANNEL_ID = "droidpilot_mcp_service"
        private const val NOTIFICATION_ID = 2001

        fun start(context: Context) {
            val intent = Intent(context, McpForegroundService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, McpForegroundService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
