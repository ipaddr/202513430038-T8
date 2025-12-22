package com.example.tarify

data class PhotonResponse(
    val features: List<PhotonFeature>
)

data class PhotonFeature(
    val properties: PhotonProperties,
    val geometry: PhotonGeometry
)

data class PhotonProperties(
    val name: String?
)

data class PhotonGeometry(
    val coordinates: List<Double> // [lon, lat]
)
