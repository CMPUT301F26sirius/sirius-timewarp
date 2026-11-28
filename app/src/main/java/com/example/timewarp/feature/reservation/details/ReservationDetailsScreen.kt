package com.example.timewarp.feature.reservation.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.core.util.DayFormatter
import com.example.timewarp.core.util.formatPrice
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Location
import com.example.timewarp.domain.model.Reservation
import com.example.timewarp.domain.model.ReservationState
import com.example.timewarp.feature.navigation.NavigationScreen
import com.example.timewarp.navigation.Screen
import com.example.timewarp.ui.theme.ComponentStyles
import com.example.timewarp.ui.theme.PitchForest
import com.example.timewarp.ui.theme.PitchError
import com.example.timewarp.ui.theme.PitchMutedText
import com.example.timewarp.ui.theme.TimewarpTheme
import androidx.compose.ui.text.style.LineBreak

/*
 * Manage reservation screen. The buttons depend on who is viewing.
 * The entrant can cancel a booking (US 01.07.01), book or decline a win (US 01.04.03) and message the owner (#166).
 * The campsite owner or an admin can reject it (US 02.08.01), message the entrant (#57) and notify a waitlisted entrant (US 02.10.01).
 * Outstanding: a won reservation shows "Campsite not chosen yet" until it's booked.
 */

/**
 * Screen showing one reservation with the actions the current user can take on it.
 *
 * @param reservationId the reservation to show.
 */
@Composable
fun ReservationDetailsScreen(
    reservationId: String,
    modifier: Modifier = Modifier,
    screen: Screen = Screen.ReservationDetails,
    navController: NavController = rememberNavController(),
    viewModel: ReservationDetailsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Load the reservation when the screen opens
    LaunchedEffect(reservationId) {
        viewModel.load(reservationId)
    }

    // React to finished actions
    LaunchedEffect(state) {
        val current = state

        // After cancelling, open the cancellation screen
        if (current is ReservationDetailsState.Cancelled) {
            navController.navigate(Screen.ReservationCancellation.createRoute(current.reservationId)) {
                // Remove this screen so Back doesn't return to a cancelled booking
                popUpTo("${Screen.ReservationDetails.route}/{id}") {
                    inclusive = true
                }
            }
        }

        // After declining or rejecting, go back to the previous screen (US 01.04.03)
        if (current is ReservationDetailsState.Declined || current is ReservationDetailsState.Rejected) {
            navController.popBackStack()
        }
    }

    NavigationScreen(
        screen = screen,
        modifier = modifier,
        navController = navController
    ) {
        ReservationDetailsContent(
            state = state,
            onCancelConfirmed = { viewModel.cancel(reservationId) },
            onMakeReservation = { navController.navigate(Screen.MakeReservation.createRoute(reservationId)) },
            onDeclineConfirmed = { viewModel.decline(reservationId) },
            onRejectConfirmed = { viewModel.reject(reservationId) },
            onMessage = { userId -> navController.navigate(Screen.DirectMessage.createRoute(userId)) },
            onSendNotification = { text -> viewModel.sendNotification(text) }
        )
    }
}

/**
 * Body of the Manage reservation screen.
 * Kept separate from the ViewModel so UI tests can use it without Firebase.
 *
 * @param state what to show.
 * @param onCancelConfirmed called after the entrant confirms the cancel dialog.
 * @param onMakeReservation called when the entrant taps Make reservation.
 * @param onDeclineConfirmed called after the entrant confirms the decline dialog.
 * @param onRejectConfirmed called after the owner or admin confirms the reject dialog.
 * @param onMessage called with the user to open a direct message with.
 * @param onSendNotification called with the text the owner wrote in the notify dialog.
 */
