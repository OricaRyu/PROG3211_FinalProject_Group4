package com.example.finalprojectgroup4.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One saved check-in: a row of the checkins table and a Firestore document.
 *
 * Kind: data class. Owner: Track B (Ana).
 */
@Entity(
    tableName = "checkins",
    // every query filters by user
    indices = [Index(value = ["user_id"])]
)
data class Checkin(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String, // UUID, also the Firestore document id
    @ColumnInfo(name = "user_id") val userId: String, // Firebase uid of the owner
    @ColumnInfo(name = "venue_id") val venueId: String? = null, // Geoapify place_id; null when typed by hand
    @ColumnInfo(name = "venue_name") val venueName: String,
    @ColumnInfo(name = "address") val address: String? = null,
    @ColumnInfo(name = "latitude") val latitude: Double = 0.0, // 0.0 when no venue was picked
    @ColumnInfo(name = "longitude") val longitude: Double = 0.0,
    @ColumnInfo(name = "category") val category: Category,
    @ColumnInfo(name = "rating") val rating: Int, // 1 to 5
    @ColumnInfo(name = "note") val note: String? = null, // up to 200 characters
    @ColumnInfo(name = "created_at") val createdAt: Long, // epoch millis
    @ColumnInfo(name = "updated_at") val updatedAt: Long, // epoch millis; newest wins when syncing
    @ColumnInfo(name = "synced", defaultValue = "0") val synced: Boolean = false, // false: still has to be sent to Firestore
    @ColumnInfo(name = "deleted", defaultValue = "0") val deleted: Boolean = false // deleted by the user, hidden everywhere
)