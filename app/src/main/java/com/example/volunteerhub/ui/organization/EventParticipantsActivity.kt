package com.example.volunteerhub.ui.organization

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerhub.databinding.ActivityEventParticipantsBinding // Import Binding
import com.example.volunteerhub.model.Participant
import com.google.firebase.firestore.FirebaseFirestore

class EventParticipantsActivity : AppCompatActivity() {

    // Setup ViewBinding
    private lateinit var binding: ActivityEventParticipantsBinding

    private val db = FirebaseFirestore.getInstance()
    private val participants = mutableListOf<Participant>()
    private lateinit var adapter: ParticipantAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inisialisasi Binding
        binding = ActivityEventParticipantsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ambil data dari Intent dengan aman
        val eventId = intent.getStringExtra("EVENT_ID")
        val eventTitle = intent.getStringExtra("EVENT_TITLE")

        if (eventId == null) {
            Toast.makeText(this, "Event ID tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        title = eventTitle ?: "Daftar Peserta"

        // Setup RecyclerView menggunakan Binding (Tidak perlu findViewById lagi)
        binding.rvParticipants.layoutManager = LinearLayoutManager(this)

        adapter = ParticipantAdapter(participants)
        binding.rvParticipants.adapter = adapter

        loadParticipants(eventId)
        showLoading(true)
    }
    private fun loadParticipants(eventId: String) {
        showLoading(true)

        db.collection("event_participants")
            .whereEqualTo("eventId", eventId)
            .get()
            .addOnSuccessListener { snap ->
                participants.clear()

                if (snap.isEmpty) {
                    showEmpty()
                    return@addOnSuccessListener
                }

                var loadedCount = 0
                val total = snap.size()

                for (doc in snap) {
                    val userId = doc.getString("userId") ?: continue
                    val status = doc.getString("status") ?: "pending"
                    val joinedAt = doc.getTimestamp("joinedAt")

                    db.collection("users").document(userId)
                        .get()
                        .addOnSuccessListener { user ->
                            if (user.exists()) {
                                val participant = Participant(
                                    userId = userId,
                                eventId = eventId,
                                name = user.getString("name") ?: "Tanpa Nama",
                                email = user.getString("email") ?: "-",
                                status = status,
                                joinedAt = joinedAt
                                )

                                // Hindari duplikasi jika terpanggil berkali-kali
                                if (!participants.any { it.userId == userId }) {
                                    participants.add(participant)
                                    adapter.notifyItemInserted(participants.size - 1)
                                }
                            }

                            loadedCount++
                            if (loadedCount == total) {
                                showLoading(false)
                            }
                        }
                }
            }
            .addOnFailureListener {
                showEmpty()
                Toast.makeText(this, "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
    }
    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.rvParticipants.visibility = if (show) View.GONE else View.VISIBLE
        binding.tvEmptyState.visibility = View.GONE
    }

    private fun showEmpty() {
        binding.progressBar.visibility = View.GONE
        binding.rvParticipants.visibility = View.GONE
        binding.tvEmptyState.visibility = View.VISIBLE
    }

}