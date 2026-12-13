package com.example.curtrack.data.model

import com.google.gson.annotations.SerializedName

data class BiquoteHistoryDto(

    @SerializedName("bars")
    val bars: List<BiquoteBarDto?>? = null
)

data class BiquoteBarDto(

    @SerializedName("openTime")
    val openTime: String? = null,

    @SerializedName("open")
    val open: Double? = null,

    @SerializedName("high")
    val high: Double? = null,

    @SerializedName("low")
    val low: Double? = null,

    @SerializedName("close")
    val close: Double? = null,

    @SerializedName("volume")
    val volume: Double? = null,

    @SerializedName("tickVolume")
    val tickVolume: Long? = null,

    @SerializedName("isOpen")
    val isOpen: Boolean? = null
)
