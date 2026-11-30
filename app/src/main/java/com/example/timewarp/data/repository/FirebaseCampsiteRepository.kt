package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.CampsiteFilter
import com.example.timewarp.domain.repository.CampsiteRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Reads and writes campsites in the Firestore `campsite` collection: listing, creating,
 * editing, deleting, filtering for Browse, and live updates for campsite details.
 */

/**
 * Firebase-backed implementation of [CampsiteRepository].
 *
 * Stores and retrieves campsites from the Firestore `campsites` collection.
 *
 * @property firestore Firestore instance used to access user documents.
 */
@Singleton
class FirebaseCampsiteRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : CampsiteRepository {
    /**
     * Gets all campsites from Firestore.
     *
     * @returns A list of campsite objects.
     */
    override suspend fun getCampsites(): MutableList<Campsite>? {
        val snapshot = firestore.collection("campsite").get().await()
        return snapshot.documents.mapNotNull {
            doc -> doc.toObject(Campsite::class.java)?.copy(campsiteId = doc.id)
        }
            .toMutableList()
    }

    /**
     * Writes to a campsites Firestore document.
     *
     * @param campsite Campsite object to write.
     */
    override suspend fun createCampsite(campsite: Campsite) {
        firestore.collection("campsite")
            .document(campsite.campsiteId)
            .set(campsite)
            .await()
    }

    /**
     * Edits a campsites Firestore document.
     *
     * @param campsiteId id of the campsite document to edit.
     * @param campsite Campsite object to write.
     */
    override suspend fun editCampsite(campsiteId: String, campsite: Campsite) {
        firestore.collection("campsite")
            .document(campsiteId)
            .update(
                mapOf(
                    "name" to campsite.name,
                    "description" to campsite.description,
                    "location.address" to campsite.location.address,
                    "occupancy.maxGuests" to campsite.occupancy.maxGuests,
                    "pricing.costPerNight" to campsite.pricing.costPerNight,
                    "pricing.preparationFee" to campsite.pricing.preparationFee,
                    "amenities" to campsite.amenities,
                    "tags" to campsite.tags,
                    "rules" to campsite.rules,
                    "cancellationPolicy.policy" to campsite.cancellationPolicy.policy,
                    "minimumStayNights" to campsite.minimumStayNights,
                    "checkInTime" to campsite.checkInTime,
                    "checkOutTime" to campsite.checkOutTime,
                    "availability.startDate" to campsite.availability.startDate,
                    "availability.endDate" to campsite.availability.endDate,
                    "availability.daysOfWeek" to campsite.availability.daysOfWeek
                )
            )
            .await()
    }

    /**
     * Retrieves a campsite by its id.
     *
     * @param campsiteId id of the campsite document to retrieve.
     * @return the campsite if the document exists, and `null` otherwise.
     */
    override suspend fun getCampsite(campsiteId: String): Campsite? {
        val snapshot = firestore.collection("campsite")
        .document(campsiteId)
            .get()
            .await()

        // No document with this id
        if (!snapshot.exists()) {
            return null
        }

        val campsite = snapshot.toObject(Campsite::class.java) ?: return null

        // The id is the document name
        return campsite.copy(campsiteId = campsiteId)
    }

    /**
     * Query a list of campsites. Might be a better way to do this.
     * Need more filters for the query (date, occupancy, etc)
     *
     * @param query string query
     */
    override suspend fun queryCampsites(query: String): MutableList<Campsite> {
        TODO("Not yet implemented")
    }

    /**
     * responsible for live updates by constantly emitting the firestore whenever
     * it changes.
     *
     * @param campsiteId Id of campsite
     */
    override fun observeCampsite(campsiteId: String): Flow<Campsite?> = callbackFlow {
        val listener = firestore.collection("campsite")
            .document(campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val campsite = snapshot
                    ?.takeIf { it.exists() }
                    ?.toObject(Campsite::class.java)
                    ?.copy(campsiteId = campsiteId)

                trySend(campsite)
            }

        awaitClose {
            listener.remove()
        }
    }

    /**
     * Returns campsites that matches every part of the filter
     * Guests are filtered by Firestore: name and location are matched in memory by
     * CampsiteFilter.matches
     */
    override suspend fun filterCampsites(filter: CampsiteFilter): MutableList<Campsite>? {
        val collection = firestore.collection("campsite")
        val query = if (filter.guests != null) {
            collection.whereGreaterThanOrEqualTo("occupancy.maxGuests", filter.guests)
        } else  {
            collection
        }
        val snapshot = query.get().await()
        return snapshot.documents.mapNotNull { it.toObject(Campsite::class.java)?.copy(campsiteId = it.id) }
            .filter { filter.matches(it) }
            .toMutableList()
    }

    /**
     * This function deletes a campsite's firestore document
     *
     * @param campsiteId id of the campsite document to delete
     */
    override suspend fun deleteCampsite(campsiteId: String) {
        firestore.collection("campsite").document(campsiteId)
            .delete().await()
    }

}