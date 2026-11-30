package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.repository.ProfileRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Reads and writes user profiles (name, email, phone, photo, interests) in the Firestore
 * `profile` collection. Each profile's document is named after its user's ID.
 */

/**
 * Firebase-backed implementation of [ProfileRepository].
 *
 * Stores and retrieves profiles from the Firestore `profile` collection.
 *
 * @property firestore Firestore instance used to access profiles.
 */
@Singleton
class FirebaseProfileRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : ProfileRepository {
    private val profiles = firestore.collection("profile")

    /**
     * Gets profile documents from the Firestore collection
     */
    override suspend fun getProfiles(): MutableList<Profile>? {
        val snapshot = profiles.get().await()
        return snapshot.documents.mapNotNull {
            it.toObject(Profile::class.java)?.copy(userId = it.id) }
            .toMutableList()
    }

    /**
     * Creates a new profile.
     *
     * @param profile Profile to create
     */
    override suspend fun createProfile(profile: Profile) {
        TODO("Not yet implemented")
    }

    /**
     * Saves a user's profile. Merges with the existing document, so only the fields in
     * [profile] are written, and creates the document if it doesn't exist yet.
     *
     * @param userId ID of the user whose profile to save; also the document name
     * @param profile New profile values
     */
    override suspend fun editProfile(userId: String, profile: Profile) {
        profiles.document(userId)
            .set(profile, SetOptions.merge())
            .await()
    }

    /**
     * Gets one user's profile.
     *
     * @param userId ID of the user
     * @return Their profile, or `null` if they don't have one
     */
    override suspend fun getProfile(userId: String): Profile? {
        val snapshot = profiles.document(userId).get().await()

        return snapshot
            .takeIf { it.exists() }
            ?.toObject(Profile::class.java)
            ?.copy(userId = userId)
    }

    /**
     * Listens to one user's profile and emits it every time it changes. The listener is
     * removed when the flow is no longer collected.
     *
     * @param userId ID of the user
     * @return a flow emitting their profile, or `null` while they don't have one
     */
    override fun observeProfile(userId: String): Flow<Profile?> = callbackFlow {
        val listener = firestore.collection("profile")
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val profile = snapshot
                    ?.takeIf { it.exists() }
                    ?.toObject(Profile::class.java)
                    ?.copy(userId = userId)

                trySend(profile)
            }

        awaitClose {
            listener.remove()
        }
    }

    /**
     * Permanently deletes a user's profile document.
     *
     * @param userId ID of the user whose profile to delete
     */
    override suspend fun deleteProfile(userId: String) {
        profiles.document(userId).delete().await()
    }

    /**
     * This function streams every profile document and reemits them when the collection changes
     */
    override fun observeProfiles(): Flow<List<Profile>> = callbackFlow {
        val listener = profiles.addSnapshotListener {
            snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(
                snapshot?.documents.orEmpty().mapNotNull {
                    it.toObject(Profile::class.java)?.copy(userId = it.id)
                }
            )
        }
        awaitClose {
            listener.remove()
        }
    }
}
