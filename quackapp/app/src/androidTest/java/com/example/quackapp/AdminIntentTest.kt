package com.example.quackapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.Lottery
import com.example.quackapp.Model.Review
import com.example.quackapp.Model.User
import com.example.quackapp.View.Admin.AdminCampsiteReviewsContent
import com.example.quackapp.View.Admin.AdminCampsitesContent
import com.example.quackapp.View.Admin.AdminHomeContent
import com.example.quackapp.View.Admin.AdminImageGalleryContent
import com.example.quackapp.View.Admin.AdminLotteriesContent
import com.example.quackapp.View.Admin.AdminProfilesContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent (UI) tests for the admin screens.
 *
 * Composables are given fake data, so tests check the UI flow without reading or writing to the real Firestore database.
 *
 * Covers US 03.06.01, 03.09.01, 03.10.01 and 03.11.01.
 */
class AdminIntentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tunnelMountain = Campsite(
        campId = "camp-banff-1", name = "Tunnel Mountain", location = "Banff, AB",
        price = 65, capacity = 8, optionalPromoImage = "https://example.com/tunnel.jpg"
    )
    private val whistlers = Campsite(
        campId = "camp-jasper-1", name = "Whistlers", location = "Jasper, AB",
        price = 48, capacity = 6, optionalPromoImage = "https://example.com/whistlers.jpg"
    )
    private val noImageCamp = Campsite(
        campId = "camp-hinton-1", name = "Hinton Hideaway", location = "Hinton, AB",
        price = 30, capacity = 4, optionalPromoImage = ""
    )

    @Test
    fun adminHomeShowsStatsAndOpensImageGallery() {
        var opened = ""
        composeRule.setContent {
            AdminHomeContent(
                campCount = 3,
                userCount = 12,
                onManageCampsites = { opened = "campsites" },
                onManageMedia = { opened = "media" },
                onSwitchProfile = {}
            )
        }
        composeRule.onNodeWithText("System Stats Overview").assertIsDisplayed()
        composeRule.onNodeWithText("3 Camps", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("12 Users", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Manage Uploaded Media").assertIsEnabled().performClick()
        assertEquals("media", opened)
        composeRule.onNodeWithText("Manage Campsites").performClick()
        assertEquals("campsites", opened)
    }

    @Test
    fun adminHomeToolsWithoutScreensAreDisabled() {
        composeRule.setContent {
            AdminHomeContent(campCount = 0, userCount = 0, onSwitchProfile = {})
        }
        composeRule.onNodeWithText("Manage Messages").assertIsNotEnabled()
        composeRule.onNodeWithText("All Notifications").assertIsNotEnabled()
    }

    /** US 03.11.01: admin switches to an entrant profile. */
    @Test
    fun switchProfileToEntrant() {
        var route = ""
        composeRule.setContent {
            AdminHomeContent(campCount = 0, userCount = 0, onSwitchProfile = { route = it })
        }
        composeRule.onNodeWithText("Switch Profile").performClick()
        composeRule.onNodeWithText("Entrant").performClick()
        assertEquals("EntrantHome", route)
    }

    /** US 03.11.01: admin switches to a campsite owner profile. */
    @Test
    fun switchProfileToCampsiteOwner() {
        var route = ""
        composeRule.setContent {
            AdminHomeContent(campCount = 0, userCount = 0, onSwitchProfile = { route = it })
        }
        composeRule.onNodeWithText("Switch Profile").performClick()
        composeRule.onNodeWithText("Campsite Owner").performClick()
        assertEquals("OwnerHome", route)
    }

    /** US 03.06.01: browse images, open one, delete it, and it disappears from the gallery. */
    @Test
    fun galleryBrowseOpenAndDeleteImage() {
        composeRule.setContent {
            var camps by remember { mutableStateOf(listOf(tunnelMountain, whistlers, noImageCamp)) }
            AdminImageGalleryContent(
                campsites = camps,
                onDeleteImage = { deleted ->
                    camps = camps.map { if (it.campId == deleted.campId) noImage(it) else it }
                }
            )
        }
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
        composeRule.onNodeWithText("Whistlers").assertIsDisplayed()
        composeRule.onNodeWithText("Hinton Hideaway").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Image of Tunnel Mountain").performClick()
        composeRule.onNodeWithContentDescription("Full image of Tunnel Mountain").assertIsDisplayed()
        composeRule.onNodeWithText("Delete image").performClick()
        composeRule.onNodeWithTag("confirmDeleteImage").performClick()

        composeRule.onNodeWithText("Image Gallery").assertIsDisplayed()
        composeRule.onNodeWithText("Tunnel Mountain").assertDoesNotExist()
        composeRule.onNodeWithText("Whistlers").assertIsDisplayed()
    }

    /** US 03.06.01: cancelling the confirmation keeps the image. */
    @Test
    fun galleryCancelDeleteKeepsImage() {
        var deleted: Campsite? = null
        composeRule.setContent {
            AdminImageGalleryContent(campsites = listOf(whistlers), onDeleteImage = { deleted = it })
        }
        composeRule.onNodeWithContentDescription("Image of Whistlers").performClick()
        composeRule.onNodeWithText("Delete image").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, deleted)
        composeRule.onNodeWithContentDescription("Full image of Whistlers").assertIsDisplayed()
    }

    @Test
    fun gallerySearchFiltersByName() {
        composeRule.setContent {
            AdminImageGalleryContent(campsites = listOf(tunnelMountain, whistlers), onDeleteImage = {})
        }
        composeRule.onNodeWithTag("gallerySearch").performTextInput("whist")
        composeRule.onNodeWithText("Whistlers").assertIsDisplayed()
        composeRule.onNodeWithText("Tunnel Mountain").assertDoesNotExist()
    }

    /** US 03.06.01: search also works with the location, and clearing it shows everything again */
    @Test
    fun gallerySearchByLocationThenClear() {
        composeRule.setContent {
            AdminImageGalleryContent(campsites = listOf(tunnelMountain, whistlers), onDeleteImage = {})
        }
        composeRule.onNodeWithTag("gallerySearch").performTextInput("banff")
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
        composeRule.onNodeWithText("Whistlers").assertDoesNotExist()

        composeRule.onNodeWithTag("gallerySearch").performTextClearance()
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
        composeRule.onNodeWithText("Whistlers").assertIsDisplayed()
    }

    /** searching for something that isnt there says no images match instead of no images at all */
    @Test
    fun gallerySearchNoMatchMessage() {
        composeRule.setContent {
            AdminImageGalleryContent(campsites = listOf(tunnelMountain, whistlers), onDeleteImage = {})
        }
        composeRule.onNodeWithTag("gallerySearch").performTextInput("zzz")
        composeRule.onNodeWithText("No images match \"zzz\"").assertIsDisplayed()
        composeRule.onNodeWithText("No uploaded images yet").assertDoesNotExist()
        composeRule.onNodeWithText("Tunnel Mountain").assertDoesNotExist()
    }


    @Test
    fun galleryEmptyWhenNoImagesUploaded() {
        composeRule.setContent {
            AdminImageGalleryContent(campsites = listOf(noImageCamp), onDeleteImage = {})
        }
        composeRule.onNodeWithText("No uploaded images yet").assertIsDisplayed()
    }

    @Test
    fun manageCampsitesOpensCampsite() {
        var clicked: Campsite? = null
        composeRule.setContent {
            AdminCampsitesContent(campsites = listOf(tunnelMountain, whistlers), onCampsiteClick = { clicked = it })
        }
        composeRule.onNodeWithText("Whistlers").performClick()
        assertEquals("camp-jasper-1", clicked?.campId)
    }

    @Test
    fun manageCampsitesDeleteCampsite() {   //test whether campsite was deleted
        composeRule.setContent {
            var camps by remember { mutableStateOf(listOf(tunnelMountain)) }
            AdminCampsitesContent(
                campsites = camps,
                onCampsiteClick = {},
                onDeleteCampsite = { deleted ->
                    camps = camps.filterNot { it.campId == deleted.campId }
                }
            )
        }
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove campsite").performClick()
        composeRule.onNodeWithText("Delete campsite?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDelete").performClick()
        composeRule.onNodeWithText("Tunnel Mountain").assertDoesNotExist()
    }

    @Test
    fun manageCampsitesCancelDeleteKeepsCampsite() {
        var deleted: Campsite? = null
        composeRule.setContent {
            AdminCampsitesContent(
                campsites = listOf(tunnelMountain),
                onCampsiteClick = {},
                onDeleteCampsite = { deleted = it }
            )
        }
        composeRule.onNodeWithContentDescription("Remove campsite").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, deleted)
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
    }


    /** US 03.04.01: searching manage campsites for a name that doesnt exist shows the empty message */
    @Test
    fun manageCampsitesSearchNoMatch() {
        composeRule.setContent {
            AdminCampsitesContent(campsites = listOf(tunnelMountain, whistlers), onCampsiteClick = {})
        }
        // search bar doesnt have a tag so just find the text field
        composeRule.onNode(hasSetTextAction()).performTextInput("zzz")
        composeRule.onNodeWithText("No campsites found").assertIsDisplayed()
        composeRule.onNodeWithText("Tunnel Mountain").assertDoesNotExist()
        composeRule.onNodeWithText("Whistlers").assertDoesNotExist()
    }

    /** US 03.09.01: remove an abusive rating. */
    @Test
    fun removeRatingFromReview() {
        composeRule.setContent {
            var reviews by remember { mutableStateOf(sampleReviews()) }
            AdminCampsiteReviewsContent(
                campsiteName = "Tunnel Mountain",
                reviews = reviews,
                onRemoveRating = { r -> reviews = reviews.filterNot { it.reviewID == r.reviewID } },
                onRemoveReview = {}
            )
        }
        composeRule.onNodeWithText("★ 1.0").assertIsDisplayed()

        // second review (rating only, no text) has a single "Remove rating" button
        composeRule.onNodeWithText("★ 5.0").assertIsDisplayed()
        composeRule.onAllNodesWithText("Remove rating")[0].performClick()
        composeRule.onNodeWithText("These actions can't be undone!").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemove").performClick()

        composeRule.onNodeWithText("★ 1.0").assertDoesNotExist()
        composeRule.onNodeWithText("★ 5.0").assertIsDisplayed()
    }

    /** US 03.10.01: remove written review text but keep the rating. */
    @Test
    fun removeReviewTextKeepsRating() {
        composeRule.setContent {
            var reviews by remember { mutableStateOf(sampleReviews()) }
            AdminCampsiteReviewsContent(
                campsiteName = "Tunnel Mountain",
                reviews = reviews,
                onRemoveRating = {},
                onRemoveReview = { r ->
                    reviews = reviews.map { if (it.reviewID == r.reviewID) Review(it.rating, "", it.reviewID, it.campsiteID, it.entrantID) else it }
                }
            )
        }
        composeRule.onNodeWithText("Worst campsite ever, owner is a scam!!!").assertIsDisplayed()
        composeRule.onNodeWithText("Remove review").performClick()
        composeRule.onNodeWithTag("confirmRemove").performClick()

        composeRule.onNodeWithText("Worst campsite ever, owner is a scam!!!").assertDoesNotExist()
        composeRule.onNodeWithText("★ 1.0").assertIsDisplayed()
    }

    @Test
    fun reviewsEmptyState() {
        composeRule.setContent {
            AdminCampsiteReviewsContent(campsiteName = "Whistlers", reviews = emptyList(), onRemoveRating = {}, onRemoveReview = {})
        }
        composeRule.onNodeWithText("No ratings or reviews yet").assertIsDisplayed()
    }

    private fun sampleReviews() = listOf(
        Review(1F, "Worst campsite ever, owner is a scam!!!", "rev-1", "camp-banff-1", "entrant-aaaa1111"),
        Review(5F, "", "rev-2", "camp-banff-1", "entrant-bbbb2222")
    )

    private fun noImage(c: Campsite) = Campsite(
        campId = c.campId, name = c.name, location = c.location, price = c.price,
        capacity = c.capacity, optionalPromoImage = ""
    )

    /** Entrant profile successfully deleted */
    @Test
    fun entrantProfileSuccessfullyDeleted() {
        val entrant = User(deviceId = "ent-1", name = "entrant1", roles = listOf("Entrant"))
        var deleted: User? = null
        composeRule.setContent {
            var users by remember { mutableStateOf(listOf(entrant)) }
            AdminProfilesContent(
                profiles = users,
                onDeleteProfile = { user ->
                    deleted = user
                    users = users.filterNot { it.deviceId == user.deviceId }
                },
                onRemoveOwner = {}
            )
        }
        composeRule.onNodeWithText("entrant1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove profile").performClick()
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDeleteProfile").performClick()
        assertEquals("ent-1", deleted?.deviceId)
        composeRule.onNodeWithText("entrant1").assertDoesNotExist()
    }

    /** Entrant profile clicked cancel and didn't delete */
    @Test
    fun entrantProfileCancelKeepsProfile() {
        val entrant = User(deviceId = "ent-1", name = "entrant1", roles = listOf("Entrant"))
        var deleted: User? = null
        composeRule.setContent {
            AdminProfilesContent(
                profiles = listOf(entrant),
                onDeleteProfile = { deleted = it },
                onRemoveOwner = {}
            )
        }
        composeRule.onNodeWithText("entrant1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove profile").performClick()
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, deleted)
        composeRule.onNodeWithText("entrant1").assertIsDisplayed()
    }

    /** Owner profile successfully deleted */
    @Test
    fun ownerProfileSuccessfullyDeleted() {
        val owner = User(deviceId = "own-1", name = "owner1", roles = listOf("Owner"))
        var deleted: User? = null
        composeRule.setContent {
            var users by remember { mutableStateOf(listOf(owner)) }
            AdminProfilesContent(
                profiles = users,
                onDeleteProfile = { user ->
                    deleted = user
                    users = users.filterNot { it.deviceId == user.deviceId }
                },
                onRemoveOwner = {}
            )
        }
        composeRule.onNodeWithText("owner1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove profile").performClick()
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDeleteProfile").performClick()
        assertEquals("own-1", deleted?.deviceId)
        composeRule.onNodeWithText("owner1").assertDoesNotExist()
    }

    /** Owner profile clicked cancel and didn't delete */
    @Test
    fun ownerProfileCancelKeepsProfile() {
        val owner = User(deviceId = "own-1", name = "owner1", roles = listOf("Owner"))
        var deleted: User? = null
        composeRule.setContent {
            AdminProfilesContent(
                profiles = listOf(owner),
                onDeleteProfile = { deleted = it },
                onRemoveOwner = {}
            )
        }
        composeRule.onNodeWithText("owner1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove profile").performClick()
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, deleted)
        composeRule.onNodeWithText("owner1").assertIsDisplayed()
    }

    /** Admin couldn't delete (correct) */
    @Test
    fun adminCannotBeDeletedWarning() {
        val admin = User(deviceId = "adm-1", name = "admin1", roles = listOf("Admin"))
        var deleted: User? = null
        composeRule.setContent {
            AdminProfilesContent(
                profiles = listOf(admin),
                onDeleteProfile = { deleted = it },
                onRemoveOwner = {}
            )
        }
        composeRule.onNodeWithText("admin1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove profile").performClick()
        composeRule.onNodeWithText("Cannot delete admin").assertIsDisplayed()
        composeRule.onNodeWithText("OK").performClick()
        assertEquals(null, deleted)
        composeRule.onNodeWithText("admin1").assertIsDisplayed()
    }


    /** Manage Lotteries button on admin home opens the lotteries screen */
    @Test
    fun adminHomeOpensManageLotteries() {
        var opened = ""
        composeRule.setContent {
            AdminHomeContent(
                campCount = 0,
                userCount = 0,
                onManageLotteries = { opened = "lotteries" },
                onSwitchProfile = {}
            )
        }
        composeRule.onNodeWithText("Manage Lotteries").assertIsEnabled().performClick()
        assertEquals("lotteries", opened)
    }

    /** admin draws a lottery early and it leaves the open lotteries list */
    @Test
    fun manageLotteriesDrawNowRemovesLottery() {
        composeRule.setContent {
            var lotteries by remember {
                mutableStateOf(listOf(Lottery(lotteryID = "lot1", campIds = listOf("camp-banff-1", "camp-jasper-1"), waitlist = listOf("x", "y"))))
            }
            AdminLotteriesContent(
                lotteries = lotteries,
                campsites = listOf(tunnelMountain, whistlers),
                onDrawLottery = { drawn ->
                    // drawing closes it so it leaves the open list
                    lotteries = lotteries.filterNot { it.lotteryID == drawn.lotteryID }
                }
            )
        }
        composeRule.onNodeWithText("Tunnel Mountain & Whistlers").assertIsDisplayed()
        composeRule.onNodeWithText("2 in waitlist", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Draw now").performClick()
        composeRule.onNodeWithText("Draw lottery now?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDraw").performClick()
        composeRule.onNodeWithText("No open lotteries").assertIsDisplayed()
    }

    /** cancelling the draw confirmation keeps the lottery open */
    @Test
    fun manageLotteriesCancelDoesntDraw() {
        var drawn: Lottery? = null
        composeRule.setContent {
            AdminLotteriesContent(
                lotteries = listOf(Lottery(lotteryID = "lot1", campIds = listOf("camp-banff-1"))),
                campsites = listOf(tunnelMountain),
                onDrawLottery = { drawn = it }
            )
        }
        composeRule.onNodeWithText("Draw now").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, drawn)
        composeRule.onNodeWithText("Tunnel Mountain").assertIsDisplayed()
    }
}
