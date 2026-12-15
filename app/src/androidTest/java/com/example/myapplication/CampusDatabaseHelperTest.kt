package com.example.myapplication

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.CampusDatabaseHelper
import com.example.myapplication.data.ChatMessage
import com.example.myapplication.data.Reservation
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.UserRole
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CampusDatabaseHelperTest {

    private lateinit var dbHelper: CampusDatabaseHelper

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Passing null creates an in-memory SQLite database for isolated testing
        dbHelper = CampusDatabaseHelper(context, databaseName = null)
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun seededDatabaseContainsUsersAnd75Rooms() {
        val rooms = dbHelper.getAllRooms()
        assertEquals(75, rooms.size)

        val admin = dbHelper.findUser("admin", UserRole.ADMIN)
        assertNotNull(admin)
        assertEquals("System Administrator", admin?.fullName)

        val invalidAdmin = dbHelper.findUser("prof.smith", UserRole.ADMIN)
        assertNull(invalidAdmin)
    }

    @Test
    fun insertAndUpdateReservationPersistsInSqlite() {
        val initialCount = dbHelper.getAllReservations().size
        val newRes = Reservation(
            reservationId = "test_res_1",
            roomId = "room_1",
            roomName = "Amphi Informatique",
            userId = "prof.smith",
            userName = "Dr. Alan Smith",
            userRole = UserRole.TEACHER,
            date = "2023-12-01",
            timeSlot = "08:00 - 10:00",
            status = ReservationStatus.PENDING,
            purpose = "SQLite Integration Test"
        )
        dbHelper.insertReservation(newRes)

        val afterInsert = dbHelper.getAllReservations()
        assertEquals(initialCount + 1, afterInsert.size)
        assertEquals(ReservationStatus.PENDING, afterInsert.last().status)

        dbHelper.updateReservationStatus("test_res_1", ReservationStatus.APPROVED)
        val updated = dbHelper.getAllReservations().first { it.reservationId == "test_res_1" }
        assertEquals(ReservationStatus.APPROVED, updated.status)
    }

    @Test
    fun insertMessagePersistsInSqlite() {
        val initialCount = dbHelper.getAllMessages().size
        val msg = ChatMessage(
            messageId = "test_msg_1",
            senderId = "club.robotics",
            senderName = "Robotics & AI Club",
            text = "Meeting moved to TP Informatique 1.",
            timestamp = System.currentTimeMillis(),
            senderRole = UserRole.CLUB
        )
        dbHelper.insertMessage(msg)

        val allMessages = dbHelper.getAllMessages()
        assertEquals(initialCount + 1, allMessages.size)
        assertEquals("Meeting moved to TP Informatique 1.", allMessages.last().text)
        assertEquals(UserRole.CLUB, allMessages.last().senderRole)
    }
}
