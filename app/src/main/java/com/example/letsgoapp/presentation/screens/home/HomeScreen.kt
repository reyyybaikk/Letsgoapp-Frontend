package com.example.letsgoapp.presentation.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    userName: String,
    userRole: String,
    userWarehouseId: String? = null,
    userWarehouse: String = "Unit Layanan Banjarmasin",
    onNavigateToScan: () -> Unit,
    onNavigateToTug4: () -> Unit,
    onNavigateToTug5: () -> Unit,
    onNavigateToTug8: () -> Unit,
    onNavigateToTug9: () -> Unit,
    onNavigateToTug10: () -> Unit,
    onNavigateToOpname: () -> Unit,
    onNavigateToReorderPoint: () -> Unit,
    onNavigateToQrPrint: () -> Unit,
    onNavigateToTransactionList: () -> Unit = {},
    onNavigateToMonitoringLogistik: (String) -> Unit = {},
    onNavigateToTransactions: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var totalMaterialCount by remember { mutableStateOf(11928) }
    var pendingCount by remember { mutableStateOf(0) }
    var recentTransactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(userWarehouseId, userRole) {
        isLoading = true
        try {
            // 1. Ambil KPI Summary dari API Real Database untuk Unit Gudang ini
            val summaryRes = ApiClient.apiService.getDashboardSummary(warehouseId = userWarehouseId)
            if (summaryRes.isSuccessful && summaryRes.body()?.success == true) {
                val summary = summaryRes.body()?.summary
                totalMaterialCount = summary?.totalItems ?: 0
                pendingCount = summary?.pendingApprovals ?: 0
            }

            // 2. Ambil Feed Transaksi Terbaru yang Sesuai dengan Gudang Pengguna
            val txRes = ApiClient.apiService.getTransactions(warehouseId = userWarehouseId, limit = 5)
            if (txRes.isSuccessful && txRes.body()?.success == true) {
                recentTransactions = txRes.body()?.transactions ?: emptyList()
            }
        } catch (e: Exception) {
            // Gunakan default fallback jika backend offline
        } finally {
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. TOP APP BAR DENGAN PROFIL & GUDANG (Mengisi penuh hingga status bar)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(PlnDeepCyan)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.take(2).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "Halo, $userName",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "📍 $userWarehouse • $userRole",
                                    color = PlnIceBlue,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = {},
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // KPI Card Summary (Real DB)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val isSpecificWarehouse = userWarehouseId != null
                                Text(
                                    text = if (isSpecificWarehouse) "TOTAL MATERIAL ($userWarehouse)" else "TOTAL MATERIAL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "%,d".format(totalMaterialCount),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isSpecificWarehouse) "● Terdaftar di $userWarehouse" else "● 6 Unit Layanan Terkoneksi",
                                    fontSize = 10.sp,
                                    color = StatusGreenText,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PlnIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, tint = PlnVibrantCyan)
                            }
                        }
                    }
                }
            }
        }

        // 2. ALERT BANNER
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StatusAmberBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("⚡", fontSize = 16.sp)
                    Column {
                        Text("Verifikasi TUG Diperlukan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusAmberText)
                        Text(
                            text = if (pendingCount > 0) "$pendingCount dokumen TUG menunggu approval manager & verifikasi fisik." else "Semua dokumen saat ini sudah terverifikasi.",
                            fontSize = 11.sp,
                            color = StatusAmberText
                        )
                    }
                }
            }
        }

        // 3. TRANSAKSI GUDANG (BERDASARKAN ROLE & OPERASIONAL FISIK)
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Layanan Cepat", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Transaksi Gudang", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onNavigateToTransactions) {
                        Text("Daftar TUG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                val isLapangan = userRole.equals("lapangan", ignoreCase = true) || userRole.contains("lapangan", ignoreCase = true) || userRole.contains("yantek", ignoreCase = true)
                val isManager = userRole.equals("manager", ignoreCase = true)
                val isPemeriksa = userRole.equals("pemeriksa", ignoreCase = true)

                if (isLapangan) {
                    // Role Lapangan (Yantek): Menu Utama adalah Permintaan TUG 5 & Scan
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickMenuCard(
                            title = "Permintaan Barang",
                            subtitle = "TUG 5",
                            icon = Icons.Default.Description,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug5
                        )
                        QuickMenuCard(
                            title = "Scan APD / Material",
                            subtitle = "Kamera Scanner",
                            icon = Icons.Default.QrCodeScanner,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToScan
                        )
                    }
                } else if (isManager) {
                    // Role Manager: Approval & Rekap
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickMenuCard(
                            title = "Approval Dokumen",
                            subtitle = "TUG Menunggu",
                            icon = Icons.Default.FactCheck,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug4
                        )
                        QuickMenuCard(
                            title = "Rencana Pengadaan",
                            subtitle = "Reorder Point",
                            icon = Icons.Default.NotificationsActive,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToReorderPoint
                        )
                    }
                } else if (isPemeriksa) {
                    // Role Pemeriksa Mutu: Verifikasi TUG 4
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickMenuCard(
                            title = "Verifikasi Penerimaan",
                            subtitle = "TUG 4 Fisik",
                            icon = Icons.Default.CallReceived,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug4
                        )
                        QuickMenuCard(
                            title = "Scan Koli Material",
                            subtitle = "Kamera Scanner",
                            icon = Icons.Default.QrCodeScanner,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToScan
                        )
                    }
                } else {
                    // Role Admin & PIC Gudang: Akses Penuh TUG 4, TUG 10, TUG 9, TUG 8
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickMenuCard(
                            title = "Penerimaan",
                            subtitle = "TUG 4",
                            icon = Icons.Default.CallReceived,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug4
                        )
                        QuickMenuCard(
                            title = "Pengembalian",
                            subtitle = "TUG 10",
                            icon = Icons.Default.AssignmentReturn,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug10
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickMenuCard(
                            title = "Pemakaian",
                            subtitle = "TUG 9",
                            icon = Icons.Default.Bolt,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug9
                        )
                        QuickMenuCard(
                            title = "Transfer / Mutasi",
                            subtitle = "TUG 8",
                            icon = Icons.Default.SwapHoriz,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTug8
                        )
                    }
                }
            }
        }

        // 4. STOCK MANAGEMENT SECTION (Disesuaikan Hak Akses)
        val isLapanganRole = userRole.equals("lapangan", ignoreCase = true) || userRole.contains("yantek", ignoreCase = true)
        if (!isLapanganRole) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(
                        text = "Stock Management",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card 1: Reorder Point
                        StockManagementCard(
                            title = "Reorder Point",
                            subtitle = "Batas Minimum",
                            icon = Icons.Default.NotificationsActive,
                            iconBg = Color(0xFFFFF3E0),
                            iconTint = Color(0xFFF57C00),
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToReorderPoint
                        )

                        // Card 2: Stok Opname
                        StockManagementCard(
                            title = "Stok Opname",
                            subtitle = "Audit Fisik",
                            icon = Icons.Default.FactCheck,
                            iconBg = PlnIceBlue,
                            iconTint = PlnDeepCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToOpname
                        )

                        // Card 3: QR Code
                        StockManagementCard(
                            title = "QR Code",
                            subtitle = "Cetak Koli",
                            icon = Icons.Default.QrCodeScanner,
                            iconBg = Color(0xFFE0F7FA),
                            iconTint = PlnVibrantCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToQrPrint
                        )
                    }
                }
            }
        }

        // 4b. SECTION KHUSUS MONITORING LOGISTIK (7 MENU LENGKAP DENGAN FILTER & EXPORT)
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Monitoring Logistik",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pantauan data real-time, filter tanggal & export Excel",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(onClick = { onNavigateToMonitoringLogistik("PERSEDIAAN") }) {
                        Text(
                            text = "Rekap →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Baris 1: Permintaan, Penerimaan, Pengembalian
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransactionShortcutItem(
                                title = "Permintaan",
                                subtitle = "TUG 5",
                                icon = Icons.Default.Description,
                                iconColor = Color(0xFF0288D1),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PERMINTAAN") }
                            )
                            TransactionShortcutItem(
                                title = "Penerimaan",
                                subtitle = "TUG 4",
                                icon = Icons.Default.CallReceived,
                                iconColor = PlnDeepCyan,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PENERIMAAN") }
                            )
                            TransactionShortcutItem(
                                title = "Pengembalian",
                                subtitle = "TUG 10",
                                icon = Icons.Default.AssignmentReturn,
                                iconColor = Color(0xFF2E7D32),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PENGEMBALIAN") }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Baris 2: Pemakaian, Transfer/Mutasi, Persediaan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransactionShortcutItem(
                                title = "Pemakaian",
                                subtitle = "TUG 9",
                                icon = Icons.Default.Bolt,
                                iconColor = Color(0xFFE65100),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PEMAKAIAN") }
                            )
                            TransactionShortcutItem(
                                title = "Transfer / Mutasi",
                                subtitle = "TUG 8",
                                icon = Icons.Default.SwapHoriz,
                                iconColor = Color(0xFF7B1FA2),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("TRANSFER") }
                            )
                            TransactionShortcutItem(
                                title = "Persediaan",
                                subtitle = "Stok Fisik",
                                icon = Icons.Default.Inventory2,
                                iconColor = Color(0xFF00897B),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PERSEDIAAN") }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Baris 3: Alker / APD Petugas & Riwayat Semua Dokumen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransactionShortcutItem(
                                title = "Alker / APD",
                                subtitle = "APD Petugas",
                                icon = Icons.Default.Shield,
                                iconColor = Color(0xFFD81B60),
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("ALKER") }
                            )
                            TransactionShortcutItem(
                                title = "Riwayat Lengkap",
                                subtitle = "Semua Dokumen",
                                icon = Icons.Default.ReceiptLong,
                                iconColor = PlnDeepCyan,
                                modifier = Modifier.weight(2f),
                                onClick = onNavigateToTransactionList
                            )
                        }
                    }
                }
            }
        }

        // 5. RECENT REALTIME FEED DARI DATABASE
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Riwayat Dokumen Terbaru", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(10.dp))

                if (recentTransactions.isEmpty()) {
                    Text("Memuat data transaksi...", color = PlnTextMuted, fontSize = 11.sp)
                } else {
                    recentTransactions.forEach { tx ->
                        RecentActivityCard(
                            docNo = tx.docNumber ?: "Draft belum terbit",
                            title = tx.workName ?: (tx.vendors?.name ?: "Transaksi Dokumen"),
                            vendor = tx.targetWarehouse?.name ?: (tx.sourceWarehouse?.name ?: userWarehouse),
                            status = if (tx.status == "NEEDS_CORRECTION") "PERLU KOREKSI" else tx.status,
                            statusBg = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenBg else StatusAmberBg,
                            statusText = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenText else StatusAmberText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QuickMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PlnIceBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = PlnVibrantCyan, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StockManagementCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RecentActivityCard(
    docNo: String,
    title: String,
    vendor: String,
    status: String,
    statusBg: Color,
    statusText: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(docNo, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Text(vendor, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(status, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = statusText)
            }
        }
    }
}

@Composable
fun TransactionShortcutItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
