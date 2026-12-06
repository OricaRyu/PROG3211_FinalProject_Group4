package com.example.finalprojectgroup4.data.remote

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** One change heard from Firestore. */
sealed interface RemoteChange {
    data class Upsert(val checkin: Checkin) : RemoteChange
    data class Removed(val id: String) : RemoteChange
}

/**
 * Reads and writes users/{uid}/checkins in Cloud Firestore. The document id is the check-in id.
 * The synced and deleted flags are local only and are never stored in Firestore.
 *
 * Kind: class. Owner: Track C (Vraj).
 */
class FirestoreSource(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private fun collection(uid: String) = db.collection("users").document(uid).collection("checkins")

    /** Creates or overwrites the document. Finishes once the server has it, so it waits while offline. */
    suspend fun push(checkin: Checkin) {
        collection(checkin.userId).document(checkin.id).set(toMap(checkin)).await()
    }

    /** Deletes the document. Deleting one that does not exist is fine. */
    suspend fun delete(uid: String, id: String) {
        collection(uid).document(id).delete().await()
    }

    /**
     * Emits the changes in the user's check-ins: everything once at the start (the pull, #42),
     * then every change from other devices while the flow is collected.
     */
    fun listen(uid: String): Flow<List<RemoteChange>> = callbackFlow {
        val registration = collection(uid).addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                close(error) // for example permission denied after a logout
                return@addSnapshotListener
            }
            val changes = snapshot.documentChanges.mapNotNull { change ->
                when (change.type) {
                    DocumentChange.Type.REMOVED -> RemoteChange.Removed(change.document.id)
                    else -> fromMap(uid, change.document.id, change.document.data)
                        ?.let { RemoteChange.Upsert(it) }
                }
            }
            trySend(changes)
        }
        awaitClose { registration.remove() }
    }

    internal companion object {
        /** Check-in -> Firestore fields. */
        fun toMap(c: Checkin): Map<String, Any?> = mapOf(
            "venueId" to c.venueId,
            "venueName" to c.venueName,
            "address" to c.address,
            "latitude" to c.latitude,
            "longitude" to c.longitude,
            "category" to c.category.name,
            "rating" to c.rating.toLong(),
            "note" to c.note,
            "createdAt" to c.createdAt,
            "updatedAt" to c.updatedAt
        )

        /** Firestore fields -> check-in, or null if a required field is missing or the wrong type. */
        fun fromMap(uid: String, id: String, data: Map<String, Any?>): Checkin? {
            val name = data["venueName"] as? String ?: return null
            val rating = (data["rating"] as? Number)?.toInt() ?: return null
            val createdAt = (data["createdAt"] as? Number)?.toLong() ?: return null
            val updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: return null
            return Checkin(
                id = id,
                userId = uid,
                venueId = data["venueId"] as? String,
                venueName = name,
                address = data["address"] as? String,
                latitude = (data["latitude"] as? Number)?.toDouble() ?: 0.0,
                longitude = (data["longitude"] as? Number)?.toDouble() ?: 0.0,
                category = Category.fromStored(data["category"] as? String),
                rating = rating,
                note = data["note"] as? String,
                createdAt = createdAt,
                updatedAt = updatedAt,
                synced = true
            )
        }
    }
}
