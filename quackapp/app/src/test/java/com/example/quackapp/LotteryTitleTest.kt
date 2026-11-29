package com.example.quackapp

import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.Lottery
import com.example.quackapp.View.Admin.lotteryTitle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the lottery titles on the admin Manage Lotteries screen.
 */
class LotteryTitleTest {

    private val campA = Campsite(campId = "a", name = "Tunnel Mountain")
    private val campB = Campsite(campId = "b", name = "Whistlers")
    private val campC = Campsite(campId = "c", name = "Hinton Hideaway")

    @Test
    fun testSingleCampLotteryUsesTheCampName() {
        val lottery = Lottery(campIds = listOf("a"))
        assertEquals("Tunnel Mountain", lotteryTitle(lottery, listOf(campA, campB, campC)))
    }

    @Test
    fun testMultiCampLotteryJoinsTheNames() {
        val lottery = Lottery(campIds = listOf("a", "b"))
        assertEquals("Tunnel Mountain & Whistlers", lotteryTitle(lottery, listOf(campA, campB, campC)))
    }

    @Test
    fun testDeletedCampsGiveTheDefaultTitle() {
        // the camp got deleted so its not in the list anymore
        val lottery = Lottery(campIds = listOf("gone"))
        assertEquals("Campsite lottery", lotteryTitle(lottery, listOf(campA)))
    }
}
