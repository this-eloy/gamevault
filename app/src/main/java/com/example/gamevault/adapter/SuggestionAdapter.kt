package com.example.gamevault.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gamevault.data.StoreSearchItem
import com.example.gamevault.data.steamHeaderUrl
import com.example.gamevault.databinding.ItemSuggestionBinding

class SuggestionAdapter(
    private val onClick: (StoreSearchItem) -> Unit
) : RecyclerView.Adapter<SuggestionAdapter.VH>() {

    private var items: List<StoreSearchItem> = emptyList()

    inner class VH(val binding: ItemSuggestionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemSuggestionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.txtSuggestionName.text = item.name.orEmpty()
        holder.binding.imgSuggestion.load(item.tiny_image ?: steamHeaderUrl(item.id))
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size

    fun submitList(newItems: List<StoreSearchItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}