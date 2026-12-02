package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.DebugUserAccount
import com.example.timewarp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory AuthRepository for instrumented tests. Lets a test choose who is signed in
 * (or no one) before launching the app, with no real Firebase sign-in.
 */

/**
 * Fake implementation of [AuthRepository].
 *
 * Keeps authentication state in memory so instrumented tests can control whether
 * the app starts with an authenticated user.
 */
@Singleton
class FakeAuthRepository @Inject constructor() : AuthRepository {
    private val currentUserIdState = MutableStateFlow<String?>(null)

    override val debugAccounts = listOf(
        DebugUserAccount("Entrant Account", "account-entrant"),
        DebugUserAccount("Campsite Owner Account", "account-owner"),
        DebugUserAccount("Admin Account", "account-admin"),
    )

    override val selectedDebugUserId: StateFlow<String?> = currentUserIdState

    override val isImpersonating: Boolean = false

    /**
     * Flow containing the currently authenticated fake user's ID.
     *
     * @return a state flow containing the current user ID, or `null` when signed out.
     */
    override val currentUserId: Flow<String?> = currentUserIdState

    /**
     * Returns the currently authenticated fake user's ID.
     *
     * @return the current user ID, or `null` when signed out.
     */
    override fun getUserId(): String? {
        return currentUserIdState.value
    }

    /**
     * Signs in the fake user and returns its ID.
     *
     * If a user is already authenticated, that user's ID is reused.
     *
     * @return the authenticated fake user's ID.
     */
    override suspend fun signIn(): String {
        val userId = currentUserIdState.value ?: "fake-user-id".also {
            currentUserIdState.value = it
        }
        return userId
    }

    override fun selectDebugUser(userId: String) {
        require(debugAccounts.any { it.userId == userId }) {
            "The requested fake debug user ID is not configured."
        }
        currentUserIdState.value = userId
    }

    override fun clearDebugUserSelection() {
        currentUserIdState.value = null
    }

    /**
     * Deletes the fake signed-in user
     */
    override suspend fun deleteAccount() {
        if (currentUserIdState.value == null) error("No user is signed in.")
        currentUserIdState.value = null
    }

    /**
     * Sets the authenticated user used by the next app launch.
     *
     * @param userId the user ID to authenticate, or `null` to sign out.
     */
    fun setCurrentUserId(userId: String?) {
        currentUserIdState.value = userId
    }
}