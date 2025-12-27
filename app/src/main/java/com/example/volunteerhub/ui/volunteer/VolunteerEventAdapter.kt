package com.example.volunteerhub.ui.volunteer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.volunteerhub.R
import com.example.volunteerhub.model.Event
import java.text.SimpleDateFormat
import java.util.Locale

class VolunteerEventAdapter(
    private val events: List<Event>,
    private val onItemClick: (Event) -> Unit,
    // Parameter onJoinClick dan onLeaveClick tetap ada agar tidak merubah konstruktor di activity lain,
    // tapi kita tidak gunakan di dashboard untuk menyederhanakan UI.
    private val onJoinClick: (Event) -> Unit = {},
    private val onLeaveClick: (Event) -> Unit = {}
) : RecyclerView.Adapter<VolunteerEventAdapter.EventViewHolder>() {

    inner class EventViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivPoster: ImageView = view.findViewById(R.id.ivEventPoster)
        val title: TextView = view.findViewById(R.id.tvTitle)
        val location: TextView = view.findViewById(R.id.tvLocation)
        val capacity: TextView = view.findViewById(R.id.tvCapacity) // Sekarang aman karena sudah ada di XML
        val btnDetail: Button = view.findViewById(R.id.btnDetail)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event_volunteer, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]

        // Load Poster menggunakan Glide
        if (!event.posterUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(event.posterUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(holder.ivPoster)
        }

        holder.title.text = event.title
        holder.location.text = event.location?.address ?: "-"
        holder.capacity.text = "Kapasitas: ${event.registered_count} / ${event.capacity}"

        // Tombol Lihat Informasi (btnDetail) mengarahkan ke halaman Detail
        holder.btnDetail.text = "LIHAT INFORMASI EVENT"
        holder.btnDetail.isEnabled = true
        holder.btnDetail.setOnClickListener {
            onItemClick(event)
        }

        // Klik pada seluruh kartu juga membuka detail
        holder.itemView.setOnClickListener {
            onItemClick(event)
        }
    }

    override fun getItemCount() = events.size
}