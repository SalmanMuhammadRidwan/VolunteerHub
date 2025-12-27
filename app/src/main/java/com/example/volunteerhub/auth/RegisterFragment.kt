package com.example.volunteerhub.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.volunteerhub.R

class RegisterFragment : Fragment() {

    private val repo = AuthRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val v = inflater.inflate(R.layout.fragment_register, container, false)

        val name = v.findViewById<EditText>(R.id.edtName)
        val email = v.findViewById<EditText>(R.id.edtEmail)
        val pass = v.findViewById<EditText>(R.id.edtPassword)
        val roleGroup = v.findViewById<RadioGroup>(R.id.radioRole)
        val btn = v.findViewById<Button>(R.id.btnRegister)

        btn.setOnClickListener {

            val roleValue = when (roleGroup.checkedRadioButtonId) {
                R.id.roleOrganization -> "organization"
                else -> "volunteer"
            }

            repo.register(
                email = email.text.toString(),
                password = pass.text.toString(),
                name = name.text.toString(),
                role = roleValue
            ) { ok, msg ->

                if (ok) {
                    // 🔥 langsung ke dashboard sesuai role
                    (activity as AuthActivity).let {
                        it.goToDashboard(roleValue)
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        msg ?: "Registrasi gagal",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        return v
    }
}
