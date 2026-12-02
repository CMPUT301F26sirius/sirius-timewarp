package com.example.timewarp.domain.model

/**
 * A locally selectable app identity for debug builds.
 *
 * A `null` user ID marks an option that is not configured yet.
 */
data class DebugUserAccount(
    val label: String,
    val userId: String?,
)
