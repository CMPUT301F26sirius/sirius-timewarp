package com.example.timewarp.feature.moderate.admin.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.repository.UserRepository
import com.example.timewarp.domain.usecase.DeleteUserProfileUseCase
import com.example.timewarp.domain.usecase.ObserveCurrentUserUseCase
import com.example.timewarp.domain.usecase.RemoveCampsiteOwnerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @param userId
 * @param name
 * @param email
 * @param userType
 * @param profile
 */
data class AdminProfile(
    val userId: String,
    val name: String,
    val email: String,
    val userType: UserType,
    val profile: Profile?
)

/**
 * @param items list of users and profile entries in the admin list
 * @param isLoading whether the user profile si being loaded or no
 * @param error shows error message if lading or deleting profile fails
 * @param isAdmin checks if the current user is admin or no
 * @param currentUserId prevents self deletion of the profile
 */
data class AdminProfilesState(
    val items: List<AdminProfile> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isAdmin: Boolean = false,
    val currentUserId: String? = null
)

/**
 * This ViewModel will load every user profile for the admin Profiles tab
 *
 * @property profileRepository used to get the user profile information
 * @property userRepository used to get the user accounts
 * @property observeCurrentUserUseCase checks current authenticated user
 * @property deleteUserProfileUseCase profile deletion
 * @property removeCampsiteOwnerUseCase
 */
@HiltViewModel
class AdminProfilesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val userRepository: UserRepository,
    private val observeCurrentUserUseCase: ObserveCurrentUserUseCase,
    private val deleteUserProfileUseCase: DeleteUserProfileUseCase,
    private val removeCampsiteOwnerUseCase: RemoveCampsiteOwnerUseCase
) : ViewModel() {

    // State
    private val _state = MutableStateFlow(AdminProfilesState())
    val state: StateFlow<AdminProfilesState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadProfiles()
    }

    /**
     * This function will load all the users and their profiles
     */
    fun loadProfiles() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val currentUser = observeCurrentUserUseCase().first()
                combine(
                    userRepository.observeUsers(),
                    profileRepository.observeProfiles()

                ) { users, profiles ->
                    val profileById = profiles.associateBy { it.userId }
                    users.map { user ->
                        val profile = profileById[user.userId]
                        AdminProfile(
                            userId = user.userId,
                            name = profile?.let {
                                "${it.firstName} ${it.lastName}".trim()
                            }.orEmpty(),
                            email = profile?.email.orEmpty(),
                            userType = user.userType,
                            profile = profile
                        )
                    }
                }
                    .catch {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                error = "Could Not Load Any Profiles"
                            )
                        }
                    }
                    .collect { items ->
                        _state.update {
                            it.copy(
                                items = items,
                                isLoading = false,
                                currentUserId = currentUser?.userId,
                                isAdmin = currentUser?.userType == UserType.Admin
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Could Not Load Any Profiles"
                    )
                }
            }
        }
    }

    /**
     * This function deletes the target user profile. The admin cannot delete their
     * own profile from the list
     */
    fun onDeleteProfile(userId: String){
        val current = state.value
        if(!current.isAdmin || userId == current.currentUserId)
            return
        val isOwner = current.items.firstOrNull() {it.userId == userId} ?.userType == UserType.CampsiteOwner
        viewModelScope.launch {
            try {
                if (isOwner) removeCampsiteOwnerUseCase(userId)
                else deleteUserProfileUseCase(userId)
            } catch (e: Exception) {
                _state.update { it.copy(error = "Could Not Remove Profile") }
            }
        }
    }
}