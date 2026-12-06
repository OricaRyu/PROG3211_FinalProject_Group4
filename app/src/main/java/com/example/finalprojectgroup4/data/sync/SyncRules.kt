package com.example.finalprojectgroup4.data.sync

import com.example.finalprojectgroup4.data.model.Checkin

/** What to do with a check-in that arrived from Firestore. */
enum class SyncDecision {
    /** The Firestore copy is newer or new: save it locally and mark it synced. */
    TAKE_REMOTE,

    /** Both copies are the same version: just mark the local row synced. */
    MARK_SYNCED,

    /** The local copy is newer: keep it; it is still unsynced and will be pushed. */
    KEEP_LOCAL
}

/**
 * The conflict rule (#43): the copy with the newer updated_at wins; older edits never overwrite
 * newer ones. Pure function so it can be unit tested without a database.
 *
 * Kind: object. Owner: Track C (Vraj).
 */
object SyncRules {

    /** [local] is the row in SQLite (deleted ones included) or null if there is none. */
    fun decide(local: Checkin?, remote: Checkin): SyncDecision = when {
        local == null -> SyncDecision.TAKE_REMOTE
        remote.updatedAt > local.updatedAt -> SyncDecision.TAKE_REMOTE
        remote.updatedAt == local.updatedAt -> SyncDecision.MARK_SYNCED
        else -> SyncDecision.KEEP_LOCAL
    }
}
