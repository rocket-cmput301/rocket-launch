/**
 *  Actual Lottery Repository for actual Lottery implementations
 *
 *  Is compatible with Firestore now
 *
 *  @property firestore a reference to the Firestore Database
 *  @property lotteries A fetched collection of documents resembling Lottery objects from the Firestore
 *  @property waitlistEntries A fetched collection of documents resembling WaitlistEntry objects from the Firestore
 */

package com.example.rl_v1.repository
import com.example.rl_v1.model.JoinWaitlistResult
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.WaitlistEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/** Shuffles [waiting] and splits it into (winners, losers), with at most [maxWinners] winners. */
fun <T> drawLottery(waiting: List<T>, maxWinners: Int, random: Random = Random.Default): Pair<List<T>, List<T>> {
    val shuffled = waiting.shuffled(random)
    val count = maxWinners.coerceAtLeast(0)
    return shuffled.take(count) to shuffled.drop(count)
}

/**
 * Lotteries that are ready for their automatic draw (US 02.05.01): not drawn yet, and the
 * registration period ended before [today]. The end date is the last day entrants can join,
 * so the draw happens the day after.
 */
fun lotteriesToDraw(lotteries: List<Lottery>, today: LocalDate): List<Lottery> {
    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")   // lottery dates look like "05/07/2027"
    val result = mutableListOf<Lottery>()
    for (lottery in lotteries) {
        if (lottery.drawn || lottery.registrationPeriod.endDate.isBlank()) {
            continue
        }
        val registrationEnd = LocalDate.parse(lottery.registrationPeriod.endDate, formatter)
        if (registrationEnd < today) {
            result.add(lottery)
        }
    }
    return result
}

class FirestoreLotteryRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
): LotteryRepository {
    private val lotteries: CollectionReference = firestore.collection("lotteries")
    private val waitlistEntries: CollectionReference = firestore.collection("waitlistEntries")
    private val campsites: CollectionReference = firestore.collection("campsites")

    /** Saves a new Lottery and returns it with its generated document ID */
    override suspend fun publishLottery(lottery: Lottery): Lottery {
        require(lottery.id.isBlank()) { "This lottery already exists, update instead." }
        require(lottery.ownerId.isNotBlank()) { "An owner is required" }
        require(lottery.campsiteIds.isNotEmpty()) { "No campsites have been selected for this lottery." }
        require(lottery.registrationPeriod.startDate.isNotEmpty() && lottery.registrationPeriod.endDate.isNotEmpty()) { "Registration Period invalid." }
        require(lottery.bookingPeriod.startDate.isNotEmpty() && lottery.bookingPeriod.endDate.isNotEmpty()) { "Booking period invalid." }
        require(lottery.maxWinners > 0) { "Requires positive (>0) number of lottery winners" }

        val document = lotteries.document()
        val savedLottery = lottery.copy(id = document.id)

        checkBookingPeriodOverlap(savedLottery) //while booking periods can technically overlap, prevent it anyway since its more tedious
        document.set(savedLottery).await()
        return savedLottery
    }

    /** Updates a new lottery and returns its already existing document ID  */
    override suspend fun updateLottery(lottery: Lottery): Unit {
        require(lottery.ownerId.isNotBlank()) { "An owner is required" }
        require(lottery.campsiteIds.isNotEmpty()) { "No campsites have been selected for this lottery update." }
        require(lottery.registrationPeriod.startDate.isNotEmpty() && lottery.registrationPeriod.endDate.isNotEmpty()) { "Registration Period invalid." }
        require(lottery.bookingPeriod.startDate.isNotEmpty() && lottery.bookingPeriod.endDate.isNotEmpty()) { "Booking period invalid." }
        require(lottery.maxWinners > 0) { "Requires positive (>0) number of lottery winners" }

        val document = lotteries.document(lottery.id)
        val snapshot = document.get().await()

        require(snapshot.exists()) { "This lottery no longer exists" }

        require(snapshot.getString("ownerId") == lottery.ownerId) {                                  //actual
            "You can only edit your own lotteries"
        }

        checkBookingPeriodOverlap(lottery)      //while booking periods can technically overlap, prevent it anyway since its more tedious
        document.update(
            mapOf(
                "campsiteIds" to lottery.campsiteIds,
                "registrationPeriod" to lottery.registrationPeriod,
                "bookingPeriod" to lottery.bookingPeriod,
                "maxWinners" to lottery.maxWinners,
                "capacity" to lottery.capacity
            )
        ).await()
    }

    override suspend fun joinWaitlist(lotteryId: String, entrantId: String): JoinWaitlistResult {
        val chosenLottery = lotteries.document(lotteryId)

        //check lottery exists
        val lotterySnapshot = chosenLottery.get().await()
        val lottery = lotterySnapshot.toObject(Lottery::class.java) ?: return JoinWaitlistResult.NOT_FOUND

        //make sure the Entrant doesn't already have an entry for this Lottery
        val exists = waitlistEntries
            .whereEqualTo("entrantId", entrantId)
            .whereEqualTo("lotteryId", lotteryId)
            .limit(1)
            .get().await()
        if (!exists.isEmpty) { return JoinWaitlistResult.ALREADY_JOINED }       //detects properly

        //check if lottery can accept new entrants
        if (!updateAndCheckStatus(chosenLottery)) {
            return when (lottery.status) {
                "FULL" -> JoinWaitlistResult.FULL
                "COMPLETED" -> JoinWaitlistResult.COMPLETED
                else -> JoinWaitlistResult.NOT_FOUND
            }
        }

        val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
        val newEntry = WaitlistEntry(
            id = entrantId,
            lotteryId = lotteryId,
            entrantId = entrantId,
            joinedAt = LocalDate.now().format(formatter),
            status = "WAITING"                                                          //technically don't need to specify, but it's easier for completeness
        )
        waitlistEntries.document("${lotteryId}_$entrantId").set(newEntry).await()              // one fixed id per entrant and lottery, so a double tap writes the same entry instead of a second one

        return JoinWaitlistResult.SUCCESS
        /*
        else{   //the lottery doesn't exist (prints 'null'), is full (prints 'FULL'), or is closed (prints 'COMPLETED') |
            // NOTE: ALL LOGIC IS ALREADY ACCOUNTED FOR IN CAMPSITEDETAILSSCREEN BUT DOES NOT NOTIFY THE USER OF THESE CONDITIONS PREVENTING THEM FROM JOINING
            println(chosenLottery.get().await().toObject(Lottery::class.java)?.status)
        }*/
    }


    override suspend fun leaveWaitlist(lotteryId: String, entrantId: String): Unit {
        //make sure Entry exists
        val exists = waitlistEntries
            .whereEqualTo("entrantId", entrantId)
            .whereEqualTo("lotteryId", lotteryId)
            .limit(1)
            .get().await()
        if (!exists.isEmpty){
            for (document in exists.documents){
                document.reference.delete().await()
            }
            //doesn't need to notify User since it disappears on their UI --

            // Recalculate lottery status after removal
            val lotteryDocument = lotteries.document(lotteryId)
            updateAndCheckStatus(lotteryDocument)
        }
    }

    /**
     *  Helper function for observeLotteriesByUser
     *
     *  @returns a Flow list of WaitlistEntries
     */
    override fun observeEntriesByUser(userId: String): Flow<List<WaitlistEntry>> = callbackFlow{
        val query = waitlistEntries.whereEqualTo("entrantId", userId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null){
                close(error)
            }
            else if (snapshot != null){
                val entryList = snapshot.documents.mapNotNull { document ->
                    document.toObject(WaitlistEntry::class.java)?.copy(id = document.id)
                }
                trySend(entryList)
            }
        }
        awaitClose { listener.remove() }
    }

    override fun observeLotteriesByUser(userId: String, type: String): Flow<List<Lottery>>{
        return combine(observeAllLotteries(), observeEntriesByUser(userId)) { lotteries, entries ->
            when (type) {
                "Selected" -> {     //return a Flow List of Lotteries the User has won (been randomly selected in)
                    val eligibleLotteries = lotteries.filter {it.status == "OPEN" || it.status == "COMPLETED"}
                    val userWonEntries = entries.filter {
                        it.entrantId == userId &&
                                it.lotteryId in eligibleLotteries.map { lottery -> lottery.id } &&
                                it.status == "WON"
                    }
                    userWonEntries.mapNotNull { entry ->
                        eligibleLotteries.find { it.id == entry.lotteryId }
                    }
                }

                "Joined" -> {   //return a Flow List of Lotteries the User has Joined
                    val openLotteries = lotteries.filter { it.status == "OPEN" || it.status == "FULL" } //even if the lottery is full, you should still be able to see you're in it

                    val userWaitlistEntries = entries.filter {
                        it.entrantId == userId &&
                                it.lotteryId in openLotteries.map { lottery -> lottery.id } &&
                                it.status == "WAITING"
                    }

                    userWaitlistEntries.mapNotNull { entry ->
                        openLotteries.find { it.id == entry.lotteryId }
                    }
                }
                "Not Selected" -> { //return a Flow List of Lotteries the User has lost
                    val eligibleLotteries = lotteries.filter { it.status == "OPEN" || it.status == "COMPLETED"}     //technically should be just 'COMPLETED' but keeping open anyway
                    val userLostEntries = entries.filter {
                        it.entrantId == userId &&
                                it.lotteryId in eligibleLotteries.map { lottery -> lottery.id } &&
                                it.status == "TERMINATED"
                    }
                    userLostEntries.mapNotNull { entry ->
                        eligibleLotteries.find { it.id == entry.lotteryId }
                    }
                }
                else -> emptyList()
            }.distinctBy { it.id }  // an entrant with two entries in one lottery would list it twice and crash the Activity list
        }
    }

    override fun observeAllLotteries(): Flow<List<Lottery>> = callbackFlow{
        val listener = lotteries.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                val lotteryList = snapshot.documents.mapNotNull { document ->
                    document.toObject(Lottery::class.java)
                        ?.copy(id = document.id)
                }
                trySend(lotteryList)
            }
        }
        awaitClose { listener.remove() }
    }

    override fun observeLotteriesByOwner(ownerId: String): Flow<List<Lottery>> = callbackFlow{        //not needed by a user story; but needed by Manage Campsites -> Lottery Screen
        // every owner in a lottery is in its ownerIds list, so shared lotteries show up too
        val query = lotteries.whereArrayContains("ownerIds", ownerId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null){
                close(error)
            }
            else if (snapshot != null){
                val entryList = snapshot.documents.mapNotNull { document ->
                    document.toObject(Lottery::class.java)?.copy(id = document.id)
                }
                trySend(entryList)
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addCampsitesToLottery(lotteryId: String, ownerId: String, campsiteIds: List<String>) {
        require(campsiteIds.isNotEmpty()) { "Select at least one of your campsites." }

        // arrayUnion adds to the lists without removing what the other owners already put in.
        // It takes each id separately, so the * passes the list's items one by one.
        lotteries.document(lotteryId).update(
            mapOf(
                "campsiteIds" to FieldValue.arrayUnion(*campsiteIds.toTypedArray()),
                "ownerIds" to FieldValue.arrayUnion(ownerId)
            )
        ).await()
    }

    override fun observeWaitlistUsersByOwner(lotteryId: String, ownerId: String): Flow<List<WaitlistEntry>> = callbackFlow {
        val query = waitlistEntries
            .whereEqualTo("lotteryId", lotteryId)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                val entryList = snapshot.documents.mapNotNull { document ->
                    document.toObject(WaitlistEntry::class.java)
                        ?.copy(id = document.id)
                }
                trySend(entryList)
            }
        }
        awaitClose { listener.remove() }
    }

    override fun notifyWaitlistUsers(campsiteId: String, ownerId: String) {                       //US 02.10.01
        TODO("Not yet implemented")
    }

    /**
     * Draws [lotteryId]: winners become WON (US 01.03.01) and everyone else still waiting becomes TERMINATED (US 01.03.02).
     * Each entrant also gets a saved SELECTED or NOT SELECTED notice, written in the same batch.
     * Returns the number of winners.
     */
    override suspend fun selectWinners(lotteryId: String): Int {
        requireNotNull(FirebaseAuth.getInstance().currentUser?.uid) { "Sign in before drawing a lottery" }
        val chosenLottery = lotteries.document(lotteryId).get().await().toObject(Lottery::class.java)
            ?: error("Lottery $lotteryId not found")
        // The notices come from the lottery's owner, even when another user's phone runs the
        // automatic draw (US 02.05.01), so they show in the owner's sent notifications (US 02.10.02)
        val ownerId = chosenLottery.ownerId
        val campsiteNames = chosenLottery.campsiteIds
            .mapNotNull { firestore.collection("campsites").document(it).get().await().getString("name") }
            .joinToString()
        // only entries still in the draw, so drawing again can't re-pick a winner or a loser
        val waiting = waitlistEntries
            .whereEqualTo("lotteryId", lotteryId)
            .whereEqualTo("status", "WAITING")
            .get()
            .await()
            .documents
        val (winners, losers) = drawLottery(waiting, chosenLottery.maxWinners)

        // One batch, so every entry and its notice save together or none do.
        // shortcut: a batch holds 500 writes (2 per entrant here); split it if a lottery ever has more than 250 waiting entrants.
        val notifications = firestore.collection("notifications")
        val batch = firestore.batch()
        for (winner in winners) {
            batch.update(winner.reference, "status", "WON")
            batch.set(notifications.document(), noticeData(
                winner.getString("entrantId").orEmpty(), ownerId, "SELECTED",
                "$campsiteNames · Choose your dates before ${chosenLottery.bookingPeriod.endDate}"
            ))
        }
        for (loser in losers) {
            batch.update(loser.reference, "status", "TERMINATED")
            batch.set(notifications.document(), noticeData(
                loser.getString("entrantId").orEmpty(), ownerId, "NOT SELECTED",
                "$campsiteNames · You were not picked this time"
            ))
        }
        batch.update(lotteries.document(lotteryId), "status", "COMPLETED")  //deem the lottery as completed
        batch.commit().await()

        return winners.size
    }

    override suspend fun drawEndedLotteries(today: LocalDate): Int {
        val allLotteries = lotteries.get().await().documents.mapNotNull { document ->
            document.toObject(Lottery::class.java)?.copy(id = document.id)
        }

        var drawnCount = 0
        for (lottery in lotteriesToDraw(allLotteries, today)) {
            val document = lotteries.document(lottery.id)

            // Two phones could open the app at the same time. The transaction reads "drawn" and
            // sets it to true in one step, so only one of them gets to draw this lottery.
            val claimed = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(document)
                if (snapshot.getBoolean("drawn") == true) {
                    false
                } else {
                    transaction.update(document, "drawn", true)
                    true
                }
            }.await()

            if (claimed) {
                selectWinners(lottery.id)
                drawnCount++
            }
        }
        return drawnCount
    }

    /*
    EXTERNAL FUNCTIONS ----------
     */

    /**
     *  Extension function that updates a Lottery's status and returns a boolean on if it is still possible to join
     *
     *  Defined here in LotteryRepository to preserve Lottery as a data class
     *  Currently checks eligibility by:
     *      - lottery size has less than lottery capacity
     *      - current date is within the registration period
     *
     *  @returns Boolean : true if the lottery is still eligible to join false otherwise
     */
    override suspend fun updateAndCheckStatus(lotteryDocument: DocumentReference): Boolean{
        val entryCount = waitlistEntries
            .whereEqualTo("lotteryId",lotteryDocument.id)    //find matching lotteries
            .get()
            .await()
            .size()

        //check capacity eligibility if owner optionally set capacity
        val actualLottery = lotteryDocument.get().await().toObject(Lottery::class.java)
        if (actualLottery?.capacity != null && entryCount >= actualLottery.capacity){
            //actualLottery.status = "FULL"
            lotteryDocument.update("status", "FULL").await()
            println("full now")
            return false
        }
        else if (actualLottery == null){    //this lottery doesn't exist
            println("dne")
            return false
        }

        //check registration eligibility
        val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
        val registrationStart = LocalDate.parse(actualLottery.registrationPeriod.startDate, formatter)
        val registrationEnd = LocalDate.parse(actualLottery.registrationPeriod.endDate, formatter)
        val currentDate = LocalDate.now()
        val todayEligible = (currentDate >= registrationStart) && (currentDate <= registrationEnd)

        if (!todayEligible){
            //actualLottery.status = "CLOSED"
            lotteryDocument.update("status", "CLOSED").await()
            println("lott is closed")
            return false
        }

        //else, the lottery is open
        //actualLottery.status = "OPEN"
        lotteryDocument.update("status", "OPEN").await()
        return true
    }

    override suspend fun getLotteryID(campID: String): String?{
        val snapshot = lotteries
            .whereArrayContains("campsiteIds", campID)
            .limit(1)
            .get()
            .await()
        return snapshot.documents.firstOrNull()?.id
    }

    override suspend fun getWaitlistEntry(
        entrantId: String,
        lotteryId: String
    ): WaitlistEntry? {
        val snapshot = waitlistEntries
            .whereEqualTo("entrantId", entrantId)
            .whereEqualTo("lotteryId", lotteryId)
            .limit(1)
            .get()
            .await()

        return snapshot.documents.firstOrNull()
            ?.toObject(WaitlistEntry::class.java)
    }

    /**
     *  Targets a User's WaitlistEntry for a lottery to decline the opportunity had they own the lottery
     *
     *  Called by ViewModel.callDeclineOp()
     *
     *  @returns nothing
     */
    override suspend fun declineOpportunity(lotteryID: String, entrantID: String): Unit{
        val chosenEntry = waitlistEntries                                                    //fetch the winning entry
            .whereEqualTo("lotteryId", lotteryID)
            .whereEqualTo("entrantId", entrantID)
            .limit(1)
            .get()
            .await()
        for (entry in chosenEntry.documents){                                               //for loop may not be the best way to do this but its the only way I know right now
            if (entry.toObject(WaitlistEntry::class.java)?.status == "WON"){    //check if its a winning entry (it should be)
                entry.reference.update("status","TERMINATED").await()        //only then, change it to terminated

                //OPTIONALLY let the User provide a reason
            }
        }
    }

    override suspend fun resetEntries(userID: String){
        val toDelete = waitlistEntries
            .whereEqualTo("entrantId", userID)
            .get()
            .await()
        for (entry in toDelete.documents){
            entry.reference.delete()
        }
    }

    /*
    override suspend fun findAssociatedLotteries(campsiteID: String): Flow<List<Lottery>> {
    }*/

    override fun findAssociatedLotteries(campsiteID: String): Flow<List<Lottery>> = callbackFlow{        //not needed by a user story; but needed for campsites-lotteries many to many relationship (for 'Join Waitlist' Button)
        val query = lotteries.whereArrayContains("campsiteIds", campsiteID)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null){
                close(error)
            }
            else if (snapshot != null){
                val entryList = snapshot.documents.mapNotNull { document ->
                    document.toObject(Lottery::class.java)?.copy(id = document.id)
                }
                trySend(entryList)
            }
        }
        awaitClose { listener.remove() }
    }


    override suspend fun checkBookingPeriodOverlap(lottery: Lottery) {
        val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
        val campsites = campsites

        val newStart = LocalDate.parse(lottery.bookingPeriod.startDate, formatter)
        val newEnd = LocalDate.parse(lottery.bookingPeriod.endDate, formatter)

        val existingLotteries = lotteries.get().await()

        for (document in existingLotteries.documents) {

            if (document.id == lottery.id) continue

            val existing = document.toObject(Lottery::class.java) ?: continue

            // Ignore completed lotteries
            if (existing.status == "COMPLETED") continue

            // Check for shared campsites
            val sharedCampsites = lottery.campsiteIds
                .intersect(existing.campsiteIds.toSet())

            if (sharedCampsites.isEmpty()) continue

            // Convert campsite IDs into campsite names
            val campsiteNames = sharedCampsites.mapNotNull { campsiteId ->
                val campsite = campsites.document(campsiteId).get().await()
                campsite.getString("name")
            }

            val existingStart = LocalDate.parse(
                existing.bookingPeriod.startDate, formatter
            )

            val existingEnd = LocalDate.parse(
                existing.bookingPeriod.endDate, formatter
            )

            val overlaps = newStart <= existingEnd &&
                    newEnd >= existingStart

            require(!overlaps) {
                "Booking period overlaps with another lottery for campsite(s): $campsiteNames"
                //"Booking period overlaps with another lottery for campsite(s): $sharedCampsites"  //if you want to show ids instead
            }
        }
    }
}