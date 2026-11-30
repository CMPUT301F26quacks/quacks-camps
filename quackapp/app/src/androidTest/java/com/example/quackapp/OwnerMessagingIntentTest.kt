package com.example.quackapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quackapp.Model.Reservation
import com.example.quackapp.Model.ReservationStatus
import com.example.quackapp.View.Owner.OwnerReservationCard
import com.example.quackapp.View.Owner.OwnerReservationsList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for owner-initiated messaging.
 *
 * Supports US 02.12.01.
 */
class OwnerMessagingIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val reservation = Reservation(
        id = "reservation1",
        campsiteId = "camp1",
        campsiteName = "Test Campsite",
        entrantDeviceId = "entrant1",
        entrantName = "Test Entrant",
        status = ReservationStatus.CONFIRMED
    )

    @Test
    fun messageButtonDisplayedForConfirmedReservation() {

        composeRule.setContent {

            OwnerReservationCard(
                reservation = reservation,
                onMessageClick = {}
            )
        }

        composeRule.onNodeWithTag("messageEntrantButton")
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    @Test
    fun correctEntrantSelectedForMessaging() {

        var selectedReservation: Reservation? = null

        composeRule.setContent {

            OwnerReservationsList(
                reservations = listOf(reservation),
                emptyMessage = "No Active Reservations",
                onMessageClick = {
                    selectedReservation = it
                }
            )
        }

        composeRule.onNodeWithTag("messageEntrantButton")
            .performClick()

        composeRule.runOnIdle {

            assertEquals(
                "entrant1",
                selectedReservation?.entrantDeviceId
            )
        }
    }

    @Test
    fun messageButtonHiddenForCancelledReservation() {

        composeRule.setContent {

            OwnerReservationCard(
                reservation = reservation.copy(
                    status = ReservationStatus.CANCELLED
                ),
                onMessageClick = {}
            )
        }

        composeRule.onNodeWithTag("messageEntrantButton")
            .assertDoesNotExist()
    }

    @Test
    fun messageButtonDisabledWhileOpeningChat() {

        composeRule.setContent {

            OwnerReservationCard(
                reservation = reservation,
                isOpeningChat = true,
                onMessageClick = {}
            )
        }

        composeRule.onNodeWithTag("messageEntrantButton")
            .assertIsNotEnabled()

        composeRule.onNodeWithText("Opening conversation...")
            .assertIsDisplayed()
    }
}