package com.example.timewarp.feature.policy

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/*
 * Logic for the Terms & Privacy Policy screen. The screen only shows fixed text, so this
 * holds a single idle state for now.
 */

/**
 * Responsible for everything the policy screen can be showing.
 */
sealed interface PolicyState {
    data object Idle : PolicyState
}

/**
 * Responsible for the policy screen's state. Always [PolicyState.Idle] for now; follows
 * the same structure as the other screens so the policy could be loaded from the
 * database later.
 */
@HiltViewModel
class PolicyViewModel @Inject constructor() : ViewModel() {
    private val _state = MutableStateFlow<PolicyState>(PolicyState.Idle)
    val state: StateFlow<PolicyState> = _state.asStateFlow()
}