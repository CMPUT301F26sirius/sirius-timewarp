package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Rating
import com.example.timewarp.domain.repository.RatingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory RatingRepository for instrumented tests. Tests save ratings with
 * createRating and reset with clear. Saving a rating with an existing ID replaces it,
 * just like the Firestore version.
 */

/**
 * Fake implementation of [RatingRepository].
 *
 * Stores and retrieves ratings from the a `rating` collection.
 */
@Singleton
class FakeRatingRepository @Inject constructor() : RatingRepository {
    private val ratings = MutableStateFlow<List<Rating>>(emptyList())

    fun clear() {
        ratings.value = emptyList()
    }

    /**
     * Returns every stored rating.
     *
     * @return all ratings in the fake collection.
     */
    override suspend fun getRatings(): MutableList<Rating>? {
        return ratings.value.toMutableList()
    }

    /**
     * Returns every rating for one campsite.
     *
     * @param campsiteId ID of the campsite.
     * @return that campsite's ratings.
     */
    override suspend fun getCampsiteRatings(campsiteId: String): MutableList<Rating>? {
        return ratings.value.filter { it.campsiteId == campsiteId }.toMutableList()
    }

    /**
     * Returns every rating a user has written.
     *
     * @param userId ID of the user.
     * @return that user's ratings.
     */
    override suspend fun getUserRatings(userId: String): MutableList<Rating>? {
        return ratings.value.filter { it.userId == userId }.toMutableList()
    }

    /**
     * This function saves a rating from the user and replaces any existing rating with the same Id
     *
     * @param rating The rating to create or update
     */
    override suspend fun createRating(rating: Rating) {
        ratings.value = ratings.value.filterNot {
            it.ratingId == rating.ratingId
        } + rating
    }

    /**
     * Retrieves a rating by its ID.
     *
     * @param ratingId ID of the rating.
     * @return the rating, or `null` when it does not exist.
     */
    override suspend fun getRating(ratingId: String): Rating? {
        return ratings.value.firstOrNull { it.ratingId == ratingId }
    }

    /**
     * Emits one campsite's ratings, and again whenever a rating is saved or deleted.
     *
     * @param campsiteId ID of the campsite.
     * @return a flow of that campsite's ratings.
     */
    override fun observeCampsiteRatings(campsiteId: String): Flow<List<Rating>> =
        ratings.map { items -> items.filter { it.campsiteId == campsiteId } }

    /**
     * This function deletes a rating and emits the updated list to observers
     *
     * @param ratingId identifier of the rating to delete
     */
    override suspend fun deleteRating(ratingId: String) {
        ratings.value = ratings.value.filterNot { it.ratingId == ratingId }
    }
}