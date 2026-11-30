package com.example.timewarp.data.repository

import com.example.timewarp.domain.model.Notification
import com.example.timewarp.domain.repository.NotificationRepository
import com.example.timewarp.domain.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestore

import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Reads and sends notifications in the Firestore `notification` collection: a user's
 * incoming and outgoing notifications, every notification (for admins), and sending a
 * new one unless the recipient has turned notifications off.
 */

/**
 * Firebase-backed implementation of [NotificationRepository].
 *
 * Stores and retrieves notifications from the Firestore `notification` collection.
 *
 * @property firestore Firestore instance used to access notifications.
 **/
@Singleton
class FirebaseNotificationRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val userRepository: UserRepository
) : NotificationRepository {

    /**
     * Gets the notifications exchanged between two users.
     *
     * @param fromUserId ID of one user.
     * @param toUserId ID of the other user.
     * @return Notifications between the two users.
     **/
    override suspend fun getCorrespondance(
        fromUserId: String,
        toUserId: String
    ): MutableList<Notification>? {
        TODO("Not yet implemented")
    }

    /**
     * Get Notifications sent by a given userId
     *
     * @param userId ID of user to get outgoing notifications for
     **/
    override suspend fun getOutgoingNotifications(userId: String): MutableList<Notification> {
        val snapshot = firestore.collection("notification")
            .whereEqualTo("fromUserId",userId ).get().await()
        return snapshot.documents
            .mapNotNull { it.toObject(Notification::class.java)?.copy(notificationId = it.id) }
            .toMutableList()
    }

    /**
     * Get Notifications received by a given userId
     *
     * @param userId ID of user to get incoming notifications for
     **/
    override suspend fun getIncomingNotifications(userId: String): MutableList<Notification> {
        val snapshot = firestore.collection("notification")
            .whereEqualTo("toUserId",userId ).get().await()
        return snapshot.documents
            .mapNotNull { it.toObject(Notification::class.java)?.copy(notificationId = it.id) }
            .toMutableList()
    }

    /**
     * Get All Notifications
     * 
     **/
    override suspend fun getNotifications(): MutableList<Notification> {
        val snapshot = firestore.collection("notification").get().await()
        return snapshot.documents
            .mapNotNull { it.toObject(Notification::class.java)?.copy(notificationId = it.id) }
            .toMutableList()
    }

    /**
     * Saves a notification to the Firestore `notification` collection,
     * using its notificationId as the document name.
     *
     * @param notification notification to save.
     **/
    override suspend fun sendNotification(notification: Notification) {
         if (userRepository.getUser(notification.toUserId)?.notificationsEnabled == false) {
            return
        }

        if (notification.notificationId.isEmpty()) {
            firestore.collection("notification")
                .add(notification)
                .await()
            return
        }

        firestore.collection("notification")
            .document(notification.notificationId)
            .set(notification)
            .await()
    }

    /**
     * Gets one notification by its ID.
     *
     * @param notificationId ID of the notification to get.
     * @return The notification, or `null` if it doesn't exist.
     **/
    override suspend fun getNotification(notificationId: String): Notification? {
        TODO("Not yet implemented")
    }
}
