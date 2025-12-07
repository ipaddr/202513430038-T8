package com.example.tarify


data class OsrmResponse(
    val routes: List<Route>
)

data class Route(
    val distance: Double
)

