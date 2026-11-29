package com.example.gamevault.adapter

import android.widget.ImageView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gamevault.R
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.data.SteamStoreClient
import com.example.gamevault.model.Game
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

private val resolvedHeaders = ConcurrentHashMap<Int, String>()
private val failedLookups = ConcurrentHashMap.newKeySet<Int>()

fun ImageView.loadCover(game: Game) {
    tag = game.id
    val portrait = game.appId?.let {
        "https://cdn.cloudflare.steamstatic.com/steam/apps/$it/library_600x900.jpg"
    }
    load(portrait ?: game.imageUri ?: R.mipmap.gamevault_logo_foreground) {
        crossfade(true)
        listener(onError = { _, _ -> loadSavedHeader(game) })
    }
}

private fun ImageView.loadSavedHeader(game: Game) {
    if (tag != game.id) return
    load(game.imageUri ?: R.mipmap.gamevault_logo_foreground) {
        listener(onError = { _, _ -> refreshFromStore(game) })
    }
}

private fun ImageView.refreshFromStore(game: Game) {
    val appId = game.appId ?: return
    if (appId in failedLookups) return
    val owner = findViewTreeLifecycleOwner() ?: return

    owner.lifecycleScope.launch {
        val url = resolvedHeaders[appId] ?: try {
            SteamStoreClient.api.appDetails(appId)[appId.toString()]?.data?.header_image
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

        if (url.isNullOrBlank() || url == game.imageUri) {
            failedLookups.add(appId)
            return@launch
        }
        resolvedHeaders[appId] = url
        if (tag == game.id) load(url)
        AppDatabase.get(context).gameDao().updateImage(game.id, url)
    }
}