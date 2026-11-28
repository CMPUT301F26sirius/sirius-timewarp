package com.example.timewarp.domain.usecase

import com.example.timewarp.data.repository.FakeNotificationRepository
import com.example.timewarp.domain.model.Reservation
import com.example.timewarp.domain.model.ReservationState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/*
 * Unit tests for NotifyEntrantUseCase
 * The fake repository is injected through the constructor, so no Firebase is needed.
 */
class NotifyEntrantUseCaseTest {

    private val ownerId = "owner-1"
    private val entrantId = "entrant-1"

    private lateinit var notificationRepository: FakeNotificationRepository
    private lateinit var notifyEntrant: NotifyEntrantUseCase

    @Before
    fun setUp() {
        notificationRepository = FakeNotificationRepository()
        notificationRepository.clear()

        // Inject the fake repository, like Hilt would in the app
        notifyEntrant = NotifyEntrantUseCase(notificationRepository)
    }

    // A reservation of the test entrant with the given state
    private fun reservation(state: ReservationState): Reservation {
        return Reservation(reservationId = "r1", reservationState = state, userId = entrantId)
    }

    @Test
    fun waitlistedEntrant_isNotified() = runBlocking {
        val result = notifyEntrant(reservation(ReservationState.Waitlisted), ownerId, "Spots open up Friday")

        assertTrue(result)
        val received = notificationRepository.getIncomingNotifications(entrantId)
        assertEquals(1, received?.size)
        assertEquals("Spots open up Friday", received!![0].notification)
    }

    @Test
    fun notification_isSentFromTheOwner() = runBlocking {
        notifyEntrant(reservation(ReservationState.Waitlisted), ownerId, "Hello")

        // Saved with the owner as sender, so it shows in their sent notifications
        val sent = notificationRepository.getOutgoingNotifications(ownerId)
        assertEquals(1, sent?.size)
    }

    @Test
    fun notification_hasTimestamp() = runBlocking {
        notifyEntrant(reservation(ReservationState.Waitlisted), ownerId, "Hello")

        // Notifications are sorted by time, so it can't be left at 0
        val received = notificationRepository.getIncomingNotifications(entrantId)
        assertTrue(received!![0].timestamp > 0)
    }

    @Test
    fun text_isTrimmed() = runBlocking {
        notifyEntrant(reservation(ReservationState.Waitlisted), ownerId, "   Hello   ")

        val received = notificationRepository.getIncomingNotifications(entrantId)
        assertEquals("Hello", received!![0].notification)
    }

    @Test
    fun blankText_sendsNothing() = runBlocking {
        val result = notifyEntrant(reservation(ReservationState.Waitlisted), ownerId, "   ")

        assertFalse(result)
        assertEquals(0, notificationRepository.getNotifications()?.size)
    }

    @Test
    fun pendingEntrant_cannotBeNotified() = runBlocking {
        val result = notifyEntrant(reservation(ReservationState.Pending), ownerId, "Hello")

        // Winners get messaged instead, so Notify is only for the waitlist
        assertFalse(result)
        assertEquals(0, notificationRepository.getNotifications()?.size)
    }
}