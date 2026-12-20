package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Reservation
import com.example.myapplication.data.Room
import com.example.myapplication.data.RoomAvailability
import com.example.myapplication.data.RoomType
import com.example.myapplication.data.SlotState
import com.example.myapplication.data.TimeSlots
import com.example.myapplication.data.UserRole
import com.example.myapplication.data.roomAvailability
import com.example.myapplication.ui.theme.StatusAvailable
import com.example.myapplication.ui.theme.StatusOccupied
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpectateurScreen(
    userName: String,
    userRole: UserRole,
    rooms: List<Room>,
    reservations: List<Reservation>,
    onRoomSelected: (Room, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<RoomType?>(null) }
    var selectedDeptFilter by remember { mutableStateOf<String?>(null) }
    var selectedSpecificRoomName by remember { mutableStateOf<String?>(null) }

    var selectedDateFilter by remember { mutableStateOf(TimeSlots.today()) }
    var selectedTimeSlotFilter by remember { mutableStateOf<String?>(null) }
    var onlyShowAvailable by remember { mutableStateOf(false) }

    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showTimePickerMenu by remember { mutableStateOf(false) }
    var showTypePickerMenu by remember { mutableStateOf(false) }
    var showDeptPickerMenu by remember { mutableStateOf(false) }
    var showSpecificRoomPickerMenu by remember { mutableStateOf(false) }

    val departments = remember(rooms) {
        rooms.map { it.department }.distinct().filter { it.isNotBlank() }.sorted().ifEmpty { listOf("Informatique", "SM", "SNV", "Math") }
    }
    val specificRoomNames = remember(rooms, selectedTypeFilter, selectedDeptFilter) {
        rooms
            .filter { room ->
                (selectedTypeFilter == null || room.type == selectedTypeFilter) &&
                (selectedDeptFilter == null || room.department == selectedDeptFilter)
            }
            .map { it.name }
            .distinct()
            .sorted()
    }

    LaunchedEffect(selectedTypeFilter, selectedDeptFilter) {
        if (selectedSpecificRoomName != null && selectedSpecificRoomName !in specificRoomNames) {
            selectedSpecificRoomName = null
        }
    }

    val timeSlots = TimeSlots.ALL

    // Current time, refreshed regularly: a room frees itself as soon as its booking ends.
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(20_000)
            value = System.currentTimeMillis()
        }
    }

    val availabilityByRoom = remember(rooms, reservations, selectedDateFilter, selectedTimeSlotFilter, now) {
        rooms.associate { room ->
            room.roomId to roomAvailability(room.roomId, reservations, selectedDateFilter, selectedTimeSlotFilter, now)
        }
    }

    fun isBooked(room: Room): Boolean = availabilityByRoom[room.roomId]?.isOccupied == true

    val filteredRooms = rooms.filter { room ->
        val matchesSearch = room.name.contains(searchQuery, ignoreCase = true) ||
            room.building.contains(searchQuery, ignoreCase = true) ||
            room.department.contains(searchQuery, ignoreCase = true)
        val matchesType = selectedTypeFilter == null || room.type == selectedTypeFilter
        val matchesDept = selectedDeptFilter == null || room.department == selectedDeptFilter
        val matchesSpecificRoom = selectedSpecificRoomName == null ||
            room.name.equals(selectedSpecificRoomName, ignoreCase = true)
        val booked = isBooked(room)
        val matchesAvailability = !onlyShowAvailable || !booked

        matchesSearch && matchesType && matchesDept && matchesSpecificRoom && matchesAvailability
    }

    val availableCount = filteredRooms.count { !isBooked(it) }
    val hasActiveFilters = selectedTimeSlotFilter != null ||
        selectedTypeFilter != null ||
        selectedDeptFilter != null ||
        selectedSpecificRoomName != null ||
        searchQuery.isNotEmpty() ||
        onlyShowAvailable

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Campus Spaces",
                                style = MaterialTheme.typography.titleLarge
                            )
                            RoleBadge(role = userRole)
                        }
                        Text(
                            text = "Signed in as $userName",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {

            // Search & Filters Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Amphi, TD room, Lab, or Dept...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date & Time Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { showDatePickerDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Date",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Date",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = selectedDateFilter,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { showTimePickerMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Time Slot",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedTimeSlotFilter ?: "All Slots",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select slot",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showTimePickerMenu,
                                onDismissRequest = { showTimePickerMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All Time Slots") },
                                    onClick = {
                                        selectedTimeSlotFilter = null
                                        showTimePickerMenu = false
                                    }
                                )
                                timeSlots.forEach { slot ->
                                    DropdownMenuItem(
                                        text = { Text(slot) },
                                        onClick = {
                                            selectedTimeSlotFilter = slot
                                            showTimePickerMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Space Type & Department Dropdown Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Space Type Dropdown Button
                        Box(modifier = Modifier.weight(1f)) {
                            val selectedTypeLabel = when (selectedTypeFilter) {
                                null -> "All Types"
                                RoomType.AMPHI -> "Amphis"
                                RoomType.ROOM -> "TD Rooms"
                                RoomType.LAB -> "Labs / TP"
                            }

                            Surface(
                                onClick = { showTypePickerMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedTypeFilter != null) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedTypeFilter != null) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Space Type",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedTypeLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select space type",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showTypePickerMenu,
                                onDismissRequest = { showTypePickerMenu = false }
                            ) {
                                val typeOptions = listOf(
                                    null to "All Types",
                                    RoomType.AMPHI to "Amphis",
                                    RoomType.ROOM to "TD Rooms",
                                    RoomType.LAB to "Labs / TP"
                                )
                                typeOptions.forEach { (typeValue, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (selectedTypeFilter == typeValue) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (selectedTypeFilter == typeValue) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedTypeFilter = typeValue
                                            showTypePickerMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Department Dropdown Button
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { showDeptPickerMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedDeptFilter != null) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedDeptFilter != null) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Department",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedDeptFilter ?: "All Departments",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select department",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showDeptPickerMenu,
                                onDismissRequest = { showDeptPickerMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "All Departments",
                                            fontWeight = if (selectedDeptFilter == null) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (selectedDeptFilter == null) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedDeptFilter = null
                                        showDeptPickerMenu = false
                                    }
                                )
                                departments.forEach { dept ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = dept,
                                                fontWeight = if (selectedDeptFilter == dept) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (selectedDeptFilter == dept) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedDeptFilter = dept
                                            showDeptPickerMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Specific Amphi / Salle Dropdown Row
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val specificRoomTitle = when (selectedTypeFilter) {
                            RoomType.AMPHI -> "Specific Amphi"
                            RoomType.ROOM -> "Specific Salle / TD"
                            RoomType.LAB -> "Specific Lab"
                            null -> "Specific Amphi / Salle"
                        }

                        val allLabel = when (selectedTypeFilter) {
                            RoomType.AMPHI -> "All Amphis"
                            RoomType.ROOM -> "All Salles / TD"
                            RoomType.LAB -> "All Labs"
                            null -> "All Amphis & Salles"
                        }

                        Surface(
                            onClick = { showSpecificRoomPickerMenu = true },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedSpecificRoomName != null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selectedSpecificRoomName != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        tint = if (selectedSpecificRoomName != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = specificRoomTitle,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedSpecificRoomName ?: allLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedSpecificRoomName != null) {
                                        IconButton(
                                            onClick = { selectedSpecificRoomName = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear specific room filter",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select specific room",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showSpecificRoomPickerMenu,
                            onDismissRequest = { showSpecificRoomPickerMenu = false },
                            modifier = Modifier.heightIn(max = 300.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = allLabel,
                                        fontWeight = if (selectedSpecificRoomName == null) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (selectedSpecificRoomName == null) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    selectedSpecificRoomName = null
                                    showSpecificRoomPickerMenu = false
                                }
                            )

                            specificRoomNames.forEach { roomName ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = roomName,
                                            fontWeight = if (selectedSpecificRoomName == roomName) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (selectedSpecificRoomName == roomName) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedSpecificRoomName = roomName
                                        showSpecificRoomPickerMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Available Only Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onlyShowAvailable = !onlyShowAvailable }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show available spaces only",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = onlyShowAvailable,
                            onCheckedChange = { onlyShowAvailable = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Results Summary + Legend Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${filteredRooms.size} spaces • $availableCount available",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(StatusAvailable)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Free", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(StatusOccupied)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Booked", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ended", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (hasActiveFilters) {
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedTypeFilter = null
                            selectedDeptFilter = null
                            selectedSpecificRoomName = null
                            selectedTimeSlotFilter = null
                            onlyShowAvailable = false
                        }
                    ) {
                        Text("Reset Filters", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Room List
            if (filteredRooms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "No spaces",
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No spaces match your filters.",
                            style = MaterialTheme.typography.titleMedium,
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
                    items(filteredRooms, key = { it.roomId }) { room ->
                        val availability = availabilityByRoom[room.roomId]
                            ?: roomAvailability(room.roomId, reservations, selectedDateFilter, selectedTimeSlotFilter, now)

                        EnhancedRoomCard(
                            room = room,
                            userRole = userRole,
                            selectedDate = selectedDateFilter,
                            selectedTimeSlot = selectedTimeSlotFilter,
                            availability = availability,
                            onReserveClick = { onRoomSelected(room, selectedDateFilter) }
                        )
                    }
                }
            }
        }
    }

    if (showDatePickerDialog) {
        CustomDatePickerDialog(
            currentDate = selectedDateFilter,
            onDismiss = { showDatePickerDialog = false },
            onDateSelected = { date ->
                selectedDateFilter = date
                showDatePickerDialog = false
            }
        )
    }
}

@Composable
fun CustomDatePickerDialog(
    currentDate: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    var dateInput by remember { mutableStateOf(currentDate) }
    val presetDates = remember { TimeSlots.upcomingDays(7) }
    val isDateValid = TimeSlots.isValidDate(dateInput.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DateRange, contentDescription = "Date", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select Date", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose a preset date or enter a custom date:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetDates.forEachIndexed { index, date ->
                        FilterChip(
                            selected = dateInput.trim() == date,
                            onClick = { dateInput = date },
                            label = {
                                Text(
                                    text = when (index) {
                                        0 -> "Today"
                                        1 -> "Tomorrow"
                                        else -> date
                                    },
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    isError = !isDateValid,
                    supportingText = if (!isDateValid) {
                        { Text("Write the date as YYYY-MM-DD.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isDateValid) {
                        onDateSelected(dateInput.trim())
                    }
                },
                enabled = isDateValid,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EnhancedRoomCard(
    room: Room,
    userRole: UserRole,
    selectedDate: String,
    selectedTimeSlot: String?,
    availability: RoomAvailability,
    onReserveClick: () -> Unit
) {
    val canReserve = (userRole == UserRole.TEACHER || userRole == UserRole.CLUB)
    val activeBooking = availability.activeBooking

    val typeLabel = when (room.type) {
        RoomType.AMPHI -> "Amphitheater"
        RoomType.ROOM -> "TD Room"
        RoomType.LAB -> "Lab / TP"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canReserve && availability.canBook, onClick = onReserveClick),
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${room.building} • ${room.department}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AvailabilityBadge(isAvailable = !availability.isOccupied, label = availability.label)
            }

            if (activeBooking != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = StatusOccupied.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Occupied",
                            tint = StatusOccupied,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${activeBooking.purpose} (${activeBooking.userName})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StatusOccupied,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Schedule for $selectedDate",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availability.slots.forEach { (slot, state) ->
                    val isSelected = selectedTimeSlot == slot
                    val slotColor = when (state) {
                        SlotState.FREE -> StatusAvailable
                        SlotState.BOOKED -> StatusOccupied
                        SlotState.ENDED -> MaterialTheme.colorScheme.outline
                    }

                    Surface(
                        color = slotColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, slotColor.copy(alpha = 0.2f))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = slot.take(5),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = slotColor
                            )
                            Text(
                                text = when (state) {
                                    SlotState.FREE -> "Free"
                                    SlotState.BOOKED -> "Booked"
                                    SlotState.ENDED -> "Ended"
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = slotColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${room.capacity} seats",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (canReserve) {
                    Button(
                        onClick = onReserveClick,
                        enabled = availability.canBook,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = when {
                                availability.canBook -> "Book Space"
                                availability.isOccupied -> availability.label
                                else -> "No slot left"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = "Managed",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
