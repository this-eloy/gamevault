package com.example.gamevault.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gamevault.R
import com.example.gamevault.adapter.PopularGameAdapter
import com.example.gamevault.data.FeaturedGame
import com.example.gamevault.data.SteamClient
import com.example.gamevault.data.SteamStoreClient
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.ActivitySearchBinding
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding

    private val searchAdapter = PopularGameAdapter { openGame(it) }
    private val mostPlayedAdapter = PopularGameAdapter { openGame(it) }
    private val topSellersAdapter = PopularGameAdapter { openGame(it) }
    private val newReleasesAdapter = PopularGameAdapter { openGame(it) }
    private val specialsAdapter = PopularGameAdapter { openGame(it) }

    private var currentQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLists()
        setupSearch()
        binding.headerMaisJogados.setOnClickListener { openCategory(CategoryListActivity.MOST_PLAYED) }
        binding.headerTopSellers.setOnClickListener { openCategory(CategoryListActivity.TOP_SELLERS) }
        binding.headerNewReleases.setOnClickListener { openCategory(CategoryListActivity.NEW_RELEASES) }
        binding.headerSpecials.setOnClickListener { openCategory(CategoryListActivity.SPECIALS) }
        setupBottomNav()
        binding.btnTentarNovamente.setOnClickListener { load() }
        load()
    }

    private fun setupLists() {
        binding.recyclerBusca.layoutManager = horizontalLayout()
        binding.recyclerBusca.adapter = searchAdapter

        binding.recyclerMostPlayed.layoutManager = horizontalLayout()
        binding.recyclerMostPlayed.adapter = mostPlayedAdapter

        binding.recyclerTopSellers.layoutManager = horizontalLayout()
        binding.recyclerTopSellers.adapter = topSellersAdapter

        binding.recyclerNewReleases.layoutManager = horizontalLayout()
        binding.recyclerNewReleases.adapter = newReleasesAdapter

        binding.recyclerSpecials.layoutManager = horizontalLayout()
        binding.recyclerSpecials.adapter = specialsAdapter
    }

    private fun horizontalLayout() =
        LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)

    private fun setupSearch() {
        binding.layoutBuscaSteam.setStartIconOnClickListener { performSearch() }
        binding.etBuscarSteam.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                hideKeyboard()
                true
            } else {
                false
            }
        }

        binding.etBuscarSteam.doAfterTextChanged { text ->
            if (text.isNullOrBlank() && currentQuery.isNotBlank()) {
                currentQuery = ""
                clearSearchResults()
                loadFeatured()
            }
        }
    }

    private fun performSearch() {
        val term = binding.etBuscarSteam.text?.toString().orEmpty().trim()
        currentQuery = term
        if (term.isEmpty()) {
            clearSearchResults()
            loadFeatured()
        } else {
            loadSearch(term)
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etBuscarSteam.windowToken, 0)
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.selectedItemId = R.id.nav_buscar
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_buscar -> true
                R.id.nav_biblioteca -> {
                    openScreen(LibraryActivity::class.java)
                    false
                }
                R.id.nav_perfil -> {
                    openScreen(ProfileActivity::class.java)
                    false
                }
                else -> false
            }
        }
    }

    private fun openScreen(target: Class<*>) {
        startActivity(
            Intent(this, target).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        finish()
    }

    private fun load() {
        if (currentQuery.isBlank()) loadFeatured() else loadSearch(currentQuery)
    }

    private fun beginLoad() {
        binding.loadingBuscar.isVisible = true
        binding.scrollBuscar.isVisible = false
        binding.tvErroBuscar.isVisible = false
        binding.btnTentarNovamente.isVisible = false
        binding.tvVazioBuscar.isVisible = false
    }

    private fun showError() {
        binding.tvErroBuscar.isVisible = true
        binding.btnTentarNovamente.isVisible = true
    }

    private fun loadFeatured() {
        beginLoad()
        clearSearchResults()

        lifecycleScope.launch {
            try {
                val response = SteamStoreClient.api.featuredCategories()
                val mostPlayed = runCatching { loadMostPlayedGames() }.getOrDefault(emptyList())
                val topSellers = response.top_sellers?.items.orEmpty()
                val newReleases = response.new_releases?.items.orEmpty()
                val specials = response.specials?.items.orEmpty()

                mostPlayedAdapter.submitList(mostPlayed)
                topSellersAdapter.submitList(topSellers)
                newReleasesAdapter.submitList(newReleases)
                specialsAdapter.submitList(specials)

                binding.headerMaisJogados.isVisible = mostPlayed.isNotEmpty()
                binding.recyclerMostPlayed.isVisible = mostPlayed.isNotEmpty()

                val hasGames = mostPlayed.isNotEmpty() ||
                    topSellers.isNotEmpty() ||
                    newReleases.isNotEmpty() ||
                    specials.isNotEmpty()
                binding.scrollBuscar.isVisible = hasGames
                binding.tvVazioBuscar.isVisible = !hasGames
            } catch (e: Exception) {
                showError()
            } finally {
                binding.loadingBuscar.isVisible = false
            }
        }
    }

    private suspend fun loadMostPlayedGames(): List<FeaturedGame> = coroutineScope {
        val ranks = SteamClient.api.mostPlayedGames().response.ranks.orEmpty().take(8)
        ranks.map { entry ->
            async {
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
        }.awaitAll()
    }

    private fun loadSearch(term: String) {
        beginLoad()

        lifecycleScope.launch {
            try {
                val response = SteamStoreClient.api.search(term)
                val games = response.items.orEmpty().map { item ->
                    FeaturedGame(
                        id = item.id,
                        name = item.name,
                        header_image = steamHeaderUrl(item.id),
                        small_capsule_image = item.tiny_image
                    )
                }
                searchAdapter.submitList(games)

                binding.tvResultadosBusca.isVisible = true
                binding.recyclerBusca.isVisible = games.isNotEmpty()
                binding.tvSemResultadosBusca.isVisible = games.isEmpty()
                binding.scrollBuscar.isVisible = true
            } catch (e: Exception) {
                showError()
            } finally {
                binding.loadingBuscar.isVisible = false
            }
        }
    }

    private fun clearSearchResults() {
        searchAdapter.submitList(emptyList())
        binding.tvResultadosBusca.isVisible = false
        binding.recyclerBusca.isVisible = false
        binding.tvSemResultadosBusca.isVisible = false
    }

    private fun formatCount(value: Int) =
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(value.toLong())

    private fun openGame(game: FeaturedGame) {
        startActivity(
            Intent(this, DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_STEAM_APP_ID, game.id)
        )
    }

    private fun openCategory(category: String) {
        startActivity(
            Intent(this, CategoryListActivity::class.java)
                .putExtra(CategoryListActivity.EXTRA_CATEGORY, category)
        )
    }
}
