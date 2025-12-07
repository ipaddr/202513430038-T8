package com.example.tarify

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Pastikan import database ini ada
import com.example.tarify.database.RideDao
import com.example.tarify.database.RideDatabase
import com.example.tarify.database.RideHistory

class OrderActivity : AppCompatActivity() {

    private lateinit var rideDao: RideDao
    private lateinit var buttonPesan: Button // Deklarasi variabel tombol

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order) // Error ini akan hilang setelah langkah 1

        // Inisialisasi Database
        val db = RideDatabase.getDatabase(this)
        rideDao = db.rideDao()

        // Hubungkan variabel dengan ID di XML
        buttonPesan = findViewById(R.id.buttonPesan)

        // Contoh data dummy (Anda bisa mengambil ini dari Intent jika dikirim dari HomeActivity)
        val origin = intent.getStringExtra("origin") ?: "Lokasi A"
        val dest = intent.getStringExtra("dest") ?: "Lokasi B"
        val jarak = intent.getDoubleExtra("distance", 0.0)
        val harga = intent.getIntExtra("price", 0)
        val vehicle = intent.getStringExtra("vehicle") ?: "Motor"

        // Set listener pada tombol
        buttonPesan.setOnClickListener {
            saveRideHistory(origin, dest, jarak, harga, vehicle)
        }
    }

    private fun saveRideHistory(
        originAddress: String,
        destinationAddress: String,
        jarak: Double,
        hargaTotal: Int,
        selectedVehicle: String
    ) {
        lifecycleScope.launch {
            val history = RideHistory(
                date = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date()),
                origin = originAddress,
                destination = destinationAddress,
                distanceKm = jarak,
                price = hargaTotal.toDouble(), // <--- PERBAIKAN DI SINI (tambahkan .toDouble())
                vehicleType = selectedVehicle
            )

            rideDao.insertRide(history)
            Toast.makeText(this@OrderActivity, "Riwayat tersimpan!", Toast.LENGTH_SHORT).show()

            // Opsional: Tutup activity setelah simpan
            finish()
        }
    }

}


