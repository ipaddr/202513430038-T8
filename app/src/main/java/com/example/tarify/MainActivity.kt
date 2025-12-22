package com.example.tarify

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // 🔥 FORCE WRITE KE ROOT DATABASE
        val database = FirebaseDatabase.getInstance()
        val ref = database.getReference("/")   // ROOT

        ref.child("status").setValue("connected")
            .addOnSuccessListener {
                Log.d("FIREBASE", "DATA BERHASIL DITULIS")
            }
            .addOnFailureListener {
                Log.e("FIREBASE", "GAGAL TULIS", it)
            }

        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }, 3000)
    }
}
