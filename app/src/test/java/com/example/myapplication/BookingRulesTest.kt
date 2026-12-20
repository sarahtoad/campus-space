package com.example.myapplication

import com.example.myapplication.data.Reservation
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.SlotState
import com.example.myapplication.data.TimeSlots
import com.example.myapplication.data.UniversityRepository
import com.example.myapplication.data.loginNameOf
import com.example.myapplication.data.UserRole
import com.example.myapplication.data.roomAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class BookingRulesTest {

    private val room = "bldg_a_amphi_a"
    private val day = "2030-03-12"
    private val morning = "08:00 - 10:00"

    private fun at(date: String, time: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("$date $time")!!.time

    private fun booking(slot: String, status: ReservationStatus = ReservationStatus.APPROVED, date: String = day) =
        Reservation(
            reservationId = "$date-$slot-$status",
            roomId = room,
            roomName = "Amphi A",
            userId = "prof.smith",
            userName = "Dr. Alan Smith",
            date = date,
            timeSlot = slot,
            status = status,
            purpose = "Lecture"
        )

    // ---- Room status follows the clock ----

    @Test
    fun roomIsOccupiedOnlyWhileItsBookingIsRunning() {
        val bookings = listOf(booking(morning))

        val before = roomAvailability(room, bookings, day, null, at(day, "07:30"))
        assertFalse(before.isOccupied)
        assertEquals("Available now", before.label)

        val during = roomAvailability(room, bookings, day, null, at(day, "09:00"))
        assertTrue(during.isOccupied)
        assertEquals("Occupied now", during.label)
        assertEquals("Lecture", during.activeBooking?.purpose)

        val after = roomAvailability(room, bookings, day, null, at(day, "10:00"))
        assertFalse(after.isOccupied)
        assertNull(after.activeBooking)
        assertEquals(SlotState.ENDED, after.slots.first { it.first == morning }.second)
    }

    @Test
    fun oneBookedSlotDoesNotBlockTheRestOfTheDay() {
        val availability = roomAvailability(room, listOf(booking(morning)), day, null, at(day, "09:00"))

        assertTrue(availability.canBook)
        assertEquals(SlotState.BOOKED, availability.slots[0].second)
        assertEquals(SlotState.FREE, availability.slots[1].second)
    }

    @Test
    fun anotherDayIsOccupiedOnlyWhenEverySlotIsBooked() {
        val now = at("2030-03-10", "09:00")

        val oneSlot = roomAvailability(room, listOf(booking(morning)), day, null, now)
        assertFalse(oneSlot.isOccupied)
        assertTrue(oneSlot.canBook)

        val allSlots = roomAvailability(room, TimeSlots.ALL.map { booking(it) }, day, null, now)
        assertTrue(allSlots.isOccupied)
        assertEquals("Fully booked", allSlots.label)
        assertFalse(allSlots.canBook)
    }

    @Test
    fun pendingAndRejectedRequestsDoNotOccupyTheRoom() {
        val requests = listOf(
            booking(morning, ReservationStatus.PENDING),
            booking("10:00 - 12:00", ReservationStatus.REJECTED)
        )
        val availability = roomAvailability(room, requests, day, null, at(day, "09:00"))

        assertFalse(availability.isOccupied)
        assertTrue(availability.slots.none { it.second == SlotState.BOOKED })
    }

    @Test
    fun slotFilterGivesTheStatusOfThatSlot() {
        val bookings = listOf(booking(morning))
        val now = at("2030-03-10", "09:00")

        val booked = roomAvailability(room, bookings, day, morning, now)
        assertTrue(booked.isOccupied)
        assertFalse(booked.canBook)

        val free = roomAvailability(room, bookings, day, "13:00 - 15:00", now)
        assertFalse(free.isOccupied)
        assertTrue(free.canBook)
    }

    @Test
    fun endedSlotsCannotBeBooked() {
        val availability = roomAvailability(room, emptyList(), day, null, at(day, "17:30"))

        assertTrue(availability.slots.all { it.second == SlotState.ENDED })
        assertFalse(availability.canBook)
        assertFalse(availability.isOccupied)
    }

    @Test
    fun datesAreValidatedAndListedFromToday() {
        assertTrue(TimeSlots.isValidDate("2030-03-12"))
        assertFalse(TimeSlots.isValidDate("2030-3-12"))
        assertFalse(TimeSlots.isValidDate("2030-02-30"))
        assertFalse(TimeSlots.isValidDate("tomorrow"))

        val days = TimeSlots.upcomingDays(3, at("2030-12-31", "12:00"))
        assertEquals(listOf("2030-12-31", "2031-01-01", "2031-01-02"), days)
    }

    // ---- Several requests for a slot, a single approval ----

    @Test
    fun severalUsersCanRequestASlotButOnlyOneIsApproved() {
        val date = "2031-05-06"
        val slot = "13:00 - 15:00"
        fun request(userId: String, userName: String, role: UserRole) = UniversityRepository.requestReservation(
            roomId = "bldg_Info_lab1",
            roomName = "Lab 1",
            userId = userId,
            userName = userName,
            userRole = role,
            date = date,
            timeSlot = slot,
            purpose = "Workshop"
        )

        assertTrue(request("prof.dupont", "Prof. Jean Dupont", UserRole.TEACHER).success)
        assertTrue(request("Quanta", "Quanta Science Club", UserRole.CLUB).success)

        // The same user cannot stack two pending requests on one slot
        assertFalse(request("Quanta", "Quanta Science Club", UserRole.CLUB).success)

        val (first, second) = UniversityRepository.reservations.value
            .filter { it.roomId == "bldg_Info_lab1" && it.date == date && it.timeSlot == slot }
        assertEquals(ReservationStatus.PENDING, first.status)
        assertEquals(ReservationStatus.PENDING, second.status)

        assertTrue(UniversityRepository.updateReservationStatus(first.reservationId, ReservationStatus.APPROVED).success)

        val refused = UniversityRepository.updateReservationStatus(second.reservationId, ReservationStatus.APPROVED)
        assertFalse(refused.success)
        assertNotNull(refused.errorMessage)
        val stillPending = UniversityRepository.reservations.value.first { it.reservationId == second.reservationId }
        assertEquals(ReservationStatus.PENDING, stillPending.status)

        // Once a booking is approved, the slot no longer accepts requests
        assertFalse(request("HBC", "Hopebuds club", UserRole.CLUB).success)

        // The other request can still be rejected
        assertTrue(UniversityRepository.updateReservationStatus(second.reservationId, ReservationStatus.REJECTED).success)
    }

    // ---- Teacher account requests ----

    @Test
    fun accountRequestIsCheckedBeforeItIsSent() {
        fun problemOf(username: String, fullName: String, email: String, password: String): String? {
            var message: String? = "not called"
            UniversityRepository.requestTeacherAccount(username, fullName, email, password) { result ->
                message = if (result.success) null else result.errorMessage
            }
            return message
        }

        assertTrue(problemOf("ab", "Dr. Test", "test@univ.dz", "secret1")!!.contains("identifier"))
        assertTrue(problemOf("prof.test", "", "test@univ.dz", "secret1")!!.contains("full name"))
        assertTrue(problemOf("prof.test", "Dr. Test", "not-an-email", "secret1")!!.contains("email"))
        assertTrue(problemOf("prof.test", "Dr. Test", "test@univ.dz", "123")!!.contains("6 characters"))
        assertTrue(problemOf("prof.smith", "Dr. Test", "test@univ.dz", "secret1")!!.contains("already used"))

        // Dots, dashes and underscores are only accepted between letters or digits
        assertTrue(problemOf(".prof", "Dr. Test", "test@univ.dz", "secret1")!!.contains("identifier"))
        assertTrue(problemOf("prof..test", "Dr. Test", "test@univ.dz", "secret1")!!.contains("identifier"))
        // An identifier that would sign in as an existing account is refused
        assertTrue(problemOf("open.source", "Dr. Test", "test@univ.dz", "secret1")!!.contains("already used"))

        // Without Firebase (as in these tests) a valid request is refused with a clear message
        assertTrue(problemOf("prof.test", "Dr. Test", "test@univ.dz", "secret1")!!.contains("online mode"))
    }

    @Test
    fun identifiersBecomeSignInNames() {
        assertEquals("open.source", loginNameOf("Open Source"))
        assertEquals("prof.smith", loginNameOf("  Prof.Smith "))
    }

    // Without Firebase (as in these tests) the demo accounts are checked on the phone
    @Test
    fun signInStillWorksForBuiltInAccounts() {
        var teacher: String? = null
        UniversityRepository.signIn("prof.smith", "teacher123", UserRole.TEACHER) { teacher = it.user?.fullName }
        assertEquals("Dr. Alan Smith", teacher)

        var unknownSucceeded = true
        UniversityRepository.signIn("prof.unknown", "whatever", UserRole.TEACHER) { unknownSucceeded = it.success }
        assertFalse(unknownSucceeded)
    }
}
