package com.example.tarify.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ride_history")
data class RideHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val origin: String,
    val destination: String,
    val distanceKm: Double,
    val price: Double,
    val vehicleType: String
)