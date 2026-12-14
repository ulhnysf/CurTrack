package com.example.curtrack.data.repository

import android.content.Context
import com.example.curtrack.data.local.FileQuoteCache
import java.io.File

object GoldRepositoryFactory {

    fun create(context: Context): GoldRepository {

        val cacheFile = File(
            context.applicationContext.noBackupFilesDir,
            "biquote_gold_quotes_v1.json"
        )

        return GoldRepository(
            cache = FileQuoteCache(cacheFile)
        )
    }
}
