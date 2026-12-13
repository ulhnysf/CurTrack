package com.example.curtrack.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {

    private const val BASE_URL = "https://biquote.io/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun createRetrofit(
        baseUrl: String
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
    }

    fun createApi(
        baseUrl: String = BASE_URL
    ): BiquoteApi {
        return createRetrofit(baseUrl)
            .create(BiquoteApi::class.java)
    }

    fun createHistoryApi(
        baseUrl: String = BASE_URL
    ): BiquoteHistoryApi {
        return createRetrofit(baseUrl)
            .create(BiquoteHistoryApi::class.java)
    }

    val api: BiquoteApi by lazy {
        createApi()
    }

    val historyApi: BiquoteHistoryApi by lazy {
        createHistoryApi()
    }
}
