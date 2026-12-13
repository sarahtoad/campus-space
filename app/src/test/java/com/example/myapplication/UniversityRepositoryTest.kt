package com.example.myapplication

import com.example.myapplication.data.UniversityRepository
import com.example.myapplication.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversityRepositoryTest {

    @Test
    fun testRoomsGeneration() {
        val rooms = UniversityRepository.rooms.value
        // Total rooms should be 75 (5 departments * 15 rooms per dept)
        assertEquals(75, rooms.size)

        val departments = setOf("Informatique", "SM", "SNV", "Math", "Architecture")
        val roomDepartments = rooms.map { it.department }.toSet()

        // Verify all 5 departments are present
        assertEquals(departments, roomDepartments)
    }

    @Test
    fun testReservationFlow() {
        val initialCount = UniversityRepository.reservations.value.size
        UniversityRepository.requestReservation(
            roomId = "amphi_1",
            roomName = "Amphi Informatique",
            userId = "user_123",
            userName = "Dr. Test",
            userRole = UserRole.TEACHER,
            date = "2023-11-25",
            timeSlot = "10:00 - 12:00",
            purpose = "AI Conference"
        )
        val updatedReservations = UniversityRepository.reservations.value
        assertEquals(initialCount + 1, updatedReservations.size)
        assertEquals("Amphi Informatique", updatedReservations.last().roomName)
    }

    @Test
    fun testChatFlowAndSpectateurRestriction() {
        assertFalse(UniversityRepository.canAccessChat(UserRole.SPECTATEUR))
        assertTrue(UniversityRepository.canAccessChat(UserRole.TEACHER))
        assertTrue(UniversityRepository.canAccessChat(UserRole.CLUB))
        assertTrue(UniversityRepository.canAccessChat(UserRole.ADMIN))

        val beforeSpectatorAttempt = UniversityRepository.messages.value.size
        UniversityRepository.sendMessage(
            senderId = "guest_1",
            senderName = "Visitor",
            text = "Should not be posted",
            senderRole = UserRole.SPECTATEUR
        )
        assertEquals(beforeSpectatorAttempt, UniversityRepository.messages.value.size)

        UniversityRepository.sendMessage(
            senderId = "user_123",
            senderName = "Dr. Test",
            text = "Hello campus chat!"
        )
        val updatedMessages = UniversityRepository.messages.value
        assertEquals(beforeSpectatorAttempt + 1, updatedMessages.size)
        assertEquals("Hello campus chat!", updatedMessages.last().text)
    }
}
