package com.example.tarify

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface OsrmApi {
    @GET("route/v1/driving/{srcLon},{srcLat};{dstLon},{dstLat}?overview=full")
    fun getRoute(
        @Path("srcLon") srcLon: Double,
        @Path("srcLat") srcLat: Double,
        @Path("dstLon") dstLon: Double,
        @Path("dstLat") dstLat: Double
    ): Call<OsrmResponse>
}