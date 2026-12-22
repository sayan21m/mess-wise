package com.srtech.messwise.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs: SharedPreferences = openPrefs(context.applicationContext)

    val accessToken: String? get() = prefs.getString(KEY_ACCESS, null)
    val refreshToken: String? get() = prefs.getString(KEY_REFRESH, null)

    val user: User?
        get() = prefs.getString(KEY_USER, null)?.let {
            runCatching { User.from(JSONObject(it)) }.getOrNull()
        }

    fun save(accessToken: String, refreshToken: String?, user: User?) {
        prefs.edit().apply {
            putString(KEY_ACCESS, accessToken)
            if (refreshToken != null) putString(KEY_REFRESH, refreshToken) else remove(KEY_REFRESH)
            if (user != null) putString(KEY_USER, user.toJson().toString())
        }.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val FILE = "messwise.session"
        const val KEY_ACCESS = "accessToken"
        const val KEY_REFRESH = "refreshToken"
        const val KEY_USER = "user"

        fun openPrefs(context: Context): SharedPreferences = try {
            val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                context,
                FILE,
                key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (error: Exception) {
            // A broken keystore (e.g. after a device restore) must not lock the user out.
            context.deleteSharedPreferences(FILE)
            context.getSharedPreferences("$FILE.plain", Context.MODE_PRIVATE)
        }
    }
}
