package com.example.timewarp.feature.lottery.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.model.Image
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.ImageRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/*
 * Logic for inviting editors to a lottery. Checks the current user owns one of the
 * lottery's campsites, lists the other campsite owners and admins with their names and
 * photos, and adds or removes them from the lottery's editors.
 */

/**
 * Information for a candidate that can be invited/revoked from the lottery
 *
 * @property userId ID of the user
 * @property name "First Last", or the user's ID if they have no name
 * @property role "Campsite owner", "Admin" or "Entrant"
 * @property profileImage The user's photo, or null if they have none
 * @property isEditor True if the user can currently edit the lottery
 */
data class InviteLotteryCandidate(
    val userId: String,
    val name: String,
    val role: String,
    val profileImage: Image?,
    val isEditor: Boolean,
)

/**
 * [InviteLotteryState] State of the ui
 */
sealed interface InviteLotteryState {
    data object Loading : InviteLotteryState
    data class Content(
        val lottery: Lottery,
        val candidates: List<InviteLotteryCandidate>,
        val savingUserId: String? = null,
        val errorMessage: String? = null,
    ) : InviteLotteryState
    data class Error(val message: String) : InviteLotteryState
}

/**
 * [InviteLotteryViewModel] for the [InviteLotteryState].
 *
 * Coordinates inviting/revoking access of other users to edit the lottery.
 * This gives them permission to edit the lottery, with their sites, and other
 * editors sites.
 */
@HiltViewModel
class InviteLotteryViewModel @Inject constructor(
    private val campsiteRepository: CampsiteRepository,
    private val lotteryRepository: LotteryRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val profileRepository: ProfileRepository,
    private val imageRepository: ImageRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<InviteLotteryState>(InviteLotteryState.Loading)
    val state: StateFlow<InviteLotteryState> = _state.asStateFlow()

    private var lotteryId: String = ""
    private var observationJob: Job? = null

    // Observe job
    fun observe(lotteryId: String) {
        // Cancel old job and start new job
        if (this.lotteryId == lotteryId && observationJob?.isActive == true) return
        this.lotteryId = lotteryId
        observationJob?.cancel()

        // Update state
        _state.value = InviteLotteryState.Loading
        observationJob = viewModelScope.launch {
            try {
                _state.value = loadContent(lotteryId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = InviteLotteryState.Error(
                    error.message ?: "Unable to load lottery editors."
                )
            }
        }
    }

    // Get the state/content to display
    private suspend fun loadContent(lotteryId: String): InviteLotteryState {
        // Get info & only owner can access
        val currentUserId = authRepository.getUserId() ?: return InviteLotteryState.Error("Sign in to manage lottery editors.")
        val lottery = lotteryRepository.getLottery(lotteryId) ?: return InviteLotteryState.Error("Lottery not found.")
        val campsites = campsiteRepository.getCampsites().orEmpty()
        val isOwner = campsites.any { it.campsiteId in lottery.campsiteIds && it.ownerUserId == currentUserId }
        if (!isOwner) { return InviteLotteryState.Error("Only lottery campsite owners can manage editors.") }

        // Get users that are owners, admins, or invited
        val users = userRepository.getUsers().orEmpty()
            .filter { user ->
                user.userId != currentUserId &&
                    (user.userType == UserType.CampsiteOwner ||
                        user.userType == UserType.Admin ||
                        user.userId in lottery.editorIds)
            }

        // Map to a list of candidates by fetching the required info
        val candidates = users.map { user ->
            val profile = profileRepository.getProfile(user.userId)
            val name = listOf(profile?.firstName, profile?.lastName)
                .filterNotNull()
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { user.userId }
            val image = profile?.imageId
                ?.takeIf { it.isNotBlank() }
                ?.let { imageRepository.getImage(it) }
            InviteLotteryCandidate(
                userId = user.userId,
                name = name,
                role = when (user.userType) {
                    UserType.CampsiteOwner -> "Campsite owner"
                    UserType.Admin -> "Admin"
                    UserType.Entrant -> "Entrant"
                },
                profileImage = image,
                isEditor = user.userId in lottery.editorIds,
            )
        }.sortedBy { it.name.lowercase() }

        return InviteLotteryState.Content(
            lottery = lottery,
            candidates = candidates,
        )
    }

    // Toggles edit permission for a userId
    fun toggleEditor(userId: String) {
        // Make sure userId is a candidate
        val content = _state.value as? InviteLotteryState.Content ?: return
        if (content.savingUserId != null) return
        val candidate = content.candidates.firstOrNull { it.userId == userId } ?: return

        // Update editorIds
        val updatedEditorIds = if (candidate.isEditor) {
            content.lottery.editorIds.filterNot { it == userId }
        } else {
            (content.lottery.editorIds + userId).distinct()
        }
        val updatedLottery = content.lottery.copy(editorIds = updatedEditorIds)
        val targetLotteryId = content.lottery.lotteryId
        _state.value = content.copy(savingUserId = userId, errorMessage = null)

        // Try to edit lottery
        viewModelScope.launch {
            try {
                lotteryRepository.editLottery(targetLotteryId, updatedLottery)
                val latest = _state.value as? InviteLotteryState.Content ?: return@launch
                if (latest.lottery.lotteryId != targetLotteryId) return@launch
                _state.value = latest.copy(
                    lottery = updatedLottery,
                    candidates = latest.candidates.map { it.copy(isEditor = it.userId in updatedEditorIds) },
                    savingUserId = null,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val latest = _state.value as? InviteLotteryState.Content ?: return@launch
                if (latest.lottery.lotteryId != targetLotteryId) return@launch
                _state.value = latest.copy(
                    savingUserId = null,
                    errorMessage = error.message ?: "Unable to update editor access.",
                )
            }
        }
    }
}
