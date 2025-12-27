package com.example.volunteerhub.auth

import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import com.google.firebase.Firebase

class AuthRepository {

    private val auth = Firebase.auth
    private val firestore = Firebase.firestore

    fun register(
        email: String,
        password: String,
        name: String,
        role: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (email.isBlank() || password.length < 6 || name.isEmpty()) {
            onResult(false, "Email/Password minimal 6 karakter, Name tidak boleh kosong.")
            return
        }

        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val user = auth.currentUser!!
                val data = hashMapOf(
                    "name" to name,
                    "email" to email,
                    "role" to role,
                    "joined_at" to FieldValue.serverTimestamp(),
                    "total_hours" to 0
                )

                firestore.collection("users").document(user.uid)
                    .set(data)
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { e -> onResult(false, e.message) }

            } else onResult(false, task.exception?.message)
        }
    }

    fun login(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (email.isBlank() || password.isBlank())
            onResult(false, "Email dan Password wajib diisi.")

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) onResult(true, null)
                else onResult(false, task.exception?.message)
            }
    }
}
