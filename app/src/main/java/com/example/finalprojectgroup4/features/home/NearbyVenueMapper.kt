package com.example.finalprojectgroup4.features.home

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Turns a Geoapify venue into a Home item, with its distance.
 *
 * Kind: top-level functions. Owner: Track D (Daniel).
 */
fun Venue.toNearbyItem(fromLatitude: Double, fromLongitude: Double) = NearbyVenueItem(
    id = placeId,
    name = name,
    category = geoapifyCategory(category),
    distanceMeters = distanceMeters(fromLatitude, fromLongitude, latitude, longitude)
)

// Geoapify categories (e.g. "catering.restaurant") to a Spot category
internal fun geoapifyCategory(raw: String): Category = Category.suggestedFor(raw)

// straight-line distance in metres
internal fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return (2 * earthRadius * asin(sqrt(a))).roundToInt()
}
