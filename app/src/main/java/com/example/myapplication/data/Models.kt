package com.example.myapplication.data

enum class UserRole {
    TEACHER,
    CLUB,
    ADMIN
}

enum class RoomType {
    AMPHI,
    ROOM,
    LAB
}

enum class ReservationStatus {
    PENDING,
    APPROVED,
    REJECTED
}

data class Room(
    val roomId: String = "",
    val name: String = "",
    val type: RoomType = RoomType.ROOM,
    val capacity: Int = 30,
    val building: String = "Main Building",
    val department: String = "Informatique",
    val isAvailable: Boolean = true
)

data class Reservation(
    val reservationId: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: UserRole = UserRole.TEACHER,
    val date: String = "",
    val timeSlot: String = "",
    val status: ReservationStatus = ReservationStatus.PENDING,
    val purpose: String = ""
)

data class ChatMessage(
    val messageId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val senderRole: UserRole = UserRole.TEACHER
)

data class UserAccount(
    val username: String,
    val passwordHash: String,
    val fullName: String,
    val role: UserRole,
    val department: String = "General",
    val email: String = "",
    val title: String = "",
    val isApproved: Boolean = true
)

data class AuthResult(
    val success: Boolean,
    val user: UserAccount? = null,
    val errorMessage: String? = null
)
