package com.example.quackapp.Controller

import android.util.Log
import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.CampsiteSummary
import com.example.quackapp.Model.Lottery
import com.example.quackapp.Model.LotteryOffer
import com.example.quackapp.Model.LotteryStatus
import com.example.quackapp.Model.NotificationRepository
import com.example.quackapp.View.toDisplayDate
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Draws the lottery winners automatically after the registration period ends.
 * US 02.05.01 - As a campsite owner, I want the system to automatically draw winners after the registration period ends.
 */
object LotteryDraw {

    /**
     * Randomly picks the winners from the waitlist.
     *
     * @param waitlist device ids of the entrants in the waitlist
     * @param numWinners the number of winners the owner set
     * @param random only passed in for the tests so the result is the same every time
     * @return list of the winners device ids
     */
    fun pickWinners(waitlist: List<String>, numWinners: Int, random: Random = Random): List<String> {
        // get rid of empty ids and people who are in there twice
        val entrants = waitlist.filter { it != "" }.distinct()
        if (numWinners <= 0) {
            return listOf()
        }
        return entrants.shuffled(random).take(numWinners)
    }


    /**
     * Goes through all the open lotteries and draws the ones where registration is over.
     * Winners get a lottery offer + a win notification, everyone else gets a loss notification.
     *
     * NOTE: we dont have a server so this only runs when someone opens the app,
     * so the lottery gets drawn the next time the app is opened after registration ends
     *
     * @param db the firestore database
     * @param now current time in millis
     */
    suspend fun drawDueLotteries(db: FirebaseFirestore = FirebaseFirestore.getInstance(), now: Long = System.currentTimeMillis()) {
        try {
            val openLotteries = db.collection("lotteries")
                .whereEqualTo("status", LotteryStatus.OPEN.name)
                .get()
                .await()

            for (doc in openLotteries.documents) {
                val registrationEnd = doc.getLong("registrationPeriodEnd")
                // skip if theres no end date or registration is still going
                // +86400000 since the milliseconds convert to 12:00am of that day
                // so the lottery should draw at the beginning of the next day
                if (registrationEnd == null || (registrationEnd + 86400000) > now) {
                    continue
                }
                closeAndDraw(db, doc.reference)
            }
        } catch (e: Exception) {
            Log.w("LotteryDraw", "Couldn't draw the lotteries", e)
        }
    }


    /**
     * Draws one lottery right now even if registration isnt over yet.
     * Used by the admin "Draw now" button so we can demo the lottery without waiting.
     *
     * @param lotteryId id of the lottery document
     * @param db the firestore database
     * @return true if it got drawn, false if it was already closed
     */
    suspend fun forceDraw(lotteryId: String, db: FirebaseFirestore = FirebaseFirestore.getInstance()): Boolean {
        val ref = db.collection("lotteries").document(lotteryId)
        return closeAndDraw(db, ref)
    }


    /**
     * Closes the lottery and then draws it.
     *
     * @param db the firestore database
     * @param ref the lottery document
     * @return true if we closed it and drew it, false if someone else already closed it
     */
    private suspend fun closeAndDraw(db: FirebaseFirestore, ref: DocumentReference): Boolean {
        // close the lottery first in a transaction so if 2 people open the app
        // at the same time it doesnt get drawn twice
        val closedIt = db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (snapshot.getString("status") == LotteryStatus.OPEN.name) {
                transaction.update(ref, "status", LotteryStatus.CLOSED.name)
                true
            } else {
                false
            }
        }.await()

        if (!closedIt) {
            return false
        }
        // read it again so we have the waitlist as it was when it closed
        val lottery = ref.get().await().toObject(Lottery::class.java)
        if (lottery == null) {
            return false
        }
        draw(db, lottery)
        return true
    }


    /**
     * Picks the winners for one lottery, saves their offers and sends out the notifications.
     *
     * @param db the firestore database
     * @param lottery the lottery being drawn
     */
    private suspend fun draw(db: FirebaseFirestore, lottery: Lottery) {
        // get the campsites in this lottery
        val campsites = mutableListOf<Campsite>()
        for (campId in lottery.campIds) {
            if (campId == "") continue
            val campsite = db.collection("campsites").document(campId).get().await().toObject(Campsite::class.java)
            if (campsite != null) {
                campsites.add(campsite)
            }
        }

        var title = campsites.joinToString(" & ") { it.name }
        if (title == "") {
            title = "Campsite lottery"
        }
        // the booking period is the date range winners can pick
        val dates = mutableListOf<String>()
        dates.add(campsites[0].availability[0].toDisplayDate() + " - " + campsites[0].availability.last().toDisplayDate())


        val summaries = campsites.map { camp ->
            CampsiteSummary(
                campsiteId = camp.campId,
                name = camp.name,
                location = camp.location,
                pricePerNight = camp.price.toDouble(),
                maxOccupancy = camp.capacity,
                description = camp.features.joinToString(", ")
            )
        }

        val winners = pickWinners(lottery.waitlist, lottery.numLotteryWinners)
        val notifications = NotificationRepository.getInstance()

        // winners get an offer so it shows up in their lottery wins tab
        for (entrantId in winners) {
            val offer = LotteryOffer(
                lotteryTitle = title,
                entrantDeviceId = entrantId,
                campsites = summaries,
                availableDateRanges = dates
            )
            db.collection("lottery_offers").document(offer.id).set(offer).await()
            notifications.notifyLotteryWin(entrantId, title, offer.id)
        }

        // everyone else lost :(
        for (entrantId in lottery.waitlist.distinct()) {
            if (entrantId != "" && entrantId !in winners) {
                notifications.notifyLotteryLoss(entrantId, title)
            }
        }
    }
}
