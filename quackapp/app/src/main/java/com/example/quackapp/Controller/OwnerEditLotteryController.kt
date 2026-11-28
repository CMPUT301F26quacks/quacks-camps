package com.example.quackapp.Controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.CreateLotteryRoute
import com.example.quackapp.Model.Lottery
import com.example.quackapp.Model.SaveStatus
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

/**
 * Controller for the editing [Lottery] details
 *
 * Holds some state variables to display on the form.
 * Contains logic to edit the [Lottery] containing the [Campsite]
 *
 * @param savedStateHandle a map used to access outside data. Used to get campsiteId in this case
 * @property campsiteId the camp ID involved in the lottery
 * @property db Firestore reference
 * @property campsiteRef Firestore reference to the campsites collection
 * @property lotteryRef Firestore reference to the lottery collection
 * @property registrationStart timestamp for the start of registration period
 * @property registrationEnd timestamp for the end of registration period
 * @property bookingStart timestamp for the start of booking period
 * @property bookingEnd timestamp for the end of booking period
 * @property names names of the campsites involved in the lottery being edited
 * @property numWinners number of entrants this lottery will notify to make their reservation
 * @property waitlistCap max number of entrants allowed in the waitlist (optional field)
 * @property newAvailability List of Long to show which days are currently available
 * @property availabilityStart timestamp for the start of the camp's available dates
 * @property availabilityEnd timestamp for the end of the camp's available dates
 * @property isLoading status of loading the campsite from Firestore
 * @property _status private status of loading info from Firestore. Holds error messages too
 * @property status public status of loading info from Firestore. Holds error messages too
 * @property campsites List of [Campsite]s in the lottery being edited
 * @property lotteryId unique ID of the lottery
 */
class OwnerEditLotteryController(savedStateHandle: SavedStateHandle): ViewModel() {
    val campsiteId: String = checkNotNull(savedStateHandle["campsiteId"])

    private val db = Firebase.firestore
    private val campsiteRef = db.collection("campsites")
    private val lotteryRef = db.collection("lotteries")
    var registrationStart by mutableStateOf<Long?>(null)
    var registrationEnd by mutableStateOf<Long?>(null)
    var bookingStart by mutableStateOf<Long?>(null)
    var bookingEnd by mutableStateOf<Long?>(null)
    var numWinners by mutableStateOf("")
    var waitlistCap by mutableStateOf("")
    var newAvailability by mutableStateOf(listOf<Long>())
    var availabilityStart by mutableStateOf<Long?>(null)
    var availabilityEnd by mutableStateOf<Long?>(null)
    var names by mutableStateOf(listOf<String>())
        private set
    var campsites = arrayListOf<Campsite>()
    var lotteryId by mutableStateOf<String>("")
    var isLoading by mutableStateOf(true)
        private set
    private val _status = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val status: StateFlow<SaveStatus> = _status

    /**
     * Initialization
     *
     * Takes all data from the given campId from Firestore and fill
     * each state variable with its value
     */
    init {
        viewModelScope.launch {
            try {
                val campsite = campsiteRef.document(campsiteId).get().await()
                    .toObject(Campsite::class.java)
                if (campsite == null) {
                    _status.value = SaveStatus.Error("Campsite not found")
                    return@launch
                }
                val id = campsite.lotteryId
                if (id.isNullOrEmpty()) {
                    _status.value = SaveStatus.Error("This campsite isn't in a lottery")
                    return@launch
                }
                lotteryId = id
                availabilityStart = campsite.availability.firstOrNull()
                availabilityEnd = campsite.availability.lastOrNull()

                val lottery = lotteryRef.document(id).get().await()
                    .toObject(Lottery::class.java)
                if (lottery == null) {
                    _status.value = SaveStatus.Error("Lottery not found")
                    return@launch
                }
                registrationStart = lottery.registrationPeriodStart
                registrationEnd = lottery.registrationPeriodEnd
                bookingStart = lottery.bookingPeriodStart
                bookingEnd = lottery.bookingPeriodEnd
                lottery.optionalWaitlistCapacity?.let { waitlistCap = it.toString() }
                numWinners = lottery.numLotteryWinners.toString()

                // skip camps that no longer exist instead of failing the whole load
                val loaded = lottery.campIds.mapNotNull { campId ->
                    campsiteRef.document(campId).get().await().toObject(Campsite::class.java)
                }
                campsites.addAll(loaded)
                names = loaded.map { it.name }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _status.value = SaveStatus.Error(e.message ?: "Couldn't load campsite")
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * Validates the inputted registration and booking periods
     * @return a String message of the error or null if all good
     */
    private fun validateDates(): String? {
        val open = registrationStart; val close = registrationEnd
        val start = bookingStart; val end = bookingEnd
        if (open == null || close == null || start == null || end == null)
            return "Pick registration and booking dates"
        if (close < open) return "Registration must close after it opens"
        if (start <= close) return "Booking must start after registration closes"
        if (end < start) return "Booking must end after it starts"
        availabilityStart?.let { if (it < end) return "Availability must start after booking ends" }
        if (availabilityEnd == null || availabilityEnd!! <= availabilityStart!!) return "Availability must be after booking period"
        return null
    }


    /**
     * Updates a [Lottery] object in the Firestore.
     *
     */
    fun updateLottery() {
        validateDates()?.let {
            _status.value = SaveStatus.Error(it)
            return
        }
        viewModelScope.launch {
            // Change status to saving
            _status.value = SaveStatus.Saving
            try {
                // Create database references, any image and campsite object will be linked by their ids (document name)
                val docRef = lotteryRef.document(lotteryId)

                docRef.update(
                    mapOf(
                        "registrationPeriodStart" to registrationStart,
                        "registrationPeriodEnd" to registrationEnd,
                        "bookingPeriodStart" to bookingStart,
                        "bookingPeriodEnd" to bookingEnd,
                        "numLotteryWinners" to numWinners.toInt(),
                        "optionalWaitlistCapacity" to if (waitlistCap != "") waitlistCap.toInt() else null,
                    )
                ).await()
                newAvailability = (availabilityStart!!..availabilityEnd!! step 86400000).toList()
                for (camp in campsites) {
                    // update the campsites availability
                    campsiteRef.document(camp.campId).update(mapOf("availability" to newAvailability)).await()
                }
                _status.value = SaveStatus.Success
            } catch (e: Exception) {
                _status.value = SaveStatus.Error(e.message ?: "Something went wrong")
            }

        }
    }
}