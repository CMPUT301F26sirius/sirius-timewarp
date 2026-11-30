package com.example.timewarp.feature.profile.update

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.model.Image
import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.repository.ImageRepository
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.usecase.ObserveCurrentUserUseCase
import com.example.timewarp.domain.usecase.ObserveUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/*
 * Logic for the Update Profile screen. Load's profile, keeps track of
 * the edits as they type, checks fields. Saves new information.
 */

private val TEST_USER_ID: String? = null // set to "test-user" during testing
/**
 * Every state the update profile screen can be in
 */
sealed interface UpdateProfileState {
    data object Loading: UpdateProfileState
    data class Content (
        val firstName: String,
        val lastName: String,
        val email: String,
        val phoneNumber: String,
        val selectedInterests: Set<String> = emptySet(),
        val profileImageId: String = "",
        val profileImage: Image? = null,
        val isUploadingImage: Boolean = false,
        val imageUploadError: String? = null,
        val isSaving: Boolean = false,
        val saveError: String? = null,
        val isSaved: Boolean = false
    ) : UpdateProfileState {
        val canSave: Boolean
            get() = firstName.isNotBlank() && lastName.isNotBlank() &&
                    email.isNotBlank() && !isSaving && !isUploadingImage
    }
    data class Error (val message: String) : UpdateProfileState
}
/**
 * View model for the update profile screen. Load the signed-in users profile,
 * into an editable form. Tracks changes, validates changes, and saves results
 *
 * @param profileRepository Saves the edited profile
 * @param observeCurrentUser Provides the signed=in user, or null if not signed in
 * @param observeUserProfile Provides the profile for given UserID
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UpdateProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val imageRepository: ImageRepository,
    private val observeCurrentUser: ObserveCurrentUserUseCase,
    private val observeUserProfile: ObserveUserProfileUseCase
) : ViewModel() {
    // Current Screen state
    private val _state = MutableStateFlow<UpdateProfileState>(UpdateProfileState.Loading)
    val state: StateFlow<UpdateProfileState> = _state.asStateFlow()

    // Profile as loaded, so saving keeps fields the form doesn't edit
    private var originalProfile: Profile? = null

    init {
        load()
    }


    /**
     * Reads the profile. Sets state when loaded, or when no user is signed in,
     * or loading fails. If the user has no profile, the form starts blank and
     * saving creates one.
     */
    fun load() {
        viewModelScope.launch {
            _state.value = UpdateProfileState.Loading

            try {
                val userId = TEST_USER_ID ?: observeCurrentUser().first()?.userId
                if (userId == null) {
                    _state.value = UpdateProfileState.Error("You need to be signed in to update your profile.")
                    return@launch
                }

                val profile = if (TEST_USER_ID != null) {
                    profileRepository.getProfile(userId)
                } else {
                    observeUserProfile(userId).first()?.profile
                }

                // No profile yet: start blank, and saving creates it
                val loadedProfile = profile ?: Profile(userId = userId)
                val profileImage = if (loadedProfile.imageId.isNotBlank()) {
                    imageRepository.getImage(loadedProfile.imageId)
                } else {
                    null
                }
                showProfile(loadedProfile, profileImage)
            } catch (error: Exception) {
                _state.value = UpdateProfileState.Error(
                    error.message ?: "Unable to load profile."
                )
            }
        }
    }
    /**
     * Fills form with loaded profile
     *
     * @param profile Profile, whose values are the form's starting values.
     */
    private fun showProfile(profile: Profile, profileImage: Image?) {
        originalProfile = profile
        _state.value = UpdateProfileState.Content(
            firstName = profile.firstName,
            lastName = profile.lastName,
            email = profile.email,
            phoneNumber = profile.phoneNumber,
            selectedInterests = profile.interests.toSet(),
            profileImageId = profile.imageId,
            profileImage = profileImage
        )
    }

    // Form events which update each field
    fun onFirstNameChange(value: String) = updateContent { copy(firstName = value) }
    fun onLastNameChange(value: String) = updateContent { copy(lastName = value) }
    fun onEmailChange(value: String) = updateContent { copy(email = value) }
    fun onPhoneNumberChange(value: String) = updateContent { copy(phoneNumber = value) }
    fun onInterestToggle(interest: String, selected: Boolean) = updateContent {
        copy(
            selectedInterests = if (selected) {
                selectedInterests + interest
            } else {
                selectedInterests - interest
            }
        )
    }

    fun onProfileImageSelected(uri: Uri) {
        val current = _state.value as? UpdateProfileState.Content ?: return
        if (current.isUploadingImage) return

        updateContent { copy(isUploadingImage = true, imageUploadError = null) }
        viewModelScope.launch {
            try {
                val image = imageRepository.uploadImage(uri)
                    ?: throw IllegalStateException("Unable to upload image.")
                updateContent {
                    copy(
                        profileImageId = image.imageId,
                        profileImage = image,
                        isUploadingImage = false,
                        imageUploadError = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                updateContent {
                    copy(
                        isUploadingImage = false,
                        imageUploadError = error.message ?: "Unable to upload image."
                    )
                }
            }
        }
    }

    fun removeProfileImage() {
        updateContent {
            copy(profileImageId = "", profileImage = null)
        }
    }

    /**
     * Trim each field (in case of whitespaces), copies values into profile.
     * While saving sends message that it's saving. Sets profile when saving
     * succeeds. On failure sends error so user can try again.
     */
    fun save() {
        val current = _state.value as? UpdateProfileState.Content ?: return
        val profile = originalProfile ?: return
        if (!current.canSave) return

        updateContent { copy(isSaving = true, saveError = null) }

        viewModelScope.launch {

          try {
                profileRepository.editProfile(
                    userId = profile.userId,
                    profile = profile.copy(
                        firstName = current.firstName.trim(),
                        lastName = current.lastName.trim(),
                        email = current.email.trim(),
                        phoneNumber = current.phoneNumber.trim(),
                        imageId = current.profileImageId,
                        interests = current.selectedInterests.toList()
                    )
                )
                updateContent { copy(isSaving = false, isSaved = true) }
            } catch (error: Exception) {
                updateContent {
                    copy(isSaving = false, saveError = error.message ?: "Unable to save profile.")
                }
            }

        }
    }

    // Only modifies state while the form is showing
    private fun updateContent(transform: UpdateProfileState.Content.() -> UpdateProfileState.Content) {
        _state.update { (it as? UpdateProfileState.Content)?.transform() ?: it }
    }
}