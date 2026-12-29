package com.mohamedkabel.nazzel

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mohamedkabel.nazzel.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onOpen: (HistoryItem) -> Unit,
    private val onDelete: (HistoryItem) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private val items = mutableListOf<HistoryItem>()
    private val format = SimpleDateFormat("d MMM • h:mm a", Locale.forLanguageTag("ar"))

    class VH(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(list: List<HistoryItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val b = holder.binding
        b.txtTitle.text = item.title.ifBlank { item.url }
        b.txtMeta.text = kindLabel(item.kind) + " • " + format.format(Date(item.time))
        b.txtPath.text = item.path
        b.root.setOnClickListener { onOpen(item) }
        b.root.setOnLongClickListener {
            onDelete(item)
            true
        }
    }

    private fun kindLabel(kind: String): String = when (kind) {
        Downloader.Mode.VIDEO.name -> "فيديو"
        Downloader.Mode.AUDIO.name -> "صوت"
        Downloader.Mode.IMAGES.name -> "صور"
        else -> kind
    }
}
