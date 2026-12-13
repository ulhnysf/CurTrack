package com.example.curtrack.data.local

import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot

interface HistoryCache {

    suspend fun read(
        request: HistoryRequest
    ): HistorySnapshot?

    suspend fun write(
        snapshot: HistorySnapshot
    )
}
