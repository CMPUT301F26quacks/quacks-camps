package com.example.quackapp

import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.quackapp.Controller.DeviceIdGetter
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Model.User
import com.example.quackapp.View.User.UserProfile
import com.example.quackapp.View.User.UserStart
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for profile management and device identification.
 *
 * Firebase operations are mocked to avoid modifying real user data.
 */
class UserProfileIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val user = User(
        deviceId = "entrant1",
        name = "Test User",
        email = "test@example.com",
        phoneNumber = "7805551234",
        notificationsEnabled = true,
        roles = listOf("ENTRANT"),
        profileImageUrl = "test-image"
    )

    @Before
    fun setUp() {

        mockkObject(DeviceIdGetter)
        mockkObject(UserRepository)

        every {
            DeviceIdGetter.getDeviceId(any(), any())
        } answers {
            firstArg<(String) -> Unit>()("entrant1")
        }

        every {
            UserRepository.getUser(any(), any(), any())
        } answers {
            secondArg<(User?) -> Unit>()(user)
        }

        every {
            UserRepository.updateUser(
                any(), any(), any(), any(),
                any(), any(), any(), any()
            )
        } answers {
            arg<() -> Unit>(6).invoke()
        }

        every {
            UserRepository.deleteUser(any(), any(), any())
        } answers {
            secondArg<() -> Unit>().invoke()
        }

        every {
            UserRepository.removeProfilePic(any(), any(), any())
        } answers {
            secondArg<() -> Unit>().invoke()
        }
    }

    @After
    fun tearDown() {
        unmockkObject(DeviceIdGetter, UserRepository)
    }

    private fun displayProfile() {

        composeRule.setContent {

            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = "profile"
            ) {

                composable("profile") {
                    UserProfile(
                        navController = navController,
                        isEditing = true
                    )
                }

                composable("UserStart") {
                    Text("Registration Screen")
                }
            }
        }
    }

    /**
     * US 01.07.03 and US 01.10.01:
     * Update personal information and opt out of notifications.
     */
    @Test
    fun updateProfileAndDisableNotifications() {

        displayProfile()

        composeRule.onNodeWithTag("profileName")
            .performScrollTo()
            .performTextReplacement("Updated User")

        composeRule.onNodeWithTag("notificationSwitch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
            .assertIsOff()

        composeRule.onNodeWithText("Save Changes")
            .performScrollTo()
            .performClick()

        composeRule.runOnIdle {

            verify(exactly = 1) {
                UserRepository.updateUser(
                    "entrant1",
                    "Updated User",
                    "test@example.com",
                    "7805551234",
                    false,
                    "test-image",
                    any(),
                    any()
                )
            }
        }
    }

    /**
     * US 01.08.01: Delete the current user's profile.
     */
    @Test
    fun deleteProfile() {

        displayProfile()

        composeRule.onNodeWithText("Delete Profile")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Registration Screen")
            .assertIsDisplayed()

        verify(exactly = 1) {
            UserRepository.deleteUser(
                "entrant1", any(), any()
            )
        }
    }

    /**
     * US 01.08.02: Remove an existing profile picture.
     */
    @Test
    fun removeProfilePicture() {

        displayProfile()

        composeRule.onNodeWithText("Remove Profile Picture")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithContentDescription(
            "Default profile picture"
        ).performScrollTo()
            .assertIsDisplayed()

        verify(exactly = 1) {
            UserRepository.removeProfilePic(
                "entrant1", any(), any()
            )
        }
    }

    /**
     * US 01.11.01: View the app policy and guidelines.
     */
    @Test
    fun viewAppPolicy() {

        displayProfile()

        composeRule.onNodeWithTag("policyContent")
            .assertDoesNotExist()

        composeRule.onNodeWithText(
            "View App Policy and Guidelines"
        ).performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("policyContent")
            .performScrollTo()
            .assertIsDisplayed()
    }

    /**
     * US 01.09.01: A registered device automatically signs in.
     */
    @Test
    fun registeredDeviceAutomaticallySignsIn() {

        composeRule.setContent {

            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = "UserStart"
            ) {

                composable("UserStart") {
                    UserStart(navController)
                }

                composable("EntrantHome") {
                    Text("Signed In Successfully")
                }
            }
        }

        composeRule.onNodeWithText("Signed In Successfully")
            .assertIsDisplayed()

        verify(exactly = 1) {
            UserRepository.getUser(
                "entrant1", any(), any()
            )
        }
    }
}