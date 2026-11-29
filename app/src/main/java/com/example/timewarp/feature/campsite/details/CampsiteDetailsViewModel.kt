package com.example.timewarp.feature.campsite.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Image
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.model.Rating
import com.example.timewarp.domain.model.User
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.ImageRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.RatingRepository
import com.example.timewarp.domain.usecase.DeleteCampsiteUseCase
import com.example.timewarp.domain.usecase.ObserveCurrentUserUseCase
import com.example.timewarp.domain.usecase.ObserveUserProfileUseCase
import com.example.timewarp.domain.usecase.RemoveCampsiteOwnerUseCase
import com.example.timewarp.feature.startup.StartupScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * [CampsiteDetailsState] State of the ui
 */
sealed interface CampsiteDetailsState {
    data object Loading : CampsiteDetailsState
    data class Content(
        val campsite: Campsite,
        val ratings: List<Rating>,
        val lotteries: List<Lottery>,
        val ownerUser: User?,
        val ownerProfile: Profile?,
        val currentUser: User?,
        val campsiteImage: Image? = null
    ) : CampsiteDetailsState {

        // Current logged-in user's own rating for the campsite. If they did not rate then null
        val myRating: Rating?
            get() = ratings.firstOrNull { it.userId == currentUser?.userId }

        // Show 0.0 for no rating. If there are ratings then average star across all ratings
        val averageRating: Double
            get() = if (ratings.isEmpty()) 0.0
            else ratings.map {it.rating}.average()

        val ratingCount: Int
            get() = ratings.size

        // The entrant can rate the campsite
        val canRate: Boolean
            get() = currentUser?.userType == UserType.Entrant

        val isAdmin: Boolean
            get() = currentUser?.userType == UserType.Admin
    }

    data class Error(val message: String) : CampsiteDetailsState
}

/**
 * [CampsiteDetailsViewModel] for the [StartupScreen].
 *
 * Loads the campsite, its image, ratings, lotteries, and owner info.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CampsiteDetailsViewModel @Inject constructor(
    private val campsiteRepository: CampsiteRepository,
    private val imageRepository: ImageRepository,
    private val ratingRepository: RatingRepository,
    private val lotteryRepository: LotteryRepository,
    private val authRepository: AuthRepository,
    private val observeUserProfile: ObserveUserProfileUseCase,
    private val observeCurrentUser: ObserveCurrentUserUseCase,
    private val deleteCampsite: DeleteCampsiteUseCase,
    private val removeCampsiteOwner: RemoveCampsiteOwnerUseCase
) : ViewModel() {
    private val _state = MutableStateFlow<CampsiteDetailsState>(CampsiteDetailsState.Loading)
    val state: StateFlow<CampsiteDetailsState> = _state.asStateFlow()

    // Current launched job
    private var observationJob: Job? = null

    // Observes the supplied campsite id. Called by screen when changed.
    fun observe(campsiteId: String) {
        // Cancel old launch
        observationJob?.cancel()

        // Start new launch
        observationJob = viewModelScope.launch {
            _state.value = CampsiteDetailsState.Loading

            campsiteRepository.observeCampsite(campsiteId)
                .flatMapLatest { campsite ->
                    if (campsite == null) {
                        // Campsite not found, set state to error.
                        flowOf<CampsiteDetailsState>(
                            CampsiteDetailsState.Error("Campsite not found.")
                        )
                    } else {
                        val campsiteImage = if (campsite.imageId.isNotBlank()) {
                            imageRepository.getImage(campsite.imageId)
                        } else {
                            null
                        }
                        // Combine all flows to update the state
                        combine(
                            flowOf(campsite),
                            ratingRepository.observeCampsiteRatings(campsiteId),
                            lotteryRepository.observeCampsiteLotteries(campsiteId),
                            observeCurrentUser(),
                            observeUserProfile(campsite.ownerUserId)
                        ) { campsite, ratings, lotteries, currentUser, ownerUserProfile ->
                            CampsiteDetailsState.Content(
                                campsite = campsite,
                                ratings = ratings,
                                lotteries = lotteries.filter { lottery ->
                                    val today =
                                        TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()).toInt()
                                    today in lottery.registrationPeriod.start..lottery.registrationPeriod.end
                                },
                                ownerUser = ownerUserProfile?.user,
                                ownerProfile = ownerUserProfile?.profile,
                                currentUser = currentUser,
                                campsiteImage = campsiteImage
                            )
                        }
                    }
                }
                .catch { error ->
                    _state.value = CampsiteDetailsState.Error(
                        error.message ?: "Unable to load campsite details."
                    )
                }
                .collect { _state.value = it }
        }
    }

    /**
    * This function posts or update the signed in entrant's rating.
     *
     * @param stars This is the Star rating. you can give rating from 1 to 5 stars
     * @param review This is the review text.
    */

    fun onSubmitRating(stars: Int, review: String) {
        val content = _state.value as? CampsiteDetailsState.Content ?: return

        // User who is not an Entrant cannot submit
        val user = content.currentUser?: return
        if (user.userType != UserType.Entrant) return

        if (stars !in 1..5) return
        val userId = user.userId

        // The user needs to be signed in to rate a campsite
        val campsiteId = content.campsite.campsiteId
        viewModelScope.launch {
            ratingRepository.createRating(
                Rating(
                    ratingId = "${campsiteId}_$userId",
                    campsiteId = campsiteId,
                    userId = userId,
                    rating = stars,
                    review = review.trim()
                )
            )
        }
    }

    /**
     * This function will let an Admin delete a rating that violates app policy
     *
     * @param ratingId the rating to remove
     */
    fun onRemoveRating(ratingId: String) {
        val content = _state.value as? CampsiteDetailsState.Content?: return
        if (!content.isAdmin) return
        viewModelScope.launch {
            ratingRepository.deleteRating(ratingId)
        }
    }

    /**
     * This function will let an Admin delete a review that violates app policy
     * But it will keep the rating stars
     *
     * @param rating the rating whose review should be removed
     */
    fun onRemoveReview(rating: Rating) {
        val content = _state.value as? CampsiteDetailsState.Content?: return
        if (!content.isAdmin) return
        viewModelScope.launch {
            ratingRepository.createRating(rating.copy(review = ""))
        }
    }

    /**
     * This function will let an admin remove the campsite
     *
     * @param onDone called after the campsite is deleted
     */
    fun onRemoveCampsite(onDone: () -> Unit) {
        val content = _state.value as? CampsiteDetailsState.Content?: return
        if (!content.isAdmin) return
        val campsite = content.campsite
        viewModelScope.launch {
            withContext(NonCancellable) {
                deleteCampsite(campsite)
            }
            onDone()
        }
    }

    /**
     * This function will let an admin remove the campsite owner
     *
     * @param onDone called after the campsite is deleted
     */
    fun onRemoveCampsiteOwner(onDone: () -> Unit) {
        val content = _state.value as? CampsiteDetailsState.Content?: return
        if (!content.isAdmin) return
        val ownerId = content.campsite.ownerUserId
        if (ownerId.isBlank() || ownerId == content.currentUser?.userId) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                removeCampsiteOwner(ownerId)
            }
            onDone()
        }
    }
}