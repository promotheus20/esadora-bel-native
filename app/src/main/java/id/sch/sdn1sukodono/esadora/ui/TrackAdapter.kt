package id.sch.sdn1sukodono.esadora.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import id.sch.sdn1sukodono.esadora.data.MusicTrack
import id.sch.sdn1sukodono.esadora.databinding.ItemTrackBinding

class TrackAdapter(
    private val onTrackClicked: (MusicTrack) -> Unit
) : RecyclerView.Adapter<TrackAdapter.VH>() {

    private var items: List<MusicTrack> = emptyList()
    private var activeTrackId: String = ""

    fun submitList(newItems: List<MusicTrack>, playingId: String) {
        items = newItems
        activeTrackId = playingId
        notifyDataSetChanged()
    }

    fun setActiveTrackId(id: String) {
        if (activeTrackId == id) return
        activeTrackId = id
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.tvTrackTitle.text = item.title
        holder.binding.tvTrackSubtitle.text = item.subtitle
        holder.binding.tvTrackBadge.text = item.badge
        holder.binding.root.isSelected = (item.id == activeTrackId)
        holder.binding.root.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos in items.indices) onTrackClicked(items[pos])
        }
    }

    override fun getItemCount(): Int = items.size

    class VH(val binding: ItemTrackBinding) : RecyclerView.ViewHolder(binding.root)
}
