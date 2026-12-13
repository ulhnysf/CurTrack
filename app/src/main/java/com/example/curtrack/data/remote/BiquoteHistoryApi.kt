package com.example.curtrack.data.remote

import com.example.curtrack.data.model.BiquoteHistoryDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface BiquoteHistoryApi {

    @GET("api/{symbol}/ohlc")
    suspend fun history(
        @Path("symbol") symbol: String,
        @Query("interval") interval: String,
        @Query("limit") limit: Int
    ): BiquoteHistoryDto
}
