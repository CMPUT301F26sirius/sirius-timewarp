package com.example.timewarp.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.model.DebugUserAccount
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.UserRepository
import com.example.timewarp.domain.usecase.DeleteUserProfileUseCase
import com.example.timewarp.domain.usecase.ObserveCurrentUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Logic for the account screen. Turns notifications on or off, deletes account. Fills in
 * "no user found" when we cannot find a profile associated to the device.
 */

/**
 * Responsible for everything the account screen can do
 */
sealed interface AccountState {
    data object Idle : AccountState
    data object Deleted: AccountState
    data class Error(val message: String) : AccountState
}

/**
 * Responsible for the account screen's actions: turning notifications on or off,
 * switching the user type, and deleting the account.
 *
 * @param userRepository Saves the notification setting and user type
 * @param authRepository Deletes the sign-in account
 * @param deleteUserProfile Cancels active reservations and fills the profile with "No user found"
 * @param observeCurrentUser Signed-in user
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val deleteUserProfile: DeleteUserProfileUseCase,
    observeCurrentUser: ObserveCurrentUserUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<AccountState>(AccountState.Idle)
    val state: StateFlow<AccountState> = _state.asStateFlow()

    val currentUser = observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val debugAccounts: List<DebugUserAccount> = authRepository.debugAccounts
    val selectedDebugUserId = authRepository.selectedDebugUserId

    private val _isUpdatingNotifications = MutableStateFlow(false)

    val isUpdatingNotifications: StateFlow<Boolean> = _isUpdatingNotifications.asStateFlow()

    private val _isUpdatingType = MutableStateFlow(false)

    val isUpdatingType: StateFlow<Boolean> = _isUpdatingType.asStateFlow()

    private val _isDeleting = MutableStateFlow(false)

    val userTypeLabels = mapOf(
        UserType.Entrant to "Entrant",
        UserType.CampsiteOwner to "Campsite Owner",
        UserType.Admin to "Admin",
    )

    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    fun selectDebugUser(userId: String) {
        authRepository.selectDebugUser(userId)
    }

    /**
     * Responsible for turning notifications on or off
     *
     * @param enabled The new setting
     */
    fun setNotificationsEnabled(enabled: Boolean) {
        val user = currentUser.value
        if (user == null) {
            _state.value = AccountState.Error("Unable to find the signed-in user")
            return
        }

        viewModelScope.launch {
            _isUpdatingNotifications.value = true
            try {
                userRepository.updateNotificationsEnabled(user.userId, enabled)
                _state.value = AccountState.Idle
            } catch (e: Exception) {
                _state.value = AccountState.Error("Unable to update notification settings")
            } finally {
                _isUpdatingNotifications.value = false
            }
        }
    }

    /**
     * Delete current account. Disconnect from auth, to keep info
     */
    fun deleteAccount() {
        val user = currentUser.value
        if (user == null) {
            _state.value = AccountState.Error("Unable to find a signed-in user.")
            return
        }

        if (_isDeleting.value) {      // Prevents double taps
            return
        }

        val isImpersonating = authRepository.isImpersonating
        viewModelScope.launch {
            _isDeleting.value = true

            try {
                withContext(NonCancellable) {
                    deleteUserProfile(user.userId)
                    if (isImpersonating) {
                        authRepository.clearDebugUserSelection()
                    } else {
                        authRepository.deleteAccount()
                    }
                }
                _state.value = AccountState.Deleted
            } catch (e: Exception) {
                _state.value = AccountState.Error("Unable to delete your account. Please try again")
            } finally {
                _isDeleting.value = false
            }
        }
    }

    /**
     * Switch Current User's UserType
     *
     * @param userType Type to switch to
     */
    fun switchUserType(userType: UserType) {
        val user = currentUser.value
        if (user == null) {
            _state.value = AccountState.Error("Unable to find the signed-in user")
            return
        }

        viewModelScope.launch {
            _isUpdatingType.value = true
            try {
                userRepository.updateUserType(user.userId, userType)
                _state.value = AccountState.Idle
            } catch (e: Exception) {
                _state.value = AccountState.Error("Unable to update User Type")
            } finally {
                _isUpdatingType.value = false
            }
        }

    }

}