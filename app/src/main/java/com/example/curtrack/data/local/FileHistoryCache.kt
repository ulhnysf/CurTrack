package com.example.curtrack.data.local

import android.content.Context
import android.util.AtomicFile
import com.example.curtrack.data.model.BiquoteBarDto
import com.example.curtrack.domain.HistoryNormalizer
import com.example.curtrack.model.HistoryRequest
import com.example.curtrack.model.HistorySnapshot
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.time.Instant
import kotlin.coroutines.coroutineContext

class FileHistoryCache(
    private val directory: File,
    private val clock: () -> Long = {
        Instant.now().epochSecond
    }
) : HistoryCache {

    constructor(context: Context) : this(
        File(
            context.noBackupFilesDir,
            "history_v1"
        )
    )

    companion object {
        private const val MAX_BYTES = 128 * 1024
    }

    private data class StoredHistory(

        @SerializedName("currency")
        val currency: String? = null,

        @SerializedName("interval")
        val interval: String? = null,

        @SerializedName("fetchedAt")
        val fetchedAt: Long? = null,

        @SerializedName("bars")
        val bars: List<BiquoteBarDto?>? = null
    )

    private val gson = Gson()

    private val mutex = Mutex()

    private fun cacheFile(
        request: HistoryRequest
    ): AtomicFile {

        return AtomicFile(
            File(
                directory,
                "${request.currency}_${request.interval}.json"
            )
        )
    }

    private fun decode(
        stored: StoredHistory,
        request: HistoryRequest
    ): HistorySnapshot {

        val now = clock()

        require(stored.currency == request.currency)
        require(stored.interval == request.interval)

        val fetchedAt = requireNotNull(
            stored.fetchedAt
        )

        require(fetchedAt in 1L..now)

        val rawBars = requireNotNull(stored.bars)

        require(
            rawBars.size in 1..(request.limit + 1)
        )

        val bars = HistoryNormalizer.normalize(
            bars = rawBars,
            inverse = false,
            now = fetchedAt
        )

        require(bars.size == rawBars.size) {
            "Invalid cached history."
        }

        return HistorySnapshot(
            request = request,
            fetchedAt = fetchedAt,
            bars = bars
        )
    }

    private fun readUnlocked(
        request: HistoryRequest
    ): HistorySnapshot? {

        val bytes = try {

            cacheFile(request).openRead().use { input ->

                require(
                    input.channel.size() <= MAX_BYTES
                )

                input.readBytes()
            }

        } catch (_: FileNotFoundException) {
            return null
        }

        require(bytes.size in 1..MAX_BYTES)

        val stored = requireNotNull(
            gson.fromJson(
                bytes.toString(Charsets.UTF_8),
                StoredHistory::class.java
            )
        )

        return decode(stored, request)
    }

    override suspend fun read(
        request: HistoryRequest
    ): HistorySnapshot? = withContext(Dispatchers.IO) {

        mutex.withLock {

            coroutineContext.ensureActive()

            val result = readUnlocked(request)

            coroutineContext.ensureActive()

            result
        }
    }

    override suspend fun write(
        snapshot: HistorySnapshot
    ) = withContext(Dispatchers.IO) {

        mutex.withLock {

            val stored = StoredHistory(
                currency = snapshot.request.currency,
                interval = snapshot.request.interval,
                fetchedAt = snapshot.fetchedAt,

                bars = snapshot.bars.map { bar ->

                    BiquoteBarDto(
                        openTime = Instant.ofEpochSecond(
                            bar.openTime
                        ).toString(),
                        open = bar.open,
                        high = bar.high,
                        low = bar.low,
                        close = bar.close,
                        isOpen = bar.isOpen
                    )
                }
            )

            require(
                decode(stored, snapshot.request) == snapshot
            )

            val bytes = gson.toJson(stored)
                .toByteArray(Charsets.UTF_8)

            require(bytes.size in 1..MAX_BYTES)

            check(directory.isDirectory || directory.mkdirs())

            coroutineContext.ensureActive()

            val file = cacheFile(snapshot.request)

            val output = file.startWrite()

            try {

                output.write(bytes)

                coroutineContext.ensureActive()

                file.finishWrite(output)

            } catch (error: Throwable) {

                file.failWrite(output)

                throw error
            }

            check(
                readUnlocked(snapshot.request) == snapshot
            ) {
                "History cache verification failed."
            }
        }
    }
}
