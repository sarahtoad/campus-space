package com.example.myapplication.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The four booking slots of a day, and the date and time rules built on them. */
object TimeSlots {

    val ALL = listOf("08:00 - 10:00", "10:00 - 12:00", "13:00 - 15:00", "15:00 - 17:00")

    private const val DATE_PATTERN = "yyyy-MM-dd"
    private const val MINUTE_PATTERN = "yyyy-MM-dd HH:mm"

    private fun formatter(pattern: String) =
        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }

    /** Today's date as yyyy-MM-dd. */
    fun today(now: Long = System.currentTimeMillis()): String =
        formatter(DATE_PATTERN).format(Date(now))

    /** Today and the following days, as yyyy-MM-dd. */
    fun upcomingDays(count: Int, now: Long = System.currentTimeMillis()): List<String> {
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        return List(count) { index ->
            if (index > 0) calendar.add(Calendar.DAY_OF_YEAR, 1)
            formatter(DATE_PATTERN).format(calendar.time)
        }
    }

    /** True for a real calendar date written exactly as yyyy-MM-dd. */
    fun isValidDate(date: String): Boolean {
        val parsed = runCatching { formatter(DATE_PATTERN).parse(date) }.getOrNull() ?: return false
        return formatter(DATE_PATTERN).format(parsed) == date
    }

    fun startMillis(date: String, slot: String): Long? = boundary(date, slot, 0)

    fun endMillis(date: String, slot: String): Long? = boundary(date, slot, 1)

    /** True once the slot is over: a booking on it no longer occupies the room. */
    fun hasEnded(date: String, slot: String, now: Long): Boolean {
        val end = endMillis(date, slot) ?: return false
        return now >= end
    }

    /** True while the slot is running. */
    fun isInProgress(date: String, slot: String, now: Long): Boolean {
        val start = startMillis(date, slot) ?: return false
        val end = endMillis(date, slot) ?: return false
        return now >= start && now < end
    }

    private fun boundary(date: String, slot: String, index: Int): Long? {
        val time = slot.split(" - ").getOrNull(index)?.trim() ?: return null
        return runCatching { formatter(MINUTE_PATTERN).parse("$date $time")?.time }.getOrNull()
    }
}

enum class SlotState {
    FREE,
    BOOKED,
    ENDED
}

/** What a room card shows for one date, computed from the approved bookings and the current time. */
data class RoomAvailability(
    val slots: List<Pair<String, SlotState>>,
    val isOccupied: Boolean,
    val label: String,
    val canBook: Boolean,
    val activeBooking: Reservation? = null
)

/**
 * Availability of a room on [date].
 *
 * Only approved bookings count, and only until their slot ends.
 * - With a [slotFilter], the status is the one of that slot.
 * - Today without a filter, the room is occupied only while an approved booking is running.
 * - On another day without a filter, it is occupied when every remaining slot is booked.
 */
fun roomAvailability(
    roomId: String,
    reservations: List<Reservation>,
    date: String,
    slotFilter: String?,
    now: Long
): RoomAvailability {
    val approvedBySlot = reservations
        .filter { it.roomId == roomId && it.date == date && it.status == ReservationStatus.APPROVED }
        .associateBy { it.timeSlot }

    val slots = TimeSlots.ALL.map { slot ->
        slot to when {
            TimeSlots.hasEnded(date, slot, now) -> SlotState.ENDED
            slot in approvedBySlot -> SlotState.BOOKED
            else -> SlotState.FREE
        }
    }

    if (slotFilter != null) {
        val state = slots.firstOrNull { it.first == slotFilter }?.second
        val booked = state == SlotState.BOOKED
        return RoomAvailability(
            slots = slots,
            isOccupied = booked,
            label = if (booked) "Booked" else "Available",
            canBook = state == SlotState.FREE,
            activeBooking = if (booked) approvedBySlot[slotFilter] else null
        )
    }

    val canBook = slots.any { it.second == SlotState.FREE }

    if (date == TimeSlots.today(now)) {
        val runningSlot = TimeSlots.ALL.firstOrNull { slot ->
            slot in approvedBySlot && TimeSlots.isInProgress(date, slot, now)
        }
        return RoomAvailability(
            slots = slots,
            isOccupied = runningSlot != null,
            label = if (runningSlot != null) "Occupied now" else "Available now",
            canBook = canBook,
            activeBooking = runningSlot?.let { approvedBySlot[it] }
        )
    }

    val remaining = slots.filter { it.second != SlotState.ENDED }
    val fullyBooked = remaining.isNotEmpty() && remaining.all { it.second == SlotState.BOOKED }
    return RoomAvailability(
        slots = slots,
        isOccupied = fullyBooked,
        label = if (fullyBooked) "Fully booked" else "Available",
        canBook = canBook
    )
}
