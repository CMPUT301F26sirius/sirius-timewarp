package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Notification
import com.example.timewarp.domain.repository.NotificationRepository
import com.example.timewarp.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

/*
 * In-memory NotificationRepository for instrumented tests. Tests add notifications with
 * addNotification and reset with clear. Sending respects the recipient's notification
 * setting, just like the Firestore version.
 */

/**
 * Fake implementation of [NotificationRepository].
 *
 * Stores notifications in memory instead of Firestore.
 **/
@Singleton
class FakeNotificationRepository @Inject constructor(
    private val userRepository: UserRepository
) : NotificationRepository {
    private val notifications = mutableListOf<Notification>()

    /**
     * Returns notifications sent from [fromUserId] to [toUserId].
     **/
    override suspend fun getCorrespondance(fromUserId: String, toUserId: String): MutableList<Notification>? {
        val result = mutableListOf<Notification>()
        for (notification in notifications) {
            if (notification.fromUserId == fromUserId && notification.toUserId == toUserId) {
                result.add(notification)
            }
        }
        return result
    }

    /**
     * Returns notifications sent by [userId].
     **/
    override suspend fun getOutgoingNotifications(userId: String): MutableList<Notification>? {
        val result = mutableListOf<Notification>()
        for (notification in notifications) {
            if (notification.fromUserId == userId) {
                result.add(notification)
            }
        }
        return result
    }

    /**
     * Returns notifications received by [userId].
     **/
    override suspend fun getIncomingNotifications(userId: String): MutableList<Notification>? {
        val result = mutableListOf<Notification>()
        for (notification in notifications) {
            if (notification.toUserId == userId) {
                result.add(notification)
            }
        }
        return result
    }


    /**
     * Returns every stored notification.
     **/
    override suspend fun getNotifications(): MutableList<Notification>? {
        return notifications.toMutableList()
    }

    /**
     * Stores a notification.
     *
     * @param notification notification to store.
     **/
    override suspend fun sendNotification(notification: Notification) {
         if (userRepository.getUser(notification.toUserId)?.notificationsEnabled == false) {
             return
         }

        if (notification.notificationId.isNotEmpty()) {
            val existingIndex = notifications.indexOfFirst {
                it.notificationId == notification.notificationId
            }
            if (existingIndex >= 0) {
                notifications[existingIndex] = notification
                return
            }
        }
        notifications.add(notification)
    }

    /**
     * Retrieves a notification by its ID.
     **/
    override suspend fun getNotification(notificationId: String): Notification? {
        for (notification in notifications) {
            if (notification.notificationId == notificationId) {
                return notification
            }
        }
        return null
    }

    /**
     * Add notification
     *
     * @param notification Notification to add
     */
    fun addNotification(notification: Notification) {
        notifications.add(notification)
    }

    /**
     * Removes all notifications from the fake collection.
     **/
    fun clear() {
        notifications.clear()
    }
}