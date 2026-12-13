package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.ReservationStatus
import com.example.myapplication.data.UserRole
import com.example.myapplication.ui.theme.StatusAvailable
import com.example.myapplication.ui.theme.StatusOccupied
import com.example.myapplication.ui.theme.StatusPending

@Composable
fun StatusBadge(status: ReservationStatus) {
    val (color, icon, text) = when (status) {
        ReservationStatus.PENDING -> Triple(StatusPending, Icons.Default.Info, "Pending")
        ReservationStatus.APPROVED -> Triple(StatusAvailable, Icons.Default.Check, "Approved")
        ReservationStatus.REJECTED -> Triple(StatusOccupied, Icons.Default.Close, "Rejected")
    }

    Surface(
        color = color.copy(alpha = 0.14f),
        contentColor = color,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                modifier = Modifier.size(13.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = color
            )
        }
    }
}

@Composable
fun AvailabilityBadge(isAvailable: Boolean) {
    val color = if (isAvailable) StatusAvailable else StatusOccupied
    val text = if (isAvailable) "Available" else "Occupied"

    Surface(
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = color
            )
        }
    }
}

@Composable
fun RoleBadge(role: UserRole) {
    val (bgColor, textColor, label) = when (role) {
        UserRole.ADMIN -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "ADMIN")
        UserRole.TEACHER -> Triple(Color(0xFFDBEAFE), Color(0xFF1E40AF), "TEACHER")
        UserRole.CLUB -> Triple(Color(0xFFCCFBF1), Color(0xFF0F766E), "CLUB")
        UserRole.SPECTATEUR -> Triple(Color(0xFFE2E8F0), Color(0xFF475569), "VISITOR")
    }

    Surface(
        color = bgColor,
        contentColor = textColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun UserAvatar(
    name: String,
    role: UserRole,
    size: Dp = 48.dp
) {
    val (bgColor, textColor) = when (role) {
        UserRole.ADMIN -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        UserRole.TEACHER -> Color(0xFFDBEAFE) to Color(0xFF1E3A8A)
        UserRole.CLUB -> Color(0xFFCCFBF1) to Color(0xFF0F766E)
        UserRole.SPECTATEUR -> Color(0xFFE2E8F0) to Color(0xFF475569)
    }

    val initials = name
        .replace("Dr.", "")
        .replace("Prof.", "")
        .trim()
        .split(" ")
        .filter { it.isNotBlank() && it.first().isLetter() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(2.dp, textColor.copy(alpha = 0.25f)),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                color = textColor
            )
        }
    }
}
