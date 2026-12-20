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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.AccountRequest
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.TimeSlots
import com.example.myapplication.data.UserRole
import com.example.myapplication.ui.theme.StatusAvailable
import com.example.myapplication.ui.theme.StatusOccupied
import com.example.myapplication.ui.theme.StatusPending

/**
 * Admin tab that lists the teachers' account requests.
 * An account exists only once the administrator has approved its request.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountRequestsScreen(
    userName: String,
    requests: List<AccountRequest>,
    isOnline: Boolean,
    isIdentifierTaken: (AccountRequest) -> Boolean,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    var selectedTabFilter by remember { mutableStateOf<ReservationStatus?>(null) }

    val pendingCount = requests.count { it.status == ReservationStatus.PENDING }
    val approvedCount = requests.count { it.status == ReservationStatus.APPROVED }
    val rejectedCount = requests.count { it.status == ReservationStatus.REJECTED }

    val filteredRequests = requests.filter { request ->
        selectedTabFilter == null || request.status == selectedTabFilter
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
                            text = "Account Requests",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$userName • Teacher accounts",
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
                text = "Teacher Account Approvals",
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
                    label = { Text("All (${requests.size})") }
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

            if (filteredRequests.isEmpty()) {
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
                            text = if (isOnline) {
                                "No account requests in this category."
                            } else {
                                "Account requests need the online mode, which is not set up in this copy of the app."
                            },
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
                    items(filteredRequests, key = { it.requestId }) { request ->
                        AccountRequestCard(
                            request = request,
                            identifierTaken = request.status == ReservationStatus.PENDING && isIdentifierTaken(request),
                            onApprove = { onApprove(request.requestId) },
                            onReject = { onReject(request.requestId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccountRequestCard(
    request: AccountRequest,
    identifierTaken: Boolean,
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(name = request.fullName, role = UserRole.TEACHER, size = 42.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = request.username,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RoleBadge(role = UserRole.TEACHER)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(status = request.status)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Email",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = request.email,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Requested on",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Requested on ${TimeSlots.today(request.createdAt)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (request.status == ReservationStatus.PENDING) {
                if (identifierTaken) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = StatusOccupied.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Another account already uses this identifier. This request can only be rejected.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StatusOccupied,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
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
                        enabled = !identifierTaken,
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
