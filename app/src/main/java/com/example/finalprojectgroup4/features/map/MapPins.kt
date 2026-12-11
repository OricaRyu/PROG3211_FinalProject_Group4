package com.example.finalprojectgroup4.features.map

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.home.geoapifyCategory

/**
 * Builds and filters the map's pins.
 *
 * Kind: top-level functions. Owner: Track D (Daniel).
 */
// pins for check-ins; ones without a position (0, 0) are left out
internal fun checkinPins(checkins: List<Checkin>): List<MapPin> =
    checkins
        .filter { it.latitude != 0.0 || it.longitude != 0.0 }
        .map {
            MapPin(
                id = it.id,
                name = it.venueName,
                category = it.category,
                latitude = it.latitude,
                longitude = it.longitude,
                isCheckin = true
            )
        }

// pins for Geoapify venues
internal fun venuePins(venues: List<Venue>): List<MapPin> =
    venues.map {
        MapPin(
            id = it.placeId,
            name = it.name,
            category = geoapifyCategory(it.category),
            latitude = it.latitude,
            longitude = it.longitude,
            isCheckin = false
        )
    }

// pins in the chosen category; null keeps all
internal fun filterPins(pins: List<MapPin>, category: Category?): List<MapPin> =
    if (category == null) pins else pins.filter { it.category == category }
