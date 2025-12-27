package com.example.volunteerhub.ui.volunteer

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.volunteerhub.databinding.ActivityEventDetailBinding
import com.example.volunteerhub.model.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class EventDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEventDetailBinding
    private val db = FirebaseFirestore.getInstance()
    private val userId by lazy { FirebaseAuth.getInstance().uid }
    private lateinit var eventId: String
    private lateinit var event: Event
    private var participantStatus: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEventDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (userId == null) {
            finish()
            return
        }

        eventId = intent.getStringExtra("eventId") ?: return

        binding.btnAction.text = "Memuat..."
        binding.btnAction.isEnabled = false

        loadEventDetail()
    }

    private fun loadEventDetail() {
        db.collection("events").document(eventId)
            .get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    finish()
                    return@addOnSuccessListener
                }

                val e = doc.toObject(Event::class.java)
                if (e == null) {
                    Toast.makeText(this, "Data event rusak", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }
                event = e.copy(id = doc.id)

                showEvent()
                checkJoinStatus()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memuat detail", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showEvent() {
        binding.tvTitle.text = event.title
        binding.tvDescription.text = event.description
        binding.tvLocation.text = event.location?.address ?: "-"
        binding.tvCapacity.text = "Kapasitas: ${event.registered_count} / ${event.capacity}"

        binding.tvDate.text = event.date_start?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(it)
        } ?: "-"

        // Di dalam showEvent()
        if (!event.posterUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(event.posterUrl)
                .into(binding.ivEventPoster)

            binding.ivEventPoster.setOnClickListener {
                showFullImage(event.posterUrl) // Memperbesar poster saat ditekan
            }
        }
    }

    private fun showFullImage(url: String?) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val imageView = ImageView(this)

        // Atur agar gambar fullscreen tetap proporsional
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER

        Glide.with(this).load(url).into(imageView)

        imageView.setOnClickListener { dialog.dismiss() }
        dialog.setContentView(imageView)
        dialog.show()
    }

    private fun checkJoinStatus() {
        val ref = db.collection("event_participants").document("${eventId}_$userId")

        ref.get()
            .addOnSuccessListener { doc ->
                participantStatus = if (doc != null && doc.exists()) {
                    doc.getString("status")
                } else {
                    null
                }
                updateButton()
            }
            .addOnFailureListener {
                participantStatus = null
                updateButton()
            }
    }

    private fun updateButton() {
        binding.btnAction.isEnabled = true

        when (participantStatus) {
            "pending" -> {
                binding.btnAction.text = "Menunggu Persetujuan"
                binding.btnAction.isEnabled = false
            }
            "approved" -> {
                binding.btnAction.text = "Leave Event"
                binding.btnAction.setOnClickListener { leaveEvent() }
            }
            "rejected" -> {
                binding.btnAction.text = "Pendaftaran Ditolak"
                binding.btnAction.isEnabled = false
            }
            else -> {
                if (event.registered_count >= event.capacity) {
                    binding.btnAction.text = "Event Penuh"
                    binding.btnAction.isEnabled = false
                } else {
                    binding.btnAction.text = "Join Event"
                    binding.btnAction.setOnClickListener { joinEvent() }
                }
            }
        }
    }

    private fun joinEvent() {
        val participantRef = db.collection("event_participants").document("${eventId}_$userId")

        db.runTransaction { tx ->
            if (tx.get(participantRef).exists()) {
                throw Exception("Sudah mendaftar")
            }

            tx.set(participantRef, mapOf(
                "eventId" to eventId,
                "userId" to userId,
                "status" to "pending",
                "joinedAt" to FieldValue.serverTimestamp()
            ))
        }.addOnSuccessListener {
            Toast.makeText(this, "Berhasil mendaftar!", Toast.LENGTH_SHORT).show()
            loadEventDetail()
        }.addOnFailureListener {
            Toast.makeText(this, "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun leaveEvent() {
        val eventRef = db.collection("events").document(eventId)
        val participantRef = db.collection("event_participants").document("${eventId}_$userId")

        db.runTransaction { tx ->
            // --- LANGKAH 1: SEMUA PEMBACAAN DATA (READS) WAJIB DI ATAS ---
            val participantSnap = tx.get(participantRef)
            val eventSnap = tx.get(eventRef)

            // Ambil status sebelum menghapus dokumen
            val status = participantSnap.getString("status")
            val currentCount = eventSnap.getLong("registered_count") ?: 0

            // --- LANGKAH 2: SEMUA PENULISAN DATA (WRITES) WAJIB DI BAWAH ---
            // Hapus data partisipan
            tx.delete(participantRef)

            // Hanya kurangi kuota jika status sebelumnya adalah 'approved'
            if (status == "approved") {
                if (currentCount > 0) {
                    tx.update(eventRef, "registered_count", currentCount - 1)
                }
            }

            null // Transaksi selesai dengan sukses
        }.addOnSuccessListener {
            Toast.makeText(this, "Berhasil keluar dari event", Toast.LENGTH_SHORT).show()
            loadEventDetail() // Refresh tampilan
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}