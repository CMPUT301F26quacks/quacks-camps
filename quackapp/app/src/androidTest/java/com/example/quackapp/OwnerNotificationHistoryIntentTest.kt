package com.example.quackapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quackapp.Controller.SentAnnouncement
import com.example.quackapp.Model.AppNotification
import com.example.quackapp.Model.NotificationType
import com.example.quackapp.View.Owner.AnnouncementCard
import org.junit.Rule
import org.junit.Test

/**
 * Tests the owner's previously sent notification cards.
 *
 * Supports US 02.10.02.
 */
class OwnerNotificationHistoryIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val announcement = SentAnnouncement(
        notification = AppNotification(
            senderDeviceId = "owner1",
            recipientDeviceId = "entrant1",
            title = "Lottery Reminder",
            message = "The lottery closes tomorrow",
            type = NotificationType.GENERAL,
            relatedCampsiteId = "camp1",
            announcementId = "announcement1"
        ),
        recipientIds = listOf("entrant1", "entrant2")
    )

    @Test
    fun announcementDisplaysCorrectDetails() {

        composeRule.setContent {
            AnnouncementCard(
                announcement = announcement,
                campsiteName = "Test Campsite"
            )
        }

        composeRule.onNodeWithText("Lottery Reminder")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Test Campsite")
            .assertIsDisplayed()

        composeRule.onNodeWithText("The lottery closes tomorrow")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Sent to 2 entrants")
            .assertIsDisplayed()
    }

    @Test
    fun ownerCanExpandAndHideRecipients() {

        composeRule.setContent {
            AnnouncementCard(
                announcement = announcement,
                campsiteName = "Test Campsite"
            )
        }

        composeRule.onNodeWithText("entrant1")
            .assertDoesNotExist()

        composeRule.onNodeWithTag("viewRecipients")
            .performClick()

        composeRule.onNodeWithText("entrant1")
            .assertIsDisplayed()

        composeRule.onNodeWithText("entrant2")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("viewRecipients")
            .performClick()

        composeRule.onNodeWithText("entrant1")
            .assertDoesNotExist()

        composeRule.onNodeWithText("entrant2")
            .assertDoesNotExist()
    }

    @Test
    fun missingCampsiteNameFallsBackToId() {

        composeRule.setContent {
            AnnouncementCard(
                announcement = announcement,
                campsiteName = null
            )
        }

        composeRule.onNodeWithText("camp1")
            .assertIsDisplayed()
    }
}