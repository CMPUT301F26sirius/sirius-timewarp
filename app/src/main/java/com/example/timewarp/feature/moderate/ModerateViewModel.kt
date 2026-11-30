package com.example.timewarp.feature.moderate

import androidx.lifecycle.ViewModel
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/*
 * Logic for the Moderate tab. Holds the screen's state; the moderation work itself is
 * done by each admin tab's own ViewModel (profiles, images, messages).
 */

/**
 * Responsible for everything the moderate screen can be showing.
 */
sealed interface ModerateState {
    data object Idle : ModerateState
}

/**
 * Responsible for the Moderate screen's state. Currently always [ModerateState.Idle],
 * since each admin tab loads its own data.
 *
 * @property userRepository For user accounts
 * @property profileRepository For user profiles
 */
@HiltViewModel
class ModerateViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {
    private val _state = MutableStateFlow<ModerateState>(ModerateState.Idle)
    val state: StateFlow<ModerateState> = _state.asStateFlow()


}