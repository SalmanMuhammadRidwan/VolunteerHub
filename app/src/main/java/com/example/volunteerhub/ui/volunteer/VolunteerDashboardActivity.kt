package com.example.volunteerhub.ui.volunteer

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.volunteerhub.R
import com.example.volunteerhub.auth.AuthUtils
import com.example.volunteerhub.databinding.ActivityVolunteerDashboardBinding
import com.example.volunteerhub.model.Event
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class VolunteerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVolunteerDashboardBinding
    private val db = FirebaseFirestore.getInstance()
    private val eventList = mutableListOf<Event>()
    private lateinit var adapter: VolunteerEventAdapter

    // Simpan listener agar bisa dihentikan saat activity hancur
    private var eventListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVolunteerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        setupRecyclerView()
        loadEvents()
    }

    private fun setupRecyclerView() {
        adapter = VolunteerEventAdapter(
            eventList,
            onItemClick = { event ->
                val intent = Intent(this, EventDetailActivity::class.java)
                intent.putExtra("eventId", event.id)
                startActivity(intent)
            },
            onJoinClick = {},
            onLeaveClick = {}
        )
        binding.rvVolunteerDashboard.layoutManager = LinearLayoutManager(this)
        binding.rvVolunteerDashboard.adapter = adapter
    }

    private fun loadEvents() {
        binding.progressBarVolunteer.visibility = View.VISIBLE

        // Menggunakan addSnapshotListener agar data (seperti kapasitas) sinkron secara otomatis
        eventListener = db.collection("events")
            .whereEqualTo("status", "published")
            .addSnapshotListener { snap, error ->
                binding.progressBarVolunteer.visibility = View.GONE

                if (error != null) {
                    Toast.makeText(this, "Gagal memuat data real-time", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snap != null) {
                    eventList.clear()
                    for (doc in snap) {
                        val event = doc.toObject(Event::class.java).copy(id = doc.id)
                        eventList.add(event)
                    }
                    adapter.notifyDataSetChanged()
                    binding.tvEmptyEvent.visibility = if (eventList.isEmpty()) View.VISIBLE else View.GONE
                }
            }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_dashboard, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menuProfile -> {
                startActivity(Intent(this, VolunteerProfileActivity::class.java))
                true
            }
            R.id.menuLogout -> {
                AuthUtils.logout(this)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Hentikan listener saat activity ditutup untuk menghemat memory
        eventListener?.remove()
    }
}