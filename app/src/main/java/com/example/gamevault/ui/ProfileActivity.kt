package com.example.gamevault.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gamevault.R
import com.example.gamevault.adapter.ProfileGameAdapter
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.data.UserSettings
import com.example.gamevault.databinding.ActivityProfileBinding
import com.example.gamevault.model.Game
import com.example.gamevault.model.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ProfileActivity : AppCompatActivity() {

    companion object {
        private const val PREVIEW_LIMIT = 20
        const val EXTRA_OPEN_STEAM_ID_EDIT = "open_steam_id_edit"
    }

    private lateinit var binding: ActivityProfileBinding
    private val db by lazy { AppDatabase.get(this) }
    private val settings by lazy { UserSettings(this) }

    private var profile = Profile()
    private var steamId = ""
    private val catalogAdapter = ProfileGameAdapter { openDetail(it) }
    private val steamAdapter = ProfileGameAdapter { openDetail(it) }
    private val naoSteamAdapter = ProfileGameAdapter { openDetail(it) }

    private val pickPhoto =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) savePhoto(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerCatalogados.layoutManager =
            LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        binding.recyclerCatalogados.adapter = catalogAdapter
        binding.recyclerSteam.layoutManager =
            LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        binding.recyclerSteam.adapter = steamAdapter
        binding.recyclerNaoSteam.layoutManager =
            LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        binding.recyclerNaoSteam.adapter = naoSteamAdapter

        val openPicker = {
            pickPhoto.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        binding.btnEditarPerfil.setOnClickListener { setEditMode(true) }
        binding.btnCancelarEdicao.setOnClickListener {
            bindProfileViews()
            setEditMode(false)
        }
        binding.cardAvatar.setOnClickListener { openPicker() }
        binding.btnAlterarFoto.setOnClickListener { openPicker() }
        binding.btnSalvarPerfil.setOnClickListener { saveProfile() }
        binding.etSteamId.doAfterTextChanged { binding.layoutSteamId.error = null }

        setEditMode(false)
        binding.headerCatalogados.setOnClickListener { openList(Game.SOURCE_MANUAL) }
        binding.headerSteam.setOnClickListener { openList(Game.SOURCE_STEAM) }
        binding.headerNaoSteam.setOnClickListener { openList(Game.SOURCE_NON_STEAM) }
        setupBottomNav()
        loadProfile()
    }

    override fun onResume() {
        super.onResume()
        loadGames()
    }

    private fun setEditMode(editing: Boolean) {
        binding.layoutVisualizacao.isVisible = !editing
        binding.btnEditarPerfil.isVisible = !editing
        binding.layoutEdicao.isVisible = editing
        binding.cardAvatar.isClickable = editing
        binding.cardAvatar.isFocusable = editing

        if (!editing) {
            currentFocus?.clearFocus()
            WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
        }
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.selectedItemId = R.id.nav_perfil
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_perfil -> true
                R.id.nav_biblioteca -> {
                    finish()
                    false
                }
                R.id.nav_buscar -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    false
                }
                else -> false
            }
        }
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            profile = db.profileDao().get() ?: Profile()
            steamId = settings.steamId
            bindProfileViews()
            showPhoto()

            if (intent.getBooleanExtra(EXTRA_OPEN_STEAM_ID_EDIT, false)) {
                intent.removeExtra(EXTRA_OPEN_STEAM_ID_EDIT)
                setEditMode(true)
                binding.etSteamId.requestFocus()
                binding.etSteamId.setSelection(binding.etSteamId.text?.length ?: 0)
            }
        }
    }

    private fun bindProfileViews() {
        binding.etNome.setText(profile.name)
        binding.etDescricao.setText(profile.description)
        binding.tvNome.text = profile.name.ifBlank { getString(R.string.perfil_sem_nome) }
        binding.tvDescricao.text = profile.description.ifBlank { getString(R.string.perfil_sem_descricao) }
        binding.etSteamId.setText(steamId)
        binding.tvSteamId.text = if (steamId.isBlank()) {
            getString(R.string.perfil_sem_steam_id)
        } else {
            getString(R.string.perfil_steam_id_fmt, steamId)
        }
    }

    private fun saveProfile() {
        val newSteamId = binding.etSteamId.text?.toString().orEmpty().trim()
        if (newSteamId.isNotBlank() && !UserSettings.isValidSteamId(newSteamId)) {
            binding.layoutSteamId.error = getString(R.string.onboarding_steam_id_invalido)
            return
        }

        val updated = profile.copy(
            name = binding.etNome.text?.toString().orEmpty().trim(),
            description = binding.etDescricao.text?.toString().orEmpty().trim()
        )
        lifecycleScope.launch {
            db.profileDao().save(updated)
            profile = updated
            steamId = newSteamId
            settings.steamId = newSteamId
            bindProfileViews()
            setEditMode(false)
            Toast.makeText(this@ProfileActivity, R.string.perfil_salvo, Toast.LENGTH_SHORT).show()
        }
    }

    private fun savePhoto(uri: Uri) {
        lifecycleScope.launch {
            val newPath = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(filesDir, "profile_${System.currentTimeMillis()}.jpg")
                    contentResolver.openInputStream(uri)!!.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    file.absolutePath
                }.getOrNull()
            }

            if (newPath == null) {
                Toast.makeText(this@ProfileActivity, R.string.perfil_foto_erro, Toast.LENGTH_SHORT).show()
                return@launch
            }

            val oldPath = profile.photoPath
            profile = profile.copy(photoPath = newPath)
            db.profileDao().save(profile)
            oldPath?.let { withContext(Dispatchers.IO) { File(it).delete() } }
            showPhoto()
        }
    }

    private fun showPhoto() {
        val file = profile.photoPath?.let { File(it) }?.takeIf { it.exists() }
        if (file != null) {
            binding.imgAvatar.load(file)
        } else {
            binding.imgAvatar.setImageDrawable(null)
        }
    }

    private fun openGameDetail(game: Game) {
        val intent = Intent(this, DetailActivity::class.java)
        intent.putExtra(DetailActivity.EXTRA_GAME_ID, game.id)
        startActivity(intent)
    }

    private fun loadGames() {
        lifecycleScope.launch {
            val dao = db.gameDao()
            val catalogCount = dao.countBySource(Game.SOURCE_MANUAL)
            val steamCount = dao.countBySource(Game.SOURCE_STEAM)
            val naoSteamCount = dao.countBySource(Game.SOURCE_NON_STEAM)

            binding.tvStatTotal.text = (catalogCount + steamCount + naoSteamCount).toString()
            binding.tvStatCatalogados.text = catalogCount.toString()
            binding.tvStatSteam.text = steamCount.toString()
            binding.tvStatNaoSteam.text = naoSteamCount.toString()

            binding.tvQtdCatalogados.text = catalogCount.toString()
            binding.tvQtdSteam.text = steamCount.toString()
            binding.tvQtdNaoSteam.text = naoSteamCount.toString()

            catalogAdapter.submitList(dao.getTopBySource(Game.SOURCE_MANUAL, PREVIEW_LIMIT))
            steamAdapter.submitList(dao.getTopBySource(Game.SOURCE_STEAM, PREVIEW_LIMIT))
            naoSteamAdapter.submitList(dao.getTopBySource(Game.SOURCE_NON_STEAM, PREVIEW_LIMIT))

            binding.tvVazioCatalogados.isVisible = catalogCount == 0
            binding.recyclerCatalogados.isVisible = catalogCount > 0
            binding.tvVazioSteam.isVisible = steamCount == 0
            binding.recyclerSteam.isVisible = steamCount > 0
            binding.tvVazioNaoSteam.isVisible = naoSteamCount == 0
            binding.recyclerNaoSteam.isVisible = naoSteamCount > 0
            binding.tvPrivadoNaoSteam.isVisible = naoSteamCount > 0
        }
    }
    private fun openDetail(game: Game) {
        startActivity(
            Intent(this, DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_GAME_ID, game.id)
        )
    }

    private fun openList(source: String) {
        startActivity(
            Intent(this, GameListActivity::class.java)
                .putExtra(GameListActivity.EXTRA_SOURCE, source)
        )
    }
}