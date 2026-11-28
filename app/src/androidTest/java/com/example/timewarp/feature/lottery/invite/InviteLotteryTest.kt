package com.example.timewarp.feature.lottery.invite

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.timewarp.data.repository.FakeReservationRepository
import com.example.timewarp.data.repository.FakeUserRepository
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.Period
import com.example.timewarp.domain.model.Profile
import com.example.timewarp.domain.model.User
import com.example.timewarp.domain.model.UserType
import com.example.timewarp.domain.repository.AuthRepository
import com.example.timewarp.domain.repository.CampsiteRepository
import com.example.timewarp.domain.repository.LotteryRepository
import com.example.timewarp.domain.repository.ProfileRepository
import com.example.timewarp.domain.repository.ReservationRepository
import com.example.timewarp.domain.repository.UserRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class InviteLotteryTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var campsiteRepository: CampsiteRepository

    @Inject
    lateinit var lotteryRepository: LotteryRepository

    @Inject
    lateinit var profileRepository: ProfileRepository

    @Inject
    lateinit var reservationRepository: ReservationRepository

    private val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()).toInt()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun setUp() {
        hiltRule.inject()

        (authRepository as FakeAuthRepository).setCurrentUserId(OWNER_ID)
        (userRepository as FakeUserRepository).apply {
            clear()
            addUser(User(userId = OWNER_ID, userType = UserType.CampsiteOwner))
            addUser(User(userId = OTHER_OWNER_ID, userType = UserType.CampsiteOwner))
            addUser(User(userId = ADMIN_ID, userType = UserType.Admin))
            addUser(User(userId = ENTRANT_ID, userType = UserType.Entrant))
        }
        (profileRepository as FakeProfileRepository).apply {
            clear()
            addProfile(Profile(userId = OWNER_ID, firstName = "Morgan", lastName = "Owner"))
            addProfile(Profile(userId = OTHER_OWNER_ID, firstName = "Jordan", lastName = "Owner"))
            addProfile(Profile(userId = ADMIN_ID, firstName = "Avery", lastName = "Admin"))
            addProfile(Profile(userId = ENTRANT_ID, firstName = "Riley", lastName = "Entrant"))
        }
        (campsiteRepository as FakeCampsiteRepository).apply {
            clear()
            addCampsite(
                Campsite(
                    campsiteId = CAMPSITE_ID,
                    ownerUserId = OWNER_ID,
                    name = "Crimson Lake",
                )
            )
        }
        (lotteryRepository as FakeLotteryRepository).apply {
            clear()
            addLottery(
                Lottery(
                    lotteryId = LOTTERY_ID,
                    registrationPeriod = Period(start = today, end = today + 2),
                    bookingPeriod = Period(start = today + 4, end = today + 6),
                    campsiteIds = listOf(CAMPSITE_ID),
                    editorIds = listOf(OTHER_OWNER_ID),
                )
            )
        }
        (reservationRepository as FakeReservationRepository).clear()
    }

    @Test
    fun inviteScreen_listsOtherOwnersAndAdminsButNotSelfOrEntrants() {
        openInviteScreen()

        composeRule.onNodeWithText("Jordan Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Avery Admin").assertIsDisplayed()
        composeRule.onNodeWithText("Campsite owner").assertIsDisplayed()
        composeRule.onNodeWithTag("lottery_editor_card_$OWNER_ID").assertDoesNotExist()
        composeRule.onNodeWithTag("lottery_editor_card_$ENTRANT_ID").assertDoesNotExist()
    }

    @Test
    fun inviteScreen_grantsAndRevokesEditorPrivileges() {
        openInviteScreen()

        composeRule.onNodeWithTag("grant_editor_$ADMIN_ID").performClick()
        waitForTag("revoke_editor_$ADMIN_ID")
        composeRule.waitUntil(5_000) {
            runBlocking { ADMIN_ID in lotteryRepository.getLottery(LOTTERY_ID)!!.editorIds }
        }

        composeRule.onNodeWithTag("revoke_editor_$OTHER_OWNER_ID").performClick()
        waitForTag("grant_editor_$OTHER_OWNER_ID")
        composeRule.waitUntil(5_000) {
            runBlocking { OTHER_OWNER_ID !in lotteryRepository.getLottery(LOTTERY_ID)!!.editorIds }
        }
    }

    @Test
    fun lotteryDetails_showsInviteOptionOnlyToCampsiteOwners() {
        (authRepository as FakeAuthRepository).setCurrentUserId(ADMIN_ID)
        openLotteryDetails()

        composeRule.onNodeWithText("Invite editors").assertDoesNotExist()
    }

    private fun openInviteScreen() {
        openLotteryDetails()
        composeRule.onNodeWithTag("lottery_invite_editors").performScrollTo().performClick()
        waitForText("Jordan Owner")
        waitForText("Avery Admin")
    }

    private fun openLotteryDetails() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForText("Crimson Lake")
        composeRule.onNodeWithText("Crimson Lake").performClick()
        waitForTag("lottery_card_$LOTTERY_ID")
        composeRule.onNodeWithTag("lottery_card_$LOTTERY_ID")
            .performScrollTo()
            .performClick()
        waitForText("PITCH/LOTTERY/DETAILS")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @After
    fun tearDown() {
        if (::scenario.isInitialized) scenario.close()
    }

    private companion object {
        const val OWNER_ID = "lottery-owner"
        const val OTHER_OWNER_ID = "other-owner"
        const val ADMIN_ID = "lottery-admin"
        const val ENTRANT_ID = "lottery-entrant"
        const val CAMPSITE_ID = "lottery-campsite"
        const val LOTTERY_ID = "invite-lottery"
    }
}
