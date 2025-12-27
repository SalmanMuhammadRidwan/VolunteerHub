package com.example.volunteerhub.auth

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.volunteerhub.R
import com.example.volunteerhub.ui.volunteer.VolunteerDashboardActivity
import com.example.volunteerhub.ui.organization.OrgDashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginFragment : Fragment() {

    private val repo = AuthRepository()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        s: Bundle?
    ): View {

        val v = inflater.inflate(R.layout.fragment_login, container, false)

        val email = v.findViewById<EditText>(R.id.edtEmailLogin)
        val pass = v.findViewById<EditText>(R.id.edtPasswordLogin)
        val btn = v.findViewById<Button>(R.id.btnLogin)

        btn.setOnClickListener {
            repo.login(
                email.text.toString(),
                pass.text.toString()
            ) { ok, msg ->
                if (ok) {
                    fetchUserRoleAndRedirect()
                } else {
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

        return v
    }

    // 🔽 INI FUNGSI BARU (DITARUH DI SINI)
    private fun fetchUserRoleAndRedirect() {
        val uid = FirebaseAuth.getInstance().uid ?: return

        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val role = doc.getString("role") ?: "volunteer"
                goToDashboard(role)
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Gagal ambil role", Toast.LENGTH_SHORT).show()
            }
    }

    // 🔽 INI JUGA DI DALAM LoginFragment
    private fun goToDashboard(role: String) {
        val ctx = requireContext()

        if (role == "volunteer") {
            startActivity(Intent(ctx, VolunteerDashboardActivity::class.java))
        } else if (role == "organization") {
            startActivity(Intent(ctx, OrgDashboardActivity::class.java))
        }

        requireActivity().finish()
    }
}
