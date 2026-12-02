package com.example.timewarp.domain.repository

import com.example.timewarp.domain.model.DebugUserAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for authentication state and sign-in operations.
 */
interface AuthRepository {
    /**
     * Debug identities available for local app-level user switching.
     */
    val debugAccounts: List<DebugUserAccount>

    /**
     * The selected debug identity, or `null` when no override is active.
     */
    val selectedDebugUserId: StateFlow<String?>

    /**
     * Whether the selected app identity differs from the Firebase Auth user.
     */
    val isImpersonating: Boolean

    /**
     * @return a flow containing the current user identifier, or `null` when signed out.
     */
    val currentUserId: Flow<String?>

    /**
     * @return the current user identifier, or `null` when signed out.
     */
    fun getUserId(): String?

    /**
     * @return the signed-in user identifier.
     */
    suspend fun signIn(): String

    /**
     * Selects a configured debug identity. Implementations reject unknown or
     * unavailable identities and calls outside debug builds.
     */
    fun selectDebugUser(userId: String)

    /**
     * Clears a selected debug identity so the app falls back to the Firebase UID.
     */
    fun clearDebugUserSelection()

    /**
     * Deletes the signed-in users account.
     */
    suspend fun deleteAccount()
}