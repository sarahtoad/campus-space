package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Reservation
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.UserRole
import com.example.myapplication.ui.theme.StatusAvailable
import com.example.myapplication.ui.theme.StatusOccupied
import com.example.myapplication.ui.theme.StatusPending

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    userName: String,
    reservations: List<Reservation>,
    totalRoomsCount: Int,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    var selectedTabFilter by remember { mutableStateOf<ReservationStatus?>(null) }

    val pendingCount = reservations.count { it.status == ReservationStatus.PENDING }
    val approvedCount = reservations.count { it.status == ReservationStatus.APPROVED }
    val rejectedCount = reservations.count { it.status == ReservationStatus.REJECTED }

    val filteredReservations = reservations.filter { res ->
        selectedTabFilter == null || res.status == selectedTabFilter
    }.sortedBy {
        when (it.status) {
            ReservationStatus.PENDING -> 0
            ReservationStatus.APPROVED -> 1
            ReservationStatus.REJECTED -> 2
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Admin Control Center",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$userName • $totalRoomsCount campus spaces",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        RoleBadge(role = UserRole.ADMIN)
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // KPI Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Pending",
                    count = pendingCount,
                    color = StatusPending,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Approved",
                    count = approvedCount,
                    color = StatusAvailable,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Rejected",
                    count = rejectedCount,
                    color = StatusOccupied,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Reservation Approvals",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Scrollable Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTabFilter == null,
                    onClick = { selectedTabFilter = null },
                    label = { Text("All (${reservations.size})") }
                )
                FilterChip(
                    selected = selectedTabFilter == ReservationStatus.PENDING,
                    onClick = { selectedTabFilter = ReservationStatus.PENDING },
                    label = { Text("Pending ($pendingCount)") }
                )
                FilterChip(
                    selected = selectedTabFilter == ReservationStatus.APPROVED,
                    onClick = { selectedTabFilter = ReservationStatus.APPROVED },
                    label = { Text("Approved ($approvedCount)") }
                )
                FilterChip(
                    selected = selectedTabFilter == ReservationStatus.REJECTED,
                    onClick = { selectedTabFilter = ReservationStatus.REJECTED },
                    label = { Text("Rejected ($rejectedCount)") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredReservations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Empty",
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No reservation requests in this category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filteredReservations, key = { it.reservationId }) { res ->
                        // Other requests for the same room, date and slot
                        val sameSlot = reservations.filter { other ->
                            other.reservationId != res.reservationId &&
                                other.roomId == res.roomId &&
                                other.date == res.date &&
                                other.timeSlot == res.timeSlot
                        }
                        AdminReservationCard(
                            reservation = res,
                            slotApprovedFor = sameSlot.firstOrNull { it.status == ReservationStatus.APPROVED }?.userName,
                            competingRequests = sameSlot.count { it.status == ReservationStatus.PENDING },
                            onApprove = { onApprove(res.reservationId) },
                            onReject = { onReject(res.reservationId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReservationCard(
    reservation: Reservation,
    slotApprovedFor: String? = null,
    competingRequests: Int = 0,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reservation.roomName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusBadge(status = reservation.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = reservation.purpose,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Date and slot",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${reservation.date}  •  ${reservation.timeSlot}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Requester",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = reservation.userName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                RoleBadge(role = reservation.userRole)
            }

            if (reservation.status == ReservationStatus.PENDING) {
                // Several users may ask for the same slot; only one request can be approved.
                val slotNote = when {
                    slotApprovedFor != null ->
                        "This slot is already approved for $slotApprovedFor. This request can only be rejected."
                    competingRequests == 1 ->
                        "1 other request is waiting for this slot. Only one can be approved."
                    competingRequests > 1 ->
                        "$competingRequests other requests are waiting for this slot. Only one can be approved."
                    else -> null
                }
                if (slotNote != null) {
                    val noteColor = if (slotApprovedFor != null) StatusOccupied else StatusPending
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = noteColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = noteColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = slotNote,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = noteColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reject", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = slotApprovedFor == null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAvailable)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
