package com.example.util

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class TrustedTimeSnapshot(
  val nowMs: Long,
  val fromServer: Boolean,
  val elapsedRealtimeMs: Long
)

/**
 * Anti-tamper time provider.
 * Uses authoritative UTC HTTP `Date` headers when online and anchors against
 * `SystemClock.elapsedRealtime()` + persisted high-water mark so rolling the
 * device clock backward cannot bypass trial/subscription expiration.
 */
object ServerTimeProvider {
  @Volatile
  private var cachedServerMs: Long = 0L

  @Volatile
  private var cachedElapsedMs: Long = 0L

  @Volatile
  private var lastFetchSucceededAtElapsedMs: Long = 0L

  private const val CACHE_TTL_MS = 5 * 60_000L

  private val ENDPOINTS = listOf(
    "https://clients3.google.com/generate_204",
    "https://www.google.com"
  )

  private fun parseHttpDate(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val patterns = listOf(
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "EEEE, dd-MMM-yy HH:mm:ss zzz",
      "EEE MMM d HH:mm:ss yyyy"
    )
    for (p in patterns) {
      val parsed = runCatching {
        SimpleDateFormat(p, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("GMT")
        }.parse(raw.trim())?.time
      }.getOrNull()
      if (parsed != null && parsed > 1_700_000_000_000L) return parsed
    }
    return null
  }

  /**
   * Fetches authoritative UTC timestamp from network when cache is stale or forced,
   * then combines with persisted monotonic high-water mark to resist clock tampering.
   */
  suspend fun resolveTrustedNow(
    persistedServerMs: Long,
    persistedElapsedMs: Long,
    forceNetwork: Boolean = false
  ): TrustedTimeSnapshot = withContext(Dispatchers.IO) {
    val elapsedNow = SystemClock.elapsedRealtime()
    val deviceNow = System.currentTimeMillis()

    // Compute anti-rollback floor from memory or DB anchor (valid if device wasn't rebooted)
    val memAnchor = if (cachedServerMs > 0L && elapsedNow >= cachedElapsedMs) {
      cachedServerMs + (elapsedNow - cachedElapsedMs)
    } else 0L

    val dbAnchor = if (persistedServerMs > 0L) {
      if (persistedElapsedMs > 0L && elapsedNow >= persistedElapsedMs) {
        persistedServerMs + (elapsedNow - persistedElapsedMs)
      } else {
        // After reboot, never allow going earlier than last recorded server timestamp
        persistedServerMs
      }
    } else 0L

    val cacheFresh = cachedServerMs > 0L && (elapsedNow - lastFetchSucceededAtElapsedMs) in 0L..CACHE_TTL_MS
    var fetchedServerMs: Long? = null

    if (forceNetwork || !cacheFresh) {
      for (endpoint in ENDPOINTS) {
        val ts = runCatching {
          val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 2500
            readTimeout = 2500
            useCaches = false
          }
          try {
            val header = conn.getHeaderField("Date")
            parseHttpDate(header)
          } finally {
            conn.disconnect()
          }
        }.getOrNull()
        if (ts != null) {
          fetchedServerMs = ts
          break
        }
      }
    }

    if (fetchedServerMs != null) {
      cachedServerMs = fetchedServerMs
      cachedElapsedMs = elapsedNow
      lastFetchSucceededAtElapsedMs = elapsedNow
      return@withContext TrustedTimeSnapshot(
        nowMs = maxOf(fetchedServerMs, dbAnchor),
        fromServer = true,
        elapsedRealtimeMs = elapsedNow
      )
    }

    val safeFallback = maxOf(deviceNow, memAnchor, dbAnchor)
    TrustedTimeSnapshot(
      nowMs = safeFallback,
      fromServer = memAnchor > 0L || dbAnchor > 0L,
      elapsedRealtimeMs = elapsedNow
    )
  }

  /** Fast synchronous estimate using cached server anchor + monotonic clock. */
  fun estimateNowMs(persistedServerMs: Long = 0L): Long {
    val elapsedNow = SystemClock.elapsedRealtime()
    val memAnchor = if (cachedServerMs > 0L && elapsedNow >= cachedElapsedMs) {
      cachedServerMs + (elapsedNow - cachedElapsedMs)
    } else 0L
    return maxOf(System.currentTimeMillis(), memAnchor, persistedServerMs)
  }
}
