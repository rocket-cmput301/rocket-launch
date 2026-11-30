package com.example.rl_v1.ui.theme.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.request.SuccessResult
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.CampsiteStatus
import com.example.rl_v1.model.DateAvailability
import com.example.rl_v1.model.Filters
import com.example.rl_v1.model.JoinWaitlistResult
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.MapSearchArea
import com.example.rl_v1.model.Message
import com.example.rl_v1.model.NearbySearchArea
import com.example.rl_v1.model.Notification
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.model.WaitlistEntry
import com.example.rl_v1.repository.CampsiteRepository
import com.example.rl_v1.repository.FirestoreCampsiteRepository
import com.example.rl_v1.repository.FirestoreLotteryRepository
import com.example.rl_v1.repository.FirestoreMessageRepository
import com.example.rl_v1.repository.FirestoreNotificationRepository
import com.example.rl_v1.repository.FirestoreReservationRepository
import com.example.rl_v1.repository.LotteryRepository
import com.example.rl_v1.repository.MessageRepository
import com.example.rl_v1.repository.FirestoreRatingRepository
import com.example.rl_v1.repository.RatingRepository
import com.example.rl_v1.repository.NotificationRepository
import com.example.rl_v1.repository.ReservationRepository
import com.example.rl_v1.repository.cancelError
import com.example.rl_v1.repository.canRate
import com.example.rl_v1.repository.reviewError
import com.example.rl_v1.model.Rating
import com.example.rl_v1.repository.stayNights
import com.example.rl_v1.search.filterBy
import com.example.rl_v1.search.search
import com.example.rl_v1.storage.FirebaseImageUploader
import com.example.rl_v1.storage.ImageUploader
import com.example.rl_v1.ui.theme.screens.owner.announcementError
import com.example.rl_v1.ui.theme.screens.owner.lotteriesToJoin
import com.google.firebase.auth.FirebaseAuth
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * connects campsite and reservation screens to Firestore.
 * lottery eligibility is not implemented as of now
 * @param campsiteRepo the repository for campsites.
 * @param reservationRepo the repository for reservations.
 * @param removedOwnerIds the set of owner IDs of removed owners.
 * @param userId the ID of the current user.
 */
