package com.namia.prbot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

// Service de premier plan : garde le bot actif et affiche un message court dans la notification
class BotService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        creerCanal()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val texte = intent?.getStringExtra(EXTRA_TEXT) ?: "En veille · 0/50"
        val notification = construire(texte)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        return START_NOT_STICKY
    }

    private fun creerCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Bot en cours", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    private fun construire(texte: String): Notification {
        val ouvrir = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CANAL)
            .setContentTitle("Namia Bot PR · Turbo")
            .setContentText(texte)
            .setSmallIcon(R.drawable.ic_notif_n)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(ouvrir)
            .build()
    }

    companion object {
        const val CANAL = "namia_bot"
        const val NOTIF_ID = 1
        const val EXTRA_TEXT = "texte"

        // Démarre le service ou met à jour le message de la notification
        fun mettreAJour(context: Context, texte: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, BotService::class.java).putExtra(EXTRA_TEXT, texte)
            )
        }
    }
}
