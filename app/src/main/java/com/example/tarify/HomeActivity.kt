package com.example.tarify

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.tarify.database.RideDatabase
import com.example.tarify.database.RideHistory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    // ===== UI =====
    private lateinit var edtFrom: EditText
    private lateinit var edtTo: EditText
    private lateinit var btnCheck: Button
    private lateinit var btnHistory: Button
    private lateinit var btnLogout: Button
    private lateinit var spinnerVehicle: Spinner
    private lateinit var textResult: TextView
    private lateinit var listSuggestions: ListView
    private lateinit var webView: WebView

    private lateinit var btnGojek: Button
    private lateinit var btnGrab: Button
    private lateinit var btnMaxim: Button

    // ===== API =====
    private lateinit var photonApi: PhotonApi
    private lateinit var osrmApi: OsrmApi

    // ===== COORD =====
    private var originLat: Double? = null
    private var originLon: Double? = null
    private var destLat: Double? = null
    private var destLon: Double? = null

    // ===== ROOM =====
    private val rideDao by lazy {
        RideDatabase.getDatabase(this).rideDao()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // ===== PROTEKSI LOGIN =====
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // ===== INIT UI =====
        edtFrom = findViewById(R.id.edt_from)
        edtTo = findViewById(R.id.edt_to)
        btnCheck = findViewById(R.id.btn_check)
        btnHistory = findViewById(R.id.btn_history)
        btnLogout = findViewById(R.id.btn_logout)
        spinnerVehicle = findViewById(R.id.spinner_vehicle)
        textResult = findViewById(R.id.textResult)
        listSuggestions = findViewById(R.id.list_suggestions)
        webView = findViewById(R.id.webview)

        btnGojek = findViewById(R.id.btn_open_gojek)
        btnGrab = findViewById(R.id.btn_open_grab)
        btnMaxim = findViewById(R.id.btn_open_maxim)

        // ===== SPINNER =====
        spinnerVehicle.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Motor", "Mobil")
        )

        // ===== WEBVIEW =====
        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(WebAppInterface(), "Android")
        webView.clearCache(true)
        webView.loadUrl("file:///android_asset/index.html")

        // ===== RETROFIT =====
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

        // ===== LISTENER =====
        edtFrom.addTextChangedListener(locationWatcher(true))
        edtTo.addTextChangedListener(locationWatcher(false))

        btnCheck.setOnClickListener {
            if (originLat == null || destLat == null) {
                textResult.text = "⚠️ Pilih lokasi asal dan tujuan"
                return@setOnClickListener
            }
            calculateCost()
        }

        btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        btnGojek.setOnClickListener { openApp("com.gojek.app") }
        btnGrab.setOnClickListener { openApp("com.grabtaxi.passenger") }
        btnMaxim.setOnClickListener { openApp("com.taxsee.taxsee") }
    }

    // ===== SEARCH LOCATION =====
    private fun searchLocation(query: String, isFrom: Boolean) {
        photonApi.searchLocation(query).enqueue(object : Callback<PhotonResponse> {
            override fun onResponse(
                call: Call<PhotonResponse>,
                response: Response<PhotonResponse>
            ) {
                val places = response.body()?.features ?: return
                val names = places.map { it.properties.name ?: "Lokasi" }

                listSuggestions.adapter =
                    ArrayAdapter(this@HomeActivity, android.R.layout.simple_list_item_1, names)
                listSuggestions.visibility = View.VISIBLE

                listSuggestions.setOnItemClickListener { _, _, pos, _ ->
                    val c = places[pos].geometry.coordinates
                    if (isFrom) {
                        edtFrom.setText(names[pos])
                        originLon = c[0]; originLat = c[1]
                        webView.evaluateJavascript("setOriginMarker(${c[1]}, ${c[0]})", null)
                    } else {
                        edtTo.setText(names[pos])
                        destLon = c[0]; destLat = c[1]
                        webView.evaluateJavascript("setDestinationMarker(${c[1]}, ${c[0]})", null)
                    }
                    listSuggestions.visibility = View.GONE
                }
            }

            override fun onFailure(call: Call<PhotonResponse>, t: Throwable) {
                textResult.text = "❌ ${t.message}"
            }
        })
    }

    // ===== HITUNG TARIF (VERSI LENGKAP) =====
    private fun calculateCost() {
        osrmApi.getRoute(originLon!!, originLat!!, destLon!!, destLat!!)
            .enqueue(object : Callback<OsrmResponse> {
                override fun onResponse(call: Call<OsrmResponse>, response: Response<OsrmResponse>) {
                    val route = response.body()?.routes?.firstOrNull() ?: return
                    val distanceKm = route.distance / 1000
                    val vehicle = spinnerVehicle.selectedItem.toString()

                    // 1. Hitung tarif dasar "Tarify"
                    val pricePerKm = if (vehicle == "Motor") 2000 else 4000
                    val totalPrice = (distanceKm * pricePerKm).toInt()

                    // 2. Hitung estimasi untuk Gojek, Grab, dan Maxim
                    val gojekPrice = if (vehicle == "Motor") (11000 + (distanceKm * 2500)).toInt() else (20000 + (distanceKm * 4500)).toInt()
                    val grabPrice = if (vehicle == "Motor") (12000 + (distanceKm * 2600)).toInt() else (22000 + (distanceKm * 4600)).toInt()
                    val maximPrice = if (vehicle == "Motor") (9000 + (distanceKm * 2100)).toInt() else (15000 + (distanceKm * 3500)).toInt()

                    // 3. Buat daftar harga untuk dicari yang termurah
                    val prices = mapOf(
                        "Maxim" to maximPrice,
                        "Gojek" to gojekPrice,
                        "Grab" to grabPrice
                    )
                    val cheapest = prices.minByOrNull { it.value }

                    // 4. Tampilkan SEMUA hasil perhitungan ke textResult
                    textResult.text = """
                        📍 Jarak: ${"%.2f".format(distanceKm)} km
                        
                        💰 Tarif Tarify: ${formatPrice(totalPrice)}
                        
                        📊 Perbandingan Estimasi:
                        🟡 Maxim: ${formatPrice(maximPrice)}
                        🟢 Gojek: ${formatPrice(gojekPrice)}
                        ⚪ Grab: ${formatPrice(grabPrice)}
                        
                        💡 Saran:
                        Pesan lewat ${cheapest?.key} karena paling murah (${formatPrice(cheapest?.value ?: 0)})
                    """.trimIndent()

                    // Simpan ke Room
                    lifecycleScope.launch {
                        rideDao.insertRide(
                            RideHistory(
                                date = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date()),
                                origin = edtFrom.text.toString(),
                                destination = edtTo.text.toString(),
                                distanceKm = distanceKm,
                                price = totalPrice.toDouble(),
                                vehicleType = vehicle
                            )
                        )
                    }

                    // Simpan ke Firebase
                    saveToFirebase(distanceKm, totalPrice, vehicle)
                }

                override fun onFailure(call: Call<OsrmResponse>, t: Throwable) {
                    textResult.text = "❌ Gagal hitung jarak"
                }
            })
    }

    // ===== FIREBASE =====
    private fun saveToFirebase(distanceKm: Double, price: Int, vehicle: String) {
        val uid = FirebaseAuth.getInstance().currentUser!!.uid
        val ref = FirebaseDatabase.getInstance()
            .getReference("users")
            .child(uid)
            .child("riwayat")

        ref.push().setValue(
            mapOf(
                "asal" to edtFrom.text.toString(),
                "tujuan" to edtTo.text.toString(),
                "jarak" to distanceKm,
                "harga" to price,
                "kendaraan" to vehicle,
                "time" to System.currentTimeMillis()
            )
        )
    }

    // ===== UTIL =====
    private fun formatPrice(v: Int): String {
        val priceAsDouble = v.toDouble()
        val formattedString = String.format(Locale.GERMANY, "%,.2f", priceAsDouble)
        return "Rp " + formattedString.replace('.', ',')
    }

    private fun openApp(pkg: String) {
        try {
            startActivity(packageManager.getLaunchIntentForPackage(pkg))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
            } catch (anfe: android.content.ActivityNotFoundException) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")))
            }
        }
    }

    private fun locationWatcher(isFrom: Boolean) = object : TextWatcher {
        override fun afterTextChanged(s: Editable?) {}
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
            if (s != null && s.length > 3) searchLocation(s.toString(), isFrom)
        }
    }

    inner class WebAppInterface {
        @android.webkit.JavascriptInterface
        fun onMapClick(lat: Double, lon: Double) {
            runOnUiThread {
                AlertDialog.Builder(this@HomeActivity)
                    .setTitle("Pilih Lokasi")
                    .setItems(arrayOf("Set Asal", "Set Tujuan")) { _, i ->
                        if (i == 0) {
                            originLat = lat; originLon = lon
                            edtFrom.setText("Koordinat: $lat, $lon")
                            webView.evaluateJavascript("setOriginMarker($lat, $lon)", null)
                        } else {
                            destLat = lat; destLon = lon
                            edtTo.setText("Koordinat: $lat, $lon")
                            webView.evaluateJavascript("setDestinationMarker($lat, $lon)", null)
                        }
                    }.show()
            }
        }
    }
}
