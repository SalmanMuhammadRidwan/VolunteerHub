package com.example.volunteerhub.auth

import android.app.Activity
import android.content.Intent
import com.example.volunteerhub.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.firebase.auth.FirebaseAuth

object AuthUtils {

    fun logout(activity: Activity) {

        // Firebase logout
        FirebaseAuth.getInstance().signOut()

        // Google logout (jika login via Google)
        val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
            com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(activity.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        val googleClient = GoogleSignIn.getClient(activity, gso)
        googleClient.signOut()

        // Kembali ke AuthActivity
        val intent = Intent(activity, AuthActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        activity.startActivity(intent)
        activity.finish()
    }
}
