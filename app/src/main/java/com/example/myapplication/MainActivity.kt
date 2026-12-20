package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.Room
import com.example.myapplication.data.UniversityRepository
import com.example.myapplication.data.UserAccount
import com.example.myapplication.data.UserRole
import com.example.myapplication.ui.*
import com.example.myapplication.ui.theme.MyApplicationTheme

enum class AppTab(val label: String, val icon: ImageVector) {
    SPACES("Spaces", Icons.Default.Place),
    DASHBOARD("Dashboard", Icons.Default.List),
    ACCOUNTS("Accounts", Icons.Default.AccountBox),
    CHAT("Messages", Icons.Default.Email),
    PROFILE("Profile", Icons.Default.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UniversityRepository.init(applicationContext)
        // The screen below always starts on the login page, so no online session is kept from before.
        UniversityRepository.signOut()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isLoggedIn by remember { mutableStateOf(false) }
                    var currentAccount by remember { mutableStateOf<UserAccount?>(null) }
                    var currentUserId by remember { mutableStateOf("") }
                    var currentUserName by remember { mutableStateOf("") }
                    var currentUserRole by remember { mutableStateOf(UserRole.TEACHER) }
                    var selectedTab by remember { mutableStateOf(AppTab.SPACES) }

                    val rooms by UniversityRepository.rooms.collectAsState()
                    val reservations by UniversityRepository.reservations.collectAsState()
                    val messages by UniversityRepository.messages.collectAsState()
                    val accountRequests by UniversityRepository.accountRequests.collectAsState()

                    var selectedRoomForReservation by remember { mutableStateOf<Pair<Room, String>?>(null) }

                    val userReservations = reservations.filter { res ->
                        currentUserRole == UserRole.ADMIN ||
                            res.userName == currentUserName ||
                            res.userId == currentUserId
                    }

                    val pendingAdminCount = reservations.count { it.status == ReservationStatus.PENDING }
                    val pendingAccountCount = accountRequests.count { it.status == ReservationStatus.PENDING }

                    fun performLogout() {
                        UniversityRepository.signOut()
                        isLoggedIn = false
                        currentAccount = null
                        currentUserId = ""
                        currentUserName = ""
                        currentUserRole = UserRole.TEACHER
                        selectedTab = AppTab.SPACES
                        selectedRoomForReservation = null
                    }

                    if (!isLoggedIn) {
                        LoginScreen(
                            onLoginSuccess = { user ->
                                currentAccount = user
                                currentUserId = user.username
                                currentUserName = user.fullName
                                currentUserRole = user.role
                                selectedTab = when (user.role) {
                                    UserRole.ADMIN -> AppTab.DASHBOARD
                                    else -> AppTab.SPACES
                                }
                                isLoggedIn = true
                            }
                        )
                    } else {
                        // Authenticated Portal (Admin, Teacher, Club) with organized bottom NavigationBar
                        val navTabs = remember(currentUserRole) {
                            if (currentUserRole == UserRole.ADMIN) {
                                listOf(AppTab.DASHBOARD, AppTab.ACCOUNTS, AppTab.SPACES, AppTab.CHAT, AppTab.PROFILE)
                            } else {
                                listOf(AppTab.SPACES, AppTab.DASHBOARD, AppTab.CHAT, AppTab.PROFILE)
                            }
                        }

                        Scaffold(
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    navTabs.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        val labelText = when {
                                            tab == AppTab.DASHBOARD && currentUserRole == UserRole.ADMIN -> "Approvals"
                                            tab == AppTab.DASHBOARD -> "Bookings"
                                            else -> tab.label
                                        }
                                        val iconVector = if (tab == AppTab.DASHBOARD && currentUserRole == UserRole.ADMIN) {
                                            Icons.Default.Home
                                        } else {
                                            tab.icon
                                        }

                                        // Number of requests waiting for the admin on this tab
                                        val badgeCount = when {
                                            currentUserRole != UserRole.ADMIN -> 0
                                            tab == AppTab.DASHBOARD -> pendingAdminCount
                                            tab == AppTab.ACCOUNTS -> pendingAccountCount
                                            else -> 0
                                        }

                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                if (badgeCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge { Text(badgeCount.toString()) }
                                                        }
                                                    ) {
                                                        Icon(iconVector, contentDescription = labelText)
                                                    }
                                                } else {
                                                    Icon(iconVector, contentDescription = labelText)
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = labelText,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (selectedTab) {
                                    AppTab.SPACES -> {
                                        SpectateurScreen(
                                            userName = currentUserName,
                                            userRole = currentUserRole,
                                            rooms = rooms,
                                            reservations = reservations,
                                            onRoomSelected = { room, date ->
                                                selectedRoomForReservation = room to date
                                            }
                                        )
                                    }
                                    AppTab.DASHBOARD -> {
                                        if (currentUserRole == UserRole.ADMIN) {
                                            AdminDashboardScreen(
                                                userName = currentUserName,
                                                reservations = reservations,
                                                totalRoomsCount = rooms.size,
                                                onApprove = { resId ->
                                                    UniversityRepository.updateReservationStatus(
                                                        resId,
                                                        ReservationStatus.APPROVED
                                                    )
                                                },
                                                onReject = { resId ->
                                                    UniversityRepository.updateReservationStatus(
                                                        resId,
                                                        ReservationStatus.REJECTED
                                                    )
                                                }
                                            )
                                        } else {
                                            TeacherDashboardScreen(
                                                userName = currentUserName,
                                                userRole = currentUserRole,
                                                reservations = userReservations,
                                                onBrowseSpaces = { selectedTab = AppTab.SPACES }
                                            )
                                        }
                                    }
                                    AppTab.ACCOUNTS -> {
                                        AccountRequestsScreen(
                                            userName = currentUserName,
                                            requests = accountRequests,
                                            isOnline = UniversityRepository.isOnline,
                                            isIdentifierTaken = { request ->
                                                UniversityRepository.isIdentifierApprovedElsewhere(request)
                                            },
                                            onApprove = { requestId ->
                                                UniversityRepository.updateAccountRequestStatus(
                                                    requestId,
                                                    ReservationStatus.APPROVED
                                                )
                                            },
                                            onReject = { requestId ->
                                                UniversityRepository.updateAccountRequestStatus(
                                                    requestId,
                                                    ReservationStatus.REJECTED
                                                )
                                            }
                                        )
                                    }
                                    AppTab.CHAT -> {
                                        ChatScreen(
                                            currentUserId = currentUserId,
                                            currentUserName = currentUserName,
                                            currentUserRole = currentUserRole,
                                            messages = messages,
                                            onSendMessage = { text ->
                                                UniversityRepository.sendMessage(
                                                    senderId = currentUserId,
                                                    senderName = currentUserName,
                                                    text = text,
                                                    senderRole = currentUserRole
                                                )
                                            },
                                            onBack = { selectedTab = AppTab.SPACES }
                                        )
                                    }
                                    AppTab.PROFILE -> {
                                        val account = currentAccount ?: UserAccount(
                                            username = currentUserId,
                                            passwordHash = "",
                                            fullName = currentUserName,
                                            role = currentUserRole
                                        )
                                        ProfileScreen(
                                            userAccount = account,
                                            reservations = reservations,
                                            totalRoomsCount = rooms.size,
                                            onNavigateToDashboard = { selectedTab = AppTab.DASHBOARD },
                                            onLogout = { performLogout() }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Reservation Request Modal for Teachers & Clubs
                    selectedRoomForReservation?.let { (room, initialDate) ->
                        ReservationDialog(
                            room = room,
                            existingReservations = reservations,
                            initialDate = initialDate,
                            onDismiss = { selectedRoomForReservation = null },
                            onSubmit = { date, timeSlot, purpose ->
                                val result = UniversityRepository.requestReservation(
                                    roomId = room.roomId,
                                    roomName = room.name,
                                    userId = currentUserId,
                                    userName = currentUserName,
                                    userRole = currentUserRole,
                                    date = date,
                                    timeSlot = timeSlot,
                                    purpose = purpose
                                )
                                if (result.success) {
                                    selectedRoomForReservation = null
                                    selectedTab = AppTab.DASHBOARD
                                    null
                                } else {
                                    // Keep the form open and show why the request was refused
                                    result.errorMessage ?: "The request could not be sent."
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
