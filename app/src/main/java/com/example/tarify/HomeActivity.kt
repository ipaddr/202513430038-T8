package com.example.tarify

// --- PERBAIKAN 1: Pisahkan baris import ini ---
import android.app.AlertDialog
import android.content.Intent
// ----------------------------------------------
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.tarify.database.RideDao
import com.example.tarify.database.RideDatabase
import com.example.tarify.database.RideHistory
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    private lateinit var edtFrom: EditText
    private lateinit var edtTo: EditText
    private lateinit var btnCheck: Button
    private lateinit var btnHistory: Button

    // Tombol Aplikasi Ojol
    private lateinit var btnGojek: Button
    private lateinit var btnGrab: Button
    private lateinit var btnMaxim: Button

    private lateinit var textResult: TextView
    private lateinit var listSuggestions: ListView
    private lateinit var spinnerVehicle: Spinner
    private lateinit var webView: WebView

    private var originLat: Double? = null
    private var originLon: Double? = null
    private var destLat: Double? = null
    private var destLon: Double? = null

    private lateinit var photonApi: PhotonApi
    private lateinit var osrmApi: OsrmApi

    // Database Reference
    private lateinit var db: RideDatabase
    private lateinit var rideDao: RideDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // 1. Inisialisasi Database
        db = RideDatabase.getDatabase(this)
        rideDao = db.rideDao()

        // 2. Inisialisasi UI View
        edtFrom = findViewById(R.id.edt_from)
        edtTo = findViewById(R.id.edt_to)
        btnCheck = findViewById(R.id.btn_check)
        btnHistory = findViewById(R.id.btn_history)
        textResult = findViewById(R.id.textResult)
        listSuggestions = findViewById(R.id.list_suggestions)
        spinnerVehicle = findViewById(R.id.spinner_vehicle)
        webView = findViewById(R.id.webview)

        // 3. Inisialisasi Tombol Ojol
        try {
            btnGojek = findViewById(R.id.btn_open_gojek)
            btnGrab = findViewById(R.id.btn_open_grab)
            btnMaxim = findViewById(R.id.btn_open_maxim)

            btnGojek.setOnClickListener { openGojek() }
            btnGrab.setOnClickListener { openGrab() }
            btnMaxim.setOnClickListener { openMaxim() }
        } catch (e: Exception) {
            // Abaikan error jika tombol belum ada di XML layout
        }

        // 4. Listener Tombol History
        btnHistory.setOnClickListener {
            startActivity(Intent(this@HomeActivity, HistoryActivity::class.java))
        }

        // 5. Setup Spinner Kendaraan
        val vehicles = listOf("Motor", "Mobil")
        val adapterVehicle =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, vehicles)
        spinnerVehicle.adapter = adapterVehicle

        // 6. Setup WebView (Map)
        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(WebAppInterface(), "Android")
        webView.loadUrl("file:///android_asset/index.html")

        // 7. Setup API Retrofit
        photonApi = Retrofit.Builder()
            .baseUrl("https://photon.komoot.io/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PhotonApi::class.java)

        osrmApi = Retrofit.Builder()
            .baseUrl("https://router.project-osrm.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OsrmApi::class.java)

        // 8. Text Watcher
        edtFrom.addTextChangedListener(locationListener(true))
        edtTo.addTextChangedListener(locationListener(false))

        // 9. Listener Tombol Cek Harga
        btnCheck.setOnClickListener {
            if (originLat == null || destLat == null) {
                textResult.text = "⚠️ Pilih lokasi asal dan tujuan dulu!"
                return@setOnClickListener
            }
            calculateCost()
        }
    }

    private fun searchLocation(query: String, isFrom: Boolean) {
        photonApi.searchLocation(query).enqueue(object : Callback<PhotonResponse> {
            override fun onResponse(call: Call<PhotonResponse>, response: Response<PhotonResponse>) {
                val places = response.body()?.features ?: return
                val names = places.map { it.properties.name ?: "Lokasi tidak diketahui" }

                val adapter = ArrayAdapter(this@HomeActivity, android.R.layout.simple_list_item_1, names)
                listSuggestions.adapter = adapter
                listSuggestions.visibility = android.view.View.VISIBLE

                listSuggestions.setOnItemClickListener { _, _, pos, _ ->
                    val coords = places[pos].geometry.coordinates
                    if (isFrom) {
                        edtFrom.setText(names[pos])
                        originLon = coords[0]
                        originLat = coords[1]
                        webView.evaluateJavascript("setOriginMarker(${coords[1]}, ${coords[0]})", null)
                    } else {
                        edtTo.setText(names[pos])
                        destLon = coords[0]
                        destLat = coords[1]
                        webView.evaluateJavascript("setDestinationMarker(${coords[1]}, ${coords[0]})", null)
                    }
                    listSuggestions.adapter = null
                    listSuggestions.visibility = android.view.View.GONE
                }
            }
            override fun onFailure(call: Call<PhotonResponse>, t: Throwable) {
                textResult.text = "❌ Error: ${t.message}"
            }
        })
    }

    private fun calculateCost() {
        osrmApi.getRoute(originLon!!, originLat!!, destLon!!, destLat!!)
            .enqueue(object : Callback<OsrmResponse> {

                override fun onResponse(call: Call<OsrmResponse>, response: Response<OsrmResponse>) {

                    val route = response.body()?.routes?.getOrNull(0)
                    val distanceKm = (route?.distance ?: 0.0) / 1000
                    val vehicle = spinnerVehicle.selectedItem.toString()

                    // --- LOGIKA HARGA TARIFY (Rumus Anda) ---
                    val pricePerKm = if (vehicle == "Motor") 2000 else 4000
                    val totalPrice = distanceKm * pricePerKm

                    // --- LOGIKA ESTIMASI OJOL LAIN (Simulasi) ---
                    val gojekPrice = if (vehicle == "Motor") (11000 + (distanceKm * 2500)).toInt() else (20000 + (distanceKm * 4500)).toInt()
                    val grabPrice = if (vehicle == "Motor") (12000 + (distanceKm * 2600)).toInt() else (22000 + (distanceKm * 4600)).toInt()
                    val maximPrice = if (vehicle == "Motor") (9000 + (distanceKm * 2100)).toInt() else (15000 + (distanceKm * 3500)).toInt()

                    // Cari yang termurah
                    val prices = mapOf(
                        "Maxim" to maximPrice,
                        "Gojek" to gojekPrice,
                        "Grab" to grabPrice
                    )
                    val cheapest = prices.minByOrNull { it.value }

                    // Tampilkan Hasil
                    textResult.text = """
                        📍 Jarak: ${"%.2f".format(distanceKm)} km
                        
                        💰 Tarif Tarify: Rp ${totalPrice.toInt()}
                        
                        📊 Perbandingan Estimasi:
                        🟡 Maxim: Rp $maximPrice
                        🟢 Gojek: Rp $gojekPrice
                        ⚪ Grab: Rp $grabPrice
                        
                        💡 Saran:
                        Pesan lewat ${cheapest?.key} karena paling murah (Rp ${cheapest?.value})
                    """.trimIndent()

                    // Simpan ke database
                    lifecycleScope.launch {
                        rideDao.insertRide(
                            RideHistory(
                                date = SimpleDateFormat(
                                    "dd MMM yyyy HH:mm",
                                    Locale.getDefault()
                                ).format(Date()),
                                origin = edtFrom.text.toString(),
                                destination = edtTo.text.toString(),
                                distanceKm = distanceKm,
                                price = totalPrice,
                                vehicleType = vehicle
                            )
                        )
                        Toast.makeText(this@HomeActivity, "Riwayat tersimpan!", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<OsrmResponse>, t: Throwable) {
                    textResult.text = "❌ Gagal hitung jarak!"
                }
            })
    }

    // --- FUNGSI DEEP LINK / BUKA APLIKASI ---

    // Fungsi untuk membuka Gojek
    private fun openGojek() {
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("gojek://goride")
            intent.setPackage("com.gojek.app")
            startActivity(intent)
        } catch (e: Exception) {
            openAppNormal("com.gojek.app")
        }
    }

    // Fungsi untuk membuka Grab
    private fun openGrab() {
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("grab://open?screenType=GRAB")
            intent.setPackage("com.grabtaxi.passenger")
            startActivity(intent)
        } catch (e: Exception) {
            openAppNormal("com.grabtaxi.passenger")
        }
    }

    // Fungsi untuk membuka Maxim
    private fun openMaxim() {
        try {
            val uri = Uri.parse("taxsee://")
            val intent = Intent(Intent.ACTION_VIEW, uri)
            intent.setPackage("com.taxsee.taxsee")
            startActivity(intent)
        } catch (e: Exception) {
            openAppNormal("com.taxsee.taxsee")
        }
    }

    // Fungsi Cadangan
    private fun openAppNormal(packageName: String) {
        try {
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                startActivity(launchIntent)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Aplikasi tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun locationListener(isFrom: Boolean): TextWatcher {
        return object : TextWatcher {
            override fun afterTextChanged(p0: Editable?) {}
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                if (text != null && text.length > 3) {
                    searchLocation(text.toString(), isFrom)
                }
            }
        }
    }

    inner class WebAppInterface {
        @android.webkit.JavascriptInterface
        fun onMapClick(lat: Double, lon: Double) {
            runOnUiThread {
                val pilihan = arrayOf("Set sebagai Asal", "Set sebagai Tujuan")

                // --- PERBAIKAN 2: Gunakan android.app.AlertDialog, bukan Compose ---
                AlertDialog.Builder(this@HomeActivity)
                    .setTitle("Pilih Lokasi")
                    .setItems(pilihan) { _, which ->
                        if (which == 0) {
                            edtFrom.setText("Koordinat: $lat,$lon")
                            originLat = lat
                            originLon = lon
                            webView.evaluateJavascript("setOriginMarker($lat, $lon)", null)
                        } else {
                            edtTo.setText("Koordinat: $lat,$lon")
                            destLat = lat
                            destLon = lon
                            webView.evaluateJavascript("setDestinationMarker($lat, $lon)", null)
                        }
                    }.show()
            }
        }
    }
}
