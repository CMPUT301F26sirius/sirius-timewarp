package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.User
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.collections.mapNotNull
import kotlin.collections.orEmpty

/*
 * Reads and writes user accounts in the Firestore `users` collection: each user's type
 * (entrant, campsite owner or admin) and notification setting. Each document is named
 * after the user's ID.
 */

/**
 * Firebase-backed implementation of [UserRepository].
 *
 * Stores and retrieves users from the Firestore `users` collection.
 *
 * **Issues**
 * - getCampsiteOwners, getAdmins and getEntrants are not implemented yet.
 *
 * @property firestore Firestore instance used to access user documents.
 */
@Singleton
class FirebaseUserRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserRepository {

    /**
     * Gets every campsite owner..
     *
     * @return Users whose type is CampsiteOwner
     */
    override suspend fun getCampsiteOwners(): MutableList<User>? {
        TODO("Not yet implemented")
    }

    /**
     * Gets every admin.
     *
     * @return Users whose type is Admin
     */
    override suspend fun getAdmins(): MutableList<User>? {
        TODO("Not yet implemented")
    }

    /**
     * Gets every entrant.
     *
     * @return Users whose type is Entrant
     */
    override suspend fun getEntrants(): MutableList<User>? {
        TODO("Not yet implemented")
    }

    /**
     * Gets user documents from the Firestore
     */
    override suspend fun getUsers(): MutableList<User>? {
        val snapshot = firestore.collection("users")
            .get().await()

        return snapshot.documents.mapNotNull {
            it.toObject(User::class.java)?.copy(userId = it.id)}
            .toMutableList()
    }

    /**
     * Writes to a user's Firestore document.
     *
     * @param user user object to add.
     */
    override suspend fun createUser(user: User) {
        firestore.collection("users")
            .document(user.userId)
            .set(user)
            .await()
    }

    override suspend fun updateNotificationsEnabled(userId: String, enabled: Boolean) {
        firestore.collection("users")
            .document(userId)
            .update("notificationsEnabled", enabled)
            .await()
    }

    /**
     * Retrieves a user by their ID.
     *
     * @param userId id of the user document to retrieve.
     * @return the user if the document exists, and `null` otherwise.
     */
    override suspend fun getUser(userId: String): User? {
        val document = firestore.collection("users")
            .document(userId)
            .get()
            .await()

        return document.toObject(User::class.java)
            ?.copy(userId = document.id)
    }

    /**
     * Sets up a flow to observe changes to a user object given a userId
     *
     * @param userId [String] - The userId to observe.
     */
    override fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val listener = firestore
            .collection("users")
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val user = snapshot
                    ?.takeIf { it.exists() }
                    ?.toObject(User::class.java)
                    ?.copy(userId = userId)

                trySend(user)
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun deleteUser(userId: String) {
        firestore.collection("users").document(userId)
            .delete()
            .await()
    }

    /**
     * This function streams every user document and reemits them when the collection changes
     */
    override fun observeUsers(): Flow<List<User>> = callbackFlow {
        val listener = firestore.collection("users")
            .addSnapshotListener {
                snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(
                snapshot?.documents.orEmpty().mapNotNull {
                    it.toObject(User::class.java)?.copy(userId = it.id)
                }
            )
        }
        awaitClose {
            listener.remove()
        }
    }

    /**
     * Updates UserType of a user by a given userId
     *
     * @param userId ID of user to change type
     * @param userType Type to change user to
     */
    override suspend fun updateUserType(userId: String, userType: UserType) {
        firestore.collection("users")
            .document(userId)
            .update("userType", userType)
            .await()
    }
}