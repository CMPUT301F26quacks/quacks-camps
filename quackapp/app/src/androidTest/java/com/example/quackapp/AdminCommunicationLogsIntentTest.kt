package com.example.quackapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quackapp.Model.AppNotification
import com.example.quackapp.Model.NotificationType
import com.example.quackapp.Model.Chat
import com.example.quackapp.View.Admin.AdminHomeContent
import com.example.quackapp.View.Admin.NotificationLogCard
import com.example.quackapp.View.Admin.ChatLogCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.example.quackapp.Model.Message
import com.example.quackapp.View.Admin.MessageLogCard
import androidx.compose.ui.test.hasSetTextAction

/**
 * Intent tests for administrator communication logs.
 *
 * Supports US 03.08.01 and US 03.12.01.
 */
class AdminCommunicationLogsIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val userNames = mapOf(
        "owner1" to "Test Owner",
        "entrant1" to "Test Entrant"
    )

    @Test
    fun adminCanSelectNotificationLogs() {

        var opened = false

        composeRule.setContent {

            AdminHomeContent(
                campCount = 1,
                userCount = 2,
                onAllNotifications = { opened = true },
                onSwitchProfile = {}
            )
        }

        composeRule.onNodeWithText("All Notifications")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeRule.runOnIdle {
            assertTrue(opened)
        }
    }

    @Test
    fun adminCanSelectMessageLogs() {

        var opened = false

        composeRule.setContent {

            AdminHomeContent(
                campCount = 1,
                userCount = 2,
                onManageMessages = { opened = true },
                onSwitchProfile = {}
            )
        }

        composeRule.onNodeWithText("Manage Messages")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeRule.runOnIdle {
            assertTrue(opened)
        }
    }

    @Test
    fun notificationLogDisplaysCorrectDetails() {

        val notification = AppNotification(
            senderDeviceId = "owner1",
            recipientDeviceId = "entrant1",
            title = "Lottery Reminder",
            message = "The lottery closes tomorrow",
            type = NotificationType.GENERAL,
            relatedCampsiteId = "camp1"
        )

        composeRule.setContent {

            NotificationLogCard(
                notification = notification,
                userNames = userNames,
                campsiteNames = mapOf(
                    "camp1" to "Test Campsite"
                )
            )
        }

        composeRule.onNodeWithText("Lottery Reminder")
            .assertIsDisplayed()

        composeRule.onNodeWithText("From: Test Owner")
            .assertIsDisplayed()

        composeRule.onNodeWithText("To: Test Entrant")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Campsite: Test Campsite")
            .assertIsDisplayed()

        composeRule.onNodeWithText("The lottery closes tomorrow")
            .assertIsDisplayed()
    }

    @Test
    fun systemNotificationDisplaysCorrectSender() {

        val notification = AppNotification(
            recipientDeviceId = "entrant1",
            title = "Lottery Result",
            message = "You won the lottery",
            type = NotificationType.LOTTERY_WIN
        )

        composeRule.setContent {

            NotificationLogCard(
                notification = notification,
                userNames = userNames,
                campsiteNames = emptyMap()
            )
        }

        composeRule.onNodeWithText("From: System")
            .assertIsDisplayed()
    }

    @Test
    fun chatLogDisplaysParticipantsAndMessage() {

        val chat = Chat(
            chatId = "chat1",
            ownerId = "owner1",
            entrantId = "entrant1",
            lastMessage = "When can we check in?"
        )

        composeRule.setContent {

            ChatLogCard(
                chat = chat,
                userNames = userNames,
                onClick = {}
            )
        }

        composeRule.onNodeWithText("Owner: Test Owner")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Entrant: Test Entrant")
            .assertIsDisplayed()

        composeRule.onNodeWithText("When can we check in?")
            .assertIsDisplayed()
    }

    @Test
    fun adminCanSelectConversation() {

        var selectedChatId: String? = null

        val chat = Chat(
            chatId = "chat1",
            ownerId = "owner1",
            entrantId = "entrant1"
        )

        composeRule.setContent {

            ChatLogCard(
                chat = chat,
                userNames = userNames,
                onClick = {
                    selectedChatId = chat.chatId
                }
            )
        }

        composeRule.onNodeWithTag("chatLogCard")
            .performClick()

        composeRule.runOnIdle {
            assertEquals("chat1", selectedChatId)
        }
    }

    /**
     * US 03.12.01: Admin can review message content
     * and the users involved.
     */
    @Test
    fun adminMessageLogDisplaysCorrectDetails() {

        val message = Message(
            messageId = "message1",
            chatId = "chat1",
            senderId = "owner1",
            recipientId = "entrant1",
            message = "Check-in starts at 2 PM"
        )

        composeRule.setContent {
            MessageLogCard(
                message = message,
                userNames = userNames
            )
        }

        composeRule.onNodeWithText("From: Test Owner")
            .assertIsDisplayed()

        composeRule.onNodeWithText("To: Test Entrant")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Check-in starts at 2 PM")
            .assertIsDisplayed()
    }

    @Test
    fun adminMessageLogCardIsReadOnly() {

        val message = Message(
            senderId = "entrant1",
            recipientId = "owner1",
            message = "Thank you!"
        )

        composeRule.setContent {
            MessageLogCard(
                message = message,
                userNames = userNames
            )
        }

        composeRule.onNodeWithText("Thank you!")
            .assertIsDisplayed()

        composeRule.onNode(hasSetTextAction())
            .assertDoesNotExist()
    }
}