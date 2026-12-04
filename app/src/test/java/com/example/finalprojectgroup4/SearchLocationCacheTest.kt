package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.location.GeoPoint
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.location.LocationResult
import com.example.finalprojectgroup4.features.checkins.SearchLocationCache
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchLocationCacheTest {

    private val real = GeoPoint(45.0, -75.0)
    private val realResult = LocationResult(real, isFallback = false)
    private val fallback = LocationResult(LocationProvider.FALLBACK, isFallback = true)

    @Test
    fun realLocationIsLookedUpOnlyOnce() = runTest {
        var calls = 0
        val cache = SearchLocationCache(locate = { calls++; realResult })
        assertEquals(realResult, cache.current())
        assertEquals(realResult, cache.current())
        assertEquals(1, calls)
    }

    @Test
    fun realLocationIsLookedUpAgainAfterItsTtl() = runTest {
        var clock = 0L
        var current = realResult
        val moved = LocationResult(GeoPoint(46.0, -76.0), isFallback = false)
        val cache = SearchLocationCache(locate = { current }, now = { clock }, realTtlMs = 1_000)
        assertEquals(realResult, cache.current())
        current = moved
        clock = 500
        assertEquals(realResult, cache.current())
        clock = 1_500
        assertEquals(moved, cache.current())
    }

    @Test
    fun refreshIgnoresTheCachedFallback() = runTest {
        var result = fallback
        val cache = SearchLocationCache(locate = { result })
        assertEquals(fallback, cache.current())
        result = realResult
        assertEquals(fallback, cache.current()) // cached
        assertEquals(realResult, cache.current(refresh = true))
    }

    @Test
    fun staleRealLocationSurvivesAFailedLookup() = runTest {
        var clock = 0L
        var fail = false
        val cache = SearchLocationCache(
            locate = { if (fail) throw SecurityException() else realResult },
            now = { clock }, realTtlMs = 1_000
        )
        assertEquals(realResult, cache.current())
        fail = true
        clock = 2_000
        assertEquals(realResult, cache.current())
    }

    @Test
    fun fallbackIsRetriedAfterItsTtlSoAGrantedPermissionIsPickedUp() = runTest {
        var clock = 0L
        var result = fallback
        var calls = 0
        val cache = SearchLocationCache(
            locate = { calls++; result }, now = { clock }, fallbackTtlMs = 30_000
        )
        assertEquals(fallback, cache.current())
        clock = 10_000
        assertEquals(fallback, cache.current())
        assertEquals(1, calls) // still inside the TTL: no new lookup

        result = realResult // user granted permission meanwhile
        clock = 31_000
        assertEquals(realResult, cache.current())
        assertEquals(2, calls)
    }

    @Test
    fun aFailedLookupGivesTheFallbackAndDoesNotPoisonLaterSearches() = runTest {
        var fail = true
        val cache = SearchLocationCache(locate = {
            if (fail) throw SecurityException("boom") else realResult
        })
        assertEquals(fallback, cache.current())
        fail = false
        assertEquals(realResult, cache.current())
    }
}
