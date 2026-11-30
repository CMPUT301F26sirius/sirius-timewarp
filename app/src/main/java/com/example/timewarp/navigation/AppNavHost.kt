package com.example.timewarp

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.timewarp.core.util.deepComposable
import com.example.timewarp.feature.account.AccountScreen
import com.example.timewarp.feature.alerts.AlertsScreen
import com.example.timewarp.feature.browse.BrowseScreen
import com.example.timewarp.feature.campsite.booked.BookedDatesScreen
import com.example.timewarp.feature.campsite.create.CreateCampsiteScreen
import com.example.timewarp.feature.campsite.details.CampsiteDetailsScreen
import com.example.timewarp.feature.campsite.edit.EditCampsiteScreen
import com.example.timewarp.feature.directmessage.DirectMessageScreen
import com.example.timewarp.feature.lotteries.LotteriesScreen
import com.example.timewarp.feature.lottery.create.CreateLotteryScreen
import com.example.timewarp.feature.lottery.details.LotteryDetailsScreen
import com.example.timewarp.feature.lottery.edit.EditLotteryScreen
import com.example.timewarp.feature.lottery.invite.InviteLotteryScreen
import com.example.timewarp.feature.lottery.waitlist.WaitlistScreen
import com.example.timewarp.feature.messages.MessagesScreen
import com.example.timewarp.feature.moderate.ModerateScreen
import com.example.timewarp.feature.notifications.NotificationsScreen
import com.example.timewarp.feature.policy.PolicyScreen
import com.example.timewarp.feature.profile.update.UpdateProfileScreen
import com.example.timewarp.feature.qr.generate.GenerateQRScreen
import com.example.timewarp.feature.startup.StartupScreen
import com.example.timewarp.feature.registration.RegistrationScreen
import com.example.timewarp.feature.reservation.cancellation.CancellationScreen
import com.example.timewarp.feature.reservation.confirmation.ReservationConfirmationScreen
import com.example.timewarp.feature.reservation.details.ReservationDetailsScreen
import com.example.timewarp.feature.reservation.make.MakeReservationScreen
import com.example.timewarp.feature.reservations.ReservationsScreen
import com.example.timewarp.navigation.Screen

/*
 * The app's navigation map. Lists every screen and the route that opens it, and starts
 * the app on the Startup screen.
 */

/**
 * Responsible for connecting every route to its screen. Each screen gets the same
 * [navController], so any screen can open any other.
 *
 * Static routes need no extra information (e.g. "browse"). Dynamic routes end in an ID,
 * e.g. "lottery/details/abc123", which is passed to the screen.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Startup.route
    ) {
        // Static routes.
        composable(Screen.Startup.route) {
            StartupScreen(
                screen = Screen.Startup,
                navController = navController
            )
        }
        composable(Screen.Registration.route) {
            RegistrationScreen(
                screen = Screen.Registration,
                navController = navController
            )
        }
        composable(Screen.Browse.route) {
            BrowseScreen(
                screen = Screen.Browse,
                navController = navController
            )
        }
        composable(Screen.Lotteries.route) {
            LotteriesScreen(
                screen = Screen.Lotteries,
                navController = navController
            )
        }
        composable(Screen.Reservations.route) {
            ReservationsScreen(
                screen = Screen.Reservations,
                navController = navController
            )
        }
        composable(Screen.Alerts.route) {
            AlertsScreen(
                screen = Screen.Alerts,
                navController = navController
            )
        }
        composable(Screen.Messages.route) {
            MessagesScreen(
                screen = Screen.Messages,
                navController = navController
            )
        }
        composable(Screen.Notifications.route) {
            NotificationsScreen(
                screen = Screen.Notifications,
                navController = navController
            )
        }
        composable(Screen.Account.route) {
            AccountScreen(
                screen = Screen.Account,
                navController = navController
            )
        }
        composable(Screen.Moderate.route) {
            ModerateScreen(
                screen = Screen.Moderate,
                navController = navController
            )
        }
        composable(Screen.UpdateProfile.route) {
            UpdateProfileScreen(
                screen = Screen.UpdateProfile,
                navController = navController
            )
        }
        composable(Screen.Policy.route) {
            PolicyScreen(
                screen = Screen.Policy,
                navController = navController
            )
        }

        composable (Screen.CreateCampsite.route){
            CreateCampsiteScreen(
                screen = Screen.CreateCampsite,
                navController = navController
            )
        }



        // Dynamic routes.
        deepComposable(Screen.InviteLottery.route) { lotteryId ->
            InviteLotteryScreen(
                screen = Screen.InviteLottery,
                lotteryId = lotteryId,
                navController = navController
            )
        }
        deepComposable(Screen.DirectMessage.route) { targetUserId ->
            DirectMessageScreen(
                screen = Screen.DirectMessage,
                targetUserId = targetUserId,
                navController = navController
            )
        }
        deepComposable(Screen.LotteryDetails.route) { lotteryId ->
            LotteryDetailsScreen(
                screen = Screen.LotteryDetails,
                lotteryId = lotteryId,
                navController = navController
            )
        }
        deepComposable(Screen.EditLottery.route) { lotteryId ->
            EditLotteryScreen(
                screen = Screen.EditLottery,
                lotteryId = lotteryId,
                navController = navController
            )
        }
        deepComposable(Screen.ViewWaitlist.route) { lotteryId ->
            WaitlistScreen(
                screen = Screen.ViewWaitlist,
                lotteryId = lotteryId,
                navController = navController,
            )
        }
        deepComposable(Screen.CreateLottery.route) { campsiteId ->
            CreateLotteryScreen(
                screen = Screen.CreateLottery,
                campsiteId = campsiteId,
                navController = navController
            )
        }
        deepComposable(Screen.CampsiteDetails.route) { campsiteId ->
            CampsiteDetailsScreen(
                screen = Screen.CampsiteDetails,
                campsiteId = campsiteId,
                navController = navController
            )
        }
        deepComposable(Screen.EditCampsite.route) { campsiteId ->
            EditCampsiteScreen(
                screen = Screen.EditCampsite,
                campsiteId = campsiteId,
                navController = navController
            )
        }
        deepComposable(Screen.BookedDates.route) { campsiteId ->
            BookedDatesScreen(
                screen = Screen.BookedDates,
                campsiteId = campsiteId,
                navController = navController
            )
        }
        deepComposable(Screen.ReservationDetails.route) { reservationId ->
            ReservationDetailsScreen(
                screen = Screen.ReservationDetails,
                reservationId = reservationId,
                navController = navController
            )
        }
        deepComposable(Screen.ReservationCancellation.route) { reservationId ->
            CancellationScreen(
                screen = Screen.ReservationCancellation,
                reservationId = reservationId,
                navController = navController
            )
        }
        deepComposable(Screen.MakeReservation.route) { reservationId ->
            MakeReservationScreen(
                screen = Screen.MakeReservation,
                reservationId = reservationId,
                navController = navController
            )
        }
        deepComposable(Screen.ReservationConfirmation.route) { reservationId ->
            ReservationConfirmationScreen(
                screen = Screen.ReservationConfirmation,
                reservationId = reservationId,
                navController = navController
            )
        }
        deepComposable(Screen.GenerateQR.route) { url ->
            GenerateQRScreen(
                screen = Screen.GenerateQR,
                url = url,
                navController = navController
            )
        }
    }
}