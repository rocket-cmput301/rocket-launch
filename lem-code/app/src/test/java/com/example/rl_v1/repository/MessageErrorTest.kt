package com.example.rl_v1.repository

import com.example.rl_v1.model.Reservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MessageErrorTest {

    private val reservation = Reservation(
        id = "r1", campsiteId = "c1", ownerId = "owner", entrantId = "camper",
        checkInDate = "2027-05-07", checkOutDate = "2027-05-09",
        numberOfGuests = 2, totalPrice = 100.0
    )

    @Test fun ownerCanMessage() {
        assertNull(messageError(reservation, "owner", "See you Friday!"))
    }

    @Test fun entrantCanReply() {
        assertNull(messageError(reservation, "camper", "Thanks, see you then"))
    }

    @Test fun someoneElseCannotMessage() {
        assertEquals("You can only message about your own reservations", messageError(reservation, "stranger", "Hi"))
    }

    @Test fun emptyMessageIsRefused() {
        assertEquals("Write a message first", messageError(reservation, "owner", ""))
    }

    @Test fun onlySpacesIsRefused() {
        assertEquals("Write a message first", messageError(reservation, "owner", "   "))
    }

    @Test fun messageOf1000CharactersIsAllowed() {
        assertNull(messageError(reservation, "owner", "a".repeat(1000)))
    }

    @Test fun messageOver1000CharactersIsRefused() {
        assertEquals("Messages can be at most 1000 characters", messageError(reservation, "owner", "a".repeat(1001)))
    }

    @Test fun strangerIsCheckedBeforeEmptyText() {
        assertEquals("You can only message about your own reservations", messageError(reservation, "stranger", ""))
    }
}