class CampsiteViewModel(
    private val campsiteRepo: CampsiteRepository = FirestoreCampsiteRepository(),
    private val reservationRepo: ReservationRepository = FirestoreReservationRepository(),
    private val lotteryRepo: LotteryRepository = FirestoreLotteryRepository(),
    removedOwnerIds: Flow<Set<String>> = emptyFlow(),
    private val userId: String = requireNotNull(
        FirebaseAuth.getInstance().currentUser?.uid
    ) { "sign in before creating CampsiteViewModel" },
    private val notificationRepo: NotificationRepository = FirestoreNotificationRepository(),
    private val messageRepo: MessageRepository = FirestoreMessageRepository(),
    imageUploader: ImageUploader? = null,
    private val ratingRepo: RatingRepository = FirestoreRatingRepository()
) : ViewModel() {

    /** Uploads campsite photos; created only when first needed, so tests without Firebase Storage still work. */
    private val uploader: ImageUploader by lazy {
        imageUploader ?: FirebaseImageUploader()
    }

    private val _message = MutableStateFlow<String?>(null)

    /** feedback shown by the screen. */
    val message: StateFlow<String?> = _message

    val allCampsites = campsiteRepo
        .observeAllCampsites()
        .asState(emptyList())

    val ownerCampsites = campsiteRepo
        .observeCampsitesByOwner(userId)
        .asState(emptyList())

    private val _searchQuery = MutableStateFlow("")

    /** the text currently in the search bar. */
    val searchQuery: StateFlow<String> = _searchQuery

    /** Changes the search text, which updates [searchedCampsites]. */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    private val activeRemovedOwnerIds: StateFlow<Set<String>> = removedOwnerIds
        .asState(emptySet())

    /** Campsites visible to entrants/browsing after hiding REMOVED campsites and REMOVED/DELETED owners. */
    val visibleCampsites: StateFlow<List<Campsite>> =
        combine(allCampsites, activeRemovedOwnerIds) { campsites, removedOwnerIds ->
            campsites.filterNot { campsite ->
                campsite.status == CampsiteStatus.REMOVED ||
                        (removedOwnerIds.isNotEmpty() && campsite.ownerId in removedOwnerIds)
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    /** Toggles ACTIVE and REMOVED status of a campsite, controlling visibility to entrants */
    fun setCampsiteRemovedByAdmin(
        campsiteId: String,
        removed: Boolean,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            _message.value = if (removed) "Removing campsite..." else "Restoring campsite..."
            try {
                campsiteRepo.setCampsiteRemovedByAdmin(campsiteId, removed)
                _message.value =
                    if (removed) "Campsite marked as removed" else "Campsite restored to active"
                onResult(Result.success(Unit))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not update campsite status: ${error.message}"
                onResult(Result.failure(error))
            }
        }
    }

    /** Campsites narrowed by search text, excluding removed campsites and owners. */
    val searchedCampsites: StateFlow<List<Campsite>> =
        combine(visibleCampsites, _searchQuery) { list, query ->
            list.search(query)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    private val _filters = MutableStateFlow(Filters())

    /** the filters currently selected on the filter screen. */
    val filters: StateFlow<Filters> = _filters

    /** Replaces the current filters, using a default for anything not given. */
    fun setFilters(
        distanceFilter: Int = 10,
        dates: DateAvailability? = null,
        numGuests: Int = 0,
        preferences: List<String> = emptyList()
    ) {
        require(distanceFilter > 0) {
            "Distance must be greater than zero"
        }

        _filters.value = Filters(
            distanceFilter = distanceFilter,
            dates = dates,
            numGuests = numGuests,
            preferences = preferences
        )

        // Update an active nearby search to use the selected radius.
        _nearbyArea.value = _nearbyArea.value?.copy(
            radiusKm = distanceFilter.toDouble()
        )
    }

    private val _searchArea = MutableStateFlow<MapSearchArea?>(null)
    val searchArea: StateFlow<MapSearchArea?> = _searchArea

    private val _nearbyArea = MutableStateFlow<NearbySearchArea?>(null)
    val nearbyArea: StateFlow<NearbySearchArea?> = _nearbyArea

    /** Latest location explicitly obtained through Locate me. */
    private val _deviceLocation =
        MutableStateFlow<Pair<Double, Double>?>(null)

    val deviceLocation: StateFlow<Pair<Double, Double>?> = _deviceLocation

    fun updateDeviceLocation(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return

        _deviceLocation.value = latitude to longitude

        // Refresh the centre if nearby filtering is already active.
        _nearbyArea.value = _nearbyArea.value?.copy(
            latitude = latitude,
            longitude = longitude
        )
    }

    /** Area search replaces any active distance search. */
    fun searchThisArea(area: MapSearchArea) {
        _nearbyArea.value = null
        _searchArea.value = area
    }

    /** Removes only the geographic area filter. */
    fun clearSearchArea() {
        _searchArea.value = null
    }

    /** Returns false when Locate me has not supplied a location yet. */
    fun toggleNearbySearch(): Boolean {
        if (_nearbyArea.value != null) {
            _nearbyArea.value = null
            return true
        }

        val location = _deviceLocation.value ?: return false

        _searchArea.value = null
        _nearbyArea.value = NearbySearchArea(
            latitude = location.first,
            longitude = location.second,
            radiusKm = _filters.value.distanceFilter.toDouble()
        )

        return true
    }

    /** Results shared by the map and list. */
    val filteredCampsites: StateFlow<List<Campsite>> =
        combine(
            searchedCampsites,
            _filters,
            _searchArea,
            _nearbyArea
        ) { list, filters, area, nearby ->
            list.filterBy(filters).filter { campsite ->
                (area == null || area.contains(campsite)) &&
                        (nearby == null || nearby.contains(campsite))
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    /** reservations other people made on the current user's campsites. */
    val ownerReservations: StateFlow<List<Reservation>> = reservationRepo
        .viewOwnerReservations(userId)
        .asState(emptyList())

    /** reservations the current user made. */
    val entrantReservations: StateFlow<List<Reservation>> = reservationRepo
        .viewEntrantReservations(userId)
        .asState(emptyList())

    private var publishing = false
    private var updating = false
    private var booking = false

    /** publishes a listing owned by the current user. */
    fun publish(
        name: String,
        location: String,
        maxOccupancy: Int,
        pricePerNight: Double,
        description: String = "",
        amenities: List<String> = emptyList(),
        latitude: Double? = null,
        longitude: Double? = null,
        imageUrl: String? = null,
        rules: String = "",
        cancellationPolicy: String = "",
        availableFrom: String = "",
        availableTo: String = "",
        imageUri: Uri? = null,
        onDone: () -> Unit = {}
    ) {
        if (publishing) return

        publishing = true
        _message.value = if (imageUri != null) "Uploading image..." else "Publishing..."

        viewModelScope.launch {
            try {
                // Upload the picked photo first; if that fails, nothing is published so the
                // owner can retry or remove the image (handled by the catch below).
                val uploadedImageUrl = if (imageUri != null) {
                    try {
                        uploader.uploadCampsiteImage(userId, imageUri)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        _message.value = "Could not upload image: ${error.message}"
                        return@launch
                    }.also { _message.value = "Publishing..." }
                } else {
                    imageUrl
                }

                val campsite = campsiteRepo.publishCampsite(
                    Campsite(
                        ownerId = userId,
                        name = name.trim(),
                        location = location.trim(),
                        maxOccupancy = maxOccupancy,
                        pricePerNight = pricePerNight,
                        description = description.trim(),
                        amenities = amenities
                            .map { it.trim() }
                            .filter { it.isNotEmpty() },
                        latitude = latitude,
                        longitude = longitude,
                        imageUrl = uploadedImageUrl?.trim()?.ifEmpty { null },
                        rules = rules.trim(),
                        cancellationPolicy = cancellationPolicy.trim(),
                        availability = DateAvailability(
                            startDate = availableFrom.trim(),
                            endDate = availableTo.trim()
                        ),
                    )
                )

                _message.value = "Published ${campsite.name}"
                onDone()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not publish: ${error.message}"
            } finally {
                publishing = false
            }
        }
    }

    /**
     * saves edits to one of the current user's campsites; [onDone] runs only on success.
     * When [newImageUri] is given, that picked photo is uploaded first and saved as the
     * campsite's imageUrl; if the upload fails nothing is saved.
     */
    fun update(campsite: Campsite, newImageUri: Uri? = null, onDone: () -> Unit = {}) {
        if (updating) return

        updating = true
        _message.value = if (newImageUri != null) "Uploading image..." else "Saving..."

        viewModelScope.launch {
            try {
                val toSave = if (newImageUri != null) {
                    val url = try {
                        uploader.uploadCampsiteImage(userId, newImageUri)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        _message.value = "Could not upload image: ${error.message}"
                        return@launch
                    }
                    _message.value = "Saving..."
                    campsite.copy(imageUrl = url)
                } else {
                    campsite
                }
                campsiteRepo.updateCampsite(toSave, userId)
                _message.value = "Saved ${campsite.name}"
                onDone()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not save: ${error.message}"
            } finally {
                updating = false
            }
        }
    }

    /**
     * books [campsite] for the current user. dates are ISO strings such as "2027-05-07".
     * [onBooked] runs only when the reservation was saved.
     */
    fun book(
        campsite: Campsite,
        checkIn: String,
        checkOut: String,
        guests: Int,
        onBooked: (Reservation) -> Unit = {}
    ) {
        if (booking) return

        val nights = stayNights(checkIn, checkOut).getOrElse {
            _message.value = it.message
            return
        }

        if (guests < 1 || guests > campsite.maxOccupancy) {
            _message.value = "Guests must be between 1 and ${campsite.maxOccupancy}"
            return
        }

        booking = true
        _message.value = "Booking..."

        viewModelScope.launch {
            try {
                reservationRepo.book(
                    campsiteId = campsite.id,
                    entrantId = userId,
                    checkInDate = checkIn,
                    checkOutDate = checkOut,
                    numberOfGuests = guests,
                    totalPrice = nights.size * campsite.pricePerNight
                ).fold(
                    onSuccess = { reservation ->
                        _message.value = null
                        notify(userId, "RESERVED", stayText(reservation, campsite.name))
                        onBooked(reservation)
                    },
                    onFailure = { error ->
                        _message.value = "Could not book: ${error.message}"
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } finally {
                booking = false
            }
        }
    }

    /** rejects a reservation on one of the current user's campsites. */
    fun reject(reservation: Reservation): Unit {
        _message.value = "Rejecting..."

        viewModelScope.launch {
            val result = reservationRepo.reject(reservation.id, userId)

            if (result.isSuccess) {
                _message.value = "Reservation rejected"
                notify(reservation.entrantId, "REJECTED", stayText(reservation))
            } else {
                _message.value =
                    "Could not reject: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** The messages about [reservationId] between its owner and entrant, updated live (US 02.06.01). */
    fun messagesFor(reservationId: String): Flow<List<Message>> =
        messageRepo.observeMessages(reservationId, userId)

    /** Every message in the app, newest first, for the admin's message log. */
    fun allMessages(): Flow<List<Message>> =
        messageRepo.observeAllMessages()

    /** Sends [text] to the other person on [reservation]; calls [onSent] if it worked. */
    fun sendMessage(reservation: Reservation, text: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            val result = messageRepo.sendMessage(reservation, userId, text)
            if (result.isSuccess) {
                _message.value = null
                onSent()
            } else {
                _message.value = "Could not send: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** True if the current user has stayed at [campsiteId], so they can rate it. */
    fun canRateCampsite(campsiteId: String, reservations: List<Reservation>): Boolean =
        canRate(campsiteId, userId, reservations, LocalDate.now().toString())

    /** Saves the current user's rating of [stars] for [campsiteId]; keeps any review they wrote. */
    fun rateCampsite(campsiteId: String, stars: Int) {
        viewModelScope.launch {
            val result = ratingRepo.rateCampsite(campsiteId, userId, stars, null)
            if (result.isSuccess) {
                _message.value = null
            } else {
                _message.value = "Could not save rating: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** Posts the current user's review of [campsiteId] with [stars]; calls [onPosted] if it worked. */
    fun postReview(campsiteId: String, stars: Int, review: String, onPosted: () -> Unit = {}) {
        val problem = reviewError(stars, review)
        if (problem != null) {
            _message.value = problem
            return
        }
        viewModelScope.launch {
            val result = ratingRepo.rateCampsite(campsiteId, userId, stars, review)
            if (result.isSuccess) {
                _message.value = "Review posted"
                onPosted()
            } else {
                _message.value = "Could not post review: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** Every rating and review for [campsiteId], newest first, updated live. */
    fun ratingsFor(campsiteId: String): Flow<List<Rating>> =
        ratingRepo.observeRatings(campsiteId)

    /** Every rating and review for every campsite, newest first, for the admin. */
    fun allRatings(): Flow<List<Rating>> =
        ratingRepo.observeAllRatings()

    /** Removes [rating] (admin); calls [onRemoved] if it worked. */
    fun removeRating(rating: Rating, onRemoved: () -> Unit = {}) {
        viewModelScope.launch {
            val result = ratingRepo.removeRating(rating)
            if (result.isSuccess) {
                _message.value = "Rating removed"
                onRemoved()
            } else {
                _message.value = "Could not remove rating: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** True if the current user can still cancel [reservation]. */
    fun canCancel(reservation: Reservation): Boolean =
        cancelError(reservation, userId, LocalDate.now().toString()) == null

    /** cancels one of the current user's reservations. */
    fun cancel(reservation: Reservation): Unit {
        _message.value = "Cancelling..."
        viewModelScope.launch {
            val result = reservationRepo.cancel(reservation.id, userId)
            if (result.isSuccess) {
                _message.value = "Reservation cancelled"
                notify(userId, "CANCELLED", stayText(reservation))
            } else {
                _message.value = "Could not cancel: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    /** Saves a notice for [recipient] from the current user. A failed notice never undoes the action it's about. */
    private fun notify(recipient: String, type: String, message: String) {
        viewModelScope.launch {
            notificationRepo.send(recipient, userId, type, message)
        }
    }

    /**
     * Sends [message] as an "ANNOUNCEMENT" notice to each entrant in [entrantIds], who then see it
     * in their Inbox (US 02.10.01). Calls [onSent] once every notice is saved.
     */
    fun sendAnnouncement(entrantIds: List<String>, message: String, onSent: () -> Unit = {}) {
        val problem = announcementError(message, entrantIds)
        if (problem != null) {
            _message.value = problem
            return
        }
        _message.value = "Sending..."
        viewModelScope.launch {
            var failed = 0
            for (entrantId in entrantIds) {
                val result = notificationRepo.send(entrantId, userId, "ANNOUNCEMENT", message)
                if (result.isFailure) {
                    failed++
                }
            }
            if (failed == 0) {
                _message.value = "Sent to ${entrantIds.size} entrants"
                onSent()
            } else {
                _message.value = "Could not send to $failed of ${entrantIds.size} entrants"
            }
        }
    }

    /** "Hinton Pines Â· 2027-05-07 to 2027-05-09 Â· Confirmation res1", for reservation notices. */
    private fun stayText(
        reservation: Reservation,
        // allCampsites is only filled while a screen is showing it, hence the fallback
        name: String = allCampsites.value
            .firstOrNull { it.id == reservation.campsiteId }?.name ?: "Your campsite"
    ): String {
        return "$name Â· ${reservation.checkInDate} to ${reservation.checkOutDate} Â· Confirmation ${reservation.id}"
    }

    /** The current user's notices that aren't dismissed, newest first. */
    val notifications: StateFlow<List<Notification>> = notificationRepo
        .viewNotifications(userId)
        .asState(emptyList())

    /** Every notice the current user has sent, newest first (US 02.10.02). */
    val sentNotifications: StateFlow<List<Notification>> = notificationRepo
        .viewSentNotifications(userId)
        .asState(emptyList())

    /** Every notice anyone has sent, newest first, for the admin's notification log. */
    fun allNotifications(): Flow<List<Notification>> =
        notificationRepo.viewAllNotifications()

    /** Hides a notice from the Inbox. It stays saved in Firestore as part of the notification log. */
    fun dismiss(notificationId: String): Unit {
        viewModelScope.launch {
            notificationRepo.dismiss(notificationId).onFailure {
                _message.value = "Could not dismiss: ${it.message}"
            }
        }
    }

    /** clears the screens feedback message */
    fun clearMessage() {
        _message.value = null
    }

    private fun <T> Flow<T>.asState(initial: T): StateFlow<T> =
        catch { error ->
            _message.value = "Could not load data: ${error.message}"
            emit(initial)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            initial
        )

    // LOTTERY Observed Variables for UI
    var userJoinedLotteries = lotteryRepo
        .observeLotteriesByUser(userId = userId, type = "Joined")
        .asState(emptyList())

    var userWonLotteries = lotteryRepo
        .observeLotteriesByUser(userId = userId, type = "Selected")
        .asState(emptyList())

    var userLostLotteries = lotteryRepo
        .observeLotteriesByUser(userId = userId, type = "Not Selected")
        .asState(emptyList())

    var ownerOwnedLotteries = lotteryRepo
        .observeLotteriesByOwner(ownerId = userId)
        .asState(emptyList())

    /** Open lotteries made by other owners that this owner could add campsites to (US 02.04.02) */
    val lotteriesToJoin: StateFlow<List<Lottery>> = lotteryRepo
        .observeAllLotteries()
        .map { lotteries -> lotteriesToJoin(lotteries, userId, LocalDate.now()) }
        .asState(emptyList())

    /** Adds the chosen campsites of this owner to another owner's lottery (US 02.04.02) */
    fun callAddCampsitesToLottery(lotteryID: String, campsiteIDs: List<String>) {
        viewModelScope.launch {
            try {
                lotteryRepo.addCampsitesToLottery(lotteryID, userId, campsiteIDs)
                _message.value = "Added your campsites to the lottery"
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not add campsites: ${error.message}"
            }
        }
    }

    //-------------- LOTTERY CALL FUNCTIONS; functions that bridge the FirestoreLotteryRepository and a separate Composable file --------------
    fun callJoinLottery(lotID: String, onSuccess: () -> Unit): Unit{
        viewModelScope.launch {
            try {
                val result = lotteryRepo.joinWaitlist(
                    lotteryId = lotID,
                    entrantId = userId
                )
                _message.value = when (result) {
                    JoinWaitlistResult.SUCCESS ->
                        "Successfully joined lottery."

                    JoinWaitlistResult.ALREADY_JOINED ->
                        "You have already joined this lottery."

                    JoinWaitlistResult.FULL ->
                        "This lottery is full."

                    JoinWaitlistResult.COMPLETED ->
                        "This lottery has already been completed."

                    JoinWaitlistResult.NOT_FOUND ->
                        "Error joining this lottery."
                }

                if (result == JoinWaitlistResult.SUCCESS){
                    onSuccess()
                }

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not join lottery: ${error.message}"
            }
        }
    }

    fun callLeaveLottery(lotID: String): Unit{
        viewModelScope.launch {
            lotteryRepo.leaveWaitlist(lotteryId = lotID, entrantId = userId)
        }
    }

    /** Called when Lottery is to select its winners ; called when a lottery's registration period ends; how is this implemented though */
    fun callWinnerSelection(lotID: String): Unit{
        viewModelScope.launch {
            lotteryRepo.selectWinners(lotteryId = lotID)
        }
    }

    /** Called when the app opens: draws winners for lotteries whose registration period has ended (US 02.05.01) */
    fun callDrawEndedLotteries() {
        viewModelScope.launch {
            try {
                lotteryRepo.drawEndedLotteries(LocalDate.now())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // the next app open tries again, so just log it
                println("Could not draw ended lotteries: ${error.message}")
            }
        }
    }

    /** Called when User wishes to opt out of a Won Lottery (US 01.07.01). */
    fun callDeclineOp(campID: String): Unit {
        viewModelScope.launch {
            val lotID = lotteryRepo.getLotteryID(campID)
            lotteryRepo.declineOpportunity(lotID.toString(), userId)
        }
    }

    /** Called when an Owner is viewing the details of a lottery */
    fun callViewOwnerWaitlistEntries(lotteryID: String): Flow<List<WaitlistEntry>> {
        return lotteryRepo.observeWaitlistUsersByOwner(
            lotteryId = lotteryID,
            ownerId = userId
        )
    }

    /** Called when a CampsiteDetailsScreen is opened; passes a list of lotteries this campsite is in so the User can choose*/

    fun callFindAssociatedLotteries(campsiteID: String): Flow<List<Lottery>>{
       return lotteryRepo.findAssociatedLotteries(
           campsiteID = campsiteID
       )
    }



    /** DEV TEST FUNCTION: used to reset all Waitlist Entries */
    fun resetEntries(){
        viewModelScope.launch {
            lotteryRepo.resetEntries(userId)
        }
    }

    //-------------- LOTTERY JOIN/LEAVE CALL FUNCTIONS --------------

    /**
     * Called when Owner wishes to publish their lottery.
     *
     * Since FirestoreLotteryRepository checks the userId vm provides,
     * ownerID doesn't need to be passed here.
     *
     * @returns nothing
     */
    fun callPublishLottery(
        campsiteIDs: List<String>,
        registrationPeriod: DateAvailability,
        bookingPeriod: DateAvailability,
        maxWinners: Int,
        capacity: Int?,
    ) {
        viewModelScope.launch {
            try {
                lotteryRepo.publishLottery(
                    Lottery(
                        id = "",
                        campsiteIds = campsiteIDs,
                        ownerId = userId,
                        ownerIds = listOf(userId),
                        registrationPeriod = registrationPeriod,
                        bookingPeriod = bookingPeriod,
                        maxWinners = maxWinners,
                        capacity = capacity
                    )
                )
                _message.value = "Published Lottery"
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _message.value = "Could not publish: ${error.message}"
            }
        }
    }

    /**
     * Called when Owner wishes to UPDATE an existing lottery.
     *
     * Since FirestoreLotteryRepository checks the userId vm provides,
     * ownerID doesn't need to be passed here.
     *
     * @returns nothing
     */
    fun callUpdateLottery(
        lotteryID: String,
        newCampsiteIDs: List<String>,
        newRegistrationPeriod: DateAvailability,
        newBookingPeriod: DateAvailability,
        newMaxWinners: Int,
        newCapacity: Int?
    ) {
        viewModelScope.launch {
            try {
                lotteryRepo.updateLottery(
                    Lottery(
                        id = lotteryID,
                        campsiteIds = newCampsiteIDs,
                        ownerId = userId,
                        registrationPeriod = newRegistrationPeriod,
                        bookingPeriod = newBookingPeriod,
                        maxWinners = newMaxWinners,
                        capacity = newCapacity
                    )
                )
                _message.value = "Updated Lottery"
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                println(error)
                _message.value = "Could not update: ${error.message}"
            }
        }
    }
}