package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.location.LocationResult
import kotlinx.coroutines.CancellationException

/**
 * The position venue searches are centred on, and whether it is the real one or the fallback.
 * - A real location is remembered for [realTtlMs], then looked up again, so a user who moved is
 *   not searched around the old spot. If the new lookup fails, the old real one is kept.
 * - The fallback point is only remembered for [fallbackTtlMs], so a permission granted (or location
 *   switched on) meanwhile is picked up, without waiting for a fix on every search.
 * - `current(refresh = true)` (Retry, the Search key) ignores both and looks up again.
 * - If [locate] throws, the fallback is used for this search and nothing is remembered,
 *   so one failure can't break later searches.
 */
internal class SearchLocationCache(
    private val locate: suspend () -> LocationResult,
    private val now: () -> Long = System::currentTimeMillis,
    private val fallbackTtlMs: Long = 30_000L,
    private val realTtlMs: Long = 300_000L
) {
    private var real: LocationResult? = null
    private var realUntil = 0L
    private var fallbackUntil = 0L

    suspend fun current(refresh: Boolean = false): LocationResult {
        if (!refresh) {
            real?.let { if (now() < realUntil) return it }
            if (real == null && now() < fallbackUntil) return FALLBACK_RESULT
        }

        val result = try {
            locate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return real ?: FALLBACK_RESULT
        }
        if (!result.isFallback) {
            real = result
            realUntil = now() + realTtlMs
            return result
        }
        // No fix this time: keep using the last real one if there is one
        real?.let { return it }
        fallbackUntil = now() + fallbackTtlMs
        return result
    }

    private companion object {
        val FALLBACK_RESULT = LocationResult(LocationProvider.FALLBACK, isFallback = true)
    }
}
