package com.example.timewarp.domain.usecase

import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.ReservationState
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.ImageRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.RatingRepository
import com.example.timewarp.domain.repository.ReservationRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * This class is for deleting a campsite and everything that is link to it.
 * Active reservations will be cancelled first then the reservation records of
 * that campsites lottery are removed. Then those lotteries and ratings and images
 * are removed. If the campsite is sharing lottery with other campsites that lottery
 * will stay but the campsite will be removed
 *
 * @param campsiteRepository
 * @param reservationRepository
 * @param ratingRepository
 * @param imageRepository
 * @param lotteryRepository
 */
class DeleteCampsiteUseCase @Inject constructor(
    private val campsiteRepository: CampsiteRepository,
    private val reservationRepository: ReservationRepository,
    private val ratingRepository: RatingRepository,
    private val imageRepository: ImageRepository,
    private val lotteryRepository: LotteryRepository
) {

    /**
     * @param campsite the campsite to be deleted
     */
    suspend operator fun invoke(campsite: Campsite) {
        val campsiteId = campsite.campsiteId
        val lotteries = lotteryRepository.observeCampsiteLotteries(campsiteId).first()
        val (sharedLotteries, ownLotteries) = lotteries.partition { it.campsiteIds.size > 1}
        val ownLotteryId = ownLotteries.map { it.lotteryId }.toSet()
        val reservations = reservationRepository.getReservations().orEmpty().filter {
            it.lotteryId in ownLotteryId
        }

        // This will cancel the stuff that is not cancelled already
        reservations.filter { it.reservationState != ReservationState.Canceled }
            .forEach { it.lotteryId in ownLotteryId }

        // This will remove all the reservation records of deleted lotteries
        reservations.forEach {
            reservationRepository.deleteReservation(it.reservationId)
        }

        // Deleting the lotteries that belong only to the campsite that is being deleted
        ownLotteries.forEach { lotteryRepository.deleteLottery(it.lotteryId) }
        sharedLotteries.forEach { lotteryRepository.editLottery(
            it.lotteryId,
            it.copy(campsiteIds = it.campsiteIds - campsiteId)
        ) }

        // This will remove the ratings and review
        ratingRepository.getCampsiteRatings(campsiteId).orEmpty().forEach {
            ratingRepository.deleteRating(it.ratingId)
        }

        // This will remove the images
        if (campsite.imageId.isNotBlank()) {
            runCatching {
                imageRepository.deleteImage(campsite.imageId)
            }
        }
        campsiteRepository.deleteCampsite(campsiteId)
    }
}