package com.example.curtrack.data.remote

import com.example.curtrack.data.model.BiquoteQuoteDto
import retrofit2.http.GET
import retrofit2.http.Query

interface BiquoteApi {

    @GET("api/latest")
    suspend fun latest(
        @Query("symbols") symbols: List<String>
    ): Map<String, BiquoteQuoteDto?>
}
