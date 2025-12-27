package com.example.volunteerhub.ui.volunteer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerhub.auth.LoginFragment
import com.example.volunteerhub.databinding.ActivityVolunteerProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class VolunteerProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVolunteerProfileBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVolunteerProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tombol kembali di Toolbar (Jika Anda pakai Toolbar di XML)
        // supportActionBar?.setDisplayHomeAsUpEnabled(true)

        loadUserProfile()

        // 1. Hubungkan ke JoinedEventsActivity
        binding.btnGoToJoinedEvents.setOnClickListener {
            val intent = Intent(this, JoinedEventActivity::class.java)
            startActivity(intent)
        }

        // 2. Tombol Logout (Jika ada di layout profile juga)
        binding.btnLogoutProfile?.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginFragment::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    private fun loadUserProfile() {
        val uid = auth.uid ?: return
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.tvProfileName.text = doc.getString("name") ?: "Nama Tidak Ada"
                    binding.tvProfileEmail.text = doc.getString("email") ?: "Email Tidak Ada"

                    // Jika Anda punya field bio atau telepon bisa ditambahkan di sini
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal mengambil data profil", Toast.LENGTH_SHORT).show()
            }
    }
}