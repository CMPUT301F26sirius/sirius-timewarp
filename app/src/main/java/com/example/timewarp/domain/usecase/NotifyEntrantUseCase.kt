package com.example.timewarp.domain.usecase

import com.example.timewarp.domain.model.Notification
import com.example.timewarp.domain.model.Reservation
import com.example.timewarp.domain.model.ReservationState
import com.example.timewarp.domain.repository.NotificationRepository
import jakarta.inject.Inject
import java.util.UUID
import java.util.concurrent.TimeUnit

/*
 * Lets a campsite owner send a waitlisted entrant a notification (US 02.10.01).
 * The owner is saved as the sender, so it shows in their sent notifications and the admin log (US 02.10.02, US 03.08.01).
 * Outstanding: doesn't check the entrant's notification opt-out.
 * Sends a written notification from an owner or admin to the entrant of a waitlisted reservation.
 */

class NotifyEntrantUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {

    /** Returns true if the entrant of [reservation] can be notified. Only Waitlisted ones can. */
    fun canNotify(reservation: Reservation): Boolean {
        if (reservation.reservationState == ReservationState.Waitlisted) {
            return true
        }
        return false
    }

    /**
     * Sends [text] from [fromUserId] to the entrant of [reservation].
     *
     * @param fromUserId the owner or admin sending it, saved as the sender.
     * @param text what the notification says. Spaces around it are removed.
     * @return true if it was sent, false if the text is blank or the reservation isn't Waitlisted.
     */
    suspend operator fun invoke(reservation: Reservation, fromUserId: String, text: String): Boolean {
        val message = text.trim()

        // Nothing to send
        if (message.isEmpty()) {
            return false
        }

        // Only entrants still on the waitlist (US 02.10.01)
        if (!canNotify(reservation)) {
            return false
        }

        notificationRepository.sendNotification(
            Notification(
                timestamp = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis()).toInt(),
                notificationId = UUID.randomUUID().toString(),
                notification = message,
                fromUserId = fromUserId,
                toUserId = reservation.userId
            )
        )
        return true
    }
}