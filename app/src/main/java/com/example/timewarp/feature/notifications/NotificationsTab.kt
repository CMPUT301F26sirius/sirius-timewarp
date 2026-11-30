package com.example.timewarp.feature.notifications

import com.example.timewarp.domain.model.UserType

/*
 * The tabs on the Notifications screen, and which tabs each type of user can see.
 */

/**
 * Responsible for one tab on the Notifications screen.
 *
 * @property label Text shown on the tab chip
 * @property key Stable name used in test tags, e.g. "notification_tab_Incoming"
 */
sealed interface NotificationsTab {
    val label: String
    val key: String

    data object Incoming: NotificationsTab {
        override val label = "Incoming"
        override val key = "Incoming"
    }

    data object Outgoing: NotificationsTab {
        override val label = "Outgoing"
        override val key = "Outgoing"
    }

    data object AllNotifications: NotificationsTab {
        override val label = "All Notifications"
        override val key = "AllNotifications"
    }

    companion object {

        fun tabsFor(userType: UserType?): List<NotificationsTab> = when (userType) {
            UserType.Entrant, null -> listOf(Incoming)
            UserType.CampsiteOwner -> listOf(Incoming, Outgoing)
            UserType.Admin -> listOf(Incoming, Outgoing, AllNotifications)
        }
    }
}