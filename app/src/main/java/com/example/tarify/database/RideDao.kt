package com.example.tarify.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface RideDao {

    @Insert
    suspend fun insertRide(ride: RideHistory)

    @Query("SELECT * FROM ride_history ORDER BY id DESC")
    suspend fun getAllRides(): List<RideHistory>

    @Query("DELETE FROM ride_history WHERE id = :rideId")
    suspend fun deleteRide(rideId: Int)

    @Query("DELETE FROM ride_history")
    suspend fun deleteAll()
}
