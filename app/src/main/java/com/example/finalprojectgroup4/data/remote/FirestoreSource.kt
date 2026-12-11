package com.example.finalprojectgroup4.data.remote

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

// one change heard from Firestore: a check-in added/changed, or removed
sealed interface RemoteChange {
    data class Upsert(val checkin: Checkin) : RemoteChange
    data class Removed(val id: String) : RemoteChange
}

/**
 * Reads and writes the user's check-ins in Firestore (users/{uid}/checkins).
 *
 * Kind: class. Owner: Track C (Vraj).
 */
class FirestoreSource(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    // the user's checkins collection
    private fun collection(uid: String) = db.collection("users").document(uid).collection("checkins")

    // creates or overwrites the document; finishes once the server has it
    suspend fun push(checkin: Checkin) {
        collection(checkin.userId).document(checkin.id).set(toMap(checkin)).await()
    }

    // deletes the document, if it exists
    suspend fun delete(uid: String, id: String) {
        collection(uid).document(id).delete().await()
    }

    // emits all check-ins once, then every change made from other devices
    fun listen(uid: String): Flow<List<RemoteChange>> = callbackFlow {
        val registration = collection(uid).addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                close(error) // e.g. permission denied after logout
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
        // check-in to Firestore fields (synced and deleted stay local)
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

        // Firestore fields to check-in, or null if a required field is missing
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
