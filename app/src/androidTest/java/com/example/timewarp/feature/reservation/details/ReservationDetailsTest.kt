package com.example.timewarp.feature.reservation.details

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.timewarp.MainActivity
import com.example.timewarp.data.repository.FakeAuthRepository
import com.example.timewarp.data.repository.FakeCampsiteRepository
import com.example.timewarp.data.repository.FakeLotteryRepository
import com.example.timewarp.data.repository.FakeNotificationRepository
import com.example.timewarp.data.repository.FakeReservationRepository
import com.example.timewarp.data.repository.FakeUserRepository
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.Reservation
import com.example.timewarp.domain.model.ReservationState
import com.example.timewarp.domain.model.User
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.NotificationRepository
import com.example.timewarp.domain.repository.ReservationRepository
import com.example.timewarp.domain.repository.UserRepository
import com.example.timewarp.navigation.Screen
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Instrumented tests for cancelling a reservation (US 01.07.01).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ReservationDetailsTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var reservationRepository: ReservationRepository

    @Inject
    lateinit var campsiteRepository: CampsiteRepository

    @Inject
    lateinit var lotteryRepository: LotteryRepository

    @Inject
    lateinit var notificationRepository: NotificationRepository

    private val userId = "test-entrant"
    private val ownerId = "test-owner"
    private val campsiteId = "test-campsite"
    private val lotteryId = "test-lottery"

    // ID of the test reservation card on the Reservations screen
    private val reservationId = "0"

    @Before
    fun setUp() {
        hiltRule.inject()

        // Signed in as an entrant, so the app opens on Browse
        (authRepository as FakeAuthRepository).setCurrentUserId(userId)
        (userRepository as FakeUserRepository).clear()
        (userRepository as FakeUserRepository).addUser(User(userId = userId, userType = UserType.Entrant))
        (userRepository as FakeUserRepository).addUser(User(userId = ownerId, userType = UserType.CampsiteOwner))
        (reservationRepository as FakeReservationRepository).clear()
        (notificationRepository as FakeNotificationRepository).clear()
        (campsiteRepository as FakeCampsiteRepository).clear()
        (campsiteRepository as FakeCampsiteRepository).addCampsite(
            Campsite(campsiteId = campsiteId, ownerUserId = ownerId, name = "Test campsite")
        )
        (lotteryRepository as FakeLotteryRepository).clear()
        (lotteryRepository as FakeLotteryRepository).addLottery(
            Lottery(lotteryId = lotteryId, campsiteIds = listOf(campsiteId))
        )
    }

    // Adds the test reservation with the given state
    private fun addReservation(state: ReservationState) {
        val reservation = Reservation(reservationId = reservationId, reservationState = state, userId = userId)
        (reservationRepository as FakeReservationRepository).addReservation(reservation)
    }

    // Launches the app, picks a tab on Reservations, and opens the test reservation's card
    private fun openReservationDetails(tabLabel: String): ActivityScenario<MainActivity> {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("PITCH/BROWSE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Reservations").performClick()

        // Each tab only shows some states, e.g. Canceled is under "Cancelled"
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("tab_$tabLabel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_$tabLabel").performClick()

        // Tap the reservation card to open Manage reservation
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("reservation_$reservationId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reservation_$reservationId").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("PITCH/RESERVATION/DETAILS").fetchSemanticsNodes().isNotEmpty()
        }
        return scenario
    }

    private fun sendOwnerNotification(): ActivityScenario<MainActivity> {
        (authRepository as FakeAuthRepository).setCurrentUserId(ownerId)
        (reservationRepository as FakeReservationRepository).addReservation(
            Reservation(
                reservationId = reservationId,
                reservationState = ReservationState.Waitlisted,
                lotteryId = lotteryId,
                userId = userId,
            )
        )

        val link = "pitch://${Screen.ReservationDetails.createRoute(reservationId)}"
        val scenario = ActivityScenario.launch<MainActivity>(
            Intent(Intent.ACTION_VIEW, Uri.parse(link))
        )
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("PITCH/RESERVATION/DETAILS")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("notify_entrant_button").performClick()
        composeRule.onNodeWithTag("notify_text_field")
            .performTextInput("A waitlist spot is available")
        composeRule.onNodeWithTag("send_notification_button").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("notification_sent").fetchSemanticsNodes().isNotEmpty()
        }
        return scenario
    }

    @Test
    fun confirmingCancel_opensCancellationScreen_andCancelsReservation() {
        addReservation(ReservationState.Reserved)
        val scenario = openReservationDetails("Reserved")

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("cancel_booking_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cancel_booking_button").performClick()
        composeRule.onNodeWithTag("confirm_cancel_button").performClick()

        // Cancellation screen appears
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("cancellation_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Reservation was cancelled, not deleted
        val state = runBlocking { reservationRepository.getReservation(reservationId)?.reservationState }
        assertEquals(ReservationState.Canceled, state)

        // Confirmation CSV button and notification (US 01.07.02)
        composeRule.onNodeWithTag("download_csv_button").assertIsDisplayed()
        val notifications = runBlocking { notificationRepository.getIncomingNotifications(userId) }
        assertEquals(1, notifications?.size)

        scenario.close()
    }

    @Test
    fun keepBooking_doesNotCancel() {
        addReservation(ReservationState.Reserved)
        val scenario = openReservationDetails("Reserved")

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("cancel_booking_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cancel_booking_button").performClick()
        composeRule.onNodeWithText("Keep booking").performClick()

        composeRule.onNodeWithTag("cancel_booking_button").assertIsDisplayed()
        val state = runBlocking { reservationRepository.getReservation(reservationId)?.reservationState }
        assertEquals(ReservationState.Reserved, state)

        scenario.close()
    }

    @Test
    fun cancelledReservation_hasNoCancelButton() {
        addReservation(ReservationState.Canceled)
        val scenario = openReservationDetails("Cancelled")

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("This reservation can't be changed.").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cancel_booking_button").assertDoesNotExist()

        scenario.close()
    }

    @Test
    fun campsiteOwner_sendsNotificationToWaitlistedEntrant() {
        val scenario = sendOwnerNotification()

        val received = runBlocking {
            notificationRepository.getIncomingNotifications(userId).orEmpty()
        }
        val sent = runBlocking {
            notificationRepository.getOutgoingNotifications(ownerId).orEmpty()
        }
        assertEquals(1, received.size)
        assertEquals(1, sent.size)
        assertEquals(ownerId, received.single().fromUserId)
        assertEquals(userId, received.single().toUserId)
        assertEquals("A waitlist spot is available", received.single().notification)

        scenario.close()
    }

    @Test
    fun campsiteOwnerNotification_isNotDeliveredWhenEntrantOptedOut() {
        (userRepository as FakeUserRepository).addUser(
            User(
                userId = userId,
                userType = UserType.Entrant,
                notificationsEnabled = false,
            )
        )
        val scenario = sendOwnerNotification()

        val received = runBlocking {
            notificationRepository.getIncomingNotifications(userId).orEmpty()
        }
        val sent = runBlocking {
            notificationRepository.getOutgoingNotifications(ownerId).orEmpty()
        }
        assertTrue(received.isEmpty())
        assertTrue(sent.isEmpty())

        scenario.close()
    }
}