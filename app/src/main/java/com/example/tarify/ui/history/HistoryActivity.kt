package com.example.tarify

import android.app.AlertDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.tarify.database.RideDao
import com.example.tarify.database.RideDatabase
import com.example.tarify.database.RideHistory
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private lateinit var btnDeleteAll: Button
    private lateinit var btnBack: ImageButton // Variabel tombol back

    private lateinit var db: RideDatabase
    private lateinit var rideDao: RideDao
    private var historyList: MutableList<RideHistory> = mutableListOf()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // 1. Inisialisasi View
        listView = findViewById(R.id.list_history)
        btnDeleteAll = findViewById(R.id.btn_delete_all)
        btnBack = findViewById(R.id.btn_back) // Init tombol back

        // 2. Setup Tombol Back
        btnBack.setOnClickListener {
            finish() // Menutup activity ini dan kembali ke activity sebelumnya (Home)
        }

        // 3. Database
        db = RideDatabase.getDatabase(this)
        rideDao = db.rideDao()

        loadHistory()

        // 4. Hapus Semua
        btnDeleteAll.setOnClickListener {
            if (historyList.isEmpty()) {
                Toast.makeText(this, "Riwayat masih kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("Hapus Semua?")
                .setMessage("Semua riwayat akan dihapus.")
                .setPositiveButton("Hapus") { _, _ ->
                    lifecycleScope.launch {
                        rideDao.deleteAll()
                        loadHistory()
                        Toast.makeText(this@HistoryActivity, "Terhapus", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun loadHistory() {
        lifecycleScope.launch {
            historyList = rideDao.getAllRides().toMutableList()

            // Format Data String
            val textList = historyList.map {
                """
                📅 ${it.date}
                🏁 ${it.origin} ➝ ${it.destination}
                💰 Rp ${it.price} | 📏 ${"%.2f".format(it.distanceKm)} km (${it.vehicleType})
                """.trimIndent()
            }

            // PERBAIKAN PENTING: Gunakan R.layout.item_history buatan kita sendiri
            // agar warna teksnya hitam.
            adapter = ArrayAdapter(
                this@HistoryActivity,
                R.layout.item_history, // Gunakan layout custom
                textList
            )
            listView.adapter = adapter

            // Klik item untuk hapus satu
            listView.setOnItemClickListener { _, _, position, _ ->
                val ride = historyList[position]
                AlertDialog.Builder(this@HistoryActivity)
                    .setTitle("Hapus Item?")
                    .setMessage("Hapus riwayat ke ${ride.destination}?")
                    .setPositiveButton("Ya") { _, _ ->
                        lifecycleScope.launch {
                            rideDao.deleteRide(ride.id)
                            loadHistory()
                        }
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
    }
}
