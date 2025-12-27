package com.example.volunteerhub.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerhub.R
import com.example.volunteerhub.databinding.ActivityAuthBinding
import com.example.volunteerhub.ui.volunteer.VolunteerDashboardActivity
import com.example.volunteerhub.ui.organization.OrgDashboardActivity
import com.google.android.gms.auth.api.signin.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var googleClient: GoogleSignInClient

    private val auth = Firebase.auth
    private val users = Firebase.firestore.collection("users")

    /* =========================
       AUTO LOGIN (SESSION)
    ========================= */
    override fun onStart() {
        super.onStart()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            redirectByRole(currentUser.uid)
        }
    }

    /* =========================
       ON CREATE
    ========================= */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Default fragment → Login
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, LoginFragment())
            .commit()

        setupGoogleSignIn()

        binding.btnGoogle.setOnClickListener {
            googleLauncher.launch(googleClient.signInIntent)
        }

        binding.btnToRegister.setOnClickListener {
            supportFragmentManager.beginTransaction()
                .replace(R.id.authContainer, RegisterFragment())
                .commit()
        }

        binding.btnToLogin.setOnClickListener {
            supportFragmentManager.beginTransaction()
                .replace(R.id.authContainer, LoginFragment())
                .commit()
        }
    }

    /* =========================
       GOOGLE SIGN IN
    ========================= */
    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleClient = GoogleSignIn.getClient(this, gso)
    }

    private val googleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val task = GoogleSignIn.getSignedInAccountFromIntent(it.data)
        try {
            val account = task.getResult(ApiException::class.java)!!
            firebaseAuthGoogle(account.idToken!!)
        } catch (e: Exception) {
            Toast.makeText(this, "Login Google gagal!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun firebaseAuthGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener {
                val user = auth.currentUser!!

                users.document(user.uid).get().addOnSuccessListener { doc ->
                    // Jika user baru (belum ada di Firestore)
                    if (!doc.exists()) {
                        val data = mapOf(
                            "name" to (user.displayName ?: "User"),
                            "email" to user.email,
                            "role" to "volunteer",
                            "joined_at" to FieldValue.serverTimestamp()
                        )
                        users.document(user.uid).set(data)
                            .addOnSuccessListener {
                                goToDashboard("volunteer")
                            }
                    } else {
                        val role = doc.getString("role") ?: "volunteer"
                        goToDashboard(role)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Google Auth Gagal", Toast.LENGTH_SHORT).show()
            }
    }

    /* =========================
       REDIRECT BY ROLE
    ========================= */
    private fun redirectByRole(uid: String) {
        users.document(uid).get()
            .addOnSuccessListener { doc ->
                val role = doc.getString("role")
                if (role != null) {
                    goToDashboard(role)
                }
            }
    }

    fun goToDashboard(role: String) {
        val intent = when (role) {
            "organization" -> Intent(this, OrgDashboardActivity::class.java)
            else -> Intent(this, VolunteerDashboardActivity::class.java)
        }

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
