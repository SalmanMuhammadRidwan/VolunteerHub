package com.example.volunteerhub.ui.organization

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerhub.auth.AuthUtils
import com.example.volunteerhub.databinding.ActivityOrgProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OrgProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrgProfileBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrgProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadOrgData()

        binding.btnLogoutOrg.setOnClickListener {
            AuthUtils.logout(this)
        }
    }

    private fun loadOrgData() {
        val uid = auth.uid ?: return

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.tvOrgName.text = doc.getString("name") ?: "N/A"
                    binding.tvOrgEmail.text = doc.getString("email") ?: "N/A"
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memuat profil", Toast.LENGTH_SHORT).show()
            }
    }
}