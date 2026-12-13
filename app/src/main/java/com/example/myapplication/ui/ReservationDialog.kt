package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservationDialog(
    room: Room,
    existingReservations: List<Reservation> = emptyList(),
    initialDate: String = "2023-11-20",
    onDismiss: () -> Unit,
    onSubmit: (date: String, timeSlot: String, purpose: String) -> Unit
) {
    val presetDates = listOf("2023-11-20", "2023-11-21", "2023-11-22", "2023-11-23", "2023-11-24")
    val presetSlots = listOf("08:00 - 10:00", "10:00 - 12:00", "13:00 - 15:00", "15:00 - 17:00")

    var dateInput by remember { mutableStateOf(initialDate) }
    var timeSlotInput by remember { mutableStateOf(presetSlots.first()) }
    var purposeInput by remember { mutableStateOf("") }

    val bookedSlots = existingReservations
        .filter {
            it.roomId == room.roomId &&
                it.date == dateInput &&
                it.status == ReservationStatus.APPROVED
        }
        .map { it.timeSlot }
        .toSet()

    // Auto-select first available slot if current selection is booked
    LaunchedEffect(dateInput, bookedSlots) {
        if (timeSlotInput in bookedSlots) {
            val firstFree = presetSlots.firstOrNull { it !in bookedSlots }
            if (firstFree != null) {
                timeSlotInput = firstFree
            }
        }
    }

    val isSelectedSlotBooked = timeSlotInput in bookedSlots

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
                modifier = Modifier.fillMaxWidth(),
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

                // Quick Preset Dates
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetDates.forEach { date ->
                        FilterChip(
                            selected = dateInput == date,
                            onClick = { dateInput = date },
                            label = { Text(date, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    leadingIcon = {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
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
                                val slotBooked = slot in bookedSlots
                                FilterChip(
                                    selected = timeSlotInput == slot && !slotBooked,
                                    enabled = !slotBooked,
                                    onClick = { timeSlotInput = slot },
                                    label = {
                                        Text(
                                            text = if (slotBooked) "$slot (Booked)" else slot,
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = purposeInput,
                    onValueChange = { purposeInput = it },
                    label = { Text("Purpose / Course / Event") },
                    placeholder = { Text("e.g. Algorithms Exam or Club Workshop") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (dateInput.isNotBlank() && !isSelectedSlotBooked) {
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
                                text = "${room.name} • $dateInput • $timeSlotInput" +
                                    if (purposeInput.isNotBlank()) "\n$purposeInput" else "",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (dateInput.isNotBlank() && timeSlotInput.isNotBlank() && purposeInput.isNotBlank() && !isSelectedSlotBooked) {
                        onSubmit(dateInput.trim(), timeSlotInput, purposeInput.trim())
                    }
                },
                enabled = dateInput.isNotBlank() && timeSlotInput.isNotBlank() && purposeInput.isNotBlank() && !isSelectedSlotBooked,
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
