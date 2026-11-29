package com.example.gamevault.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.gamevault.R
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.data.UserSettings
import com.example.gamevault.databinding.ActivityMainBinding
import com.example.gamevault.model.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val settings by lazy { UserSettings(this) }
    private val db by lazy { AppDatabase.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (settings.onboardingDone) {
            openLibrary()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnComecar.setOnClickListener { saveAndContinue() }
        binding.btnAgoraNao.setOnClickListener {
            settings.onboardingDone = true
            openLibrary()
        }

        binding.etNome.doAfterTextChanged { binding.layoutNome.error = null }
        binding.etSteamId.doAfterTextChanged { binding.layoutSteamId.error = null }

        lifecycleScope.launch {
            val profile = withContext(Dispatchers.IO) { db.profileDao().get() }
            if (binding.etNome.text.isNullOrBlank()) {
                binding.etNome.setText(profile?.name.orEmpty())
            }
        }
    }

    private fun saveAndContinue() {
        val name = binding.etNome.text?.toString().orEmpty().trim()
        val steamId = binding.etSteamId.text?.toString().orEmpty().trim()

        binding.layoutNome.error = null
        binding.layoutSteamId.error = null

        if (name.isBlank()) {
            binding.layoutNome.error = getString(R.string.onboarding_nome_obrigatorio)
            return
        }
        if (!UserSettings.isValidSteamId(steamId)) {
            binding.layoutSteamId.error = getString(R.string.onboarding_steam_id_invalido)
            return
        }

        binding.btnComecar.isEnabled = false
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val profile = db.profileDao().get() ?: Profile()
                    db.profileDao().save(profile.copy(name = name))
                }
                settings.steamId = steamId
                settings.onboardingDone = true
                openLibrary()
            } catch (_: Exception) {
                binding.btnComecar.isEnabled = true
                Toast.makeText(this@MainActivity, R.string.onboarding_erro, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openLibrary() {
        startActivity(
            Intent(this, LibraryActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        finish()
    }
}
