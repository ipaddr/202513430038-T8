package com.example.tarify

data class OsrmResponse(
    val routes: List<OsrmRoute>
)

data class OsrmRoute(
    val distance: Double, // Jarak dalam meter
    val geometry: String? // Encoded polyline untuk digambar di peta
)
