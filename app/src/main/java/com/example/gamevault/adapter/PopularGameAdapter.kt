package com.example.gamevault.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gamevault.R
import com.example.gamevault.data.FeaturedGame
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.ItemPopularGameBinding
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

class PopularGameAdapter(
    private val grid: Boolean = false,
    private val onClick: (FeaturedGame) -> Unit
) : RecyclerView.Adapter<PopularGameAdapter.VH>() {

    private var items: List<FeaturedGame> = emptyList()

    inner class VH(val binding: ItemPopularGameBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val holder = VH(
            ItemPopularGameBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
        if (grid) {
            val margin = (4 * parent.resources.displayMetrics.density).toInt()
            holder.binding.root.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(margin, margin, margin, margin) }
        }
        return holder
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val game = items[position]
        val cover = game.header_image
            ?: game.large_capsule_image
            ?: steamHeaderUrl(game.id)

        val portrait = "https://cdn.cloudflare.steamstatic.com/steam/apps/${game.id}/library_600x900.jpg"
        holder.binding.imgPopular.load(portrait) {
            crossfade(true)
            listener(onError = { _, _ ->
                holder.binding.imgPopular.load(cover) {
                    error(R.mipmap.gamevault_logo_foreground)
                }
            })
        }
        holder.binding.txtPopularName.text = game.name.orEmpty()

        val meta = buildMeta(game)
        holder.binding.txtPopularMeta.isVisible = meta.isNotEmpty()
        holder.binding.txtPopularMeta.text = meta

        holder.itemView.setOnClickListener { onClick(game) }
    }

    override fun getItemCount() = items.size

    fun submitList(newItems: List<FeaturedGame>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun buildMeta(game: FeaturedGame): String {
        game.subtitle?.let { return it }
        val price = formatPrice(game)
        val discount = game.discount_percent ?: 0
        return when {
            discount > 0 && price.isNotEmpty() -> "$price  -$discount%"
            discount > 0 -> "-$discount%"
            else -> price
        }
    }

    private fun formatPrice(game: FeaturedGame): String {
        val price = game.final_price ?: return ""
        return runCatching {
            val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
            formatter.currency = Currency.getInstance(game.currency ?: "BRL")
            formatter.format(price / 100.0)
        }.getOrDefault("")
    }
}
