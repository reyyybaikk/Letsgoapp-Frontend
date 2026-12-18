package com.example.letsgoapp.core.notifications

import android.content.Context
import android.util.Log
import com.example.letsgoapp.BuildConfig
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.session.SessionStore
import com.example.letsgoapp.data.remote.dto.NotificationDeviceRequest
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object PushNotificationManager {
    private const val TAG = "LetsGoNotifications"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun registerAfterLogin(context: Context) {
        ioScope.launch {
            try {
                registerDevice(context.applicationContext)
            } catch (error: Exception) {
                Log.e(TAG, "Failed to register this device for signer notifications", error)
            }
        }
    }

    fun initialize(context: Context): Boolean = firebaseApp(context.applicationContext) != null

    suspend fun unregisterCurrentDevice(context: Context) {
        val app = firebaseApp(context.applicationContext) ?: return
        val token = try {
            FirebaseMessaging.getInstance().token.awaitResult()
        } catch (error: Exception) {
            Log.e(TAG, "Failed to retrieve the FCM token while logging out", error)
            return
        }
        val response = try {
            ApiClient.apiService.removeNotificationDevice(NotificationDeviceRequest(token))
        } catch (error: Exception) {
            Log.e(TAG, "Failed to unregister this device from signer notifications", error)
            return
        }
        if (!response.isSuccessful || response.body()?.success != true) {
            Log.e(TAG, "Server rejected notification device removal (HTTP ${response.code()})")
        }
    }

    private suspend fun registerDevice(context: Context) {
        SessionStore.init(context)
        if (SessionStore.loadToken() == null) {
            Log.i(TAG, "Device token registration skipped because no signed-in session is available")
            return
        }
        val app = firebaseApp(context) ?: return
        val token = FirebaseMessaging.getInstance().token.awaitResult()
        val response = ApiClient.apiService.registerNotificationDevice(NotificationDeviceRequest(token))
        if (!response.isSuccessful || response.body()?.success != true) {
            Log.e(TAG, "Server rejected notification device registration (HTTP ${response.code()})")
        }
    }

    private fun firebaseApp(context: Context): FirebaseApp? {
        val configured = BuildConfig.FIREBASE_APP_ID.isNotBlank() &&
            BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.FIREBASE_SENDER_ID.isNotBlank()
        if (!configured) {
            Log.w(TAG, "FCM is not configured; set the letsgoFirebase* Gradle properties")
            return null
        }
        return try {
            FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                ?: FirebaseApp.initializeApp(
                    context,
                    FirebaseOptions.Builder()
                        .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                        .setApiKey(BuildConfig.FIREBASE_API_KEY)
                        .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                        .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                        .build()
                )
        } catch (error: Exception) {
            Log.e(TAG, "Firebase initialization failed", error)
            null
        }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
        suspendCoroutine { continuation ->
            addOnSuccessListener { continuation.resume(it) }
            addOnFailureListener { continuation.resumeWithException(it) }
        }
}
