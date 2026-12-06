package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Category
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for #48: which Spot category is suggested for a venue's Geoapify categories
 * (mapping in PROJECT_PLAN section 6). No emulator needed.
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
        // Only activity.events_venue is an Event; a sports club or community centre is not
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
        // Geoapify can list a broader group first, e.g. building: the first one that maps decides
        assertEquals(Category.RESTAURANT, Category.suggestedFor("building,building.catering,catering,catering.restaurant"))
        assertEquals(Category.EVENT, Category.suggestedFor("activity,activity.events_venue"))
    }

    @Test
    fun mainCategoryDecidesWhenSeveralMap() {
        // A theatre with a cafe stays an Event; a restaurant with live music stays a Restaurant
        assertEquals(Category.EVENT, Category.suggestedFor("entertainment.culture.theatre,catering.cafe"))
        assertEquals(Category.RESTAURANT, Category.suggestedFor("catering.restaurant,entertainment"))
    }
}