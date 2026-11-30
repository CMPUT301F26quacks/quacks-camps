package com.example.quackapp

import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.quackapp.Controller.ChatRepository
import com.example.quackapp.Controller.DeviceIdGetter
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Controller.OwnerCampDetailsController
import com.example.quackapp.Model.Chat
import com.example.quackapp.Model.User
import com.example.quackapp.View.Entrant.OwnerSection
import com.example.quackapp.View.Owner.OwnerNotificationDialog
import io.mockk.*
import org.junit.Rule
import org.junit.Test

/**
 * Tests initiating conversations and composing
 * waitlist announcements.
 */
class CommunicationActionsIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * US 02.10.01: Owner composes and sends an announcement.
     */
    @Test
    fun ownerSendsWaitlistAnnouncement() {

        val controller =
            mockk<OwnerCampDetailsController>(relaxed = true)

        every {
            controller.notificationSentCount
        } returns null

        every {
            controller.notificationSending
        } returns false

        every {
            controller.notificationError
        } returns null

        composeRule.setContent {

            OwnerNotificationDialog(
                viewModel = controller,
                entrantCount = 2,
                onDismiss = {}
            )
        }

        composeRule.onNodeWithTag("sendNotificationButton")
            .assertIsNotEnabled()

        composeRule.onNodeWithTag("notificationTitle")
            .performTextInput("Reminder")

        composeRule.onNodeWithTag("notificationMessage")
            .performTextInput("Lottery closes tomorrow")

        composeRule.onNodeWithTag("sendNotificationButton")
            .assertIsEnabled()
            .performClick()

        verify(exactly = 1) {
            controller.sendWaitlistNotification(
                "Reminder",
                "Lottery closes tomorrow"
            )
        }
    }

    /**
     * US 01.14.01: Entrant initiates a conversation
     * with a campsite owner.
     */
    @Test
    fun entrantOpensOwnerConversation() {

        mockkObject(DeviceIdGetter)
        mockkObject(UserRepository)
        mockkObject(ChatRepository)

        try {

            every {
                DeviceIdGetter.getDeviceId(any(), any())
            } answers {
                firstArg<(String) -> Unit>()("entrant1")
            }

            every {
                UserRepository.getUser(any(), any(), any())
            } answers {
                secondArg<(User?) -> Unit>()(
                    User(
                        deviceId = "owner1",
                        name = "Test Owner"
                    )
                )
            }

            every {
                ChatRepository.getOrCreateChat(
                    any(), any(), any(), any(), any()
                )
            } answers {
                arg<(Chat) -> Unit>(3)(
                    Chat(
                        chatId = "chat1",
                        entrantId = "entrant1",
                        ownerId = "owner1"
                    )
                )
            }

            composeRule.setContent {

                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "campsite"
                ) {

                    composable("campsite") {

                        OwnerSection(
                            ownerId = "owner1",
                            navController = navController
                        )
                    }

                    composable("chat/chat1") {
                        Text("Conversation Opened")
                    }
                }
            }

            composeRule.onNodeWithTag("messageOwnerButton")
                .performClick()

            composeRule.onNodeWithText("Conversation Opened")
                .assertIsDisplayed()

            verify(exactly = 1) {
                ChatRepository.getOrCreateChat(
                    "entrant1",
                    "owner1",
                    "entrant1",
                    any(),
                    any()
                )
            }

        } finally {

            unmockkObject(
                DeviceIdGetter,
                UserRepository,
                ChatRepository
            )
        }
    }
}