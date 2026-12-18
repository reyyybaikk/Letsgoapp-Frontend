package com.example.letsgoapp.core.session

import android.content.Context
import android.content.SharedPreferences
import com.example.letsgoapp.core.network.ApiClient

/**
 * Penyimpanan sesi login berbasis [SharedPreferences] bawaan Android SDK.
 *
 * Token akses yang diterima saat login disimpan ke disk sehingga pengguna tidak
 * perlu login ulang setiap kali aplikasi dibuka kembali. Nilai yang tersimpan
 * langsung diterapkan ke [ApiClient] agar setiap permintaan HTTP membawa header
 * `Authorization: Bearer <token>`.
 */
object SessionStore {

    private const val PREFS_NAME = "letsgo_session"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_WAREHOUSE_ID = "warehouse_id"
    private const val KEY_WAREHOUSE_NAME = "warehouse_name"
    private const val KEY_GLOBAL_WAREHOUSE_VISIBILITY = "global_warehouse_visibility"

    data class UserSession(
        val role: String,
        val fullName: String,
        val warehouseId: String?,
        val warehouseName: String,
        val globalWarehouseVisibility: Boolean = false
    )

    @Volatile
    private var preferences: SharedPreferences? = null

    /**
     * Menyiapkan penyimpanan sesi dengan `applicationContext` dan memuat token
     * tersimpan (bila ada) ke [ApiClient]. Aman dipanggil lebih dari sekali.
     */
    @Synchronized
    fun init(context: Context) {
        if (preferences == null) {
            preferences = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        ApiClient.setAccessToken(loadToken())
    }

    /** Menyimpan token dan langsung menerapkannya ke [ApiClient]. */
    fun saveToken(token: String?) {
        val normalized = token?.takeIf { it.isNotBlank() }
        ApiClient.setAccessToken(normalized)
        val editor = preferences?.edit() ?: return
        if (normalized == null) {
            editor.remove(KEY_ACCESS_TOKEN).apply()
        } else {
            editor.putString(KEY_ACCESS_TOKEN, normalized).apply()
        }
    }

    /** Stores the authenticated user profile needed to restore the app after process death. */
    fun saveSession(token: String, session: UserSession) {
        val normalizedToken = token.takeIf { it.isNotBlank() }
            ?: error("Cannot save an empty access token.")
        val editor = checkNotNull(preferences) {
            "SessionStore must be initialized before saving a session."
        }.edit()
        ApiClient.setAccessToken(normalizedToken)
        editor
            .putString(KEY_ACCESS_TOKEN, normalizedToken)
            .putString(KEY_USER_ROLE, session.role)
            .putString(KEY_USER_NAME, session.fullName)
            .putString(KEY_WAREHOUSE_ID, session.warehouseId)
            .putString(KEY_WAREHOUSE_NAME, session.warehouseName)
            .putBoolean(KEY_GLOBAL_WAREHOUSE_VISIBILITY, session.globalWarehouseVisibility)
            .apply()
    }

    /** Mengambil token tersimpan, atau `null` bila belum ada. */
    fun loadToken(): String? =
        preferences?.getString(KEY_ACCESS_TOKEN, null)?.takeIf { it.isNotBlank() }

    /** Loads the saved profile only when an access token is also present. */
    fun loadSession(): UserSession? {
        val prefs = preferences ?: return null
        if (loadToken() == null) return null
        val role = prefs.getString(KEY_USER_ROLE, null)?.takeIf { it.isNotBlank() }
            ?: return null
        val fullName = prefs.getString(KEY_USER_NAME, null)?.takeIf { it.isNotBlank() }
            ?: return null
        return UserSession(
            role = role,
            fullName = fullName,
            warehouseId = prefs.getString(KEY_WAREHOUSE_ID, null),
            warehouseName = prefs.getString(KEY_WAREHOUSE_NAME, null)
                ?.takeIf { it.isNotBlank() }
                ?: "Semua Unit",
            globalWarehouseVisibility = prefs.getBoolean(KEY_GLOBAL_WAREHOUSE_VISIBILITY, false)
        )
    }

    /** Clears the saved token and profile, and removes the authorization header. */
    fun clear() {
        ApiClient.setAccessToken(null)
        preferences?.edit()
            ?.remove(KEY_ACCESS_TOKEN)
            ?.remove(KEY_USER_ROLE)
            ?.remove(KEY_USER_NAME)
            ?.remove(KEY_WAREHOUSE_ID)
            ?.remove(KEY_WAREHOUSE_NAME)
            ?.remove(KEY_GLOBAL_WAREHOUSE_VISIBILITY)
            ?.apply()
    }
}
