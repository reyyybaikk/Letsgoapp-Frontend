package com.example.letsgoapp.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.ui.theme.*

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "Beranda", Icons.Default.Home)
    object Monitoring : BottomNavItem("monitoring", "Monitoring", Icons.Default.Insights)
    object Scan : BottomNavItem("scanner", "Scan QR", Icons.Default.QrCodeScanner)
    object MasterData : BottomNavItem("master_data", "Master Data", Icons.Default.FolderShared)
    object Account : BottomNavItem("account", "Profil", Icons.Default.Person)
}

@Composable
fun AppBottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Beranda
            BottomNavTab(
                modifier = Modifier.weight(1f),
                item = BottomNavItem.Home,
                isSelected = currentRoute == BottomNavItem.Home.route,
                onClick = { onNavigate(BottomNavItem.Home.route) }
            )

            // 2. Monitoring (Dashboard Analytics)
            BottomNavTab(
                modifier = Modifier.weight(1f),
                item = BottomNavItem.Monitoring,
                isSelected = currentRoute == BottomNavItem.Monitoring.route,
                onClick = { onNavigate(BottomNavItem.Monitoring.route) }
            )

            // 3. Center Scan Button (Inline compact, tidak offset terpotong)
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = { onNavigate(BottomNavItem.Scan.route) },
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = PlnVibrantCyan,
                    shadowElevation = 5.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Scan QR",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 4. Master Data (Katalog, Unit, Mitra)
            BottomNavTab(
                modifier = Modifier.weight(1f),
                item = BottomNavItem.MasterData,
                isSelected = currentRoute == BottomNavItem.MasterData.route,
                onClick = { onNavigate(BottomNavItem.MasterData.route) }
            )

            // 5. Profil / Akun
            BottomNavTab(
                modifier = Modifier.weight(1f),
                item = BottomNavItem.Account,
                isSelected = currentRoute == BottomNavItem.Account.route,
                onClick = { onNavigate(BottomNavItem.Account.route) }
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    modifier: Modifier = Modifier,
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else inactiveColor,
        label = "bottom-nav-icon"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else inactiveColor,
        label = "bottom-nav-label"
    )

    Column(
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = iconColor,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) activeColor.copy(alpha = 0.12f) else Color.Transparent)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title,
            fontSize = 10.sp,
            maxLines = 1,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor
        )
    }
}

