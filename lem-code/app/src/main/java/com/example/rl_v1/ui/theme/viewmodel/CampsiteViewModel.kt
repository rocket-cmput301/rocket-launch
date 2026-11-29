package com.example.rl_v1.ui.theme.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.DateAvailability
import com.example.rl_v1.model.Filters
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.MapSearchArea
import com.example.rl_v1.model.NearbySearchArea
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.repository.CampsiteRepository
import com.example.rl_v1.repository.FirestoreCampsiteRepository
import com.example.rl_v1.repository.FirestoreLotteryRepository
import com.example.rl_v1.repository.FirestoreReservationRepository
import com.example.rl_v1.repository.LotteryRepository
import com.example.rl_v1.repository.ReservationRepository
import com.example.rl_v1.repository.stayNights
import com.example.rl_v1.search.filterBy
import com.example.rl_v1.search.search
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * connects campsite and reservation screens to Firestore.
 * lottery eligibility is not implemented as of now
 */
class CampsiteViewModel(
    private val campsiteRepo: CampsiteRepository = FirestoreCampsiteRepository(),
    private val reservationRepo: ReservationRepository = FirestoreReservationRepository(),
    private val lotteryRepo: LotteryRepository = FirestoreLotteryRepository(),
    private val userId: String = requireNotNull(
        FirebaseAuth.getInstance().currentUser?.uid
    ) { "sign in before creating CampsiteViewModel" }
) : ViewModel() {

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

    /** all campsites narrowed by the search text. */
    val searchedCampsites: StateFlow<List<Campsite>> =
        combine(allCampsites, _searchQuery) { list, query ->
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
        onDone: () -> Unit = {}
    ) {
        if (publishing) return

        publishing = true
        _message.value = "Publishing..."

        viewModelScope.launch {
            try {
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
                        imageUrl = imageUrl?.trim()?.ifEmpty { null },
                        rules = rules.trim(),
                        cancellationPolicy = cancellationPolicy.trim(),
                        availability = DateAvailability(
                            startDate = availableFrom.trim(),
                            endDate = availableTo.trim()
                        ),
                        lottery = Lottery(
                            registrationPeriod = DateAvailability(
                                availableFrom.trim(),
                                availableTo.trim()
                            )
                        ) // test
                        // lottery = Lottery()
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

    /** saves edits to one of the current user's campsites; [onDone] runs only on success. */
    fun update(campsite: Campsite, onDone: () -> Unit = {}) {
        if (updating) return

        updating = true
        _message.value = "Saving..."

        viewModelScope.launch {
            try {
                campsiteRepo.updateCampsite(campsite, userId)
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
    fun reject(reservation: Reservation) {
        _message.value = "Rejecting..."

        viewModelScope.launch {
            val result = reservationRepo.reject(reservation.id, userId)

            if (result.isSuccess) {
                _message.value = "Reservation rejected"
            } else {
                _message.value =
                    "Could not reject: ${result.exceptionOrNull()?.message}"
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

    var userWonLotteries = lotteryRepo // implementing currently
        .observeLotteriesByUser(userId = userId, type = "Selected")
        .asState(emptyList())

    var userLostLotteries = lotteryRepo // not implemented yet
        .observeLotteriesByUser(userId = userId, type = "Not Selected")
        .asState(emptyList())

    // LOTTERY JOIN/LEAVE call functions
    fun callJoinLottery(campID: String) {
        viewModelScope.launch {
            val lotID = lotteryRepo.getLotteryID(campID)
            lotteryRepo.joinWaitlist(
                lotteryId = lotID.toString(),
                entrantId = userId
            )
        }
    }

    fun callLeaveLottery(campID: String): Unit {
        viewModelScope.launch {
            val lotID = lotteryRepo.getLotteryID(campID)
            lotteryRepo.leaveWaitlist(
                lotteryId = lotID.toString(),
                entrantId = userId
            )
        }
    }

    /** Called when Lottery is to select its winners; called when a lottery's registration period ends. */
    fun callWinnerSelection(campID: String): Unit {
        viewModelScope.launch {
            val lotID = lotteryRepo.getLotteryID(campID = campID)
            lotteryRepo.selectWinners(lotteryId = lotID.toString())
        }
    }

    /** Called when User wishes to opt out of a Won Lottery (US 01.07.01). */
    fun callDeclineOp(campID: String): Unit {
        viewModelScope.launch {
            val lotID = lotteryRepo.getLotteryID(campID)
            lotteryRepo.declineOpportunity(lotID.toString(), userId)
        }
    }

    /** DEV TEST FUNCTION: used to reset all Waitlist Entries. */
    fun resetEntries() {
        viewModelScope.launch {
            lotteryRepo.resetEntries(userId)
        }
    }
}