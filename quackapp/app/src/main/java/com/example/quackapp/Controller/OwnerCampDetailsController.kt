package com.example.quackapp.Controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.Lottery
import com.example.quackapp.Model.NotificationRepository
import com.example.quackapp.Model.Reservation
import com.example.quackapp.Model.ReservationRepository
import com.example.quackapp.Model.SaveStatus
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException


/**
 * Controller for the "Detailed Campsite" screen.
 *
 * Fetches a campsite from Firestore once, then keeps its [Lottery] (status, waitlist, and so on)
 * live with Firestore snapshot listeners.
 *
 * @param savedStateHandle a map used to access outside data. Used to get campsiteId in this case
 * @property campsiteId unique camp ID. This is the camp whose details we grab from Firestore
 * @property campsiteRef reference to the campsite document in Firestore
 * @property name campsite's name fetched from the
 * @property location campsite's location
 * @property price campsite's price
 * @property capacity campsite's max capacity
 * @property features campsite's amenities/features
 * @property rules campsite's rules
 * @property cancellationPolicy campsite's cancellation policy
 * @property selectedTags campsite's tags
 * @property latitude campsite's map latitude
 * @property longitude campsite's map longitude
 * @property lottery the camp's current [Lottery], kept live. Null if there is none (or it was deleted)
 * @property waitlistUsers entrant ID to display name for everyone on the waitlist, kept live
 * @property isLoading status of loading the campsite from Firestore
 * @property _status private status of loading info from Firestore. Holds error messages too
 * @property status public status of loading info from Firestore. Holds error messages too
 */
class OwnerCampDetailsController(savedStateHandle: SavedStateHandle): ViewModel() {
    val campsiteId: String = checkNotNull(savedStateHandle["campsiteId"])
    private val campsiteRef = Firebase.firestore.collection("campsites").document(campsiteId)
    private val lotteryRef = Firebase.firestore.collection("lotteries")

    var name by mutableStateOf("")
    var location by mutableStateOf("")
    var price by mutableStateOf("")
    var capacity by mutableStateOf("")
    var features by mutableStateOf(listOf(""))
        private set
    var rules by mutableStateOf(listOf(""))
    var cancellationPolicy by mutableStateOf("")
    var selectedTags by mutableStateOf(setOf<String>())
        private set
    var imageUrl by mutableStateOf("")
        private set
    var latitude by mutableDoubleStateOf(0.00)
    var longitude by mutableDoubleStateOf(0.00)
    var lottery by mutableStateOf<Lottery?>(null)
        private set
    var lotteryId by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(true)
        private set
    private val _status = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val status: StateFlow<SaveStatus> = _status
    var rating by mutableStateOf("0.0")
        private set
    var bookedReservations by mutableStateOf<List<Reservation>>(emptyList())

    var waitlistUsers by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    val waitlistEntrants: List<String>
        get() = waitlistUsers.values.toList()

    var notificationSending by mutableStateOf(false)
        private set

    var notificationError by mutableStateOf<String?>(null)
        private set

    var notificationSentCount by mutableStateOf<Int?>(null)
        private set

    // live listeners, removed in onCleared
    private var lotteryListener: ListenerRegistration? = null
    private var waitlistListener: ListenerRegistration? = null

    // entrant IDs from the "waitlist" collection, used when the lottery document's own list is empty
    private var collectionWaitlistIds: List<String> = emptyList()

    // entrant ID to display name, so a waitlist change only looks up the new people
    private val nameCache = mutableMapOf<String, String>()
    private var waitlistJob: Job? = null

