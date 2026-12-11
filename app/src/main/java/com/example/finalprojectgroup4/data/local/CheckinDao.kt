package com.example.finalprojectgroup4.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import kotlinx.coroutines.flow.Flow

/**
 * The SQL for the checkins table. Room writes the code behind each function.
 *
 * Kind: interface (Room @Dao). Owner: Track B (Ana).
 */
@Dao
interface CheckinDao {

    // ---------- Create ----------

    // adds a new check-in; fails if the id already exists
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(checkin: Checkin)

    // ---------- Read ----------

    // all of the user's check-ins, newest first
    @Query("SELECT * FROM checkins WHERE user_id = :userId AND deleted = 0 ORDER BY created_at DESC")
    fun observeAll(userId: String): Flow<List<Checkin>>

    // one check-in, or null if missing, deleted or not the user's
    @Query("SELECT * FROM checkins WHERE id = :id AND user_id = :userId AND deleted = 0")
    fun observeById(id: String, userId: String): Flow<Checkin?>

    // one check-in, read once (fills the Edit form)
    @Query("SELECT * FROM checkins WHERE id = :id AND user_id = :userId AND deleted = 0")
    suspend fun getById(id: String, userId: String): Checkin?

    // the user's check-ins in one category, newest first
    @Query(
        "SELECT * FROM checkins WHERE user_id = :userId AND deleted = 0 " +
                "AND category = :category ORDER BY created_at DESC"
    )
    fun observeByCategory(userId: String, category: Category): Flow<List<Checkin>>

    // rows not yet sent to Firestore, deleted ones included
    @Query("SELECT * FROM checkins WHERE user_id = :userId AND synced = 0")
    suspend fun getUnsynced(userId: String): List<Checkin>

    // how many rows still wait to be sent
    @Query("SELECT COUNT(*) FROM checkins WHERE user_id = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>

    // one row, deleted ones included (used by the sync)
    @Query("SELECT * FROM checkins WHERE id = :id AND user_id = :userId")
    suspend fun getAnyById(id: String, userId: String): Checkin?

    // ---------- Update ----------

    // adds or replaces a row (copies pulled from Firestore)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(checkin: Checkin)

    // saves an edit and flags the row for sync; returns 0 if nothing was changed
    @Query(
        "UPDATE checkins SET venue_id = :venueId, venue_name = :venueName, address = :address, " +
                "latitude = :latitude, longitude = :longitude, category = :category, rating = :rating, " +
                "note = :note, updated_at = :now, synced = 0 " +
                "WHERE id = :id AND user_id = :userId AND deleted = 0"
    )
    suspend fun update(
        id: String,
        userId: String,
        venueId: String?,
        venueName: String,
        address: String?,
        latitude: Double,
        longitude: Double,
        category: Category,
        rating: Int,
        note: String?,
        now: Long
    ): Int

    // marks a row as sent, unless it changed while it was being sent (then returns 0)
    @Query(
        "UPDATE checkins SET synced = 1 " +
                "WHERE id = :id AND user_id = :userId AND updated_at = :pushedUpdatedAt"
    )
    suspend fun markSynced(id: String, userId: String, pushedUpdatedAt: Long): Int

    // ---------- Delete ----------

    // hides the row and flags it for sync; returns 0 if it was already deleted
    @Query(
        "UPDATE checkins SET deleted = 1, synced = 0, updated_at = :now " +
                "WHERE id = :id AND user_id = :userId AND deleted = 0"
    )
    suspend fun markDeleted(id: String, userId: String, now: Long): Int

    // removes a hidden row for good, after its delete reached Firestore
    @Query("DELETE FROM checkins WHERE id = :id AND user_id = :userId AND deleted = 1")
    suspend fun hardDelete(id: String, userId: String): Int

    // removes a row whatever its state (gone from Firestore)
    @Query("DELETE FROM checkins WHERE id = :id AND user_id = :userId")
    suspend fun deleteRow(id: String, userId: String): Int
}
