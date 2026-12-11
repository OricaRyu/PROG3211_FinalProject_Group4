package com.example.finalprojectgroup4.data.repository

import android.content.Context
import com.example.finalprojectgroup4.data.local.AppDatabase
import com.example.finalprojectgroup4.data.local.CheckinDao
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.sync.SyncDecision
import com.example.finalprojectgroup4.data.sync.SyncRules
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import java.util.UUID

/**
 * Where the ViewModels read and save check-ins (they never use Room directly).
 *
 * Kind: class. Owner: Track B (Ana), with Track C.
 */
@OptIn(ExperimentalCoroutinesApi::class) // for flatMapLatest
class CheckinRepository private constructor(
    private val dao: CheckinDao
) {

    companion object {
        // user id while nobody is signed in; owns no rows
        const val LOCAL_USER_ID = "local-user"

        @Volatile
        private var instance: CheckinRepository? = null

        // one shared repository for the whole app
        fun getInstance(context: Context): CheckinRepository =
            instance ?: synchronized(this) {
                instance ?: CheckinRepository(AppDatabase.getInstance(context).checkinDao())
                    .also { instance = it }
            }
    }

    private val _userId = MutableStateFlow(LOCAL_USER_ID)

    // the signed-in user; every read and write uses it
    val userId: StateFlow<String> = _userId.asStateFlow()

    // called on login and logout; open screens switch to the new user
    fun setUser(uid: String) {
        _userId.value = uid
    }

    // ---------- Read ----------
    // each read follows the signed-in user and switches when the user changes

    // the user's check-ins, newest first, without deleted ones
    val checkins: Flow<List<Checkin>> =
        _userId.flatMapLatest { uid -> dao.observeAll(uid) }

    // one category only, newest first
    fun observeByCategory(category: Category): Flow<List<Checkin>> =
        _userId.flatMapLatest { uid -> dao.observeByCategory(uid, category) }

    // one check-in for Detail; null if missing or deleted
    fun observe(id: String): Flow<Checkin?> =
        _userId.flatMapLatest { uid -> dao.observeById(id, uid) }

    // one check-in, read once (Edit form); null if missing or deleted
    suspend fun getById(id: String): Checkin? = dao.getById(id, _userId.value)

    // ---------- Write ----------

    // saves a new check-in and returns it
    suspend fun create(
        venueName: String,
        category: Category,
        rating: Int,
        note: String?,
        venueId: String? = null,
        address: String? = null,
        latitude: Double = 0.0,
        longitude: Double = 0.0
    ): Checkin {
        val now = System.currentTimeMillis()
        val checkin = Checkin(
            id = UUID.randomUUID().toString(),
            userId = _userId.value,
            venueId = venueId,
            venueName = venueName,
            address = address,
            latitude = latitude,
            longitude = longitude,
            category = category,
            rating = rating,
            note = note,
            createdAt = now,
            updatedAt = now,
            synced = false
        )
        dao.insert(checkin)
        return checkin
    }

    // saves an edit; false if the check-in is missing, deleted or not the user's
    suspend fun update(checkin: Checkin): Boolean {
        if (checkin.userId != _userId.value) return false
        return dao.update(
            id = checkin.id,
            userId = checkin.userId,
            venueId = checkin.venueId,
            venueName = checkin.venueName,
            address = checkin.address,
            latitude = checkin.latitude,
            longitude = checkin.longitude,
            category = checkin.category,
            rating = checkin.rating,
            note = checkin.note,
            now = System.currentTimeMillis()
        ) > 0
    }

    // hides a check-in; the sync removes it for good later
    suspend fun delete(id: String): Boolean =
        dao.markDeleted(id, _userId.value, System.currentTimeMillis()) > 0

    // ---------- Firestore sync ----------
    // markSynced and hardDelete use the row's own user, not the one signed in now

    // rows not yet sent to Firestore, deleted ones included
    suspend fun getUnsynced(): List<Checkin> = dao.getUnsynced(_userId.value)

    // marks the sent copy as synced; false if the row changed while it was sent
    suspend fun markSynced(pushed: Checkin): Boolean =
        dao.markSynced(pushed.id, pushed.userId, pushedUpdatedAt = pushed.updatedAt) > 0

    // removes a hidden row for good, after its delete reached Firestore
    suspend fun hardDelete(pushed: Checkin): Boolean =
        dao.hardDelete(pushed.id, pushed.userId) > 0

    // how many rows still wait to be sent
    val unsyncedCount: Flow<Int> =
        _userId.flatMapLatest { uid -> dao.observeUnsyncedCount(uid) }

    // saves a check-in from Firestore if it is newer than the local copy (SyncRules)
    suspend fun applyRemote(uid: String, remote: Checkin): SyncDecision {
        val local = dao.getAnyById(remote.id, uid)
        val decision = SyncRules.decide(local, remote)
        when (decision) {
            SyncDecision.TAKE_REMOTE -> dao.upsert(remote.copy(userId = uid, synced = true, deleted = false))
            SyncDecision.MARK_SYNCED -> dao.markSynced(remote.id, uid, remote.updatedAt)
            SyncDecision.KEEP_LOCAL -> Unit
        }
        return decision
    }

    // a check-in was deleted on another device: remove it here too,
    // unless it has a local change not sent yet
    suspend fun applyRemoteDelete(uid: String, id: String) {
        val local = dao.getAnyById(id, uid) ?: return
        if (local.synced || local.deleted) dao.deleteRow(id, uid)
    }
}
