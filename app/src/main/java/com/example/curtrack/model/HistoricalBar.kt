package com.example.curtrack.model

data class HistoricalBar(
    val openTime: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val isOpen: Boolean?
)
