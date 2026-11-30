package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Rating
import com.example.timewarp.domain.repository.RatingRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Reads and writes campsite ratings and reviews in the Firestore `rating` collection:
 * all ratings, a campsite's or a user's ratings, saving and deleting a rating, and live
 * updates for a campsite's ratings.
 */

/**
 * Firebase-backed implementation of [RatingRepository].
 *
 * Stores and retrieves ratings from the Firestore `rating` collection.
 *
 * @property firestore Firestore instance used to access user documents.
 */
@Singleton
class FirebaseRatingRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : RatingRepository {

    /**
     * Gets every rating in the app.
     *
     * @return All ratings, each with its document ID as [Rating.ratingId]
     */
    override suspend fun getRatings(): MutableList<Rating>? {
        return firestore.collection("rating")
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(Rating::class.java)?.copy(ratingId = it.id) }
            .toMutableList()
    }

    /**
     * Gets every rating for one campsite.
     *
     * @param campsiteId ID of the campsite
     * @return That campsite's ratings, each with its document ID as [Rating.ratingId]
     */
    override suspend fun getCampsiteRatings(campsiteId: String): MutableList<Rating>? {
        val snapshot = firestore.collection("rating")
            .whereEqualTo("campsiteId", campsiteId).get().await()

        return snapshot.documents.mapNotNull {
            it.toObject(Rating::class.java)?.copy(ratingId = it.id)
        }
            .toMutableList()
    }

    /**
     * Gets every rating a user has written.
     *
     * @param userId ID of the user
     * @return That user's ratings, each with its document ID as [Rating.ratingId]
     */
    override suspend fun getUserRatings(userId: String): MutableList<Rating>? {
        val snapshot = firestore.collection("rating")
            .whereEqualTo("userId", userId).get().await()

        return snapshot.documents.mapNotNull {
            it.toObject(Rating::class.java)?.copy(ratingId = it.id)
        }.toMutableList()
    }

    /**
     * Saves a rating under its ratingId. If a rating with that ID already exists, it is
     * replaced, so this is also used to edit a rating or remove just its review text.
     *
     * @param rating Rating to save
     */
    override suspend fun createRating(rating: Rating) {
        firestore.collection("rating")
            .document(rating.ratingId)
            .set(rating)
            .await()
    }

    /**
     * Gets one rating by its ID.
     *
     * @param ratingId ID of the rating
     * @return The rating, or `null` if it doesn't exist
     */
    override suspend fun getRating(ratingId: String): Rating? {
        return firestore.collection("rating")
            .document(ratingId)
            .get()
            .await()
            .toObject(Rating::class.java)?.copy(ratingId = ratingId)
    }

    /**
     * Listens to one campsite's ratings and emits them again whenever one is added,
     * edited or deleted, so the campsite's average and reviews update in real time.
     * The listener is removed when the flow is no longer collected.
     *
     * @param campsiteId ID of the campsite
     * @return a flow of that campsite's ratings
     */
    override fun observeCampsiteRatings(campsiteId: String): Flow<List<Rating>> = callbackFlow {
        val listener = firestore.collection("rating")
            .whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val ratings = snapshot
                    ?.documents
                    .orEmpty()
                    .mapNotNull { it.toObject(Rating::class.java)?.copy(ratingId = it.id) }

                trySend(ratings)
            }

        awaitClose {
            listener.remove()
        }
    }

    /**
     * Permanently deletes a rating and its review. Used by admins to remove ratings
     * that break the app's policy.
     *
     * @param ratingId ID of the rating to delete
     */
    override suspend fun deleteRating(ratingId: String) {
        firestore.collection("rating").document(ratingId)
            .delete().await()
    }
}