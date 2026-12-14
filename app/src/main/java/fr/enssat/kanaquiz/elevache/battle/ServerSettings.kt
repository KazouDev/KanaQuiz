package fr.enssat.kanaquiz.elevache.battle

import android.content.Context
import fr.enssat.kanaquiz.elevache.BuildConfig

class ServerSettings(context: Context) {

    private val preferences = context.getSharedPreferences("server", Context.MODE_PRIVATE)

    fun url(): String {
        return read("url", BuildConfig.BATTLE_SERVER_URL)
    }

    fun clientId(): String {
        return read("clientId", BuildConfig.BATTLE_CLIENT_ID)
    }

    fun clientSecret(): String {
        return read("clientSecret", BuildConfig.BATTLE_CLIENT_SECRET)
    }

    fun save(url: String, clientId: String, clientSecret: String) {
        preferences.edit()
            .putString("url", url.trim().trimEnd('/'))
            .putString("clientId", clientId.trim())
            .putString("clientSecret", clientSecret.trim())
            .apply()
    }

    fun reset() {
        preferences.edit().clear().apply()
    }

    private fun read(key: String, defaultValue: String): String {
        val value = preferences.getString(key, "") ?: ""
        return value.ifEmpty { defaultValue }
    }
}
