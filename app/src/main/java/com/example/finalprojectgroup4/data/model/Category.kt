package com.example.finalprojectgroup4.data.model

/**
 * The three categories a user can pick for a check-in.
 * Room and Firestore store it as the enum name ("RESTAURANT", "EVENT", "OTHER").
 *
 * Kind: enum class. Owner: Track B (Ana).
 */
enum class Category {
    RESTAURANT,
    EVENT,
    OTHER;

    companion object {
        /**
         * Turns a stored text value back into a Category (for example from Firestore, Track C).
         * Unknown or missing values fall back to OTHER instead of crashing.
         */
        fun fromStored(value: String?): Category =
            entries.firstOrNull { it.name == value } ?: OTHER

        /**
         * #48: the Spot category to suggest for a venue's Geoapify categories, such as
         * "catering,catering.restaurant" (mapping in PROJECT_PLAN section 6).
         * It is only a suggestion: the user can change it.
         * - any catering category -> RESTAURANT
         * - any entertainment category, or activity.events_venue -> EVENT
         * - anything else (or none) -> OTHER
         *
         * @param geoapifyCategories one category or several separated by commas, as in Venue.category
         */
        fun suggestedFor(geoapifyCategories: String): Category {
            val categories = geoapifyCategories.split(",").map { it.trim() }
            return when {
                categories.any { it.isUnder("catering") } -> RESTAURANT
                categories.any { it.isUnder("entertainment") || it.isUnder("activity.events_venue") } -> EVENT
                else -> OTHER
            }
        }

        // "catering.restaurant" is under "catering", but "cateringfoo" is not
        private fun String.isUnder(key: String): Boolean = this == key || startsWith("$key.")
    }
}