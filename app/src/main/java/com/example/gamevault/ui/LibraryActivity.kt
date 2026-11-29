package com.example.gamevault.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gamevault.BuildConfig
import com.example.gamevault.R
import com.example.gamevault.adapter.GameAdapter
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.data.SteamClient
import com.example.gamevault.data.UserSettings
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.ActivityLibraryBinding
import com.example.gamevault.model.Game
import kotlinx.coroutines.launch
import androidx.core.widget.doAfterTextChanged

private enum class RatingFilter { ALL, RATED, UNRATED }
class LibraryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLibraryBinding
    private lateinit var adapter: GameAdapter
    private val dao by lazy { AppDatabase.get(this).gameDao() }
    private val settings by lazy { UserSettings(this) }

    private var allGames: List<Game> = emptyList()
    private var filter = RatingFilter.ALL
    private var query = ""
    private var lastSyncedSteamId: String? = null
    private var syncing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = GameAdapter(emptyList(), onItemClick = { game ->
            val intent = Intent(this, DetailActivity::class.java)
            intent.putExtra(DetailActivity.EXTRA_GAME_ID, game.id)
            startActivity(intent)
        })
        binding.recyclerGames.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerGames.adapter = adapter

        binding.fabCatalogar.setOnClickListener {
            CatalogGameBottomSheet().show(supportFragmentManager, "catalogar")
        }
        supportFragmentManager.setFragmentResultListener(
            CatalogGameBottomSheet.RESULT_KEY, this
        ) { _, _ -> loadGames() }

        binding.etBuscar.doAfterTextChanged {
            query = it?.toString().orEmpty().trim()
            applyFilters()
        }

        binding.chipGroupFiltro.setOnCheckedStateChangeListener { _, checkedIds ->
            filter = when (checkedIds.firstOrNull()) {
                R.id.chipAvaliados -> RatingFilter.RATED
                R.id.chipSemNota -> RatingFilter.UNRATED
                else -> RatingFilter.ALL
            }
            applyFilters()
        }

        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        loadGames()
        syncFromSteamIfNeeded()
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.selectedItemId = R.id.nav_biblioteca
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_biblioteca -> true
                R.id.nav_buscar -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    false
                }
                R.id.nav_perfil -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    false
                }
                else -> false
            }
        }
    }

    private fun loadGames() {
        lifecycleScope.launch {
            allGames = dao.getAll()
            applyFilters()
        }
    }

    private fun applyFilters() {
        val filtered = allGames.filter { game ->
            val passesFilter = when (filter) {
                RatingFilter.ALL -> true
                RatingFilter.RATED -> game.rating > 0f
                RatingFilter.UNRATED -> game.rating == 0f
            }
            val passesQuery = query.isEmpty() || game.name.contains(query, ignoreCase = true)
            passesFilter && passesQuery
        }
        adapter.submitList(filtered)
        binding.tvContagemJogos.text = getString(R.string.games_qtd_fmt, filtered.size)
    }

    private fun syncFromSteamIfNeeded() {
        val steamId = settings.steamId.ifBlank { BuildConfig.STEAM_ID }
        if (syncing || !UserSettings.isValidSteamId(steamId) || steamId == lastSyncedSteamId) {
            return
        }

        syncing = true
        lifecycleScope.launch {
            try {
                val result = SteamClient.api.getOwnedGames(
                    BuildConfig.STEAM_API_KEY,
                    steamId
                )
                result.response.games.orEmpty().forEach { steamGame ->
                    if (dao.getByAppId(steamGame.appid) == null) {
                        dao.insert(
                            Game(
                                appId = steamGame.appid,
                                name = steamGame.name ?: "?",
                                imageUri = steamHeaderUrl(steamGame.appid),
                                playtimeMinutes = steamGame.playtime_forever ?: 0,
                                source = Game.SOURCE_STEAM
                            )
                        )
                    }
                }
                lastSyncedSteamId = steamId
                loadGames()
            } catch (_: Exception) {
                Toast.makeText(this@LibraryActivity, R.string.sync_error, Toast.LENGTH_LONG).show()
            } finally {
                syncing = false
            }
        }
    }
}