package com.example.tarify

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({

            val currentUser = FirebaseAuth.getInstance().currentUser

            if (currentUser == null) {
                // BELUM LOGIN → KE LOGIN
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                // SUDAH LOGIN → KE HOME
                startActivity(Intent(this, HomeActivity::class.java))
            }

            finish()

        }, 2000)
    }
}
