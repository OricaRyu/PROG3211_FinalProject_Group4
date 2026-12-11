package com.example.finalprojectgroup4.data.sync

import com.example.finalprojectgroup4.data.model.Checkin

// what to do with a check-in that came from Firestore
enum class SyncDecision {
    // Firestore copy is new or newer: save it
    TAKE_REMOTE,

    // same version: mark the local row synced
    MARK_SYNCED,

    // local copy is newer: keep it and send it later
    KEEP_LOCAL
}

/**
 * The conflict rule: the copy with the newer updatedAt wins.
 *
 * Kind: object. Owner: Track C (Vraj).
 */
object SyncRules {

    // local: the SQLite row (deleted ones included), or null if there is none
    fun decide(local: Checkin?, remote: Checkin): SyncDecision = when {
        local == null -> SyncDecision.TAKE_REMOTE
        remote.updatedAt > local.updatedAt -> SyncDecision.TAKE_REMOTE
        remote.updatedAt == local.updatedAt -> SyncDecision.MARK_SYNCED
        else -> SyncDecision.KEEP_LOCAL
    }
}
