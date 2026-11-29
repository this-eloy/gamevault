package com.example.gamevault.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.gamevault.R
import com.example.gamevault.adapter.GameAdapter
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.databinding.ActivityGameListBinding
import com.example.gamevault.model.Game
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GameListActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SOURCE = "extra_source"
        private const val MENU_EDITAR = 1
        private const val MENU_EXCLUIR = 2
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
            else if (source == Game.SOURCE_NON_STEAM) R.string.perfil_secao_nao_steam
            else R.string.perfil_secao_catalogados
        )
        binding.btnVoltar.setOnClickListener { finish() }

        adapter = GameAdapter(
            emptyList(),
            onItemClick = { game ->
                startActivity(
                    Intent(this, DetailActivity::class.java)
                        .putExtra(DetailActivity.EXTRA_GAME_ID, game.id)
                )
            },
            onMenuClick = if (source == Game.SOURCE_NON_STEAM) {
                { game, anchor -> showGameMenu(game, anchor) }
            } else {
                null
            }
        )
        binding.recyclerGames.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerGames.adapter = adapter

        supportFragmentManager.setFragmentResultListener(EditGameDialog.RESULT_KEY, this) { _, _ ->
            loadGames()
        }
    }

    override fun onResume() {
        super.onResume()
        loadGames()
    }

    private fun loadGames() {
        lifecycleScope.launch {
            val games = dao.getAllBySource(source)
            adapter.submitList(games)
            binding.tvQtd.text = getString(R.string.games_qtd_fmt, games.size)
        }
    }

    private fun showGameMenu(game: Game, anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add(0, MENU_EDITAR, 0, R.string.jogo_editar)
            menu.add(0, MENU_EXCLUIR, 1, R.string.jogo_excluir)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    MENU_EDITAR -> EditGameDialog.newInstance(game.id)
                        .show(supportFragmentManager, EditGameDialog.TAG)
                    MENU_EXCLUIR -> confirmDelete(game)
                }
                true
            }
            show()
        }
    }

    private fun confirmDelete(game: Game) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.jogo_excluir_titulo)
            .setMessage(getString(R.string.jogo_excluir_mensagem, game.name))
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton(R.string.jogo_excluir) { _, _ -> deleteGame(game) }
            .show()
    }

    private fun deleteGame(game: Game) {
        lifecycleScope.launch {
            dao.delete(game)
            withContext(Dispatchers.IO) { deleteInternalImage(game.imageUri) }
            loadGames()
            Toast.makeText(
                this@GameListActivity,
                getString(R.string.jogo_excluido, game.name),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun deleteInternalImage(uri: String?) {
        if (uri == null || !uri.startsWith("file://")) return
        runCatching {
            val path = Uri.parse(uri).path ?: return
            File(path).delete()
        }
    }
}