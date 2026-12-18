package com.example.letsgoapp.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.letsgoapp.MainActivity
import com.example.letsgoapp.R
import com.example.letsgoapp.core.session.SessionStore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LetsGoFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        PushNotificationManager.registerAfterLogin(applicationContext)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        SessionStore.init(applicationContext)
        val title = message.notification?.title ?: "Tanda tangan TUG diperlukan"
        val body = message.notification?.body ?: "Ada dokumen yang menunggu tanda tangan Anda."
        showNotification(
            title = title,
            body = body,
            transactionId = message.data["transaction_id"].orEmpty(),
            notificationId = message.data["notification_id"].orEmpty()
        )
    }

    private fun showNotification(
        title: String,
        body: String,
        transactionId: String,
        notificationId: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Notification permission is not granted; push remains available in the inbox")
            return
        }
        NotificationChannels.ensureCreated(this)
        val manager = getSystemService(NotificationManager::class.java)
        val openApp = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_TRANSACTION_ID, transactionId)
            putExtra(MainActivity.EXTRA_NOTIFICATION_ID, notificationId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            transactionId.hashCode(),
            openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(notificationId.hashCode(), notification)
    }

    private companion object {
        const val TAG = "LetsGoNotifications"
    }
}

internal object NotificationChannels {
    const val CHANNEL_ID = "signature_tasks"

    fun ensureCreated(context: android.content.Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Tanda tangan dokumen", NotificationManager.IMPORTANCE_HIGH)
        )
    }
}
