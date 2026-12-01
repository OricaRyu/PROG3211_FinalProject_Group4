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
 * Formats [millis] with a date skeleton (for example "MMMd"), in the order the phone's language
 * expects. Reads the language from the configuration, so it updates if the user changes it.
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

/** Short date such as "Nov 8", used on check-in cards. */
@Composable
fun formatShortDate(millis: Long): String = formatDate(millis, "MMMd")

/**
 * Full date and time such as "Sun, Nov 8, 2026, 7:30 PM", in the phone's language and its 12/24 h setting
 * (the skeleton letter "j" would only follow the language's default, not the user's toggle).
 *
 * The 12/24 h setting is not part of the configuration, so changing it does not redraw the
 * screen by itself. It is read again each time the screen resumes (the user changes it in
 * Settings, so they always leave and come back to the app).
 */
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
