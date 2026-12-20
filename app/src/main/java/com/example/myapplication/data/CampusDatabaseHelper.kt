package com.example.myapplication.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class CampusDatabaseHelper(
    val context: Context,
    databaseName: String? = DATABASE_NAME
) : SQLiteOpenHelper(context, databaseName, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "campus_space.db"
        const val DATABASE_VERSION = 6

        // Table names
        private const val TABLE_USERS = "users"
        private const val TABLE_ROOMS = "rooms"
        private const val TABLE_RESERVATIONS = "reservations"
        private const val TABLE_MESSAGES = "messages"

        // Users columns
        private const val COL_USERNAME = "username"
        private const val COL_PASSWORD_HASH = "password_hash"
        private const val COL_FULL_NAME = "full_name"
        private const val COL_ROLE = "role"
        private const val COL_DEPARTMENT = "department"
        private const val COL_EMAIL = "email"
        private const val COL_TITLE = "title"
        private const val COL_IS_APPROVED = "is_approved"

        // Rooms columns
        private const val COL_ROOM_ID = "room_id"
        private const val COL_ROOM_NAME = "name"
        private const val COL_ROOM_TYPE = "type"
        private const val COL_CAPACITY = "capacity"
        private const val COL_BUILDING = "building"
        private const val COL_IS_AVAILABLE = "is_available"

        // Reservations columns
        private const val COL_RESERVATION_ID = "reservation_id"
        private const val COL_RES_ROOM_ID = "room_id"
        private const val COL_RES_ROOM_NAME = "room_name"
        private const val COL_RES_USER_ID = "user_id"
        private const val COL_RES_USER_NAME = "user_name"
        private const val COL_RES_USER_ROLE = "user_role"
        private const val COL_RES_DATE = "date"
        private const val COL_RES_TIME_SLOT = "time_slot"
        private const val COL_RES_STATUS = "status"
        private const val COL_RES_PURPOSE = "purpose"
        private const val COL_RES_CREATED_AT = "created_at"

        // Messages columns
        private const val COL_MESSAGE_ID = "message_id"
        private const val COL_SENDER_ID = "sender_id"
        private const val COL_SENDER_NAME = "sender_name"
        private const val COL_TEXT = "text"
        private const val COL_TIMESTAMP = "timestamp"
        private const val COL_SENDER_ROLE = "sender_role"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COL_USERNAME TEXT PRIMARY KEY,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_ROLE TEXT NOT NULL,
                $COL_DEPARTMENT TEXT NOT NULL,
                $COL_EMAIL TEXT NOT NULL,
                $COL_TITLE TEXT NOT NULL,
                $COL_IS_APPROVED INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ROOMS (
                $COL_ROOM_ID TEXT PRIMARY KEY,
                $COL_ROOM_NAME TEXT NOT NULL,
                $COL_ROOM_TYPE TEXT NOT NULL,
                $COL_CAPACITY INTEGER NOT NULL,
                $COL_BUILDING TEXT NOT NULL,
                $COL_DEPARTMENT TEXT NOT NULL,
                $COL_IS_AVAILABLE INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_RESERVATIONS (
                $COL_RESERVATION_ID TEXT PRIMARY KEY,
                $COL_RES_ROOM_ID TEXT NOT NULL,
                $COL_RES_ROOM_NAME TEXT NOT NULL,
                $COL_RES_USER_ID TEXT NOT NULL,
                $COL_RES_USER_NAME TEXT NOT NULL,
                $COL_RES_USER_ROLE TEXT NOT NULL,
                $COL_RES_DATE TEXT NOT NULL,
                $COL_RES_TIME_SLOT TEXT NOT NULL,
                $COL_RES_STATUS TEXT NOT NULL,
                $COL_RES_PURPOSE TEXT NOT NULL,
                $COL_RES_CREATED_AT INTEGER NOT NULL,
                FOREIGN KEY($COL_RES_ROOM_ID) REFERENCES $TABLE_ROOMS($COL_ROOM_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MESSAGES (
                $COL_MESSAGE_ID TEXT PRIMARY KEY,
                $COL_SENDER_ID TEXT NOT NULL,
                $COL_SENDER_NAME TEXT NOT NULL,
                $COL_TEXT TEXT NOT NULL,
                $COL_TIMESTAMP INTEGER NOT NULL,
                $COL_SENDER_ROLE TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_reservations_room_date ON $TABLE_RESERVATIONS($COL_RES_ROOM_ID, $COL_RES_DATE)")
        db.execSQL("CREATE INDEX idx_messages_timestamp ON $TABLE_MESSAGES($COL_TIMESTAMP)")

        seedDatabase(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MESSAGES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RESERVATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ROOMS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (!db.isReadOnly) {
            ensureColumnsExist(db)
            syncSeededRooms(db)
        }
    }

    private fun ensureColumnsExist(db: SQLiteDatabase) {
        runCatching {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COL_IS_APPROVED INTEGER NOT NULL DEFAULT 1")
        }
    }

    private fun syncSeededRooms(db: SQLiteDatabase) {
        val seededRooms = UniversityRepository.buildInitialRooms()
        val seededIds = seededRooms.map { it.roomId }.toSet()
        db.beginTransaction()
        try {
            seededRooms.forEach { room ->
                val values = room.toContentValues()
                val updated = db.update(TABLE_ROOMS, values, "$COL_ROOM_ID = ?", arrayOf(room.roomId))
                if (updated == 0) {
                    db.insert(TABLE_ROOMS, null, values)
                }
            }

            val existingIds = mutableListOf<String>()
            db.query(TABLE_ROOMS, arrayOf(COL_ROOM_ID), null, null, null, null, null).use { cursor ->
                while (cursor.moveToNext()) {
                    existingIds.add(cursor.getString(0))
                }
            }
            existingIds.filter { it !in seededIds }.forEach { obsoleteId ->
                db.delete(
                    TABLE_ROOMS,
                    "$COL_ROOM_ID = ? AND NOT EXISTS (SELECT 1 FROM $TABLE_RESERVATIONS WHERE $COL_RES_ROOM_ID = ?)",
                    arrayOf(obsoleteId, obsoleteId)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun seedDatabase(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            UniversityRepository.seedAccounts.forEach { user ->
                db.insert(TABLE_USERS, null, user.toContentValues())
            }

            UniversityRepository.buildInitialRooms().forEach { room ->
                db.insert(TABLE_ROOMS, null, room.toContentValues())
            }

            UniversityRepository.seedReservations.forEachIndexed { index, reservation ->
                db.insert(
                    TABLE_RESERVATIONS,
                    null,
                    reservation.toContentValues(createdAt = System.currentTimeMillis() + index)
                )
            }

            UniversityRepository.seedMessages.forEach { message ->
                db.insert(TABLE_MESSAGES, null, message.toContentValues())
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---- Users DAO Operations ----

    fun findUser(username: String, role: UserRole): UserAccount? {
        val db = writableDatabase
        ensureColumnsExist(db)
        val cursor = db.query(
            TABLE_USERS,
            null,
            "LOWER($COL_USERNAME) = LOWER(?) AND $COL_ROLE = ?",
            arrayOf(username.trim(), role.name),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) {
                val aIdx = it.getColumnIndex(COL_IS_APPROVED)
                val isApproved = if (aIdx != -1) it.getInt(aIdx) == 1 else true
                UserAccount(
                    username = it.getString(it.getColumnIndexOrThrow(COL_USERNAME)),
                    passwordHash = it.getString(it.getColumnIndexOrThrow(COL_PASSWORD_HASH)),
                    fullName = it.getString(it.getColumnIndexOrThrow(COL_FULL_NAME)),
                    role = parseEnum(it.getString(it.getColumnIndexOrThrow(COL_ROLE)), UserRole.TEACHER),
                    department = it.getString(it.getColumnIndexOrThrow(COL_DEPARTMENT)),
                    email = it.getString(it.getColumnIndexOrThrow(COL_EMAIL)),
                    title = it.getString(it.getColumnIndexOrThrow(COL_TITLE)),
                    isApproved = isApproved
                )
            } else {
                null
            }
        }
    }

    fun getAllUsers(): List<UserAccount> {
        val users = mutableListOf<UserAccount>()
        val db = writableDatabase
        ensureColumnsExist(db)
        val cursor = db.query(TABLE_USERS, null, null, null, null, null, null)
        cursor.use {
            val uIdx = it.getColumnIndexOrThrow(COL_USERNAME)
            val pIdx = it.getColumnIndexOrThrow(COL_PASSWORD_HASH)
            val fIdx = it.getColumnIndexOrThrow(COL_FULL_NAME)
            val rIdx = it.getColumnIndexOrThrow(COL_ROLE)
            val dIdx = it.getColumnIndexOrThrow(COL_DEPARTMENT)
            val eIdx = it.getColumnIndexOrThrow(COL_EMAIL)
            val tIdx = it.getColumnIndexOrThrow(COL_TITLE)
            val aIdx = it.getColumnIndex(COL_IS_APPROVED)

            while (it.moveToNext()) {
                val isApproved = if (aIdx != -1) it.getInt(aIdx) == 1 else true
                users.add(
                    UserAccount(
                        username = it.getString(uIdx),
                        passwordHash = it.getString(pIdx),
                        fullName = it.getString(fIdx),
                        role = parseEnum(it.getString(rIdx), UserRole.TEACHER),
                        department = it.getString(dIdx),
                        email = it.getString(eIdx),
                        title = it.getString(tIdx),
                        isApproved = isApproved
                    )
                )
            }
        }
        return users
    }

    fun insertUser(user: UserAccount): Long {
        val db = writableDatabase
        return db.insertWithOnConflict(
            TABLE_USERS,
            null,
            user.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun updateUserApproval(username: String, isApproved: Boolean): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_IS_APPROVED, if (isApproved) 1 else 0)
        }
        return db.update(
            TABLE_USERS,
            values,
            "$COL_USERNAME = ?",
            arrayOf(username)
        )
    }

    fun deleteUser(username: String): Int {
        val db = writableDatabase
        return db.delete(
            TABLE_USERS,
            "$COL_USERNAME = ?",
            arrayOf(username)
        )
    }

    // ---- Rooms DAO Operations ----

    fun getAllRooms(): List<Room> {
        val rooms = mutableListOf<Room>()
        val db = readableDatabase
        val cursor = db.query(TABLE_ROOMS, null, null, null, null, null, null)
        cursor.use {
            val idIdx = it.getColumnIndexOrThrow(COL_ROOM_ID)
            val nameIdx = it.getColumnIndexOrThrow(COL_ROOM_NAME)
            val typeIdx = it.getColumnIndexOrThrow(COL_ROOM_TYPE)
            val capIdx = it.getColumnIndexOrThrow(COL_CAPACITY)
            val bldgIdx = it.getColumnIndexOrThrow(COL_BUILDING)
            val deptIdx = it.getColumnIndexOrThrow(COL_DEPARTMENT)
            val availIdx = it.getColumnIndexOrThrow(COL_IS_AVAILABLE)

            while (it.moveToNext()) {
                rooms.add(
                    Room(
                        roomId = it.getString(idIdx),
                        name = it.getString(nameIdx),
                        type = parseEnum(it.getString(typeIdx), RoomType.ROOM),
                        capacity = it.getInt(capIdx),
                        building = it.getString(bldgIdx),
                        department = it.getString(deptIdx),
                        isAvailable = it.getInt(availIdx) == 1
                    )
                )
            }
        }
        return rooms
    }

    // ---- Reservations DAO Operations ----

    fun getAllReservations(): List<Reservation> {
        val reservations = mutableListOf<Reservation>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_RESERVATIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_RES_CREATED_AT ASC"
        )
        cursor.use {
            val idIdx = it.getColumnIndexOrThrow(COL_RESERVATION_ID)
            val roomIdIdx = it.getColumnIndexOrThrow(COL_RES_ROOM_ID)
            val roomNameIdx = it.getColumnIndexOrThrow(COL_RES_ROOM_NAME)
            val userIdIdx = it.getColumnIndexOrThrow(COL_RES_USER_ID)
            val userNameIdx = it.getColumnIndexOrThrow(COL_RES_USER_NAME)
            val userRoleIdx = it.getColumnIndexOrThrow(COL_RES_USER_ROLE)
            val dateIdx = it.getColumnIndexOrThrow(COL_RES_DATE)
            val slotIdx = it.getColumnIndexOrThrow(COL_RES_TIME_SLOT)
            val statusIdx = it.getColumnIndexOrThrow(COL_RES_STATUS)
            val purposeIdx = it.getColumnIndexOrThrow(COL_RES_PURPOSE)

            while (it.moveToNext()) {
                reservations.add(
                    Reservation(
                        reservationId = it.getString(idIdx),
                        roomId = it.getString(roomIdIdx),
                        roomName = it.getString(roomNameIdx),
                        userId = it.getString(userIdIdx),
                        userName = it.getString(userNameIdx),
                        userRole = parseEnum(it.getString(userRoleIdx), UserRole.TEACHER),
                        date = it.getString(dateIdx),
                        timeSlot = it.getString(slotIdx),
                        status = parseEnum(it.getString(statusIdx), ReservationStatus.PENDING),
                        purpose = it.getString(purposeIdx)
                    )
                )
            }
        }
        return reservations
    }

    fun insertReservation(reservation: Reservation): Long {
        val db = writableDatabase
        return db.insert(
            TABLE_RESERVATIONS,
            null,
            reservation.toContentValues(createdAt = System.currentTimeMillis())
        )
    }

    fun updateReservationStatus(reservationId: String, status: ReservationStatus): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_RES_STATUS, status.name)
        }
        return db.update(
            TABLE_RESERVATIONS,
            values,
            "$COL_RESERVATION_ID = ?",
            arrayOf(reservationId)
        )
    }

    // ---- Messages DAO Operations ----

    fun getAllMessages(): List<ChatMessage> {
        val messages = mutableListOf<ChatMessage>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_MESSAGES,
            null,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP ASC"
        )
        cursor.use {
            val idIdx = it.getColumnIndexOrThrow(COL_MESSAGE_ID)
            val senderIdIdx = it.getColumnIndexOrThrow(COL_SENDER_ID)
            val senderNameIdx = it.getColumnIndexOrThrow(COL_SENDER_NAME)
            val textIdx = it.getColumnIndexOrThrow(COL_TEXT)
            val timeIdx = it.getColumnIndexOrThrow(COL_TIMESTAMP)
            val roleIdx = it.getColumnIndexOrThrow(COL_SENDER_ROLE)

            while (it.moveToNext()) {
                messages.add(
                    ChatMessage(
                        messageId = it.getString(idIdx),
                        senderId = it.getString(senderIdIdx),
                        senderName = it.getString(senderNameIdx),
                        text = it.getString(textIdx),
                        timestamp = it.getLong(timeIdx),
                        senderRole = parseEnum(it.getString(roleIdx), UserRole.TEACHER)
                    )
                )
            }
        }
        return messages
    }

    fun insertMessage(message: ChatMessage): Long {
        val db = writableDatabase
        return db.insert(TABLE_MESSAGES, null, message.toContentValues())
    }

    // ---- Mapping Helpers ----

    private fun UserAccount.toContentValues() = ContentValues().apply {
        put(COL_USERNAME, username)
        put(COL_PASSWORD_HASH, passwordHash)
        put(COL_FULL_NAME, fullName)
        put(COL_ROLE, role.name)
        put(COL_DEPARTMENT, department)
        put(COL_EMAIL, email)
        put(COL_TITLE, title)
        put(COL_IS_APPROVED, if (isApproved) 1 else 0)
    }

    private fun Room.toContentValues() = ContentValues().apply {
        put(COL_ROOM_ID, roomId)
        put(COL_ROOM_NAME, name)
        put(COL_ROOM_TYPE, type.name)
        put(COL_CAPACITY, capacity)
        put(COL_BUILDING, building)
        put(COL_DEPARTMENT, department)
        put(COL_IS_AVAILABLE, if (isAvailable) 1 else 0)
    }

    private fun Reservation.toContentValues(createdAt: Long) = ContentValues().apply {
        put(COL_RESERVATION_ID, reservationId)
        put(COL_RES_ROOM_ID, roomId)
        put(COL_RES_ROOM_NAME, roomName)
        put(COL_RES_USER_ID, userId)
        put(COL_RES_USER_NAME, userName)
        put(COL_RES_USER_ROLE, userRole.name)
        put(COL_RES_DATE, date)
        put(COL_RES_TIME_SLOT, timeSlot)
        put(COL_RES_STATUS, status.name)
        put(COL_RES_PURPOSE, purpose)
        put(COL_RES_CREATED_AT, createdAt)
    }

    private fun ChatMessage.toContentValues() = ContentValues().apply {
        put(COL_MESSAGE_ID, messageId)
        put(COL_SENDER_ID, senderId)
        put(COL_SENDER_NAME, senderName)
        put(COL_TEXT, text)
        put(COL_TIMESTAMP, timestamp)
        put(COL_SENDER_ROLE, senderRole.name)
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String, fallback: T): T {
        return runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)
    }
}
