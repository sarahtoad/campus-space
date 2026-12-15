package com.example.myapplication.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

object UniversityRepository {

    private var dbHelper: CampusDatabaseHelper? = null

    // Seed user accounts (persisted in SQLite `users` table on first launch)
    val seedAccounts = listOf(
        // Single System Admin Account
        UserAccount(
            username = "admin",
            passwordHash = "admin123",
            fullName = "System Administrator",
            role = UserRole.ADMIN,
            department = "Central Administration",
            email = "admin@campusspace.edu",
            title = "Campus Space & Operations Director"
        ),

        // Teacher Accounts
        UserAccount(
            username = "prof.smith",
            passwordHash = "teacher123",
            fullName = "Dr. Alan Smith",
            role = UserRole.TEACHER,
            department = "Informatique",
            email = "a.smith@campusspace.edu",
            title = "Associate Professor"
        ),
        UserAccount(
            username = "prof.johnson",
            passwordHash = "teacher123",
            fullName = "Dr. Sarah Johnson",
            role = UserRole.TEACHER,
            department = "Math",
            email = "s.johnson@campusspace.edu",
            title = "Senior Lecturer"
        ),
        UserAccount(
            username = "prof.dupont",
            passwordHash = "teacher123",
            fullName = "Prof. Jean Dupont",
            role = UserRole.TEACHER,
            department = "SM",
            email = "j.dupont@campusspace.edu",
            title = "Department Professor"
        ),

        // Club Accounts
        UserAccount(
            username = "club.robotics",
            passwordHash = "club123",
            fullName = "Robotics & AI Club",
            role = UserRole.CLUB,
            department = "Informatique",
            email = "robotics@clubs.campusspace.edu",
            title = "Accredited Student Organization"
        ),
        UserAccount(
            username = "club.science",
            passwordHash = "club123",
            fullName = "Science Society",
            role = UserRole.CLUB,
            department = "SNV",
            email = "science@clubs.campusspace.edu",
            title = "Accredited Student Organization"
        ),
        UserAccount(
            username = "club.art",
            passwordHash = "club123",
            fullName = "Architecture & Design Club",
            role = UserRole.CLUB,
            department = "Architecture",
            email = "design@clubs.campusspace.edu",
            title = "Accredited Student Organization"
        )
    )

    val seedReservations = listOf(
        Reservation(
            reservationId = "res_1",
            roomId = "room_1",
            roomName = "Amphi Informatique",
            userId = "prof.smith",
            userName = "Dr. Alan Smith",
            userRole = UserRole.TEACHER,
            date = "2023-11-20",
            timeSlot = "08:00 - 10:00",
            status = ReservationStatus.APPROVED,
            purpose = "Algorithmique Exam"
        ),
        Reservation(
            reservationId = "res_2",
            roomId = "room_2",
            roomName = "TD Informatique 1",
            userId = "club.robotics",
            userName = "Robotics & AI Club",
            userRole = UserRole.CLUB,
            date = "2023-11-20",
            timeSlot = "10:00 - 12:00",
            status = ReservationStatus.APPROVED,
            purpose = "AI Workshop Session"
        ),
        Reservation(
            reservationId = "res_3",
            roomId = "room_1",
            roomName = "Amphi Informatique",
            userId = "prof.johnson",
            userName = "Dr. Sarah Johnson",
            userRole = UserRole.TEACHER,
            date = "2023-11-21",
            timeSlot = "13:00 - 15:00",
            status = ReservationStatus.PENDING,
            purpose = "Math Lecture"
        )
    )

    val seedMessages = listOf(
        ChatMessage(
            messageId = "1",
            senderId = "admin",
            senderName = "System Administrator",
            text = "Welcome to the CampusSpace Coordination Channel for Faculty, Clubs, and Administration.",
            timestamp = System.currentTimeMillis() - 120000,
            senderRole = UserRole.ADMIN
        ),
        ChatMessage(
            messageId = "2",
            senderId = "prof.smith",
            senderName = "Dr. Alan Smith",
            text = "Hello everyone, Amphi Informatique is reserved for the Algorithmique Exam on Nov 20 (08:00 - 10:00).",
            timestamp = System.currentTimeMillis() - 60000,
            senderRole = UserRole.TEACHER
        ),
        ChatMessage(
            messageId = "3",
            senderId = "club.robotics",
            senderName = "Robotics & AI Club",
            text = "Thanks! We'll be hosting our AI Workshop in TD Informatique 1 right after at 10:00.",
            timestamp = System.currentTimeMillis() - 30000,
            senderRole = UserRole.CLUB
        )
    )

    private val _rooms = MutableStateFlow(buildInitialRooms())
    val rooms: StateFlow<List<Room>> = _rooms.asStateFlow()

    private val _reservations = MutableStateFlow(seedReservations)
    val reservations: StateFlow<List<Reservation>> = _reservations.asStateFlow()

    private val _messages = MutableStateFlow(seedMessages)
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    /**
     * Initializes the SQLite database helper and loads persisted state into reactive StateFlows.
     * Safe to call multiple times (only initializes once).
     */
    @Synchronized
    fun init(context: Context) {
        if (dbHelper != null) return
        val helper = CampusDatabaseHelper(context.applicationContext)
        dbHelper = helper
        refreshFromDatabase()
    }

