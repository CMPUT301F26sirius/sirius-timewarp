package com.example.timewarp.domain.usecase

import com.example.timewarp.domain.repository.CampsiteRepository
import javax.inject.Inject

/**
 * This class will remove a campsite owner. Every campsite the owner owns is also deleted together
 * with the lotteries, reservations, ratings and images.
 *
 * @param campsiteRepository used to find the campsites the owner owns
 * @param deleteCampsite used to delete one campsite and everything related to it
 * @param deleteUserProfile used to delete the owner's profile and user records
 */
class RemoveCampsiteOwnerUseCase @Inject constructor(
    private val campsiteRepository: CampsiteRepository,
    private val deleteCampsite: DeleteCampsiteUseCase,
    private val deleteUserProfile: DeleteUserProfileUseCase,
) {
    /**
     * @param ownerId
     */
    suspend operator fun invoke(ownerId: String) {
        campsiteRepository.getCampsites().orEmpty().filter { it.ownerUserId == ownerId }
            .forEach { deleteCampsite(it) }
        deleteUserProfile(ownerId)
    }
}