package com.example.gamevault.data

import android.content.Context

// Configurações do usuário que não fazem parte do domínio de jogos/perfil do Room.
class UserSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    var steamId: String
        get() = prefs.getString(KEY_STEAM_ID, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_STEAM_ID, value.trim()).apply()

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    companion object {
        private const val PREFS_NAME = "gamevault_settings"
        private const val KEY_STEAM_ID = "steam_id"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"

        // SteamID64 é o formato aceito pela API da Steam.
        fun isValidSteamId(value: String): Boolean =
            value.length == 17 && value.all { it.isDigit() }
    }
}
