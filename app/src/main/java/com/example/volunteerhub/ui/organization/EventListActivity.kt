package com.example.volunteerhub.ui.organization

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerhub.databinding.ActivityEventListBinding
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class EventListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEventListBinding
    private val db = FirebaseFirestore.getInstance()
    private val events = mutableListOf<DocumentSnapshot>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEventListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerEvents.layoutManager = LinearLayoutManager(this)

        loadEvents()
    }

    private fun loadEvents() {
        db.collection("events")
            .orderBy("created_at")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                events.clear()
                if (snapshot != null) {
                    events.addAll(snapshot.documents)
                }

                binding.recyclerEvents.adapter = EventAdapter(
                    events,
                    onClick = { doc ->
                        val intent = Intent(this, EditEventActivity::class.java)
                        intent.putExtra("eventId", doc.id)
                        startActivity(intent)
                    },
                    onLongClick = { doc ->
                        deleteEvent(doc.id)
                    },
                    onParticipantClick = { doc ->
                        val intent = Intent(this, EventParticipantsActivity::class.java)
                        intent.putExtra("EVENT_ID", doc.id)
                        intent.putExtra("EVENT_TITLE", doc.getString("title"))
                        startActivity(intent)
                    }
                )
            }
    }

    private fun deleteEvent(id: String) {
        db.collection("events")
            .document(id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Event dihapus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
