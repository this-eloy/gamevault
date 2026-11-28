package com.example.gamevault.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gamevault.R
import com.example.gamevault.adapter.SuggestionAdapter
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.data.StoreSearchItem
import com.example.gamevault.data.SteamStoreClient
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.SheetCatalogGameBinding
import com.example.gamevault.model.Game
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CatalogGameBottomSheet : BottomSheetDialogFragment() {

    companion object {
        const val RESULT_KEY = "game_cataloged"
        private const val MIN_CHARS = 2
        private const val DEBOUNCE_MS = 350L
    }

    private var _binding: SheetCatalogGameBinding? = null
    private val binding get() = _binding!!

    private val dao by lazy { AppDatabase.get(requireContext()).gameDao() }
    private lateinit var adapter: SuggestionAdapter
    private var searchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = SheetCatalogGameBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SuggestionAdapter { item -> addGame(item) }
        binding.recyclerSugestoes.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerSugestoes.adapter = adapter

        // Cada letra digitada reinicia o timer: só busca quando o usuário para de digitar
        binding.etBuscaJogo.doAfterTextChanged { search(it?.toString().orEmpty()) }
        binding.etBuscaJogo.requestFocus()
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    private fun search(raw: String) {
        searchJob?.cancel()
        val term = raw.trim()

        if (term.length < MIN_CHARS) {
            adapter.submitList(emptyList())
            binding.progress.isInvisible = true
            showMessage(null)
            return
        }

        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(DEBOUNCE_MS)
            binding.progress.isInvisible = false
            try {
                val items = SteamStoreClient.api.search(term)
                    .items.orEmpty()
                    .filter { !it.name.isNullOrBlank() && (it.type == null || it.type == "app") }
                adapter.submitList(items)
                showMessage(if (items.isEmpty()) getString(R.string.catalogar_sem_resultados) else null)
            } catch (e: CancellationException) {
                throw e // busca antiga cancelada pela nova: não mexe na UI
            } catch (e: Exception) {
                adapter.submitList(emptyList())
                showMessage(getString(R.string.catalogar_erro))
            }
            binding.progress.isInvisible = true
        }
    }

    private fun showMessage(text: String?) {
        binding.tvEstado.isVisible = text != null
        binding.tvEstado.text = text
    }

    private fun addGame(item: StoreSearchItem) {
        val name = item.name.orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = requireContext().applicationContext

            if (dao.getByAppId(item.id) != null) {
                Toast.makeText(ctx, ctx.getString(R.string.catalogar_ja_existe, name), Toast.LENGTH_SHORT).show()
                return@launch
            }

            dao.insert(
                Game(
                    appId = item.id,
                    name = name,
                    imageUri = steamHeaderUrl(item.id),
                    source = Game.SOURCE_MANUAL
                )
            )
            Toast.makeText(ctx, ctx.getString(R.string.catalogar_adicionado, name), Toast.LENGTH_SHORT).show()

            // Avisa a biblioteca para recarregar a lista
            parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf())
        }
    }

    override fun onDestroyView() {
        searchJob?.cancel()
        _binding = null
        super.onDestroyView()
    }
}