package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.repository.LotteryRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Reads and writes lotteries in the Firestore `lottery` collection: creating, editing,
 * deleting, loading one or all lotteries, and live updates for a campsite's lotteries.
 */

/**
 * Firebase-backed implementation of [LotteryRepository].
 *
 * Stores and retrieves lotteries from the Firestore `lottery` collection.
 *
 * @property firestore Firestore instance used to access user documents.
 */
@Singleton
class FirebaseLotteryRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : LotteryRepository {
    /**
     * Write a new lottery entry to Firestore 'lottery' collection
     *
     * document generated ID for lotteryID
     *
     * @param lottery Instance of lottery to write to Firestore
     */
    override suspend fun createLottery(lottery: Lottery) {
        val document = firestore.collection("lottery").document()
        document.set(lottery.copy(lotteryId = document.id)).await()
    }

    /**
     * Updates existing lottery entry
     *
     * @param lotteryId ID of Lottery to Update
     * @param lottery Lottery Object to replace with
     */
    override suspend fun editLottery(lotteryId: String, lottery: Lottery) {
        firestore.collection("lottery")
            .document(lotteryId)
            .set(lottery.copy(lotteryId = lotteryId))
            .await()
    }

    /**
     * Gets every lottery from Firestore.
     *
     * @return All lotteries, each with its document ID as [Lottery.lotteryId].
     * Documents that can't be read as a Lottery are skipped.
     */
    override suspend fun getLotteries(): MutableList<Lottery>? {
        val snapshot = firestore.collection("lottery").get().await()
        return snapshot.documents
            .mapNotNull { it.toObject(Lottery::class.java)?.copy(lotteryId = it.id) }
            .toMutableList()
    }

    /**
     * Gets one lottery from Firestore.
     *
     * @param lotteryId ID of the lottery document to fetch.
     * @return The lottery, or `null` if it doesn't exist.
     */
    override suspend fun getLottery(lotteryId: String): Lottery? {
        val snapshot = firestore.collection("lottery").document(lotteryId).get().await()
        return snapshot.toObject(Lottery::class.java)?.copy(lotteryId = snapshot.id)
    }

    /**
     * Listens to every lottery that includes the given campsite, and emits the list again
     * whenever one is created, changed or deleted. Used by the campsite details screen.
     * The listener is removed when the flow is no longer collected.
     *
     * @param campsiteId ID of the campsite.
     * @return a flow of the lotteries whose campsiteIds include that campsite.
     */
    override fun observeCampsiteLotteries(campsiteId: String): Flow<List<Lottery>> = callbackFlow {
        val listener = firestore.collection("lottery")
            .whereArrayContains("campsiteIds", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val lotteries = snapshot
                    ?.documents
                    .orEmpty()
                    .mapNotNull { it.toObject(Lottery::class.java)?.copy(lotteryId = it.id) }

                trySend(lotteries)
            }

        awaitClose {
            listener.remove()
        }
    }

    /**
     * This function deletes a campsite's firestore document
     *
     * @param lotteryId id of the lottery document to delete
     */
    override suspend fun deleteLottery(lotteryId: String) {
        firestore.collection("lottery").document(lotteryId)
            .delete().await()
    }
}