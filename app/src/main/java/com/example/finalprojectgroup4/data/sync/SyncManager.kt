package com.example.finalprojectgroup4.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.util.Log
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.remote.FirestoreSource
import com.example.finalprojectgroup4.data.remote.RemoteChange
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Keeps SQLite and Firestore in step for the signed-in user (Track C, #40 to #44).
 *
 * SQLite is the source the screens read. While a user is signed in ([start]):
 * - Pull and listen (#42): every document in users/{uid}/checkins is applied to SQLite when the
 *   app starts and again whenever another device changes one. [SyncRules] decides conflicts (#43).
 * - Push (#40, #41): whenever rows are waiting (synced = 0) and there is a network, they are sent.
 *   Edits and creates are written to Firestore; soft-deleted rows delete the document and are then
 *   removed locally.
 * - Retry (#44): if a push fails or times out it is tried again every [RETRY_MS], and it also
 *   runs again as soon as the network comes back.
 *
 * Kind: class. Owner: Track C (Vraj).
 */
class SyncManager private constructor(
    private val context: Context,
    private val repository: CheckinRepository,
    private val source: FirestoreSource
) {
    companion object {
        private const val TAG = "SyncManager"

        /** Without a network a Firestore write never finishes, so give up after this and retry later. */
        private const val PUSH_TIMEOUT_MS = 15_000L
        private const val RETRY_MS = 15_000L

        @Volatile
        private var instance: SyncManager? = null

        fun getInstance(context: Context): SyncManager =
            instance ?: synchronized(this) {
                instance ?: SyncManager(
                    context.applicationContext,
                    CheckinRepository.getInstance(context),
                    FirestoreSource()
                ).also { instance = it }
            }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var jobs: List<Job> = emptyList()
    private var currentUid: String? = null

    /** Starts syncing for [uid], or stops when it is null (logged out). Safe to call again with the same uid. */
    @Synchronized
    fun setUser(uid: String?) {
        if (uid == currentUid) return
        jobs.forEach { it.cancel() }
        currentUid = uid
        jobs = if (uid == null) emptyList() else listOf(
            scope.launch { pullLoop(uid) },
            scope.launch { pushLoop(uid) }
        )
    }

    // ---------- Pull (#42, #43) ----------

    private suspend fun pullLoop(uid: String) {
        // The listener ends on an error (for example no network at first start); listen again after a pause
        while (scope.isActive && currentUid == uid) {
            try {
                source.listen(uid).collect { changes -> applyChanges(uid, changes) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e // the user changed or logged out: stop, don't re-listen
                if (BuildConfig.DEBUG) Log.w(TAG, "Listening stopped: ${e.message}")
            }
            delay(RETRY_MS)
        }
    }

    private suspend fun applyChanges(uid: String, changes: List<RemoteChange>) {
        for (change in changes) {
            when (change) {
                is RemoteChange.Upsert -> repository.applyRemote(uid, change.checkin)
                is RemoteChange.Removed -> repository.applyRemoteDelete(uid, change.id)
            }
        }
    }

    // ---------- Push (#40, #41) and retry (#44) ----------

    private suspend fun pushLoop(uid: String) {
        // collectLatest restarts when rows are added or the network flips; a push in progress is cancelled
        combine(repository.unsyncedCount, networkAvailable().distinctUntilChanged()) { count, online ->
            count > 0 && online
        }.collectLatest { shouldPush ->
            if (!shouldPush) return@collectLatest
            while (scope.isActive && currentUid == uid) {
                if (pushPending(uid)) break
                delay(RETRY_MS)
            }
        }
    }

    /** Sends every waiting row. Returns false if one failed, so the caller tries again later. */
    private suspend fun pushPending(uid: String): Boolean {
        // Rows of this uid only: a push must never write into another account's path
        val rows = repository.getUnsynced().filter { it.userId == uid }
        var allSent = true
        for (row in rows) {
            try {
                withTimeout(PUSH_TIMEOUT_MS) {
                    if (row.deleted) {
                        source.delete(uid, row.id)
                        repository.hardDelete(row) // #41: gone from Firestore, now gone locally
                    } else {
                        source.push(row)
                        repository.markSynced(row) // stays unsynced if it was edited meanwhile
                    }
                }
            } catch (e: TimeoutCancellationException) {
                if (BuildConfig.DEBUG) Log.w(TAG, "Push timed out for ${row.id}")
                allSent = false
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (BuildConfig.DEBUG) Log.w(TAG, "Push failed for ${row.id}: ${e.message}")
                allSent = false
            }
        }
        return allSent
    }

    // ---------- Network ----------

    /** true while the device has a default network, false when it is lost. */
    private fun networkAvailable(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(false) }
        }
        trySend(cm.activeNetwork != null)
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }
}
