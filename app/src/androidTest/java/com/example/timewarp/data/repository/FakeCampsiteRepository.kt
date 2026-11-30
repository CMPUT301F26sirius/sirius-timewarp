package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.CampsiteFilter
import com.example.timewarp.domain.repository.CampsiteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory CampsiteRepository for instrumented tests. Tests add campsites with
 * addCampsite and reset with clear, so each test controls exactly which campsites exist.
 */

/**
 * Fake implementation of [CampsiteRepository].
 *
 * Stores and retrieves campsites from a `campsites` collection.
 */
@Singleton
class FakeCampsiteRepository @Inject constructor() : CampsiteRepository {
    private val campsites = MutableStateFlow<Map<String, Campsite>>(emptyMap())

    /**
     * Returns every stored campsite.
     *
     * @return all campsites in the fake collection.
     */
    override suspend fun getCampsites(): MutableList<Campsite>? {
        return campsites.value.values.toMutableList()
    }

    /**
     * Stores a campsite, replacing any with the same ID.
     *
     * @param campsite campsite to store.
     */
    override suspend fun createCampsite(campsite: Campsite) {
        campsites.value = campsites.value + (campsite.campsiteId to campsite)
    }

    /**
     * Replaces the campsite with [campsiteId].
     *
     * @param campsiteId ID of the campsite to replace.
     * @param campsite the new campsite data.
     */
    override suspend fun editCampsite(campsiteId: String, campsite: Campsite) {
        campsites.value = campsites.value + (campsiteId to campsite)
    }

    /**
     * Retrieves a campsite by ID.
     *
     * @param campsiteId ID of the campsite.
     * @return the campsite, or `null` when it does not exist.
     */
    override suspend fun getCampsite(campsiteId: String): Campsite? {
        return campsites.value[campsiteId]
    }

    /**
     * Finds campsites whose name contains [query], ignoring case.
     *
     * @param query text to search for.
     * @return matching campsites.
     */
    override suspend fun queryCampsites(query: String): MutableList<Campsite> {
        return campsites.value.values
            .filter { it.name.contains(query, ignoreCase = true) }
            .toMutableList()
    }

    /**
     * Emits the campsite, and again whenever it is added, changed or removed.
     *
     * @param campsiteId ID of the campsite.
     * @return a flow of the campsite, or `null` while it doesn't exist.
     */
    override fun observeCampsite(campsiteId: String): Flow<Campsite?> =
        campsites.map { it[campsiteId] }

    /**
     * Returns campsites matching every part of the filter: location in the address,
     * enough guests, and the search text in the name (all ignoring case).
     *
     * @param filter location, guests and search text to filter by.
     * @return matching campsites.
     */

    override suspend fun filterCampsites(filter: CampsiteFilter): MutableList<Campsite>? {
        return campsites.value.values
            .filter { campsite ->
                val locationMatches = filter.location.isBlank() ||
                    campsite.location.address.contains(filter.location, ignoreCase = true)
                val guestsMatch = filter.guests == null || campsite.occupancy.maxGuests >= filter.guests
                val queryMatches = filter.query.isBlank() ||
                        campsite.name.contains(filter.query, ignoreCase = true)
                locationMatches && guestsMatch && queryMatches
            }
            .toMutableList()
    }

    /**
     * Adds a campsite synchronously for test setup.
     *
     * @param campsite campsite to add.
     */
    fun addCampsite(campsite: Campsite) {
        campsites.value = campsites.value + (campsite.campsiteId to campsite)
    }

    /**
     * Removes all campsites from the fake collection.
     */
    fun clear() {
        campsites.value = emptyMap()
    }

    /**
     * This function removes a campsite. will show "Campsite not found"
     *
     * @param campsiteId id of the campsite document to remove
     */
    override suspend fun deleteCampsite(campsiteId: String) {
        campsites.value = campsites.value - campsiteId
    }
}