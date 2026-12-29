package com.mohamedkabel.nazzel

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mohamedkabel.nazzel.databinding.ItemSearchResultBinding

class SearchAdapter(
    private val onClick: (SearchResult) -> Unit
) : RecyclerView.Adapter<SearchAdapter.VH>() {

    private val items = mutableListOf<SearchResult>()

    class VH(val binding: ItemSearchResultBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(list: List<SearchResult>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSearchResultBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val b = holder.binding
        b.txtTitle.text = item.title
        b.txtMeta.text = if (item.duration.isBlank()) item.channel else "${item.channel} • ${item.duration}"
        b.imgThumb.load(item.thumbnail) {
            crossfade(true)
            placeholder(R.color.surface_2)
            error(R.color.surface_2)
        }
        b.root.setOnClickListener { onClick(item) }
    }
}
