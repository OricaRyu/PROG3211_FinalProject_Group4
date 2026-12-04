package com.example.finalprojectgroup4.features.home

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Turns a Geoapify [Venue] into what Home draws, with its distance from the given point. */
fun Venue.toNearbyItem(fromLatitude: Double, fromLongitude: Double) = NearbyVenueItem(
    id = placeId,
    name = name,
    category = geoapifyCategory(category),
    distanceMeters = distanceMeters(fromLatitude, fromLongitude, latitude, longitude)
)

/** Geoapify categories look like "catering.restaurant" or "entertainment.culture". */
internal fun geoapifyCategory(raw: String): Category = when {
    raw.startsWith("catering") -> Category.RESTAURANT
    raw.startsWith("entertainment") || raw.startsWith("activity") -> Category.EVENT
    else -> Category.OTHER
}

/** Straight-line distance in metres (haversine formula). */
internal fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return (2 * earthRadius * asin(sqrt(a))).roundToInt()
}
