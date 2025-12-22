package com.example.tarify

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        // AUTO-LOGIN (kalau sudah login, langsung Home)
        if (auth.currentUser != null) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        val edtEmail = findViewById<EditText>(R.id.edt_email)
        val edtPassword = findViewById<EditText>(R.id.edt_password)
        val btnLogin = findViewById<Button>(R.id.btn_login)
        val btnRegister = findViewById<Button>(R.id.btn_register)
        val txtForgot = findViewById<TextView>(R.id.txt_forgot)

        // LOGIN
        btnLogin.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val pass = edtPassword.text.toString().trim()

            if (email.isEmpty() || pass.isEmpty()) {
                toast("Isi email & password")
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener {
                    toast("Login berhasil")
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                }
                .addOnFailureListener {
                    toast(it.message ?: "Login gagal")
                }
        }

        // REGISTER
        btnRegister.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val pass = edtPassword.text.toString().trim()

            if (email.isEmpty() || pass.length < 6) {
                toast("Password minimal 6 karakter")
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener {
                    toast("Akun berhasil dibuat, silakan login")
                }
                .addOnFailureListener {
                    toast(it.message ?: "Register gagal")
                }
        }

        // FORGOT PASSWORD
        txtForgot.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            if (email.isEmpty()) {
                toast("Masukkan email dulu")
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    toast("Email reset password terkirim")
                }
                .addOnFailureListener {
                    toast(it.message ?: "Gagal kirim email")
                }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
