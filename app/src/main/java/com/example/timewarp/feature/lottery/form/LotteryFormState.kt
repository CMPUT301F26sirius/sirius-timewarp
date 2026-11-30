package com.example.timewarp.feature.lottery.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.timewarp.domain.model.Campsite
import com.example.timewarp.domain.model.Lottery
import com.example.timewarp.domain.model.Period
import kotlin.collections.plus

/*
 * Responsible for holding values typed into the lottery form. Also checks
 * for form validity
 */

/**
 * Which step of the lottery form is currently showing
 */
enum class LotteryFormStep {Campsites, Details}

/**
 * Responsible for the lottery form's values. Each value is Compose state, so the form
 * redraws whenever one changes.
 *
 * @property step Which step of the form is showing
 * @property selectedCampsites Campsites chosen for the lottery
 * @property winnerCount How many people win, or null if the field is empty or invalid
 * @property waitlistCount How many people can be on the waitlist, or null if empty or invalid
 * @property registrationPeriod Dates users can enter the lottery, or null if not picked
 * @property bookingPeriod Dates winners can book, or null if not picked
 */
class LotteryFormState {

    var step by mutableStateOf(LotteryFormStep.Campsites)
    var selectedCampsites by mutableStateOf<List<Campsite>>(emptyList())

    var winnerCount by mutableStateOf<Int?>(Lottery().winnerCount)
    var waitlistCount by mutableStateOf<Int?>(Lottery().waitlistCapacity)

    var registrationPeriod by mutableStateOf<Period?>(null)
    var bookingPeriod by mutableStateOf<Period?>(null)

    val isValid: Boolean
        get() = selectedCampsites.isNotEmpty() &&
                (winnerCount ?:0) >= 1 &&
                (waitlistCount ?: -1) >= 0 &&
                registrationPeriod != null &&
                bookingPeriod != null

    /**
     * Adds the campsite if it isn't chosen yet, or removes it if it is.
     *
     * @param campsite The campsite that was tapped
     */
    fun toggleCampsite(campsite: Campsite) {
        selectedCampsites =
            if (campsite in selectedCampsites) {
                selectedCampsites - campsite
            } else {
                selectedCampsites + campsite
            }
    }

    /**
     * Updates the winner count from the text field.
     *
     * @param text What the user typed; anything that isn't a whole number becomes null
     */
    fun onWinnerCountChange(text: String) {
        winnerCount = text.toIntOrNull()
    }

    /**
     * Updates the waitlist capacity from the text field.
     *
     * @param text What the user typed; anything that isn't a whole number becomes null
     */
    fun onWaitListCountChange(text: String) {
        waitlistCount = text.toIntOrNull()
    }

    /**
     * Updates the registration period after dates are picked.
     *
     * @param period The picked dates, or null to clear them
     */
    fun onRegistrationPeriodChange(period: Period?) {
        registrationPeriod = period
    }

    /**
     * Updates the booking period after dates are picked.
     *
     * @param period The picked dates, or null to clear them
     */
    fun onBookingPeriodChange(period: Period?) {
        bookingPeriod = period
    }

    /**
     * Fills the form with an existing lottery's values, used when editing.
     *
     * @param lottery The lottery being edited
     * @param ownedCampsites Campsites the user can choose; the lottery's ones are ticked
     */
    fun fillExistingFields(lottery: Lottery, ownedCampsites: List<Campsite>) {
        selectedCampsites = ownedCampsites.filter { it.campsiteId in lottery.campsiteIds }

        winnerCount = lottery.winnerCount
        waitlistCount = lottery.waitlistCapacity
        registrationPeriod = lottery.registrationPeriod
        bookingPeriod = lottery.bookingPeriod

    }
}