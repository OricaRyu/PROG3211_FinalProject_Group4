package com.example.finalprojectgroup4.data.model

/**
 * The three categories a user can pick for a check-in.
 *
 * Kind: enum class. Owner: Track B (Ana).
 */
enum class Category {
    RESTAURANT,
    EVENT,
    OTHER;

    companion object {
        // stored text to Category; unknown or missing values become OTHER
        fun fromStored(value: String?): Category =
            entries.firstOrNull { it.name == value } ?: OTHER

        // category to suggest for a venue's Geoapify categories, e.g. "catering,catering.restaurant"
        // the first one that maps wins; OTHER if none do
        fun suggestedFor(geoapifyCategories: String): Category =
            geoapifyCategories.split(",")
                .firstNotNullOfOrNull { mapOne(it.trim()) }
                ?: OTHER

        // one Geoapify category to a Spot category, or null
        private fun mapOne(category: String): Category? = when {
            category.isUnder("catering") -> RESTAURANT
            category.isUnder("entertainment") || category.isUnder("activity.events_venue") -> EVENT
            else -> null
        }

        // "catering.restaurant" is under "catering", but "cateringfoo" is not
        private fun String.isUnder(key: String): Boolean = this == key || startsWith("$key.")
    }
}