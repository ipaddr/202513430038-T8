package com.example.tarify

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface PhotonApi {
    @GET("api/")
    fun searchLocation(@Query("q") query: String): Call<PhotonResponse>
}

