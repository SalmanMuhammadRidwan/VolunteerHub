package com.example.volunteerhub.ui.volunteer

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.volunteerhub.R
import com.example.volunteerhub.model.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class JoinedEventActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VolunteerEventAdapter
    private val joinedEvents = mutableListOf<Event>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_joined_event)

        recyclerView = findViewById(R.id.rvJoinedEvents)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = VolunteerEventAdapter(
            events = joinedEvents,
            onJoinClick = {}, // Kosongkan jika tidak dipakai
            onLeaveClick = { event -> leaveEvent(event) },
            // TAMBAHKAN BARIS DI BAWAH INI
            onItemClick = { event ->
                // TODO: Tambahkan kode untuk pindah ke DetailActivity
                // Contoh:
                // val intent = Intent(this, EventDetailActivity::class.java)
                // intent.putExtra("EVENT_ID", event.id)
                // startActivity(intent)
                Toast.makeText(this, "Klik event: ${event.title}", Toast.LENGTH_SHORT).show()
            }
        )

        recyclerView.adapter = adapter

        loadJoinedEvents()
    }

    private fun loadJoinedEvents() {
        val userId = FirebaseAuth.getInstance().uid ?: return
        val db = FirebaseFirestore.getInstance()

        db.collection("event_participants")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "approved")
            .get()
            .addOnSuccessListener { snap ->

                joinedEvents.clear()

                if (snap.isEmpty) {
                    adapter.notifyDataSetChanged()
                    return@addOnSuccessListener
                }

                snap.forEach { doc ->
                    val eventId = doc.getString("eventId") ?: return@forEach

                    db.collection("events")
                        .document(eventId)
                        .get()
                        .addOnSuccessListener { eventDoc ->
                            if (!eventDoc.exists()) return@addOnSuccessListener

                            val event = eventDoc.toObject(Event::class.java)
                                ?.copy(id = eventDoc.id)
                                ?: return@addOnSuccessListener

                            event.isJoined = true
                            event.participantStatus = "approved"

                            joinedEvents.add(event)
                            adapter.notifyDataSetChanged()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
            }
    }


    private fun leaveEvent(event: Event) {
        val userId = FirebaseAuth.getInstance().uid ?: return
        val db = FirebaseFirestore.getInstance()

        // Cari dulu dokumen di event_participants yang userId dan eventId-nya cocok
        db.collection("event_participants")
            .whereEqualTo("eventId", event.id)
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) return@addOnSuccessListener

                val docId = snap.documents[0].id
                val eventRef = db.collection("events").document(event.id)
                val participantRef = db.collection("event_participants").document(docId)

                db.runTransaction { transaction ->
                    transaction.delete(participantRef)

                    val eventSnap = transaction.get(eventRef)
                    val count = eventSnap.getLong("registered_count") ?: 0
                    if (count > 0) {
                        transaction.update(eventRef, "registered_count", count - 1)
                    }
                }.addOnSuccessListener {
                    Toast.makeText(this, "Berhasil keluar", Toast.LENGTH_SHORT).show()
                    loadJoinedEvents()
                }.addOnFailureListener { e ->
                    Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }
}
