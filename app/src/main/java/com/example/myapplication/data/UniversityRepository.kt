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
            username = "Open Source",
            passwordHash = "club123",
            fullName = "Open Source Club",
            role = UserRole.CLUB,
            department = "Informatique",
            email = "open.sourceclub@univ-alger.dz",
            title = "Accredited Student Organization"
        ),
        UserAccount(
            username = "Quanta",
            passwordHash = "club123",
            fullName = "Quanta Science Club",
            role = UserRole.CLUB,
            department = "SNV",
            email = "quanta@clubs.campusspace.edu",
            title = "Accredited Student Organization"
        ),
        UserAccount(
            username = "HBC",
            passwordHash = "club123",
            fullName = "Hopebuds club",
            role = UserRole.CLUB,
            department = "Architecture",
            email = "hbc@clubs.campusspace.edu",
            title = "Accredited Student Organization"
        )
    )

    val seedReservations = listOf(
        Reservation(
            reservationId = "res_1",
            roomId = "bldg_a_amphi_a",
            roomName = "Amphi A",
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
            roomId = "bldg_Info_lab1",
            roomName = "Lab 1",
            userId = "Open Source",
            userName = "Open Source Club",
            userRole = UserRole.CLUB,
            date = "2023-11-20",
            timeSlot = "10:00 - 12:00",
            status = ReservationStatus.APPROVED,
            purpose = "AI Workshop Session"
        ),
        Reservation(
            reservationId = "res_3",
            roomId = "bldg_c_amphi_benbadis",
            roomName = "Amphi Benbadis",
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
            text = "Hello everyone, Amphi A (Building A - Rectorat) is reserved for the Algorithmique Exam on Nov 20 (08:00 - 10:00).",
            timestamp = System.currentTimeMillis() - 60000,
            senderRole = UserRole.TEACHER
        ),
        ChatMessage(
            messageId = "3",
            senderId = "Open Source",
            senderName = "Open Source Club",
            text = "Thanks! We'll be hosting our AI Workshop in Lab 1 (Building C - Informatique) right after at 10:00.",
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

    private val _pendingUsers = MutableStateFlow<List<UserAccount>>(emptyList())
    val pendingUsers: StateFlow<List<UserAccount>> = _pendingUsers.asStateFlow()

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
        setupFirestoreRealtimeSync()
    }

    private fun refreshFromDatabase() {
        val helper = dbHelper ?: return
        _rooms.value = helper.getAllRooms()
        _reservations.value = helper.getAllReservations()
        _messages.value = helper.getAllMessages()
        _pendingUsers.value = helper.getAllUsers().filter { !it.isApproved }
    }

    private fun setupFirestoreRealtimeSync() {
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()

            // Real-time Reservations Sync
            firestore.collection("reservations")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val onlineReservations = mutableListOf<Reservation>()
                    for (doc in snapshot.documents) {
                        runCatching {
                            val res = Reservation(
                                reservationId = doc.getString("reservationId") ?: doc.id,
                                roomId = doc.getString("roomId") ?: "",
                                roomName = doc.getString("roomName") ?: "",
                                userId = doc.getString("userId") ?: "",
                                userName = doc.getString("userName") ?: "",
                                userRole = runCatching { UserRole.valueOf(doc.getString("userRole") ?: "TEACHER") }.getOrDefault(UserRole.TEACHER),
                                date = doc.getString("date") ?: "",
                                timeSlot = doc.getString("timeSlot") ?: "",
                                status = runCatching { ReservationStatus.valueOf(doc.getString("status") ?: "PENDING") }.getOrDefault(ReservationStatus.PENDING),
                                purpose = doc.getString("purpose") ?: ""
                            )
                            onlineReservations.add(res)
                            dbHelper?.insertReservation(res)
                        }
                    }
                    if (onlineReservations.isNotEmpty()) {
                        _reservations.value = onlineReservations
                    }
                }

            // Real-time Chat Messages Sync
            firestore.collection("messages")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    val onlineMessages = mutableListOf<ChatMessage>()
                    for (doc in snapshot.documents) {
                        runCatching {
                            val msg = ChatMessage(
                                messageId = doc.getString("messageId") ?: doc.id,
                                senderId = doc.getString("senderId") ?: "",
                                senderName = doc.getString("senderName") ?: "",
                                text = doc.getString("text") ?: "",
                                timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                                senderRole = runCatching { UserRole.valueOf(doc.getString("senderRole") ?: "TEACHER") }.getOrDefault(UserRole.TEACHER)
                            )
                            onlineMessages.add(msg)
                            dbHelper?.insertMessage(msg)
                        }
                    }
                    if (onlineMessages.isNotEmpty()) {
                        _messages.value = onlineMessages.sortedBy { it.timestamp }
                    }
                }

            // Real-time Registered Users Sync
            firestore.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    for (doc in snapshot.documents) {
                        runCatching {
                            val user = UserAccount(
                                username = doc.getString("username") ?: doc.id,
                                passwordHash = doc.getString("passwordHash") ?: "",
                                fullName = doc.getString("fullName") ?: "",
                                role = runCatching { UserRole.valueOf(doc.getString("role") ?: "TEACHER") }.getOrDefault(UserRole.TEACHER),
                                department = doc.getString("department") ?: "General",
                                email = doc.getString("email") ?: "",
                                title = doc.getString("title") ?: "",
                                isApproved = doc.getBoolean("isApproved") ?: true
                            )
                            dbHelper?.insertUser(user)
                        }
                    }
                    refreshFromDatabase()
                }
        }
    }

    fun canAccessChat(role: UserRole): Boolean {
        return true
    }

    fun registerAccount(
        fullNameInput: String,
        usernameInput: String,
        emailInput: String,
        departmentInput: String,
        passwordInput: String,
        selectedRole: UserRole
    ): AuthResult {
        val username = usernameInput.trim()
        val password = passwordInput.trim()
        val fullName = fullNameInput.trim()
        val email = emailInput.trim()
        val department = departmentInput.trim().ifBlank { "Informatique" }

        if (username.isBlank() || password.isBlank() || fullName.isBlank()) {
            return AuthResult(
                success = false,
                errorMessage = "Please fill in all required registration fields (Full Name, Username, and Password)."
            )
        }

        val existing = dbHelper?.findUser(username, selectedRole)
            ?: seedAccounts.find { it.username.equals(username, ignoreCase = true) }

        if (existing != null) {
            return AuthResult(
                success = false,
                errorMessage = "Username '$username' is already registered. Please sign in or choose another ID."
            )
        }

        val newUser = UserAccount(
            username = username,
            passwordHash = password,
            fullName = fullName,
            role = selectedRole,
            department = department,
            email = email,
            title = if (selectedRole == UserRole.TEACHER) "Faculty Member" else "Student Club",
            isApproved = false
        )

        dbHelper?.insertUser(newUser)
        refreshFromDatabase()

        // Push new user to Cloud Firestore (Real-Time Online Sync)
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("users").document(username).set(
                mapOf(
                    "username" to newUser.username,
                    "passwordHash" to newUser.passwordHash,
                    "fullName" to newUser.fullName,
                    "role" to newUser.role.name,
                    "department" to newUser.department,
                    "email" to newUser.email,
                    "title" to newUser.title,
                    "isApproved" to false
                )
            )
        }

        return AuthResult(
            success = true,
            user = newUser,
            errorMessage = null
        )
    }

    fun approveUserAccount(username: String) {
        val helper = dbHelper
        if (helper != null) {
            helper.updateUserApproval(username, isApproved = true)
            refreshFromDatabase()
        }
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("users").document(username).update("isApproved", true)
        }
    }

    fun rejectUserAccount(username: String) {
        val helper = dbHelper
        if (helper != null) {
            helper.deleteUser(username)
            refreshFromDatabase()
        }
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("users").document(username).delete()
        }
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

        if (match != null) {
            if (match.passwordHash != password) {
                return AuthResult(
                    success = false,
                    errorMessage = "Authentication failed: Invalid password for ${match.username}. Please check your credentials."
                )
            }

            if (!match.isApproved) {
                return AuthResult(
                    success = false,
                    errorMessage = "Registration Pending: Your account ($username) is waiting for Administrator approval before you can sign in."
                )
            }

            return AuthResult(success = true, user = match)
        }

        return AuthResult(
            success = false,
            errorMessage = "Authentication failed: Invalid ${selectedRole.name} ID or Password. Please check your credentials."
        )
    }

    fun buildInitialRooms(): List<Room> {
        val list = mutableListOf<Room>()

        fun add(
            id: String,
            name: String,
            type: RoomType,
            capacity: Int,
            building: String,
            department: String,
            isAvail: Boolean = true
        ) {
            list.add(
                Room(
                    roomId = id,
                    name = name,
                    type = type,
                    capacity = capacity,
                    building = building,
                    department = department,
                    isAvailable = isAvail
                )
            )
        }

        // Building A : Rectorat (Informatique)
        add("bldg_a_amphi_a", "Amphi A", RoomType.AMPHI, 250, "Building A - Rectorat", "Informatique")
        add("bldg_a_amphi_b", "Amphi B", RoomType.AMPHI, 250, "Building A - Rectorat", "Informatique")
        add("bldg_a_amphi_c", "Amphi C", RoomType.AMPHI, 250, "Building A - Rectorat", "Informatique")
        add("bldg_a_salle_r3", "Salle R3", RoomType.ROOM, 40, "Building A - Rectorat", "Informatique")

        // Building C : Département Informatique
        add("bldg_c_amphi_benbadis", "Amphi Benbadis", RoomType.AMPHI, 250, "Building C - Département Informatique", "Informatique")
        add("bldg_Info_lab1", "Lab 1", RoomType.LAB, 35, "Building C - Département Informatique", "Informatique")
        add("bldg_Info_lab2", "Lab 2", RoomType.LAB, 35, "Building C - Département Informatique", "Informatique")
        add("bldg_Info_lab3", "Lab 3", RoomType.LAB, 35, "Building C - Département Informatique", "Informatique")
        add("bldg_Info_lab4", "Lab 4", RoomType.LAB, 35, "Building C - Département Informatique", "Informatique")
        add("bldg_Info_lab5", "Lab 5", RoomType.LAB, 35, "Building C - Département Informatique", "Informatique")

        // Building D : Math & Informatique
        add("bldg_d_amphi_benbaatouche", "Amphi Benbaatouche", RoomType.AMPHI, 250, "Building D - Math & Info", "Informatique")

        // Building G : Centre de Calcul
        add("bldg_g_salle_08_geo", "Salle 08 Géo", RoomType.ROOM, 35, "Building G - Centre de Calcul", "SNV")
        add("bldg_g_salle_09_geo", "Salle 09 Géo", RoomType.ROOM, 35, "Building G - Centre de Calcul", "SNV")
        add("bldg_g_amphi_geologie", "Amphi Géologie", RoomType.AMPHI, 200, "Building G - Centre de Calcul", "SNV")

        // Building H : Bloc Pédagogique
        add("bldg_h_salle_ecologie", "Salle Ecologie", RoomType.ROOM, 40, "Building H - Bloc Pédagogique", "SNV")
        add("bldg_h_salle_14_math", "Salle 14 Math", RoomType.ROOM, 40, "Building H - Bloc Pédagogique", "Math")
        add("bldg_h_amphi_ait_zaouche", "Amphi Ait Zaouche", RoomType.AMPHI, 200, "Building H - Bloc Pédagogique", "Math")
        add("bldg_h_amphi_ali_gherib", "Amphi Ali Gherib", RoomType.AMPHI, 200, "Building H - Bloc Pédagogique", "SM")

        // Building I : Département Mathématique
        add("bldg_i_salle_dep", "Salle dep", RoomType.ROOM, 35, "Building I - Département Mathématique", "Math")
        add("bldg_i_amphi_science_b", "Amphi Science B", RoomType.AMPHI, 200, "Building I - Département Mathématique", "Math")

        // Building K : Décanat (SM)
        add("bldg_k_amphi_ampere", "Amphi Ampère", RoomType.AMPHI, 200, "Building K - Décanat", "SM")
        add("bldg_k_amphi_derraz", "Amphi Derraz", RoomType.AMPHI, 200, "Building K - Décanat", "SM")
        add("bldg_k_amphi_kouaci", "Amphi Kouaci", RoomType.AMPHI, 200, "Building K - Décanat", "SM")
        add("bldg_k_salle_14_sm", "Salle 14 SM", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_15", "Salle 15", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_16", "Salle 16", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_17", "Salle 17", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_18", "Salle 18", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_19", "Salle 19", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_20", "Salle 20", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_21", "Salle 21", RoomType.ROOM, 40, "Building K - Décanat", "SM")
        add("bldg_k_salle_22", "Salle 22", RoomType.ROOM, 40, "Building K - Décanat", "SM")

        // Building M : Bâtiment Mathématiques/UFC (Informatique)
        add("bldg_m_salle_02", "Salle 02", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_03", "Salle 03", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_04", "Salle 04", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_05", "Salle 05", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_06", "Salle 06", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_07", "Salle 7", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_08", "Salle 8", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_09", "Salle 9", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_10", "Salle 10", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_33", "Salle 33", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_34", "Salle 34", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_101", "Salle 101", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_103", "Salle 103", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_grande_01", "Salle Grande 01", RoomType.AMPHI, 150, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_2_4etage", "Salle 2 (4ème étage)", RoomType.ROOM, 40, "Building M - Math/UFC", "Informatique")
        add("bldg_m_salle_cours", "Salle Cours", RoomType.ROOM, 50, "Building M - Math/UFC", "Informatique")

        // Building O : Galénique
        add("bldg_o_grande_salle", "Grande Salle", RoomType.AMPHI, 200, "Building O - Galénique", "SM")
        add("bldg_o_amphi_hygiene", "Amphi Hygiène", RoomType.AMPHI, 200, "Building O - Galénique", "Informatique")

        // Building P : Département SNV
        add("bldg_p_amphi_matibane", "Amphi Matibane", RoomType.AMPHI, 250, "Building P - Département SNV", "SNV")
        add("bldg_p_amphi_chellali", "Amphi Chellali", RoomType.AMPHI, 250, "Building P - Département SNV", "SNV")
        add("bldg_p_amphi_laghouiter", "Amphi Laghouiter", RoomType.AMPHI, 250, "Building P - Département SNV", "SNV")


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
            _reservations.value += newRes
        }

        // Real-time Cloud Sync
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("reservations").document(newRes.reservationId).set(
                mapOf(
                    "reservationId" to newRes.reservationId,
                    "roomId" to newRes.roomId,
                    "roomName" to newRes.roomName,
                    "userId" to newRes.userId,
                    "userName" to newRes.userName,
                    "userRole" to newRes.userRole.name,
                    "date" to newRes.date,
                    "timeSlot" to newRes.timeSlot,
                    "status" to newRes.status.name,
                    "purpose" to newRes.purpose
                )
            )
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

        // Real-time Cloud Sync
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("reservations").document(reservationId).update("status", status.name)
        }
    }

    fun isRoomBookedAt(roomId: String, date: String, timeSlot: String): Boolean {
        return date.isNotBlank() && _reservations.value.any { res ->
            res.roomId == roomId &&
                res.date == date &&
                (timeSlot.isBlank() || res.timeSlot == timeSlot) &&
                res.status == ReservationStatus.APPROVED
        }
    }

    fun getBookedSlotsForDate(roomId: String, date: String): Set<String> {
        if (date.isBlank()) return emptySet()
        return _reservations.value
            .asSequence()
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
        if (text.isBlank()) return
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
            _messages.value += msg
        }

        // Real-time Cloud Sync
        runCatching {
            val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
            firestore.collection("messages").document(msg.messageId).set(
                mapOf(
                    "messageId" to msg.messageId,
                    "senderId" to msg.senderId,
                    "senderName" to msg.senderName,
                    "text" to msg.text,
                    "timestamp" to msg.timestamp,
                    "senderRole" to msg.senderRole.name
                )
            )
        }
    }
}
