package com.example.curtrack.data.model

import com.google.gson.annotations.SerializedName

data class BiquoteQuoteDto(
    @SerializedName("symbol")
    val symbol: String? = null,

    @SerializedName("mid")
    val mid: Double? = null,

    @SerializedName("bid")
    val bid: Double? = null,

    @SerializedName("ask")
    val ask: Double? = null,

    @SerializedName("high")
    val high: Double? = null,

    @SerializedName("low")
    val low: Double? = null,

    @SerializedName("dayDiffPercent")
    val dayDiffPercent: Double? = null,

    @SerializedName("direction")
    val direction: String? = null,

    @SerializedName("timestamp")
    val timestamp: String? = null,

    @SerializedName("marketState")
    val marketState: String? = null,

    @SerializedName("stale")
    val stale: Boolean? = null,

    @SerializedName("source")
    val source: String? = null
)