    private fun refreshFromDatabase() {
        val helper = dbHelper ?: return
        _rooms.value = helper.getAllRooms()
        _reservations.value = helper.getAllReservations()
        _messages.value = helper.getAllMessages()
    }

    fun canAccessChat(role: UserRole): Boolean {
        return role != UserRole.SPECTATEUR
    }

    fun authenticate(usernameInput: String, passwordInput: String, selectedRole: UserRole): AuthResult {
        val username = usernameInput.trim()
        val password = passwordInput.trim()

        if (username.isBlank() || password.isBlank()) {
            return AuthResult(success = false, errorMessage = "Please enter both Username/ID and Password.")
        }

        val match = dbHelper?.findUser(username, selectedRole)
            ?: seedAccounts.find { it.role == selectedRole && it.username.equals(username, ignoreCase = true) }

        if (selectedRole == UserRole.ADMIN) {
            return if (match != null && match.passwordHash == password) {
                AuthResult(success = true, user = match)
            } else {
                AuthResult(
                    success = false,
                    errorMessage = "Access Denied: Only the official System Administrator account can log in as Admin."
                )
            }
        }

        return if (match != null && match.passwordHash == password) {
            AuthResult(success = true, user = match)
        } else {
            AuthResult(
                success = false,
                errorMessage = "Authentication failed: Invalid ${selectedRole.name} ID or Password. Please check your credentials."
            )
        }
    }

    fun buildInitialRooms(): List<Room> {
        val list = mutableListOf<Room>()
        val departments = listOf("Informatique", "SM", "SNV", "Math", "Architecture")

        var roomIdCounter = 1
        for (dept in departments) {
            // 1 Amphi per department
            list.add(
                Room(
                    roomId = "room_$roomIdCounter",
                    name = "Amphi $dept",
                    type = RoomType.AMPHI,
                    capacity = 250,
                    building = "Building $dept",
                    department = dept,
                    isAvailable = roomIdCounter % 2 != 0
                )
            )
            roomIdCounter++

            // 7 Salles de TD per department
            for (i in 1..7) {
                list.add(
                    Room(
                        roomId = "room_$roomIdCounter",
                        name = "TD $dept $i",
                        type = RoomType.ROOM,
                        capacity = 40,
                        building = "Building $dept",
                        department = dept,
                        isAvailable = i % 3 != 0
                    )
                )
                roomIdCounter++
            }

            // 7 Salles de TP per department
            for (i in 1..7) {
                list.add(
                    Room(
                        roomId = "room_$roomIdCounter",
                        name = "TP $dept $i",
                        type = RoomType.LAB,
                        capacity = 30,
                        building = "Building $dept",
                        department = dept,
                        isAvailable = i % 4 != 0
                    )
                )
                roomIdCounter++
            }
        }

        return list
    }

    fun requestReservation(
        roomId: String,
        roomName: String,
        userId: String,
        userName: String,
        userRole: UserRole,
        date: String,
        timeSlot: String,
        purpose: String
    ) {
        val newRes = Reservation(
            reservationId = UUID.randomUUID().toString(),
            roomId = roomId,
            roomName = roomName,
            userId = userId,
            userName = userName,
            userRole = userRole,
            date = date,
            timeSlot = timeSlot,
            status = ReservationStatus.PENDING,
            purpose = purpose
        )

        val helper = dbHelper
        if (helper != null) {
            helper.insertReservation(newRes)
            _reservations.value = helper.getAllReservations()
        } else {
            _reservations.value = _reservations.value + newRes
        }
    }

    fun updateReservationStatus(reservationId: String, status: ReservationStatus) {
        val helper = dbHelper
        if (helper != null) {
            helper.updateReservationStatus(reservationId, status)
            _reservations.value = helper.getAllReservations()
        } else {
            _reservations.value = _reservations.value.map {
                if (it.reservationId == reservationId) {
                    it.copy(status = status)
                } else {
                    it
                }
            }
        }
    }

    fun isRoomBookedAt(roomId: String, date: String, timeSlot: String): Boolean {
        if (date.isBlank()) return false
        return _reservations.value.any { res ->
            res.roomId == roomId &&
                res.date == date &&
                (timeSlot.isBlank() || res.timeSlot == timeSlot) &&
                res.status == ReservationStatus.APPROVED
        }
    }

    fun getBookedSlotsForDate(roomId: String, date: String): Set<String> {
        if (date.isBlank()) return emptySet()
        return _reservations.value
            .filter { it.roomId == roomId && it.date == date && it.status == ReservationStatus.APPROVED }
            .map { it.timeSlot }
            .toSet()
    }

    fun sendMessage(
        senderId: String,
        senderName: String,
        text: String,
        senderRole: UserRole = UserRole.TEACHER
    ) {
        if (text.isBlank() || senderRole == UserRole.SPECTATEUR) return
        val msg = ChatMessage(
            messageId = UUID.randomUUID().toString(),
            senderId = senderId,
            senderName = senderName,
            text = text.trim(),
            timestamp = System.currentTimeMillis(),
            senderRole = senderRole
        )

        val helper = dbHelper
        if (helper != null) {
            helper.insertMessage(msg)
            _messages.value = helper.getAllMessages()
        } else {
            _messages.value = _messages.value + msg
        }
    }
}
