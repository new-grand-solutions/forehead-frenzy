package com.example.foreheadfrenzy.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class DeckSource {
    /** Local cache was younger than [DeckRepository.MAX_CACHE_AGE_MS]; no network used. */
    CACHE,
    /** Freshly downloaded from the server (and cached). */
    NETWORK,
    /** Cache older than a day, but the server was unreachable, so the old cache is used. */
    STALE_CACHE,
    /** No cache and no network: the small sample deck bundled in the APK. */
    BUNDLED,
}

data class DeckLoadResult(val decks: List<Deck>, val source: DeckSource)

/**
 * Load order:
 *  1. Cache exists and is < 1 day old      -> use it.
 *  2. Cache missing or >= 1 day old        -> download; on success cache + use.
 *  3. Download fails (offline, HTTP error, bad JSON)
 *       - cache exists                     -> use the old cache.
 *       - no cache                         -> bundled fallback deck.
 */
class DeckRepository(
    private val context: Context,
    private val url: String,
    private val maxCacheAgeMs: Long = MAX_CACHE_AGE_MS,
) {
    private val cacheFile = File(context.filesDir, "decks_cache.json")

    suspend fun load(forceRefresh: Boolean = false): DeckLoadResult = withContext(Dispatchers.IO) {
        val cached = readCache()
        val ageMs = if (cacheFile.exists()) System.currentTimeMillis() - cacheFile.lastModified() else Long.MAX_VALUE
        val cacheIsFresh = cached != null && ageMs in 0 until maxCacheAgeMs

        if (cacheIsFresh && !forceRefresh) {
            return@withContext DeckLoadResult(cached!!, DeckSource.CACHE)
        }

        try {
            val body = download()
            val decks = DeckParser.parse(body) // validate before caching
            writeCache(body)
            DeckLoadResult(decks, DeckSource.NETWORK)
        } catch (e: Exception) {
            if (cached != null) DeckLoadResult(cached, DeckSource.STALE_CACHE)
            else DeckLoadResult(readBundled(), DeckSource.BUNDLED)
        }
    }

    private fun readCache(): List<Deck>? = try {
        if (cacheFile.exists()) DeckParser.parse(cacheFile.readText()) else null
    } catch (e: Exception) {
        null // corrupt cache is treated as no cache
    }

    private fun writeCache(body: String) {
        val tmp = File(context.filesDir, "decks_cache.json.tmp")
        tmp.writeText(body)
        if (!tmp.renameTo(cacheFile)) {
            cacheFile.writeText(body)
            tmp.delete()
        }
        cacheFile.setLastModified(System.currentTimeMillis())
    }

    private fun readBundled(): List<Deck> =
        DeckParser.parse(context.assets.open("decks_fallback.json").bufferedReader().use { it.readText() })

    private fun download(): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 10_000
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw java.io.IOException("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val MAX_CACHE_AGE_MS = 24L * 60 * 60 * 1000
    }
}
