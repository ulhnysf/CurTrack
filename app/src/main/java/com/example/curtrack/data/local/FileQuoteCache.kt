package com.example.curtrack.data.local

import android.content.Context
import android.util.AtomicFile
import com.example.curtrack.data.model.BiquoteQuoteDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

class FileQuoteCache(
    cacheFile: File
) : QuoteCache {

    constructor(context: Context) : this(
        File(
            context.noBackupFilesDir,
            "biquote_quotes_v1.json"
        )
    )

    private val atomicFile = AtomicFile(cacheFile)

    private val gson = Gson()

    private val mutex = Mutex()

    private val quoteMapType = object :
        TypeToken<Map<String, BiquoteQuoteDto?>>() {}.type

    companion object {

        private const val MAX_CACHE_BYTES =
            128 * 1024
    }

    override suspend fun read():
        Map<String, BiquoteQuoteDto?>? =
        withContext(Dispatchers.IO) {

            mutex.withLock {

                val json = try {

                    atomicFile.openRead().use { input ->

                        check(
                            input.channel.size() <=
                                MAX_CACHE_BYTES.toLong()
                        ) {
                            "Cache file exceeds size limit."
                        }

                        input.readBytes()
                            .toString(Charsets.UTF_8)
                    }

                } catch (_: FileNotFoundException) {

                    return@withLock null
                }

                ensureActive()

                gson.fromJson<Map<String, BiquoteQuoteDto?>?>(
                    json,
                    quoteMapType
                )
            }
        }

    override suspend fun write(
        quotes: Map<String, BiquoteQuoteDto?>
    ): Unit = withContext(Dispatchers.IO) {

        mutex.withLock {

            val bytes = gson.toJson(
                quotes,
                quoteMapType
            ).toByteArray(Charsets.UTF_8)

            require(bytes.size <= MAX_CACHE_BYTES) {
                "Cache data exceeds size limit."
            }

            ensureActive()

            val output = atomicFile.startWrite()

            try {

                output.write(bytes)

                ensureActive()

                atomicFile.finishWrite(output)

            } catch (exception: Throwable) {

                atomicFile.failWrite(output)

                throw exception
            }
        }
    }
}
