package com.example.rl_v1.ui

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.CampsiteStatus
import com.example.rl_v1.model.JoinWaitlistResult
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.Notification
import com.example.rl_v1.model.Rating
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.model.WaitlistEntry
import com.example.rl_v1.repository.CampsiteRepository
import com.example.rl_v1.repository.FirestoreLotteryRepository
import com.example.rl_v1.repository.LotteryRepository
import com.example.rl_v1.model.Message
import com.example.rl_v1.repository.MessageRepository
import com.example.rl_v1.repository.NotificationRepository
import com.example.rl_v1.repository.RatingRepository
import com.example.rl_v1.repository.ReservationRepository
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import com.google.firebase.firestore.DocumentReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Keeps campsites in a list instead of Firestore, so UI tests don't need the internet. */
class FakeCampsiteRepository(campsites: List<Campsite>) : CampsiteRepository {

    val campsites = MutableStateFlow(campsites)

    override suspend fun publishCampsite(campsite: Campsite): Campsite {
        val saved = campsite.copy(id = "new-campsite")
        campsites.value += saved
        return saved
    }

    override fun observeAllCampsites(): Flow<List<Campsite>> {
        return campsites
    }

    override fun observeCampsitesByOwner(ownerId: String): Flow<List<Campsite>> {
        return campsites
    }

    override suspend fun updateCampsite(campsite: Campsite, ownerId: String) {
    }

    override suspend fun setCampsiteRemovedByAdmin(campsiteId: String, removed: Boolean) {
        val status = if (removed) CampsiteStatus.REMOVED else CampsiteStatus.ACTIVE
        campsites.value = campsites.value.map { if (it.id == campsiteId) it.copy(status = status) else it }
    }
}

/** Keeps reservations in a list instead of Firestore, so UI tests don't need the internet. */
class FakeReservationRepository(reservations: List<Reservation>) : ReservationRepository {

    val reservations = MutableStateFlow(reservations)

    override suspend fun book(
        campsiteId: String,
        entrantId: String,
        checkInDate: String,
        checkOutDate: String,
        numberOfGuests: Int,
        totalPrice: Double
    ): Result<Reservation> {
        val reservation = Reservation(id = "new-reservation", campsiteId = campsiteId)
        return Result.success(reservation)
    }

    override fun viewEntrantReservations(entrantId: String): Flow<List<Reservation>> {
        return reservations
    }

    override fun viewOwnerReservations(ownerId: String): Flow<List<Reservation>> {
        return reservations
    }

    override suspend fun reject(reservationId: String, ownerId: String): Result<Unit> {
        val updated = mutableListOf<Reservation>()
        for (reservation in reservations.value) {
            if (reservation.id == reservationId) {
                updated.add(reservation.copy(status = "rejected"))
            } else {
                updated.add(reservation)
            }
        }
        reservations.value = updated
        return Result.success(Unit)
    }

    override suspend fun cancel(reservationId: String, entrantId: String): Result<Unit> {
        reservations.value = reservations.value.map {
            if (it.id == reservationId) it.copy(status = "cancelled") else it
        }
        return Result.success(Unit)
    }
}

/** Keeps every user's notices in one list, newest first, instead of Firestore. */
class FakeNotificationRepository(notifications: List<Notification> = emptyList()) : NotificationRepository {

    val notifications = MutableStateFlow(notifications)

    override suspend fun send(userId: String, sentBy: String, type: String, message: String): Result<Unit> {
        val notice = Notification("notice-${notifications.value.size}", userId, sentBy, type, message)
        notifications.value = listOf(notice) + notifications.value
        return Result.success(Unit)
    }

    override fun viewNotifications(userId: String): Flow<List<Notification>> =
        notifications.map { list -> list.filter { it.userId == userId && !it.dismissed } }

    override fun viewSentNotifications(senderId: String): Flow<List<Notification>> =
        notifications.map { list -> list.filter { it.sentBy == senderId } }

    override fun viewAllNotifications(): Flow<List<Notification>> = notifications

    override suspend fun dismiss(notificationId: String): Result<Unit> {
        notifications.value = notifications.value.map {
            if (it.id == notificationId) it.copy(dismissed = true) else it
        }
        return Result.success(Unit)
    }
}

