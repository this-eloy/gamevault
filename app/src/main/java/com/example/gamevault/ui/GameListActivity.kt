package com.example.gamevault.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gamevault.R
import com.example.gamevault.adapter.GameAdapter
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.databinding.ActivityGameListBinding
import com.example.gamevault.model.Game
import kotlinx.coroutines.launch

class GameListActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SOURCE = "extra_source"
    }

    private lateinit var binding: ActivityGameListBinding
    private lateinit var adapter: GameAdapter
    private val dao by lazy { AppDatabase.get(this).gameDao() }
    private var source = Game.SOURCE_MANUAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        source = intent.getStringExtra(EXTRA_SOURCE) ?: Game.SOURCE_MANUAL
        binding.tvTitulo.setText(
            if (source == Game.SOURCE_STEAM) R.string.perfil_secao_steam
            else R.string.perfil_secao_catalogados
        )
        binding.btnVoltar.setOnClickListener { finish() }

        adapter = GameAdapter(emptyList()) { game ->
            startActivity(
                Intent(this, DetailActivity::class.java)
                    .putExtra(DetailActivity.EXTRA_GAME_ID, game.id)
            )
        }
        binding.recyclerGames.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerGames.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val games = dao.getAllBySource(source)
            adapter.submitList(games)
            binding.tvQtd.text = getString(R.string.games_qtd_fmt, games.size)
        }
    }
}