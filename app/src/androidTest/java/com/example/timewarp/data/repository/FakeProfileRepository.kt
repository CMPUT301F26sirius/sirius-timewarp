package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory ProfileRepository for instrumented tests. Tests add profiles with
 * addProfile and reset with clear, so each test controls exactly which profiles exist.
 */

/**
 * Fake implementation of [ProfileRepository].
 *
 * Stores and retrieves profiles from a `profile` collection.
 */
@Singleton
class FakeProfileRepository @Inject constructor() : ProfileRepository {
    private val profiles = MutableStateFlow<Map<String, Profile>>(emptyMap())

    /**
     * Returns every stored profile.
     *
     * @return all profiles in the fake collection.
     */
    override suspend fun getProfiles(): MutableList<Profile>? {
        return profiles.value.values.toMutableList()
    }

    /**
     * Stores a profile under its userId, replacing any existing one.
     *
     * @param profile profile to store.
     */
    override suspend fun createProfile(profile: Profile) {
        profiles.value = profiles.value + (profile.userId to profile)
    }

    /**
     * Replaces the profile for [userId] with [profile], or adds it if there isn't one.
     *
     * @param userId ID of the profile's owner.
     * @param profile the new profile data.
     */
    override suspend fun editProfile(userId: String, profile: Profile) {
        profiles.value = profiles.value + (userId to profile)
    }

    /**
     * Retrieves a user's profile.
     *
     * @param userId ID of the profile's owner.
     * @return the profile, or `null` when it does not exist.
     */
    override suspend fun getProfile(userId: String): Profile? {
        return profiles.value[userId]
    }

    /**
     * Emits a user's profile, and again whenever it is added, changed or removed.
     *
     * @param userId ID of the profile's owner.
     * @return a flow of the profile, or `null` while it doesn't exist.
     */
    override fun observeProfile(userId: String): Flow<Profile?> =
        profiles.map { it[userId] }

    /**
     * Adds a profile synchronously for test setup.
     *
     * @param profile profile to add.
     */
    fun addProfile(profile: Profile) {
        profiles.value = profiles.value + (profile.userId to profile)
    }

    /**
     * Removes all profiles from the fake collection.
     */
    fun clear() {
        profiles.value = emptyMap()
    }

    /**
     * Removes a profile from the fake collection
     * @param userId ID of profile owner
     */
    override suspend fun deleteProfile(userId: String) {
        profiles.value = profiles.value - userId
    }

    /**
     * Emits every profile stored
     */
    override fun observeProfiles(): Flow<List<Profile>> = profiles.map{
         it.values.toList()
    }
}
