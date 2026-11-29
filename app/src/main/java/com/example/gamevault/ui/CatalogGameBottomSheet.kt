package com.example.gamevault.ui

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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
    private var selectedImageUri: Uri? = null

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                _binding?.imgManual?.load(uri)
            }
        }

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

        setupManualForm()
    }

    private fun setupManualForm() {
        binding.btnAdicionarManual.setOnClickListener { showManualForm(true) }
        binding.btnCancelarManual.setOnClickListener { showManualForm(false) }
        binding.btnEscolherImagem.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        binding.btnSalvarManual.setOnClickListener { saveManualGame() }
    }

    private fun showManualForm(show: Boolean) {
        binding.tvSubtituloCatalogo.setText(
            if (show) R.string.catalogar_manual_subtitulo else R.string.catalogar_subtitulo
        )
        binding.scrollManual.isVisible = show
        binding.btnAdicionarManual.isVisible = !show
        binding.etBuscaJogo.isVisible = !show
        binding.progress.isVisible = false
        binding.tvEstado.isVisible = false
        binding.recyclerSugestoes.isVisible = !show

        if (show) {
            searchJob?.cancel()
            binding.etNomeManual.requestFocus()
        } else {
            selectedImageUri = null
            binding.layoutNomeManual.error = null
            binding.etNomeManual.text?.clear()
            binding.etTempoManual.text?.clear()
            binding.imgManual.setImageDrawable(null)
        }
    }

    private fun saveManualGame() {
        val name = binding.etNomeManual.text?.toString().orEmpty().trim()
        if (name.isEmpty()) {
            binding.layoutNomeManual.error = getString(R.string.catalogar_manual_nome_obrigatorio)
            return
        }
        binding.layoutNomeManual.error = null

        if (selectedImageUri == null) {
            Toast.makeText(requireContext(), R.string.catalogar_manual_imagem_obrigatoria, Toast.LENGTH_SHORT).show()
            return
        }

        val playtime = binding.etTempoManual.text?.toString().orEmpty().trim()
            .toIntOrNull()?.coerceAtLeast(0) ?: 0
        val pickedImage = selectedImageUri
        val ctx = requireContext().applicationContext

        viewLifecycleOwner.lifecycleScope.launch {
            val savedImage = withContext(Dispatchers.IO) {
                pickedImage?.let { copyImageToInternalStorage(ctx, it) }
            }

            if (pickedImage != null && savedImage == null) {
                Toast.makeText(ctx, R.string.catalogar_manual_imagem_erro, Toast.LENGTH_SHORT).show()
                return@launch
            }

            try {
                dao.insert(
                    Game(
                        name = name,
                        imageUri = savedImage,
                        playtimeMinutes = playtime,
                        source = Game.SOURCE_NON_STEAM
                    )
                )
                Toast.makeText(ctx, ctx.getString(R.string.catalogar_adicionado, name), Toast.LENGTH_SHORT).show()
                parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf())
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(ctx, R.string.catalogar_manual_erro, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun copyImageToInternalStorage(context: Context, uri: Uri): String? =
        runCatching {
            val file = File(context.filesDir, "game_${System.currentTimeMillis()}.jpg")
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Could not open image")
            input.use { source ->
                file.outputStream().use { target -> source.copyTo(target) }
            }
            Uri.fromFile(file).toString()
        }.getOrNull()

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
        selectedImageUri = null
        _binding = null
        super.onDestroyView()
    }
}