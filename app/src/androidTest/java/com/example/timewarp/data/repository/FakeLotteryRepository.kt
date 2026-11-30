package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.repository.LotteryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory LotteryRepository for instrumented tests. Tests add lotteries with
 * addLottery and reset with clear, so each test controls exactly which lotteries exist.
 */

/**
 * Fake implementation of [LotteryRepository].
 *
 * Stores and retrieves lotteries from a `lottery` collection.
 */
@Singleton
class FakeLotteryRepository @Inject constructor() : LotteryRepository {
    private val lotteries = MutableStateFlow<List<Lottery>>(emptyList())

    /**
     * Stores a new lottery. Unlike Firestore, no ID is generated, so the lottery
     * keeps whatever lotteryId it already has.
     *
     * @param lottery lottery to store.
     */
    override suspend fun createLottery(lottery: Lottery) {
        lotteries.value = lotteries.value + lottery
    }

    /**
     * Replaces the lottery with [lotteryId]. Does nothing if it doesn't exist.
     *
     * @param lotteryId ID of the lottery to replace.
     * @param lottery the new lottery data.
     */
    override suspend fun editLottery(lotteryId: String, lottery: Lottery) {
        lotteries.value = lotteries.value.map { if (it.lotteryId == lotteryId) lottery else it }
    }

    /**
     * Returns every stored lottery.
     *
     * @return all lotteries in the fake collection.
     */
    override suspend fun getLotteries(): MutableList<Lottery>? {
        return lotteries.value.toMutableList()
    }

    /**
     * Retrieves a lottery by ID.
     *
     * @param lotteryId ID of the lottery.
     * @return the lottery, or `null` when it does not exist.
     */
    override suspend fun getLottery(lotteryId: String): Lottery? {
        return lotteries.value.firstOrNull { it.lotteryId == lotteryId }
    }

    /**
     * Emits the lotteries that include a campsite, and again whenever lotteries change.
     *
     * @param campsiteId ID of the campsite.
     * @return a flow of the lotteries whose campsiteIds include that campsite.
     */
    override fun observeCampsiteLotteries(campsiteId: String): Flow<List<Lottery>> =
        lotteries.map { items -> items.filter { campsiteId in it.campsiteIds } }

    /**
     * Adds a lottery synchronously for test setup.
     *
     * @param lottery lottery to add.
     */
    fun addLottery(lottery: Lottery) {
        lotteries.value = lotteries.value + lottery
    }

    /**
     * Removes all lotteries from the fake collection.
     */
    fun clear() {
        lotteries.value = emptyList()
    }

    /**
     * This function removes a lottery
     *
     * @param lotteryId id of the campsite document to remove
     */
    override suspend fun deleteLottery(lotteryId: String) {
        lotteries.value = lotteries.value.filter { it.lotteryId != lotteryId }
    }
}