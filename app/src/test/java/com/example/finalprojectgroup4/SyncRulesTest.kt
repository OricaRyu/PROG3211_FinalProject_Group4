package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.remote.FirestoreSource
import com.example.finalprojectgroup4.data.sync.SyncDecision
import com.example.finalprojectgroup4.data.sync.SyncRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests the sync conflict rule and the Firestore field mapping.
 *
 * Kind: unit test class. Owner: Track C (Vraj).
 */
class SyncRulesTest {

    private fun checkin(updatedAt: Long, synced: Boolean = false) = Checkin(
        id = "c1", userId = "u1", venueName = "Cafe", category = Category.RESTAURANT,
        rating = 4, createdAt = 1_000L, updatedAt = updatedAt, synced = synced
    )

    @Test
    fun newDocumentIsTaken() {
        assertEquals(SyncDecision.TAKE_REMOTE, SyncRules.decide(null, checkin(5)))
    }

    @Test
    fun newerRemoteWins() {
        assertEquals(SyncDecision.TAKE_REMOTE, SyncRules.decide(checkin(5), checkin(9)))
    }

    @Test
    fun olderRemoteNeverOverwritesNewerLocal() {
        assertEquals(SyncDecision.KEEP_LOCAL, SyncRules.decide(checkin(9), checkin(5)))
    }

    @Test
    fun sameVersionJustMarksSynced() {
        assertEquals(SyncDecision.MARK_SYNCED, SyncRules.decide(checkin(5), checkin(5)))
    }

    @Test
    fun mapRoundTripKeepsFieldsAndDropsLocalFlags() {
        val original = checkin(7).copy(
            venueId = "p1", address = "1 Main St", latitude = 43.4, longitude = -80.5, note = "good"
        )
        val map = FirestoreSource.toMap(original)
        assertEquals(false, map.containsKey("synced"))
        assertEquals(false, map.containsKey("deleted"))
        val back = FirestoreSource.fromMap("u1", "c1", map)
        assertEquals(original.copy(synced = true), back)
    }

    @Test
    fun missingRequiredFieldIsRejected() {
        val map = FirestoreSource.toMap(checkin(7)) - "updatedAt"
        assertNull(FirestoreSource.fromMap("u1", "c1", map))
    }

    @Test
    fun unknownCategoryFallsBackToOther() {
        val map = FirestoreSource.toMap(checkin(7)) + ("category" to "MUSEUM")
        assertEquals(Category.OTHER, FirestoreSource.fromMap("u1", "c1", map)?.category)
    }
}
