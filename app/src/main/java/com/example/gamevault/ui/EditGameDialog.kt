package com.example.gamevault.ui

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.gamevault.R
import com.example.gamevault.data.AppDatabase
import com.example.gamevault.databinding.DialogEditGameBinding
import com.example.gamevault.model.Game
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class EditGameDialog : DialogFragment() {

    companion object {
        const val TAG = "EditGameDialog"
        const val RESULT_KEY = "edit_game_result"
        private const val ARG_GAME_ID = "arg_game_id"

        fun newInstance(gameId: Int) = EditGameDialog().apply {
            arguments = bundleOf(ARG_GAME_ID to gameId)
        }
    }

    private var _binding: DialogEditGameBinding? = null
    private val binding get() = _binding!!

    private val gameId: Int get() = requireArguments().getInt(ARG_GAME_ID)
    private var currentGame: Game? = null
    private var selectedImageUri: Uri? = null

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                _binding?.imgCapa?.load(uri)
            }
        }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogEditGameBinding.inflate(LayoutInflater.from(requireContext()))

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.jogo_editar_titulo)
            .setView(binding.root)
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton(R.string.jogo_salvar, null)
            .create()

        binding.btnEscolherImagem.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener { save() }
        }

        lifecycleScope.launch {
            val game = AppDatabase.get(requireContext()).gameDao().getById(gameId)
            if (_binding == null) return@launch
            if (game == null) {
                dismissAllowingStateLoss()
                return@launch
            }
            currentGame = game
            binding.etNome.setText(game.name)
            if (game.playtimeMinutes > 0) {
                binding.etTempo.setText(game.playtimeMinutes.toString())
            }
            binding.imgCapa.load(game.imageUri ?: R.mipmap.gamevault_logo_foreground)
        }

        return dialog
    }

    private fun save() {
        val game = currentGame ?: return
        val name = binding.etNome.text?.toString().orEmpty().trim()
        if (name.isEmpty()) {
            binding.layoutNome.error = getString(R.string.catalogar_manual_nome_obrigatorio)
            return
        }
        binding.layoutNome.error = null

        val playtime = binding.etTempo.text?.toString().orEmpty().trim()
            .toIntOrNull()?.coerceAtLeast(0) ?: 0
        val picked = selectedImageUri
        val ctx = requireContext().applicationContext

        lifecycleScope.launch {
            val savedImage = withContext(Dispatchers.IO) {
                picked?.let { copyImageToInternalStorage(ctx, it) }
            }
            if (picked != null && savedImage == null) {
                Toast.makeText(ctx, R.string.catalogar_manual_imagem_erro, Toast.LENGTH_SHORT).show()
                return@launch
            }
            try {
                AppDatabase.get(ctx).gameDao().update(
                    game.copy(
                        name = name,
                        playtimeMinutes = playtime,
                        imageUri = savedImage ?: game.imageUri
                    )
                )
                Toast.makeText(ctx, R.string.jogo_salvo, Toast.LENGTH_SHORT).show()
                parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf())
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(ctx, R.string.jogo_editar_erro, Toast.LENGTH_SHORT).show()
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

    override fun onDismiss(dialog: DialogInterface) {
        _binding = null
        super.onDismiss(dialog)
    }
}
