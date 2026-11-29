package com.example.timewarp.feature.moderate

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.timewarp.MainActivity
import com.example.timewarp.data.repository.FakeAuthRepository
import com.example.timewarp.data.repository.FakeCampsiteRepository
import com.example.timewarp.data.repository.FakeLotteryRepository
import com.example.timewarp.data.repository.FakeProfileRepository
import com.example.timewarp.data.repository.FakeRatingRepository
import com.example.timewarp.data.repository.FakeUserRepository
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.model.Rating
import com.example.timewarp.domain.model.Reservation
import com.example.timewarp.domain.model.ReservationState
import com.example.timewarp.domain.model.User
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.repository.RatingRepository
import com.example.timewarp.domain.repository.ReservationRepository
import com.example.timewarp.domain.repository.UserRepository
import com.example.timewarp.feature.campsite.details.CampsiteDetailsScreen
import com.example.timewarp.ui.theme.TimewarpTheme
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import junit.framework.TestCase
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AdminRemoveCampsiteTest {
    @get:
    Rule(order = 0) val hiltRule = HiltAndroidRule(this)

    @get:
    Rule(order = 1) val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var campsiteRepository: FakeCampsiteRepository

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var ratingRepository: RatingRepository

    @Inject
    lateinit var lotteryRepository: LotteryRepository

    @Inject
    lateinit var reservationRepository: ReservationRepository

    @Inject
    lateinit var profileRepository: ProfileRepository

    /*
    * This function signs in as admin and seeds users, a campsite, a lottery
    * , a rating and two reservations
    */
    @Before
    fun setUp() {
        hiltRule.inject()
        (userRepository as FakeUserRepository).clear()
        (ratingRepository as FakeRatingRepository).clear()
        (lotteryRepository as FakeLotteryRepository).clear()
        (profileRepository as FakeProfileRepository).clear()
        (profileRepository as FakeProfileRepository).addProfile(
            Profile(
                userId = "owner-1",
                firstName = "Uncle",
                lastName = "Grandpa"
            )
        )
        (authRepository as FakeAuthRepository).setCurrentUserId("admin-user")



        val users = userRepository as FakeUserRepository
        users.addUser(User(userId = "admin-user", userType = UserType.Admin))
        users.addUser(User(userId = "entrant-1", userType = UserType.Entrant))
        users.addUser(User(userId = "owner-1", userType = UserType.CampsiteOwner))

        campsiteRepository.clear()
        campsiteRepository.addCampsite(
            Campsite(
                campsiteId = "1",
                name = "Test Campsite",
                ownerUserId = "owner-1"
            )
        )

        runBlocking {
            lotteryRepository.createLottery(
                Lottery(
                    lotteryId = "lottery-1",
                    campsiteIds = listOf("1")
                )
            )
            ratingRepository.createRating(
                Rating(
                    ratingId = "rating-1",
                    campsiteId = "1",
                    userId = "entrant-1",
                    rating = 4,
                    review = "W spot to hangout"
                )
            )

            reservationRepository.createReservation(
                Reservation(
                    reservationId = "res-active",
                    reservationState = ReservationState.Waitlisted,
                    lotteryId = "lottery-1",
                    userId = "entrant-1",
                    campsiteId = "1"
                )
            )
            reservationRepository.createReservation(
                Reservation(
                    reservationId = "res-past",
                    reservationState = ReservationState.Canceled,
                    lotteryId = "lottery-1",
                    userId = "entrant-1",
                    campsiteId = "1"
                )
            )
        }
    }

    /*
    * This function will wait 5 seconds for the tag to appear
    */
    private fun waitFor_Tag(tag: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    /*
    * This function will open the campsite details screen for campsite 1 and then waits for
    * the rating
    */
    private fun openCampsiteDetails(): ActivityScenario<MainActivity> {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity {
            it.setContent {
                TimewarpTheme { CampsiteDetailsScreen(campsiteId = "1") }
            }
        }
        waitFor_Tag("details_name")
        return scenario
    }

    /*
    * This test will remove a campsite, its reservations, lottery and rating.
    */
    @Test
    fun admin_canRemove_Campsite() {
        val scenario = openCampsiteDetails()

        composeRule.onNodeWithTag("remove_campsite_button").performScrollTo().performClick()
        waitFor_Tag("confirm_remove_campsite")
        composeRule.onNodeWithTag("confirm_remove_campsite").performClick()

        composeRule.waitUntil(5_000) {
            runBlocking {
                campsiteRepository.getCampsite("1") == null
            }
        }
        runBlocking{
            TestCase.assertNull(reservationRepository.getReservation("res-active"))
            TestCase.assertNull(reservationRepository.getReservation("res-past"))
            TestCase.assertNull(lotteryRepository.getLottery("lottery-1"))
            TestCase.assertNull(ratingRepository.getRating("rating-1"))
        }
        scenario.close()
    }

    /*
    * This test will the cancel button that keeps the campsite and everything that it is
    * related to
    */
    @Test
    fun admin_cancel_KeepEverything() {
        val scenario = openCampsiteDetails()

        composeRule.onNodeWithTag("remove_campsite_button").performScrollTo().performClick()
        waitFor_Tag("confirm_remove_campsite")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.waitUntil(5_000) {
            runBlocking {
                composeRule.onAllNodesWithTag("confirm_remove_campsite")
                    .fetchSemanticsNodes().isEmpty()
            }
        }
        runBlocking{
            TestCase.assertNotNull(campsiteRepository.getCampsite("1"))
            TestCase.assertNotNull(reservationRepository.getReservation("res-active"))
            TestCase.assertNotNull(lotteryRepository.getLottery("lottery-1"))
            TestCase.assertNotNull(ratingRepository.getRating("rating-1"))
        }
        scenario.close()
    }

    /*
    * This test will check that entrant does not have the remove campsite button
    */
    @Test
    fun entrant_cannotSee_RemoveCampsite() {
        (authRepository as FakeAuthRepository).setCurrentUserId("entrant-1")
        val scenario = openCampsiteDetails()
        composeRule.onNodeWithTag("remove_campsite_button").assertDoesNotExist()
        composeRule.onNodeWithTag("remove_owner_button").assertDoesNotExist()
        scenario.close()
    }

    /*
    * This test will check that campsite owner does not have the remove campsite button
    */
    @Test
    fun owner_cannotSee_RemoveCampsite() {
        (authRepository as FakeAuthRepository).setCurrentUserId("owner-1")
        val scenario = openCampsiteDetails()
        composeRule.onNodeWithTag("remove_campsite_button").assertDoesNotExist()
        composeRule.onNodeWithTag("remove_owner_button").assertDoesNotExist()
        scenario.close()
    }

    @Test
    fun admin_canRemove_CampsiteOwner() {
        campsiteRepository.addCampsite(
            Campsite(
                campsiteId = "2",
                name = "Good Campsite",
                ownerUserId = "owner-1"
            )
        )
        val scenario = openCampsiteDetails()
        composeRule.onNodeWithTag("remove_owner_button").performScrollTo().performClick()
        waitFor_Tag("confirm_remove_owner")
        composeRule.onNodeWithTag("confirm_remove_owner").performClick()

        composeRule.waitUntil(5_000) {
            runBlocking {
                userRepository.getUser("owner-1") == null
            }
        }
        runBlocking {
            TestCase.assertNull(campsiteRepository.getCampsite("1"))
            TestCase.assertNull(campsiteRepository.getCampsite("2"))
            TestCase.assertNull(lotteryRepository.getLottery("lottery-1"))
            TestCase.assertNull(profileRepository.getProfile("owner-1"))
        }
        scenario.close()
    }

    @Test
    fun admin_canRemoveOwner_KeepEverything() {
        val scenario = openCampsiteDetails()
        composeRule.onNodeWithTag("remove_owner_button").performScrollTo().performClick()
        waitFor_Tag("confirm_remove_owner")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.waitUntil(5_000) {
            runBlocking {
                composeRule.onAllNodesWithTag("confirm_remove_owner")
                    .fetchSemanticsNodes().isEmpty()
            }
        }

        runBlocking {
            TestCase.assertNotNull(userRepository.getUser("owner-1"))
            TestCase.assertNotNull(profileRepository.getProfile("owner-1"))
            TestCase.assertNotNull(campsiteRepository.getCampsite("1"))
        }
        scenario.close()

    }
}