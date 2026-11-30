package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.CampsiteFilter
import com.example.timewarp.domain.model.Location
import com.example.timewarp.domain.model.Occupancy
import com.example.timewarp.domain.model.Pricing
import com.example.timewarp.domain.repository.CampsiteRepository
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/*
 * In-memory CampsiteRepository with two sample campsites. Used for trying screens
 * (e.g. Browse) without Firestore. Only listing and filtering work; the other functions
 * are not implemented yet.
 */

/**
 * Mock implementation of [CampsiteRepository] with two fixed campsites in Jasper and
 * Banff. Nothing is saved: the same two campsites are returned every time.
 */
class MockCampsiteRepository @Inject constructor(): CampsiteRepository {

    /**
     * Returns the two sample campsites.
     *
     * @return A new list with the same two campsites every time
     */
    override suspend fun getCampsites(): MutableList<Campsite>? {
        return mutableListOf(
            Campsite(
                campsiteId = "1",
                ownerUserId = "owner_1",
                name = "Townsite Campground",
                description = "",
                rating = 4.6,
                location = Location(address = "Townsite Road, Jasper, Alberta"),
                occupancy = Occupancy(maxGuests = 6),
                pricing = Pricing(costPerNight = 45.0)
            ),
            Campsite(
                campsiteId = "2",
                ownerUserId = "owner_2",
                name = "Two Jack Main",
                description = "",
                rating = 4.6,
                location = Location(address = "Two Jack Lake Road, Banff, Alberta"),
                occupancy = Occupancy(maxGuests = 6),
                pricing = Pricing(costPerNight = 45.0)
            )
        )
    }

    /**
     * Would add a campsite.
     *
     * @param campsite Campsite to add
     */
    override suspend fun createCampsite(campsite: Campsite) {
        TODO("Not yet implemented")
    }

    /**
     * Would replace a campsite.
     *
     * @param campsiteId ID of the campsite to edit
     * @param campsite New campsite values
     */
    override suspend fun editCampsite(campsiteId: String, campsite: Campsite) {
        TODO("Not yet implemented")
    }

    /**
     * Would find a campsite by its ID.
     *
     * @param campsiteId ID of the campsite
     * @return The campsite, or `null` if it doesn't exist
     */
    override suspend fun getCampsite(campsiteId: String): Campsite? {
        TODO("Not yet implemented")
    }

    /**
     * Would search campsites by name.
     *
     * @param query Text to search for
     * @return Matching campsites
     */
    override suspend fun queryCampsites(query: String): MutableList<Campsite> {
        TODO("Not yet implemented")
    }

    /**
     * Would watch one campsite for changes.
     *
     * @param campsiteId ID of the campsite
     * @return a flow emitting the campsite
     */
    override fun observeCampsite(campsiteId: String): Flow<Campsite?> = flowOf(
        TODO("Not yet implemented")
    )

    /**
     * Returns the sample campsites that match the filter, using the same matching
     * rules as the real repository.
     *
     * @param filter Guests, name and location to filter by
     * @return Sample campsites matching every part of the filter
     */
    override suspend fun filterCampsites(filter: CampsiteFilter): MutableList<Campsite>? =
        getCampsites().orEmpty().filter { filter.matches(it) }.toMutableList()

    /**
     * Would delete a campsite.
     *
     * @param campsiteId ID of the campsite to delete
     */
    override suspend fun deleteCampsite(campsiteId: String) {
        TODO("Not yet implemented")
    }
}