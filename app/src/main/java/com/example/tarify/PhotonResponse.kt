package com.example.tarify


data class PhotonResponse(
    val features: List<Feature>
)

data class Feature(
    val geometry: Geometry,
    val properties: Properties
)

data class Geometry(
    val coordinates: List<Double>
)

data class Properties(
    val name: String?
)
