package com.example.volunteerhub.ui.organization

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.volunteerhub.R
import com.example.volunteerhub.model.Participant
import com.google.firebase.firestore.FirebaseFirestore

class ParticipantAdapter(
    private val list: MutableList<Participant> // 🔥 ubah ke MutableList
) : RecyclerView.Adapter<ParticipantAdapter.VH>() {

    private val db = FirebaseFirestore.getInstance()

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.tvName)
        val email: TextView = v.findViewById(R.id.tvEmail)
        val status: TextView = v.findViewById(R.id.tvStatus)
        val btnApprove: Button = v.findViewById(R.id.btnApprove)
        val btnReject: Button = v.findViewById(R.id.btnReject)
        val layoutAction: LinearLayout = v.findViewById(R.id.layoutAction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_participant, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = list[position]

        holder.name.text = p.name
        holder.email.text = p.email
        holder.status.text = holder.itemView.context.getString(R.string.status_format, p.status)
        holder.btnApprove.isEnabled = true
        holder.btnReject.isEnabled = true

        // 🔥 LOGIKA VISIBILITAS TOMBOL
        if (p.status == "pending") {
            holder.layoutAction.visibility = View.VISIBLE
        } else {
            holder.layoutAction.visibility = View.GONE
        }

        holder.btnApprove.setOnClickListener {
            // 🔥 Kirim context dari holder.itemView.context
            updateStatus(p, "approved", position, holder.itemView.context)
            holder.btnApprove.isEnabled = false
        }

        holder.btnReject.setOnClickListener {
            // 🔥 Kirim context dari holder.itemView.context
            updateStatus(p, "rejected", position, holder.itemView.context)
            holder.btnReject.isEnabled = false
        }
    }

    private fun updateStatus(
        p: Participant,
        newStatus: String,
        position: Int,
        context: android.content.Context
    ) {
        val participantRef = db.collection("event_participants")
            .document("${p.eventId}_${p.userId}")

        val eventRef = db.collection("events")
            .document(p.eventId)

        db.runTransaction { tx ->
            // --- LANGKAH 1: SEMUA PEMBACAAN DATA (READS) DI ATAS ---
            val participantSnap = tx.get(participantRef)
            val eventSnap = tx.get(eventRef)

            val oldStatus = participantSnap.getString("status") ?: "pending"

            // Jika status sudah sama, tidak perlu lanjut
            if (oldStatus == newStatus) return@runTransaction

            // Ambil data event untuk validasi kuota
            val count = eventSnap.getLong("registered_count") ?: 0
            val capacity = eventSnap.getLong("capacity") ?: 0

            // --- LANGKAH 2: LOGIKA VALIDASI ---
            if (oldStatus == "pending" && newStatus == "approved") {
                if (count >= capacity) {
                    throw Exception("Event sudah penuh!")
                }
            }

            // --- LANGKAH 3: SEMUA PENULISAN DATA (WRITES) DI BAWAH ---
            // Update status peserta
            tx.update(participantRef, "status", newStatus)

            // Update jumlah pendaftar di dokumen event
            if (oldStatus == "pending" && newStatus == "approved") {
                tx.update(eventRef, "registered_count", count + 1)
            } else if (oldStatus == "approved" && newStatus == "rejected") {
                tx.update(eventRef, "registered_count", if (count > 0) count - 1 else 0)
            }

            null // Transaksi selesai
        }.addOnSuccessListener {
            p.status = newStatus
            notifyItemChanged(position)
            Toast.makeText(context, "Berhasil: $newStatus", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener {
            Toast.makeText(context, it.message ?: "Gagal update status", Toast.LENGTH_SHORT).show()
            notifyItemChanged(position) // Reset tombol agar bisa diklik lagi
        }
    }


    override fun getItemCount(): Int = list.size
}
