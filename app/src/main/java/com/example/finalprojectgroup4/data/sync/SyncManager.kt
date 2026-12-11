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
 * Keeps SQLite and Firestore in step for the signed-in user:
 * pulls and listens for changes, sends waiting rows, and retries when sending fails.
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

        // a send that takes longer is stopped and retried later
        private const val PUSH_TIMEOUT_MS = 15_000L
        private const val RETRY_MS = 15_000L

        @Volatile
        private var instance: SyncManager? = null

        // one shared sync manager for the whole app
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

    // starts syncing for the user, or stops when uid is null (logged out)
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

    // ---------- Pull ----------

    // listens to Firestore; starts again after a pause if listening stops
    private suspend fun pullLoop(uid: String) {
        while (scope.isActive && currentUid == uid) {
            try {
                source.listen(uid).collect { changes -> applyChanges(uid, changes) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e // user changed or logged out
                if (BuildConfig.DEBUG) Log.w(TAG, "Listening stopped: ${e.message}")
            }
            delay(RETRY_MS)
        }
    }

    // saves each change from Firestore locally
    private suspend fun applyChanges(uid: String, changes: List<RemoteChange>) {
        for (change in changes) {
            when (change) {
                is RemoteChange.Upsert -> repository.applyRemote(uid, change.checkin)
                is RemoteChange.Removed -> repository.applyRemoteDelete(uid, change.id)
            }
        }
    }

    // ---------- Push and retry ----------

    // sends waiting rows while online, retrying until all are sent
    private suspend fun pushLoop(uid: String) {
        // starts over when rows are added or the network changes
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

    // sends every waiting row; false if one failed
    private suspend fun pushPending(uid: String): Boolean {
        // this user's rows only
        val rows = repository.getUnsynced().filter { it.userId == uid }
        var allSent = true
        for (row in rows) {
            try {
                withTimeout(PUSH_TIMEOUT_MS) {
                    if (row.deleted) {
                        source.delete(uid, row.id)
                        repository.hardDelete(row) // gone from Firestore, now gone here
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

    // true while the device is online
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
