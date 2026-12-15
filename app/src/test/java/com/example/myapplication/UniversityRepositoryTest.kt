package com.example.myapplication

import com.example.myapplication.data.ReservationStatus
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
        assertEquals(53, rooms.size)

        val departments = setOf("Informatique", "SM", "SNV", "Math")
        val roomDepartments = rooms.map { it.department }.toSet()

        assertTrue(roomDepartments.containsAll(departments))
        assertEquals(5, rooms.count { it.type == com.example.myapplication.data.RoomType.LAB })
    }

    @Test
    fun testAuthentication() {
        val adminResult = UniversityRepository.authenticate("admin", "admin123", UserRole.ADMIN)
        assertTrue(adminResult.success)
        assertEquals(UserRole.ADMIN, adminResult.user?.role)

        val badAdmin = UniversityRepository.authenticate("prof.smith", "teacher123", UserRole.ADMIN)
        assertFalse(badAdmin.success)

        val teacherResult = UniversityRepository.authenticate("prof.smith", "teacher123", UserRole.TEACHER)
        assertTrue(teacherResult.success)
        assertEquals("Dr. Alan Smith", teacherResult.user?.fullName)
    }

    @Test
    fun testReservationFlow() {
        val initialCount = UniversityRepository.reservations.value.size
        UniversityRepository.requestReservation(
            roomId = "bldg_a_amphi_a",
            roomName = "Amphi A",
            userId = "user_123",
            userName = "Dr. Test",
            userRole = UserRole.TEACHER,
            date = "2023-11-25",
            timeSlot = "10:00 - 12:00",
            purpose = "AI Conference"
        )
        val updatedReservations = UniversityRepository.reservations.value
        assertEquals(initialCount + 1, updatedReservations.size)
        val created = updatedReservations.last()
        assertEquals("Amphi A", created.roomName)
        assertEquals(ReservationStatus.PENDING, created.status)

        UniversityRepository.updateReservationStatus(created.reservationId, ReservationStatus.APPROVED)
        val approved = UniversityRepository.reservations.value.first { it.reservationId == created.reservationId }
        assertEquals(ReservationStatus.APPROVED, approved.status)
    }

    @Test
    fun testChatFlowForAuthorizedRoles() {
        assertTrue(UniversityRepository.canAccessChat(UserRole.TEACHER))
        assertTrue(UniversityRepository.canAccessChat(UserRole.CLUB))
        assertTrue(UniversityRepository.canAccessChat(UserRole.ADMIN))

        val beforeCount = UniversityRepository.messages.value.size

        UniversityRepository.sendMessage(
            senderId = "user_123",
            senderName = "Dr. Test",
            text = "Hello campus chat!"
        )
        val updatedMessages = UniversityRepository.messages.value
        assertEquals(beforeCount + 1, updatedMessages.size)
        assertEquals("Hello campus chat!", updatedMessages.last().text)
    }
}
