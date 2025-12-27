package com.example.volunteerhub.ui.organization

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.volunteerhub.databinding.ItemEventBinding
import com.google.firebase.firestore.DocumentSnapshot
import java.text.SimpleDateFormat // Tambahan untuk format tanggal yang rapi
import java.util.Locale

class EventAdapter(
    private val events: List<DocumentSnapshot>,
    private val onClick: (DocumentSnapshot) -> Unit,
    private val onLongClick: (DocumentSnapshot) -> Unit,
    private val onParticipantClick: (DocumentSnapshot) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {
    private val dateFormatter =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    class EventViewHolder(val binding: ItemEventBinding)
        : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val binding = ItemEventBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EventViewHolder(binding)
    }

    override fun getItemCount() = events.size

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val doc = events[position]

        holder.binding.tvTitle.text = doc.getString("title") ?: "-"

        // Firestore menyimpan tanggal sebagai Timestamp object
        val timestamp = doc.getTimestamp("date_start")

        if (timestamp != null) {
            val date = timestamp.toDate()
            holder.binding.tvDate.text = dateFormatter.format(timestamp.toDate())
        } else {
            holder.binding.tvDate.text = "-"
        }

        // klik -> edit event
        holder.itemView.setOnClickListener {
            onClick(doc)
        }

        // long klik -> delete event
        holder.itemView.setOnLongClickListener {
            onLongClick(doc)
            true
        }

        // tombol lihat peserta
        holder.binding.btnParticipants.setOnClickListener {
            onParticipantClick(doc)
        }
    }
}