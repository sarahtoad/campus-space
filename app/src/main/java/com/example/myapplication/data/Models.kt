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
    val purpose: String = "",
    // Creation time in milliseconds; 0 means "not set yet" (the database fills it in on insert).
    val createdAt: Long = 0L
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
    val title: String = ""
)

data class AuthResult(
    val success: Boolean,
    val user: UserAccount? = null,
    val errorMessage: String? = null
)

/** Outcome of an action that a rule can refuse (booking request, approval, account request). */
data class ActionResult(
    val success: Boolean,
    val errorMessage: String? = null
)

/**
 * A teacher's request to open an account. The administrator approves or rejects it.
 * The password is not part of it: Firebase Authentication keeps it.
 */
data class AccountRequest(
    val requestId: String = "",
    val username: String = "",
    val fullName: String = "",
    val email: String = "",
    // Same three states as a booking: pending, approved, rejected.
    val status: ReservationStatus = ReservationStatus.PENDING,
    val createdAt: Long = 0L
)
