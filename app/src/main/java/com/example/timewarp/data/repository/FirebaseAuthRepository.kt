package com.example.timewarp.data.repository

import com.example.timewarp.BuildConfig
import com.example.timewarp.domain.model.DebugUserAccount
import com.example.timewarp.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Sign-in for the app using Firebase anonymous accounts. Each device gets its own user
 * ID with no username or password. Also reports who is signed in, and deletes the
 * account when a user deletes their profile.
 */

/**
 * Firebase-backed implementation of [AuthRepository].
 *
 * Anonymous authentication is reused when a user is already signed in so
 * callers receive a stable Firebase user ID for the current session.
 * Guarantees persistence between sessions, and ensures that the user
 * doesn't need a password.
 *
 * @property auth Firebase Authentication instance used to manage the current user.
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
) : AuthRepository {
    override val debugAccounts: List<DebugUserAccount> =
        if (BuildConfig.DEBUG) {
            listOf(
                DebugUserAccount("Hammad (Entrant)", EXTRA_ENTRANT_1_USER_ID),
                DebugUserAccount("Muhammad (Entrant)", EXTRA_ENTRANT_2_USER_ID),
                DebugUserAccount("Eric (Entrant)", EXTRA_ENTRANT_3_USER_ID),
                DebugUserAccount("Graeme (Entrant)", ENTRANT_USER_ID),
                DebugUserAccount("Matvey (Owner)", EXTRA_OWNER_1_USER_ID),
                DebugUserAccount("Robert (Owner)", EXTRA_OWNER_2_USER_ID),
                DebugUserAccount("Vlad (Owner)", CAMPSITE_OWNER_USER_ID),
                DebugUserAccount("Arron (Admin)", ADMIN_USER_ID),
            )
        } else {
            emptyList()
        }

    private val _selectedDebugUserId = MutableStateFlow(
        EXTRA_ENTRANT_1_USER_ID.takeIf { BuildConfig.DEBUG }
    )

    override val selectedDebugUserId: StateFlow<String?> = _selectedDebugUserId.asStateFlow()

    override val isImpersonating: Boolean
        get() {
            val firebaseUserId = auth.currentUser?.uid ?: return false
            val selectedUserId = _selectedDebugUserId.value ?: return false
            return BuildConfig.DEBUG && firebaseUserId != selectedUserId
        }

    private val firebaseUserId: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }

        auth.addAuthStateListener(listener)

        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    /**
     * Flow for acquiring current user's ID
     *
     * @return callbackFlow for the user's ID.
     */
    override val currentUserId: Flow<String?> =
        combine(firebaseUserId, selectedDebugUserId) { firebaseId, selectedId ->
            effectiveUserId(firebaseId, selectedId)
        }

    /**
     * Returns the app user ID, or `null` when no Firebase user is authenticated.
     *
     * @return the selected app user ID in debug mode, otherwise the Firebase UID.
     */
    override fun getUserId(): String? {
        return effectiveUserId(auth.currentUser?.uid, _selectedDebugUserId.value)
    }

    /**
     * Signs in anonymously and returns the resulting app user ID.
     *
     * If a Firebase user is already signed in, no additional sign-in request
     * is made and the existing user's ID is returned.
     *
     * @return the signed-in app user ID.
     * @throws IllegalStateException if Firebase reports a successful sign-in
     * without returning a user.
     */
    override suspend fun signIn(): String {
        val firebaseUserId = auth.currentUser?.uid
            ?: auth.signInAnonymously()
                .await()
                .user
                ?.uid
                // Firebase should always return a user after a successful sign-in.
                ?: error("Anonymous sign-in did not return a user.")

        return effectiveUserId(firebaseUserId, _selectedDebugUserId.value)
            ?: error("Sign-in did not produce an app user ID.")
    }

    override fun selectDebugUser(userId: String) {
        check(BuildConfig.DEBUG) { "Debug identities can only be selected in debug builds." }
        require(debugAccounts.any { it.userId == userId }) {
            "The requested debug user ID is not configured."
        }
        _selectedDebugUserId.value = userId
    }

    override fun clearDebugUserSelection() {
        check(BuildConfig.DEBUG) { "Debug identities can only be selected in debug builds." }
        _selectedDebugUserId.value = null
    }

    /**
     * Deletes the current user Firebase
     *
     * @throws IllegalStateException if no user is signed in
     */
    override suspend fun deleteAccount() {
        check(!isImpersonating) {
            "Cannot delete the Firebase account while using a different debug identity."
        }
        val user = auth.currentUser ?: error("No user is currently signed in.")
        user.delete().await()
        auth.signOut()
        _selectedDebugUserId.value = null
    }

    private fun effectiveUserId(firebaseUserId: String?, selectedUserId: String?): String? {
        if (firebaseUserId == null) return null
        return if (BuildConfig.DEBUG) selectedUserId ?: firebaseUserId else firebaseUserId
    }

    private companion object {
        const val EXTRA_ENTRANT_1_USER_ID = "extra-entrant-1"
        const val EXTRA_ENTRANT_2_USER_ID = "extra-entrant-2"
        const val EXTRA_ENTRANT_3_USER_ID = "extra-entrant-3"
        const val ENTRANT_USER_ID = "account-entrant"
        const val EXTRA_OWNER_1_USER_ID = "extra-owner-1"
        const val EXTRA_OWNER_2_USER_ID = "extra-owner-2"
        const val CAMPSITE_OWNER_USER_ID = "account-owner"
        const val ADMIN_USER_ID = "account-admin"
    }
}