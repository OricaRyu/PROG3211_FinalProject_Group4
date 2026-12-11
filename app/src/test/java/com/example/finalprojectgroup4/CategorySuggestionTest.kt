package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Category
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests the category suggested for a venue's Geoapify categories.
 *
 * Kind: unit test class. Owner: Track B (Ana).
 */
class CategorySuggestionTest {

    @Test
    fun cateringSuggestsRestaurant() {
        assertEquals(Category.RESTAURANT, Category.suggestedFor("catering"))
        assertEquals(Category.RESTAURANT, Category.suggestedFor("catering.restaurant"))
        assertEquals(Category.RESTAURANT, Category.suggestedFor("catering.cafe.bubble_tea"))
    }

    @Test
    fun entertainmentSuggestsEvent() {
        assertEquals(Category.EVENT, Category.suggestedFor("entertainment"))
        assertEquals(Category.EVENT, Category.suggestedFor("entertainment.culture.theatre"))
    }

    @Test
    fun eventsVenueSuggestsEvent() {
        assertEquals(Category.EVENT, Category.suggestedFor("activity.events_venue"))
    }

    @Test
    fun otherActivitiesSuggestOther() {
        // sports club, community centre
        assertEquals(Category.OTHER, Category.suggestedFor("activity.sport_club"))
        assertEquals(Category.OTHER, Category.suggestedFor("activity"))
    }

    @Test
    fun anythingElseSuggestsOther() {
        assertEquals(Category.OTHER, Category.suggestedFor("commercial.supermarket"))
        assertEquals(Category.OTHER, Category.suggestedFor(""))
    }

    @Test
    fun similarLookingKeysDontMatch() {
        // "cateringfoo" is not under "catering"
        assertEquals(Category.OTHER, Category.suggestedFor("cateringfoo"))
    }

    @Test
    fun categoriesThatDontMapAreSkipped() {
        // a group that doesn't map comes first
        assertEquals(Category.RESTAURANT, Category.suggestedFor("building,building.catering,catering,catering.restaurant"))
        assertEquals(Category.EVENT, Category.suggestedFor("activity,activity.events_venue"))
    }

    @Test
    fun mainCategoryDecidesWhenSeveralMap() {
        // theatre with a cafe, restaurant with live music
        assertEquals(Category.EVENT, Category.suggestedFor("entertainment.culture.theatre,catering.cafe"))
        assertEquals(Category.RESTAURANT, Category.suggestedFor("catering.restaurant,entertainment"))
    }
}