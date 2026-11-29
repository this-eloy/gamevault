package com.example.gamevault.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gamevault.R
import com.example.gamevault.adapter.PopularGameAdapter
import com.example.gamevault.data.FeaturedGame
import com.example.gamevault.data.SteamClient
import com.example.gamevault.data.SteamStoreClient
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.ActivityGameListBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.text.NumberFormat
import java.util.Locale

class CategoryListActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CATEGORY = "extra_category"
        const val MOST_PLAYED = "most_played"
        const val TOP_SELLERS = "top_sellers"
        const val NEW_RELEASES = "new_releases"
        const val SPECIALS = "specials"
        private const val MOST_PLAYED_LIMIT = 30
    }

    private lateinit var binding: ActivityGameListBinding
    private val adapter = PopularGameAdapter(grid = true) { openGame(it) }
    private var category = MOST_PLAYED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        category = intent.getStringExtra(EXTRA_CATEGORY) ?: MOST_PLAYED
        binding.tvTitulo.setText(
            when (category) {
                TOP_SELLERS -> R.string.buscar_mais_vendidos
                NEW_RELEASES -> R.string.buscar_lancamentos
                SPECIALS -> R.string.buscar_promocoes
                else -> R.string.buscar_mais_jogados
            }
        )
        binding.btnVoltar.setOnClickListener { finish() }
        binding.btnTentarNovamente.setOnClickListener { load() }

        binding.recyclerGames.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerGames.adapter = adapter
        load()
    }

    private fun load() {
        binding.loading.isVisible = true
        binding.tvErro.isVisible = false
        binding.btnTentarNovamente.isVisible = false
        binding.tvVazio.isVisible = false
        binding.recyclerGames.isVisible = false

        lifecycleScope.launch {
            try {
                val games = if (category == MOST_PLAYED) {
                    loadMostPlayed()
                } else {
                    val response = SteamStoreClient.api.featuredCategories()
                    when (category) {
                        TOP_SELLERS -> response.top_sellers?.items
                        NEW_RELEASES -> response.new_releases?.items
                        else -> response.specials?.items
                    }.orEmpty()
                }

                adapter.submitList(games)
                binding.tvQtd.text = getString(R.string.games_qtd_fmt, games.size)
                binding.recyclerGames.isVisible = games.isNotEmpty()
                binding.tvVazio.isVisible = games.isEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                binding.tvErro.isVisible = true
                binding.btnTentarNovamente.isVisible = true
            } finally {
                binding.loading.isVisible = false
            }
        }
    }

    private suspend fun loadMostPlayed(): List<FeaturedGame> = coroutineScope {
        val limit = Semaphore(6)
        val ranks = SteamClient.api.mostPlayedGames().response.ranks.orEmpty()
            .take(MOST_PLAYED_LIMIT)

        ranks.map { entry ->
            async {
                limit.withPermit {
                    val data = runCatching {
                        SteamStoreClient.api.appDetails(entry.appid).values.firstOrNull()?.data
                    }.getOrNull()
                    val peak = entry.peak_in_game ?: 0
                    FeaturedGame(
                        id = entry.appid,
                        name = data?.name?.takeIf { it.isNotBlank() } ?: "App ${entry.appid}",
                        header_image = data?.header_image ?: steamHeaderUrl(entry.appid),
                        subtitle = if (peak > 0) {
                            getString(R.string.buscar_jogadores_fmt, formatCount(peak))
                        } else {
                            null
                        }
                    )
                }
            }
        }.awaitAll()
    }

    private fun formatCount(value: Int) =
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(value.toLong())

    private fun openGame(game: FeaturedGame) {
        startActivity(
            Intent(this, DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_STEAM_APP_ID, game.id)
        )
    }
}