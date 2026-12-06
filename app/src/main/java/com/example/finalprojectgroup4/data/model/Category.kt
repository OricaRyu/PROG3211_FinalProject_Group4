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
         *
         * The categories are checked in Geoapify's order and the first one that maps to
         * Restaurant or Event decides, so the venue's main category wins
         * (a theatre that also has a cafe stays an Event).
         * If none of them maps, or there are none, the suggestion is OTHER.
         *
         * @param geoapifyCategories one category or several separated by commas, as in Venue.category
         */
        fun suggestedFor(geoapifyCategories: String): Category =
            geoapifyCategories.split(",")
                .firstNotNullOfOrNull { mapOne(it.trim()) }
                ?: OTHER

        /**
         * One Geoapify category -> Spot category, or null if it doesn't map to one:
         * - catering... -> RESTAURANT
         * - entertainment..., activity.events_venue -> EVENT
         * Other activity places (activity.community_center, activity.sport_club...) are not
         * Events in the plan's table, so they map to null and end up as OTHER.
         */
        private fun mapOne(category: String): Category? = when {
            category.isUnder("catering") -> RESTAURANT
            category.isUnder("entertainment") || category.isUnder("activity.events_venue") -> EVENT
            else -> null
        }

        // "catering.restaurant" is under "catering", but "cateringfoo" is not
        private fun String.isUnder(key: String): Boolean = this == key || startsWith("$key.")
    }
}