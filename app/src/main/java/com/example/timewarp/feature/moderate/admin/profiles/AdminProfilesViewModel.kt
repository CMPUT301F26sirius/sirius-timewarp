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

/*
 * Logic for the admin's Profiles moderation tab. Streams every user and profile in real
 * time, combines them into one list, and deletes an account (or removes a campsite owner
 * and everything they own) when the admin confirms.
 */

/**
 * One user as shown in the admin's Profiles list.
 *
 * @property userId ID of the user
 * @property name "First Last", or blank if they have no profile
 * @property email Email from their profile, or blank
 * @property userType Entrant, CampsiteOwner or Admin
 * @property profile Their full profile, or null if they have none
 */
data class AdminProfile(
    val userId: String,
    val name: String,
    val email: String,
    val userType: UserType,
    val profile: Profile?
)

/**
 * State of the admin Profiles tab.
 *
 * @property items Every user and their profile, shown in the list
 * @property isLoading True until the profiles first load
 * @property error Message shown if loading or deleting failed, or null
 * @property isAdmin True if the signed-in user is an admin; only admins can delete
 * @property currentUserId Signed-in user's ID, so admins can't delete themselves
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