package com.example.finalprojectgroup4.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.util.Date

/**
 * Formats a date in the phone's language, from a skeleton such as "MMMd".
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun formatDate(millis: Long, skeleton: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(millis, skeleton, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
        DateFormat.format(pattern, Date(millis)).toString()
    }
}

// short date such as "Nov 8"
@Composable
fun formatShortDate(millis: Long): String = formatDate(millis, "MMMd")

// full date and time such as "Sun, Nov 8, 2026, 7:30 PM", following the phone's 12/24 h setting
// (read again each time the screen comes back)
@Composable
fun formatDateTime(millis: Long): String {
    val context = LocalContext.current
    var is24Hour by remember(context) { mutableStateOf(DateFormat.is24HourFormat(context)) }
    LifecycleResumeEffect(context) {
        is24Hour = DateFormat.is24HourFormat(context)
        onPauseOrDispose { }
    }
    return formatDate(millis, if (is24Hour) "EEEMMMdyyyyHmm" else "EEEMMMdyyyyhmm")
}