/** Returns fixed lists for the lotteries the user won and lost; the rest isn't faked yet. */
class FakeLotteryRepository(
    private val won: List<Lottery> = emptyList(),
    private val lost: List<Lottery> = emptyList()
): LotteryRepository{
    override suspend fun publishLottery(lottery: Lottery): Lottery {
        TODO("Not yet implemented")
    }

    override suspend fun updateLottery(lottery: Lottery) {
        TODO("Not yet implemented")
    }

    override suspend fun joinWaitlist(lotteryId: String, entrantId: String): JoinWaitlistResult{
        TODO("Not yet implemented")
    }

    override suspend fun leaveWaitlist(lotteryId: String, entrantId: String) {
        TODO("Not yet implemented")
    }

    override fun observeEntriesByUser(userId: String): Flow<List<WaitlistEntry>> {
        TODO("Not yet implemented")
    }

    // the view model calls this when it's created, so it must not throw
    override fun observeLotteriesByUser(
        userId: String,
        type: String
    ): Flow<List<Lottery>> = flowOf(
        when (type) {
            "Selected" -> won
            "Not Selected" -> lost
            else -> emptyList()
        }
    )

    // the view model calls this when it's created, so it must not throw
    override fun observeAllLotteries(): Flow<List<Lottery>> = flowOf(won + lost)

    override fun observeLotteriesByOwner(ownerId: String): Flow<List<Lottery>> {
        return emptyFlow()          //roughly 10-11 UI tests fail if this isn't implemented, but they don't actually need this implementation, so just fill with an empty return
    }

    override suspend fun addCampsitesToLottery(lotteryId: String, ownerId: String, campsiteIds: List<String>) {
        TODO("Not yet implemented")
    }

    override fun observeWaitlistUsersByOwner(
        lotteryId: String,
        ownerId: String
    ): Flow<List<WaitlistEntry>> {
        TODO("Not yet implemented")
    }

    override fun notifyWaitlistUsers(campsiteId: String, ownerId: String) {
        TODO("Not yet implemented")
    }

    override suspend fun selectWinners(lotteryId: String): Int {
        TODO("Not yet implemented")
    }

    override suspend fun drawEndedLotteries(today: java.time.LocalDate): Int {
        return 0        // the UI tests have no lotteries to draw
    }

    override suspend fun updateAndCheckStatus(lotteryDocument: DocumentReference): Boolean {
        TODO("Not yet implemented")
    }

    override suspend fun getLotteryID(campID: String): String? {
        TODO("Not yet implemented")
    }

    override suspend fun getWaitlistEntry(
        entrantId: String,
        lotteryId: String
    ): WaitlistEntry? {
        TODO("Not yet implemented")
    }

    override suspend fun declineOpportunity(lotteryID: String, entrantID: String) {
        TODO("Not yet implemented")
    }

    override suspend fun resetEntries(userID: String) {
        TODO("Not yet implemented")
    }

    override fun findAssociatedLotteries(campsiteID: String): Flow<List<Lottery>> {
        TODO("Not yet implemented")
    }

    override suspend fun checkBookingPeriodOverlap(lottery: Lottery) {
        TODO("Not yet implemented")
    }
}

/** Two campsites used by most of the UI tests. */
val hintonPines = Campsite(
    id = "hinton",
    ownerId = "test-user",
    name = "Hinton Pines",
    location = "Hinton, AB",
    maxOccupancy = 6,
    pricePerNight = 65.0,
    rules = "Quiet hours 10 pm to 7 am",
    cancellationPolicy = "Free cancellation up to 7 days before"
)

val lakeView = Campsite(
    id = "lake",
    ownerId = "test-user",
    name = "Lake View",
    location = "Canmore, AB",
    maxOccupancy = 4,
    pricePerNight = 40.0
)

/** A reservation on Hinton Pines. */
val testReservation = Reservation(
    id = "res1",
    campsiteId = "hinton",
    ownerId = "test-user",
    entrantId = "test-user",
    checkInDate = "2027-05-07",
    checkOutDate = "2027-05-09",
    numberOfGuests = 2,
    totalPrice = 130.0
)

/** Keeps messages in a list instead of Firestore. */
class FakeMessageRepository : MessageRepository {

    val messages = MutableStateFlow(listOf<Message>())

    override suspend fun sendMessage(reservation: Reservation, senderId: String, text: String): Result<Message> {
        val message = Message(id = "msg${messages.value.size}", reservationId = reservation.id, senderId = senderId, text = text)
        messages.value = messages.value + message
        return Result.success(message)
    }

    override fun observeMessages(reservationId: String, userId: String): Flow<List<Message>> {
        return messages
    }

    override fun observeAllMessages(): Flow<List<Message>> {
        return messages
    }
}

/** Keeps ratings in a list instead of Firestore. */
class FakeRatingRepository(ratings: List<Rating> = emptyList()) : RatingRepository {
    val ratings = MutableStateFlow(ratings)

    override suspend fun rateCampsite(campsiteId: String, userId: String, stars: Int, review: String?): Result<Unit> {
        val rating = Rating(campsiteId + "_" + userId, campsiteId, userId, stars, 0, review ?: "")
        ratings.value = listOf(rating) + ratings.value.filter { it.id != rating.id }
        return Result.success(Unit)
    }

    override fun observeRatings(campsiteId: String): Flow<List<Rating>> =
        ratings.map { list -> list.filter { it.campsiteId == campsiteId } }

    override fun observeAllRatings(): Flow<List<Rating>> = ratings

    override suspend fun removeRating(rating: Rating): Result<Unit> {
        ratings.value = ratings.value.filter { it.id != rating.id }
        return Result.success(Unit)
    }
}

/** A view model that uses the fake repositories and a made up user id. */
fun fakeViewModel(
    campsites: FakeCampsiteRepository = FakeCampsiteRepository(listOf(hintonPines, lakeView)),
    reservations: FakeReservationRepository = FakeReservationRepository(emptyList()),
    lotteries: FakeLotteryRepository = FakeLotteryRepository(),
    notifications: FakeNotificationRepository = FakeNotificationRepository(),
    messages: FakeMessageRepository = FakeMessageRepository()
): CampsiteViewModel {
    return CampsiteViewModel(campsites, reservations, lotteries, userId = "test-user", notificationRepo = notifications, messageRepo = messages, ratingRepo = FakeRatingRepository())
}
