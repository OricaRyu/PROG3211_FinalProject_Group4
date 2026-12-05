package com.example.finalprojectgroup4.data.remote

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.R
import java.io.IOException

/**
 * Turns a failed Geoapify call into the strings.xml message to show.
 *
 * Kind: top-level function. Owner: Track D (Daniel).
 */
@StringRes
fun venueErrorMessage(error: Exception): Int = when (error) {
    // no connection or timeout
    is IOException -> R.string.error_venues_no_network
    // bad key, server error or bad JSON
    else -> R.string.error_venues_api
}
