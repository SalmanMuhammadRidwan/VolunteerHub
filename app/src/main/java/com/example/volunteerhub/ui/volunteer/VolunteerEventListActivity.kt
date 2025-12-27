package com.example.volunteerhub.ui.volunteer

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.volunteerhub.R
import com.example.volunteerhub.model.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class VolunteerEventListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VolunteerEventAdapter
    private val eventList = mutableListOf<Event>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_volunteer_event_list)

        recyclerView = findViewById(R.id.rvEvents)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = VolunteerEventAdapter(
            eventList,
            onItemClick = { event ->
                val intent = Intent(this, EventDetailActivity::class.java)
                intent.putExtra("eventId", event.id)
                startActivity(intent)
            },
            onJoinClick = { event -> joinEvent(event) },
            onLeaveClick = { event -> leaveEvent(event) }
        )

        recyclerView.adapter = adapter
        loadEvents()
    }

    private fun loadEvents() {
        updateUI(true)

        val userId = FirebaseAuth.getInstance().uid ?: return
        val db = FirebaseFirestore.getInstance()

        db.collection("event_participants")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { joinedSnap ->

                val joinedMap = joinedSnap.documents.associate {
                    it.getString("eventId")!! to it.getString("status")
                }

                db.collection("events")
                    .whereEqualTo("status", "published")
                    .get()
                    .addOnSuccessListener { eventSnap ->

                        eventList.clear()

                        for (doc in eventSnap) {
                            val event = doc.toObject(Event::class.java)
                                .copy(id = doc.id)

                            if (joinedMap.containsKey(event.id)) {
                                event.isJoined = true
                                event.participantStatus = joinedMap[event.id]
                            }

                            eventList.add(event)
                        }

                        adapter.notifyDataSetChanged()
                        updateUI(false)
                    }
            }
    }


    /**
     * JOIN EVENT → status = pending
     * ❗ TIDAK update registered_count
     */
    private fun joinEvent(event: Event) {
        val userId = FirebaseAuth.getInstance().uid ?: return
        val db = FirebaseFirestore.getInstance()

        val participantRef = db.collection("event_participants")
            .document("${event.id}_$userId")

        db.runTransaction { transaction ->

            if (transaction.get(participantRef).exists()) {
                throw Exception("Kamu sudah join event ini")
            }

            transaction.set(participantRef, mapOf(
                "eventId" to event.id,
                "userId" to userId,
                "status" to "pending",
                "joinedAt" to FieldValue.serverTimestamp()
            ))

        }.addOnSuccessListener {
            Toast.makeText(this, "Menunggu persetujuan organisasi", Toast.LENGTH_SHORT).show()
            loadEvents()
        }.addOnFailureListener {
            Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * LEAVE EVENT
     * - pending → hapus saja
     * - approved → hapus + kurangi registered_count
     */
    private fun leaveEvent(event: Event) {
        val userId = FirebaseAuth.getInstance().uid ?: return
        val db = FirebaseFirestore.getInstance()

        val participantRef = db.collection("event_participants")
            .document("${event.id}_$userId")
        val eventRef = db.collection("events").document(event.id)

        db.runTransaction { transaction ->
            val participantSnap = transaction.get(participantRef)
            if (!participantSnap.exists()) throw Exception("Belum join")

            val status = participantSnap.getString("status")
            transaction.delete(participantRef)

            // HANYA kurangi count jika user sudah masuk daftar tetap (approved)
            if (status == "approved") {
                val eventSnap = transaction.get(eventRef)
                val current = eventSnap.getLong("registered_count") ?: 0
                if (current > 0) {
                    transaction.update(eventRef, "registered_count", current - 1)
                }
            }
        }.addOnSuccessListener {
            Toast.makeText(this, "Berhasil dibatalkan", Toast.LENGTH_SHORT).show()
            loadEvents()
        }.addOnFailureListener {
            Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
        }
    }
    private fun updateUI(isLoading: Boolean) {
        findViewById<View>(R.id.progressBarEvent).visibility =
            if (isLoading) View.VISIBLE else View.GONE

        recyclerView.visibility =
            if (isLoading) View.GONE else View.VISIBLE

        findViewById<View>(R.id.tvEmpty).visibility =
            if (!isLoading && eventList.isEmpty()) View.VISIBLE else View.GONE
    }

}
