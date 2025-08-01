package com.favdevs.homcareassist.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Modern feature card inspired by Google Home design with enhanced accessibility
 */
@Composable
fun ModernFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Default.Home, // Keep parameter for compatibility but won't display
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFF2D2D2D),
    iconColor: Color = Color(0xFF4285F4)
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = "$title - $subtitle"
            ) { onClick() },
        shape = RoundedCornerShape(24.dp), // Google Home style rounded corners
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp) // Slightly increased for better visual hierarchy
    ) {
        Column(
            modifier = Modifier.padding(24.dp), // Increased padding for easier touch
            verticalArrangement = Arrangement.spacedBy(16.dp) // Increased spacing
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$title icon",
                tint = iconColor,
                modifier = Modifier.size(36.dp) // Larger icon for better visibility
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp) // Increased spacing
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp, // Larger text for elderly users
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp // Better line height for readability
                )

                Text(
                    text = subtitle,
                    color = Color(0xFFB0B0B0), // Improved contrast
                    fontSize = 15.sp, // Larger subtitle text
                    lineHeight = 20.sp // Better line height
                )
            }
        }
    }
}

/**
 * Quick action card for frequently used features with improved accessibility
 */
@Composable
fun QuickActionCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    val backgroundColor = if (isActive) Color(0xFF4285F4) else Color(0xFF2D2D2D)
    val contentColor = if (isActive) Color.White else Color.White // Make text white for better visibility

    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(
                onClickLabel = title
            ) { onClick() },
        shape = RoundedCornerShape(20.dp), // Slightly smaller radius for quick actions
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp) // Increased elevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp), // Reduced padding to make more room for text
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$title icon",
                tint = contentColor,
                modifier = Modifier.size(26.dp) // Slightly smaller icon to make room for text
            )

            Spacer(modifier = Modifier.height(6.dp)) // Reduced spacing to fit text better

            Text(
                text = title,
                color = contentColor,
                fontSize = 12.sp, // Appropriate size for quick action buttons
                fontWeight = FontWeight.SemiBold, // Make text bolder for better visibility
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2, // Allow text wrapping for longer titles
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, // Handle overflow gracefully
                lineHeight = 14.sp // Tighter line height for better fit
            )
        }
    }
}

/**
 * Status card showing current information
 */
@Composable
fun StatusCard(
    title: String,
    value: String,
    unit: String = "",
    icon: ImageVector,
    modifier: Modifier = Modifier,
    statusColor: Color = Color(0xFF34A853)
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp), // Google Home style rounded corners
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2D2D2D)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    color = Color(0xFF9AA0A6),
                    fontSize = 14.sp
                )
                
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (unit.isNotEmpty()) {
                        Text(
                            text = unit,
                            color = Color(0xFF9AA0A6),
                            fontSize = 16.sp
                        )
                    }
                }
            }
            
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = statusColor,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

/**
 * Emergency button with prominent styling and enhanced accessibility
 */
@Composable
fun EmergencyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = "Emergency assistance - tap for immediate help"
            ) { onClick() },
        shape = RoundedCornerShape(24.dp), // Google Home style rounded corners
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFEA4335) // Google red
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp) // Increased for prominence
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp), // Increased padding for easier touch
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Emergency,
                contentDescription = "Emergency icon",
                tint = Color.White,
                modifier = Modifier.size(36.dp) // Larger icon for better visibility
            )

            Column {
                Text(
                    text = "Emergency",
                    color = Color.White,
                    fontSize = 20.sp, // Larger text for elderly users
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Tap for immediate help",
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 16.sp // Larger subtitle text
                )
            }
        }
    }
}