@Composable
fun ReservationDetailsContent(
    state: ReservationDetailsState,
    onCancelConfirmed: () -> Unit,
    onMakeReservation: () -> Unit,
    onDeclineConfirmed: () -> Unit,
    onRejectConfirmed: () -> Unit,
    onMessage: (String) -> Unit,
    onSendNotification: (String) -> Unit
) {
    // Which confirmation dialog is open
    var showCancelDialog by remember { mutableStateOf(false) }
    var showDeclineDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var showNotifyDialog by remember { mutableStateOf(false) }
    var notifyText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        when (state) {
            ReservationDetailsState.Loading -> Text("Loading reservation...")
            is ReservationDetailsState.Error -> Text("Error: ${state.message}", color = PitchError)
            is ReservationDetailsState.Cancelled -> Text("Reservation cancelled.")
            ReservationDetailsState.Declined -> Text("Reservation declined.")
            ReservationDetailsState.Rejected -> Text("Reservation rejected.")

            is ReservationDetailsState.Content -> {
                // Top: the reservation's details, takes the free space and scrolls on small screens
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Campsite info, or placeholders if it couldn't be loaded
                    var campsiteName = "Campsite not chosen yet"
                    var address = ""
                    if (state.campsite != null) {
                        campsiteName = state.campsite.name
                        address = state.campsite.location.address
                    }

                    Text(text = campsiteName, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = address, color = PitchMutedText)
                    StatusMessage(state = state.reservation.reservationState)


                    DetailRow(label = "Reservation #", value = state.reservation.reservationId)
                    DetailRow(label = "Status", value = state.reservation.reservationState.name)

                    // Booked dates, if this reservation has them (US 02.06.01)
                    var datesText = "Not booked yet"
                    val checkIn =
                        DayFormatter.fromDateString(state.reservation.datesBooked.startDate)
                    val checkOut =
                        DayFormatter.fromDateString(state.reservation.datesBooked.endDate)
                    if (checkIn != null && checkOut != null) {
                        datesText =
                            "${DayFormatter.shortDate(checkIn)} – ${DayFormatter.shortDate(checkOut)}"
                    }
                    DetailRow(label = "Check-in / Check-out", value = datesText)

                    // Capacity and nightly price of the campsite, once it's chosen
                    val campsite = state.campsite
                    if (campsite != null) {
                        val pricing = campsite.pricing
                        DetailRow(
                            label = "Max guests",
                            value = campsite.occupancy.maxGuests.toString()
                        )
                        DetailRow(
                            label = "Price per night",
                            value = formatPrice(pricing.costPerNight, pricing.currencyCode)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {

                    // Entrant's won reservation: book it on the Make reservation screen
                    if (state.canMakeReservation) {
                        Button(
                            onClick = onMakeReservation,
                            shape = ComponentStyles.ButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("make_reservation_button")
                        ) {
                            Text("Make reservation")
                        }
                    }

                    // Entrant's won reservation: ask the owner something before booking (#166)
                    val ownerToMessage = state.ownerToMessage
                    if (ownerToMessage != null) {
                        OutlinedButton(
                            onClick = { onMessage(ownerToMessage) },
                            shape = ComponentStyles.ButtonShape,
                            border = BorderStroke(1.dp, PitchForest),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchForest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("message_owner_button")
                        ) {
                            Text("Message owner")
                        }
                    }

                    // Entrant's won reservation: turn it down (US 01.04.03)
                    if (state.canDecline) {
                        OutlinedButton(
                            onClick = { showDeclineDialog = true },
                            shape = ComponentStyles.ButtonShape,
                            border = BorderStroke(1.dp, PitchError),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("decline_reservation_button")
                        ) {
                            Text("Decline reservation")
                        }
                    }

                    // Entrant's booked stay: cancel it (US 01.07.01)
                    if (state.canCancel) {
                        Button(
                            onClick = { showCancelDialog = true },
                            shape = ComponentStyles.ButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("cancel_booking_button")
                        ) {
                            Text("Cancel Booking")
                        }
                    }

                    // Owner or admin: talk to the winner before they book (#57)
                    if (state.canMessageEntrant) {
                        OutlinedButton(
                            onClick = { onMessage(state.reservation.userId) },
                            shape = ComponentStyles.ButtonShape,
                            border = BorderStroke(1.dp, PitchForest),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchForest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("message_entrant_button")
                        ) {
                            Text("Message entrant")
                        }
                    }

                    // Owner or admin: write to an entrant still on the waitlist
                    if (state.canNotify) {
                        OutlinedButton(
                            onClick = { showNotifyDialog = true },
                            shape = ComponentStyles.ButtonShape,
                            border = BorderStroke(1.dp, PitchForest),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchForest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("notify_entrant_button")
                        ) {
                            Text("Notify entrant")
                        }
                    }

                    // Shown after a notification goes through
                    if (state.notificationSent) {
                        Text(
                            text = "Notification sent.",
                            color = PitchForest,
                            modifier = Modifier.testTag("notification_sent")
                        )
                    }

                    // Campsite owner or admin: reject it
                    if (state.canReject) {
                        Button(
                            onClick = { showRejectDialog = true },
                            shape = ComponentStyles.ButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ComponentStyles.ButtonHeight)
                                .testTag("reject_reservation_button")
                        ) {
                            Text("Reject reservation")
                        }
                    }

                    var hasAction = false
                    if (state.canMakeReservation || state.canDecline || state.canCancel || state.canReject) {
                        hasAction = true
                    }
                    if (state.canMessageEntrant || state.ownerToMessage != null || state.canNotify) {
                        hasAction = true
                    }
                    if (!hasAction) {
                        Text("This reservation can't be changed.", color = PitchMutedText)
                    }
                }
            }
        }
    }

    // Confirmation before cancelling a booked stay
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel booking?") },
            text = { Text("Your spot will be released. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancelConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_cancel_button")
                ) {
                    Text("Yes, cancel", color = PitchError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep booking")
                }
            }
        )
    }

    // Confirmation before declining a win
    if (showDeclineDialog) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            title = { Text("Decline reservation?") },
            text = { Text("Your spot will go to someone else from the lottery. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeclineDialog = false
                        onDeclineConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_decline_button")
                ) {
                    Text("Yes, decline", color = PitchError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineDialog = false }) {
                    Text("Keep it")
                }
            }
        )
    }

    // Confirmation before rejecting someone's reservation
    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject reservation?") },
            text = { Text("The entrant will be notified and their spot goes back to the lottery. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRejectDialog = false
                        onRejectConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_reject_button")
                ) {
                    Text("Yes, reject", color = PitchError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Go back")
                }
            }
        )
    }

    // Owner writes the notification for the waitlisted entrant
    if (showNotifyDialog) {
        AlertDialog(
            onDismissRequest = { showNotifyDialog = false },
            title = { Text("Notify entrant") },
            text = {
                OutlinedTextField(
                    value = notifyText,
                    onValueChange = { newText -> notifyText = newText },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notify_text_field")
                )
            },
            confirmButton = {
                TextButton(
                    // Can't send an empty notification
                    enabled = notifyText.isNotBlank(),
                    onClick = {
                        showNotifyDialog = false
                        onSendNotification(notifyText)
                        notifyText = ""
                    },
                    modifier = Modifier.testTag("send_notification_button")
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// A short line under the title that explains where this reservation stands
@Composable
private fun StatusMessage(state: ReservationState) {
    var text = ""
    var color = PitchMutedText
    if (state == ReservationState.Pending) {
        text = "You won this lottery! Book your stay or decline it."
        color = PitchForest
    } else if (state == ReservationState.Reserved) {
        text = "Your stay is booked."
        color = PitchForest
    } else if (state == ReservationState.Waitlisted) {
        text = "On the waitlist for this lottery."
    } else if (state == ReservationState.Declined) {
        text = "This reservation was declined."
        color = PitchError
    } else if (state == ReservationState.Rejected) {
        text = "This reservation was rejected by the campsite owner."
        color = PitchError
    } else if (state == ReservationState.Canceled) {
        text = "This reservation was cancelled."
        color = PitchError
    }

    Text(
        text = text,
        color = color,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
        modifier = Modifier.testTag("status_message")
    )
}

// One label/value pair, e.g. "Status" / "Reserved"
@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true, showSystemUi = true, device = "id:pixel_7")
@Composable
private fun ReservationDetailsContentPreview() {
    val reservation = Reservation(reservationId = "PT-271204", reservationState = ReservationState.Pending)
    val campsite = Campsite(name = "Two Jack Lakeside Campground", location = Location(address = "Banff, Alberta"))

    TimewarpTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp)
        ) {
            ReservationDetailsContent(
                state = ReservationDetailsState.Content(
                    reservation = reservation,
                    campsite = campsite,
                    canCancel = false,
                    canMakeReservation = true,
                    canDecline = true,
                    ownerToMessage = "owner-1"
                ),
                onCancelConfirmed = {},
                onMakeReservation = {},
                onDeclineConfirmed = {},
                onRejectConfirmed = {},
                onMessage = { userId -> },
                onSendNotification = { text -> }
            )
        }
    }
}