package com.example.finalprojectgroup4.navigation

/**
 * Every route name in the app.
 *
 * Kind: object. Owner: Track A (Sébastien).
 */
object Routes {

    // the check-in id in DETAIL and EDIT
    const val ARG_ID = "id"

    // the Geoapify place_id in NEW_FROM_VENUE
    const val ARG_VENUE_ID = "venueId"

    // start and sign-in
    const val SPLASH = "splash"
    const val LOGIN = "login"

    // bottom tabs
    const val HOME = "home"
    const val MAP = "map"
    const val CHECKINS = "checkins"

    // screens opened on top of the tabs
    const val DETAIL = "checkin/{$ARG_ID}"
    const val NEW = "new"
    const val EDIT = "edit/{$ARG_ID}"
    const val NEW_FROM_VENUE = "new/{$ARG_VENUE_ID}"

    // Detail route for one check-in, e.g. "checkin/42"
    fun detail(id: String) = "checkin/$id"

    // Edit route for one check-in, e.g. "edit/42"
    fun edit(id: String) = "edit/$id"

    // New check-in filled from a nearby venue, e.g. "new/51ab..."
    fun newFromVenue(venueId: String) = "new/$venueId"
}