    /**
     * Initialization
     *
     * Reads the campsite once and fills each state variable with its value,
     * then starts listening to its lottery so status and waitlist stay current.
     */
    init {
        viewModelScope.launch {
            try {
                val campsite = campsiteRef.get().await().toObject(Campsite::class.java)
                if (campsite != null) {
                    name = campsite.name
                    location = campsite.location
                    price = campsite.price.toString()
                    capacity = campsite.capacity.toString()
                    imageUrl = campsite.optionalPromoImage
                    features = campsite.features
                    rules = campsite.rules
                    cancellationPolicy = campsite.cancellationPolicy
                    selectedTags = campsite.tags.toSet()
                    lotteryId = campsite.lotteryId
                    rating = campsite.rating.toString()
                    longitude = campsite.longitude
                    latitude = campsite.latitude
                } else {
                    _status.value = SaveStatus.Error("Campsite not found")
                }

                lotteryId?.takeIf { it.isNotBlank() }?.let { listenToLottery(it) }

                ReservationRepository.getInstance()
                    .getConfirmedReservations(campsiteId) { reservations ->
                        bookedReservations = reservations }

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
     * Starts live listeners for the lottery document and for the "waitlist" collection.
     * Every change updates [lottery] and rebuilds [waitlistUsers].
     *
     * @param id unique ID of the lottery to follow
     */
    private fun listenToLottery(id: String) {
        lotteryListener?.remove()
        waitlistListener?.remove()

        lotteryListener = lotteryRef.document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                _status.value = SaveStatus.Error(error.message ?: "Lost connection to the lottery")
                return@addSnapshotListener
            }
            lottery = try {
                snapshot?.toObject(Lottery::class.java)   // null if the lottery was deleted
            } catch (_: Exception) {
                null
            }
            refreshWaitlist()
        }

        // Only matters if entrants are stored in the "waitlist" collection instead of the lottery document
        waitlistListener = Firebase.firestore.collection("waitlist")
            .whereEqualTo("lotteryID", id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                collectionWaitlistIds = snapshot?.documents
                    ?.mapNotNull { it.getString("entrantID") }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()
                refreshWaitlist()
            }
    }

    /**
     * Rebuilds [waitlistUsers] from the current lottery and waitlist collection.
     * A newer change cancels an older rebuild still in progress.
     */
    private fun refreshWaitlist() {
        waitlistJob?.cancel()
        val ids = (lottery?.waitlist?.filter { it.isNotBlank() }.orEmpty()
            .ifEmpty { collectionWaitlistIds })
            .distinct()

        waitlistJob = viewModelScope.launch {
            val users = LinkedHashMap<String, String>()
            for (entrantId in ids) {
                users[entrantId] = entrantName(entrantId)
            }
            waitlistUsers = users
        }
    }

    /**
     * Looks up an entrant's display name in the "users" collection, remembering it for next time.
     *
     * @param entrantId unique ID of the entrant
     * @return the entrant's name, or "Entrant" if they have none or it can't be read
     */
    private suspend fun entrantName(entrantId: String): String {
        nameCache[entrantId]?.let { return it }
        return try {
            val doc = Firebase.firestore.collection("users").document(entrantId).get().await()
            val found = doc.getString("name")?.trim()?.takeIf { it.isNotBlank() } ?: "Entrant"
            nameCache[entrantId] = found
            found
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            "Entrant"   // not cached, so the next update tries again
        }
    }

    override fun onCleared() {
        lotteryListener?.remove()
        waitlistListener?.remove()
    }

    /**
     * Sends a notification to entrants on the campsite's lottery waitlist.
     *
     * Supports US 02.10.01.
     *
     * @param title Tile of the notification
     * @param message Content of the notification
     */
    fun sendWaitlistNotification(
        title: String,
        message: String
    ) {

        if (notificationSending) {
            return
        }

        notificationError = null
        notificationSentCount = null

        val currentLotteryId = lotteryId

        if (currentLotteryId.isNullOrBlank()) {
            notificationError = "No lottery found"
            return
        }

        notificationSending = true

        DeviceIdGetter.getDeviceId(

            onSuccess =  { ownerId ->

                NotificationRepository.getInstance()
                    .sendWaitlistNotification(
                        ownerId = ownerId,
                        campsiteId = campsiteId,
                        lotteryId = currentLotteryId,
                        title = title,
                        message = message,

                        onSuccess = { count ->
                            notificationSentCount = count
                            notificationSending = false
                        },

                        onFail = { exception ->
                            notificationError = exception.message ?: "Unable to send notification"

                            notificationSending = false
                        }
                    )
            },

            onFail = { exception ->
                notificationError = exception.message ?: "Unable to identify this device"

                notificationSending = false
            }
        )
    }

    /**
     * Resets notification status before opening a new announcement.
     */
    fun resetNotificationStatus() {
        if (!notificationSending) {
            notificationError = null
            notificationSentCount = null
        }
    }
}
