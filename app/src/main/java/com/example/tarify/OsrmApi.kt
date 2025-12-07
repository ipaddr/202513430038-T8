package com.example.tarify

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface OsrmApi {
    @GET("route/v1/driving/{lon1},{lat1};{lon2},{lat2}?overview=false")
    fun getRoute(
        @Path("lon1") lon1: Double,
        @Path("lat1") lat1: Double,
        @Path("lon2") lon2: Double,
        @Path("lat2") lat2: Double
    ): Call<OsrmResponse>
}

