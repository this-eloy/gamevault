package com.example.gamevault.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class Game(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val appId: Int? = null,
    val name: String,
    val imageUri: String? = null,
    val playtimeMinutes: Int = 0,
    val rating: Float = 0f,

    val source: String = SOURCE_MANUAL
) {
    // Jogos não Steam são privados: não devem aparecer em uma futura visualização pública.
    val isPrivate: Boolean
        get() = source == SOURCE_NON_STEAM

    companion object {
        const val SOURCE_MANUAL = "manual"
        const val SOURCE_STEAM = "steam"
        const val SOURCE_NON_STEAM = "non_steam"
    }
}