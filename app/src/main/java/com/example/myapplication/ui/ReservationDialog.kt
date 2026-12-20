package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Reservation
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.Room
import com.example.myapplication.data.SlotState
import com.example.myapplication.data.TimeSlots
import com.example.myapplication.data.roomAvailability
import kotlinx.coroutines.delay

/**
 * Booking request form: a room, a date and one of the four time slots.
 * [onSubmit] returns null when the request was accepted, or the reason it was refused.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservationDialog(
    room: Room,
    existingReservations: List<Reservation> = emptyList(),
    initialDate: String = TimeSlots.today(),
    onDismiss: () -> Unit,
    onSubmit: (date: String, timeSlot: String, purpose: String) -> String?
) {
    val presetDates = remember { TimeSlots.upcomingDays(7) }
    val presetSlots = TimeSlots.ALL

    var dateInput by remember {
        val today = presetDates.first()
        mutableStateOf(if (TimeSlots.isValidDate(initialDate) && initialDate >= today) initialDate else today)
    }
    var timeSlotInput by remember { mutableStateOf(presetSlots.first()) }
    var purposeInput by remember { mutableStateOf("") }
    var submitError by remember { mutableStateOf<String?>(null) }

    // Current time, refreshed so that a slot closes by itself when it ends.
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(20_000)
            value = System.currentTimeMillis()
        }
    }

    val date = dateInput.trim()
    val isDateValid = TimeSlots.isValidDate(date) && date >= TimeSlots.today(now)
    val slotStates = roomAvailability(room.roomId, existingReservations, date, null, now).slots.toMap()

    fun isSelectable(slot: String) = isDateValid && slotStates[slot] == SlotState.FREE

    // Move the selection to the first free slot when the current one is taken or over
    LaunchedEffect(date, slotStates) {
        if (!isSelectable(timeSlotInput)) {
            presetSlots.firstOrNull { isSelectable(it) }?.let { timeSlotInput = it }
        }
    }

    val isSelectedSlotFree = isSelectable(timeSlotInput)
    val canSubmit = isSelectedSlotFree && purposeInput.isNotBlank()
    val pendingForSlot = existingReservations.count {
        it.roomId == room.roomId &&
            it.date == date &&
            it.timeSlot == timeSlotInput &&
            it.status == ReservationStatus.PENDING
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(
                    text = "Request Space Booking",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${room.name} • ${room.department}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(room.building, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${room.capacity} seats", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Quick dates: today and the following days
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetDates.forEachIndexed { index, presetDate ->
                        FilterChip(
                            selected = date == presetDate,
                            onClick = {
                                dateInput = presetDate
                                submitError = null
                            },
                            label = {
                                Text(
                                    text = when (index) {
                                        0 -> "Today"
                                        1 -> "Tomorrow"
                                        else -> presetDate
                                    },
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {
                        dateInput = it
                        submitError = null
                    },
                    label = { Text("Date (YYYY-MM-DD)") },
                    leadingIcon = {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    isError = !isDateValid,
                    supportingText = if (!isDateValid) {
                        { Text("Enter a date from today onwards, written as YYYY-MM-DD.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    text = "Select Time Slot",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Clean 2x2 grid for time slots
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetSlots.chunked(2).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                val selectable = isSelectable(slot)
                                FilterChip(
                                    selected = timeSlotInput == slot && selectable,
                                    enabled = selectable,
                                    onClick = {
                                        timeSlotInput = slot
                                        submitError = null
                                    },
                                    label = {
                                        Text(
                                            text = when (slotStates[slot]) {
                                                SlotState.BOOKED -> "$slot (Booked)"
                                                SlotState.ENDED -> "$slot (Ended)"
                                                else -> slot
                                            },
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (isDateValid && !isSelectedSlotFree) {
                    Text(
                        text = "No free slot is left on this date. Choose another date.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (isSelectedSlotFree && pendingForSlot > 0) {
                    Text(
                        text = if (pendingForSlot == 1) {
                            "1 request is already waiting for this slot. The administrator approves only one."
                        } else {
                            "$pendingForSlot requests are already waiting for this slot. The administrator approves only one."
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = purposeInput,
                    onValueChange = {
                        purposeInput = it
                        submitError = null
                    },
                    label = { Text("Purpose / Course / Event") },
                    placeholder = { Text("e.g. Algorithms Exam or Club Workshop") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (isSelectedSlotFree) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Booking Summary",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${room.name} • $date • $timeSlotInput" +
                                    if (purposeInput.isNotBlank()) "\n$purposeInput" else "",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                submitError?.let { message ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSubmit) {
                        submitError = onSubmit(date, timeSlotInput, purposeInput.trim())
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
