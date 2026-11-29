package com.example.quackapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quackapp.Model.Review
import com.example.quackapp.View.Admin.AdminCampsiteReviewsContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for admin review deletion (US 03.10.01).
 */
class AdminReviewTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleReview = Review(
        rating = 4.0F,
        feedback = "this is the worst campsite ever and the owner sucks",
        reviewID = "review1",
        campsiteID = "camp1",
        entrantID = "entrant1"
    )

    /** Delete review - check if its not there (success) */
    @Test
    fun deleteReviewSuccess() {
        var removedReview: Review? = null
        composeRule.setContent {
            var reviews by remember { mutableStateOf(listOf(sampleReview)) }
            AdminCampsiteReviewsContent(
                campsiteName = "Test Campsite",
                reviews = reviews,
                onRemoveRating = {},
                onRemoveReview = { r ->
                    removedReview = r
                    reviews = reviews.filterNot { it.reviewID == r.reviewID }
                }
            )
        }

        composeRule.onNodeWithText("this is the worst campsite ever and the owner sucks").assertIsDisplayed()
        composeRule.onNodeWithText("Remove review").performClick()
        composeRule.onNodeWithText("Remove review?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemove").performClick()

        assertEquals("review1", removedReview?.reviewID)
        composeRule.onNodeWithText("this is the worst campsite ever and the owner sucks").assertDoesNotExist()
    }

    /** Clicks delete review, but then cancels - check if its there (success) */
    @Test
    fun deleteReviewCancelKeepsReview() {
        var removedReview: Review? = null
        composeRule.setContent {
            val reviews = remember { listOf(sampleReview) }
            AdminCampsiteReviewsContent(
                campsiteName = "Test Campsite",
                reviews = reviews,
                onRemoveRating = {},
                onRemoveReview = { r ->
                    removedReview = r
                }
            )
        }

        composeRule.onNodeWithText("this is the worst campsite ever and the owner sucks").assertIsDisplayed()
        composeRule.onNodeWithText("Remove review").performClick()
        composeRule.onNodeWithText("Remove review?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(null, removedReview)
        composeRule.onNodeWithText("this is the worst campsite ever and the owner sucks").assertIsDisplayed()
    }
}
