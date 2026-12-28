// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import dev.badhusha.droidpilot.R
import dev.badhusha.droidpilot.brand.ProductIdentity

/**
 * Foreground service hosting the local-first DroidPilot MCP server with explicit user lifecycle.
 */
class McpForegroundService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val notification = buildNotification("${ProductIdentity.DEFAULT_BIND_ADDRESS}:${ProductIdentity.DEFAULT_PORT}")
        startForeground(NOTIFICATION_ID, notification)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_server),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(endpoint: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle(ProductIdentity.PRODUCT_NAME)
            .setContentText(getString(R.string.notification_server_running, endpoint))
            .setSmallIcon(R.drawable.ic_droidpilot_mark)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "droidpilot_mcp_service"
        private const val NOTIFICATION_ID = 2001
    }
}
