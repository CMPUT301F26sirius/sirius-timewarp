package com.example.timewarp.feature.campsite.edit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.ImageRepository
import com.example.timewarp.feature.campsite.create.CreateCampsiteState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/*
 * Logic for editing an existing campsite. Loads the campsite into an editable draft, checks
 * to see if the current user is the campsite owner for the campsite. Saves changes upon button
 * click
 */


/**
 * Responsible for everything the edit campsite screen can display
 */
sealed interface EditCampsiteState {
    data object Loading : EditCampsiteState
    data class Error(val message: String) : EditCampsiteState
    data class Ready(
        val campsiteId: String,
        val draft: CreateCampsiteState
    ) : EditCampsiteState
}



/**
 * Loads an existing campsite into an editable draft and saves changes after
 * validating the form and verifying that the signed-in user owns the campsite.
 *
 * @param campsiteRepository Reads and updates the existing campsite record.
 * @param imageRepository Loads and uploads campsite photos.
 * @param authRepository Provides the signed-in user ID for ownership checks.
 */
@HiltViewModel
class EditCampsiteViewModel @Inject constructor(
    private val campsiteRepository: CampsiteRepository,
    private val imageRepository: ImageRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow<EditCampsiteState>(EditCampsiteState.Loading)
    val state = _state.asStateFlow()

    private var requestedId: String? = null
    private var loadJob: Job? = null

    /**
     * Loads the campsite and prefills the edit form.
     * A failed load can be retried by calling this again with the same ID.
     *
     * @param campsiteId ID of the campsite to load.
     */

    fun observe(campsiteId: String) {
        if (requestedId == campsiteId && _state.value !is EditCampsiteState.Error) return

        loadJob?.cancel()
        requestedId = campsiteId
        _state.value = EditCampsiteState.Loading

        loadJob = viewModelScope.launch {
            try {
                val campsite = campsiteRepository.getCampsite(campsiteId)
                val userId = authRepository.getUserId()

                _state.value = when {
                    campsite == null ->
                        EditCampsiteState.Error("Campsite not found.")

                    userId.isNullOrBlank() || userId != campsite.ownerUserId ->
                        EditCampsiteState.Error("Only the owner can edit this campsite.")

                    else -> {
                        val campsiteImage = if (campsite.imageId.isNotBlank()) {
                            imageRepository.getImage(campsite.imageId)
                        } else {
                            null
                        }
                        EditCampsiteState.Ready(
                            campsiteId = campsiteId,
                            draft = CreateCampsiteState(
                                name = campsite.name,
                                description = campsite.description,
                                address = campsite.location.address,
                                maxGuests = campsite.occupancy.maxGuests.toString(),
                                costPerNight = campsite.pricing.costPerNight.toString(),
                                preparationFee = campsite.pricing.preparationFee.toString(),
                                minimumStayNights = campsite.minimumStayNights.toString(),
                                amenities = campsite.amenities,
                                tags = campsite.tags,
                                rules = campsite.rules.joinToString("\n"),
                                cancellationPolicy = campsite.cancellationPolicy.policy,
                                startDate = campsite.availability.startDate,
                                endDate = campsite.availability.endDate,
                                daysOfWeek = campsite.availability.daysOfWeek,
                                checkInTime = campsite.checkInTime.ifBlank { "14:00" },
                                checkOutTime = campsite.checkOutTime.ifBlank { "11:00" },
                                imageId = campsite.imageId,
                                campsiteImage = campsiteImage
                            )
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = EditCampsiteState.Error("Could not load this campsite.")
            }
        }
    }

    /**
     * Updates the current form values and clears the previous save error.
     *
     * @param draft The latest form values from the screen.
     */
    fun updateDraft(draft: CreateCampsiteState) {
        val current = _state.value as? EditCampsiteState.Ready ?: return
        if (current.draft.isSaving || current.draft.savedCampsiteId != null) return

        _state.value = current.copy(draft = draft.copy(saveError = null))
    }

    /**
     * Uploads the photo the owner picked and sets it as the campsite's image.
     * Shows an upload error on the form if it fails. Ignored while saving or uploading.
     *
     * @param uri Location of the picked photo on the device.
     */
    fun onCampsiteImageSelected(uri: Uri) {
        val current = _state.value as? EditCampsiteState.Ready ?: return
        if (current.draft.isSaving || current.draft.isUploadingImage ||
            current.draft.savedCampsiteId != null
        ) return

        _state.value = current.copy(
            draft = current.draft.copy(isUploadingImage = true, imageUploadError = null)
        )
        viewModelScope.launch {
            try {
                val image = imageRepository.uploadImage(uri)
                    ?.takeIf { it.imageId.isNotBlank() && it.url.isNotBlank() }
                    ?: throw IllegalStateException("Unable to upload campsite image.")
                updateReadyDraft {
                    copy(
                        imageId = image.imageId,
                        campsiteImage = image,
                        isUploadingImage = false,
                        imageUploadError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                updateReadyDraft {
                    copy(
                        isUploadingImage = false,
                        imageUploadError = error.message ?: "Unable to upload campsite image."
                    )
                }
            }
        }
    }

    /**
     * Removes the campsite's photo from the draft. The change is saved with the rest
     * of the form. Ignored while saving or uploading.
     */
    fun removeCampsiteImage() {
        val current = _state.value as? EditCampsiteState.Ready ?: return
        if (current.draft.isSaving || current.draft.isUploadingImage ||
            current.draft.savedCampsiteId != null
        ) return

        updateReadyDraft {
            copy(imageId = "", campsiteImage = null, imageUploadError = null)
        }
    }

    /**
     * Changes the draft only if the campsite is still loaded, so a late photo upload
     * can't overwrite an error or loading state.
     *
     * @param transform How to change the current draft.
     */
    private fun updateReadyDraft(
        transform: CreateCampsiteState.() -> CreateCampsiteState
    ) {
        _state.update { state ->
            (state as? EditCampsiteState.Ready)?.let { current ->
                current.copy(draft = current.draft.transform())
            } ?: state
        }
    }

    /**
     * Validates the draft, checks ownership, and updates the existing campsite.
     * If the save fails, keeps the draft available for retry.
     */
    fun save() {
        val current = _state.value as? EditCampsiteState.Ready ?: return
        val draft = current.draft

        if (draft.isSaving || draft.isUploadingImage || draft.savedCampsiteId != null) return
        if (draft.fieldErrors.isNotEmpty()) {
            _state.value = current.copy(draft = draft.copy(showErrors = true))
            return
        }

        _state.value = current.copy(draft = draft.copy(isSaving = true, saveError = null))

        viewModelScope.launch {
            try {
                val campsite = campsiteRepository.getCampsite(current.campsiteId)
                val userId = authRepository.getUserId()

                if (campsite == null || userId.isNullOrBlank() ||
                    userId != campsite.ownerUserId
                ) {
                    _state.value = current.copy(
                        draft = draft.copy(saveError = "This campsite is no longer available to edit.")
                    )
                    return@launch
                }

                val updated = campsite.copy(
                    name = draft.name.trim(),
                    description = draft.description.trim(),
                    location = campsite.location.copy(address = draft.address.trim()),
                    occupancy = campsite.occupancy.copy(maxGuests = draft.maxGuests.toInt()),
                    pricing = campsite.pricing.copy(
                        costPerNight = draft.costPerNight.toDouble(),
                        preparationFee = draft.preparationFee.toDouble()
                    ),
                    amenities = draft.amenities.distinct(),
                    tags = draft.tags.distinct(),
                    rules = draft.rules.lines().map { it.trim() }.filter { it.isNotEmpty() },
                    cancellationPolicy = campsite.cancellationPolicy.copy(
                        policy = draft.cancellationPolicy.trim()
                    ),
                    imageId = draft.imageId,
                    minimumStayNights = draft.minimumStayNights.toInt(),
                    checkInTime = draft.checkInTime,
                    checkOutTime = draft.checkOutTime,
                    availability = campsite.availability.copy(
                        startDate = draft.startDate,
                        endDate = draft.endDate,
                        daysOfWeek = draft.daysOfWeek
                    )
                )

                campsiteRepository.editCampsite(current.campsiteId, updated)
                _state.value = current.copy(
                    draft = draft.copy(saveError = null, savedCampsiteId = current.campsiteId)
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = current.copy(
                    draft = draft.copy(saveError = "Could not save your changes. Please try again.")
                )
            }
        }
    }
}