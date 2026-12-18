package com.example.letsgoapp.presentation.screens.home

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.presentation.components.AppCard
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async

@Composable
fun HomeScreen(
    userName: String,
    userRole: String,
    userWarehouseId: String? = null,
    userWarehouse: String = "Unit Layanan Banjarmasin",
    globalWarehouseVisibility: Boolean = false,
    onNavigateToScan: () -> Unit,
    onNavigateToWorkspace: (String) -> Unit,
    onNavigateToTransactionRecords: (String, String?) -> Unit = { _, _ -> },
    onNavigateToOpname: () -> Unit,
    onNavigateToReorderPoint: () -> Unit,
    onNavigateToQrPrint: () -> Unit,
    onNavigateToTransactionList: () -> Unit = {},
    onOpenRecentTransaction: (String) -> Unit = {},
    onNavigateToMonitoringLogistik: (String) -> Unit = {},
    onNavigateToManagerApproval: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {}
) {
    var totalMaterialCount by remember { mutableStateOf<Int?>(null) }
    var pendingCount by remember { mutableStateOf<Int?>(null) }
    var recentTransactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var summaryErrorMessage by remember { mutableStateOf<String?>(null) }
    var transactionsErrorMessage by remember { mutableStateOf<String?>(null) }
    var unreadNotificationCount by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLapangan = userRole.equals("lapangan", ignoreCase = true) ||
        userRole.contains("lapangan", ignoreCase = true) ||
        userRole.contains("yantek", ignoreCase = true)
    val quickMenuActions = listOf(
        QuickMenuAction(
            title = "Penerimaan",
            subtitle = "TUG 4",
            icon = Icons.AutoMirrored.Filled.CallReceived,
            onClick = { onNavigateToWorkspace("TUG3_4_PENERIMAAN") }
        ),
        QuickMenuAction(
            title = "Pengembalian",
            subtitle = "TUG 10",
            icon = Icons.AutoMirrored.Filled.AssignmentReturn,
            onClick = { onNavigateToWorkspace("TUG10_RETURN") }
        ),
        QuickMenuAction(
            title = "Pemakaian",
            subtitle = "TUG 9",
            icon = Icons.Default.Bolt,
            onClick = { onNavigateToWorkspace("TUG9_PEMAKAIAN") }
        ),
        QuickMenuAction(
            title = "Transfer / Mutasi",
            subtitle = "TUG 8",
            icon = Icons.Default.SwapHoriz,
            onClick = { onNavigateToWorkspace("TUG8_MUTASI_KELUAR") }
        )
    )

    LaunchedEffect(userWarehouseId, globalWarehouseVisibility, userRole, refreshKey) {
        isLoading = true
        totalMaterialCount = null
        pendingCount = null
        recentTransactions = emptyList()
        summaryErrorMessage = null
        transactionsErrorMessage = null

        val readWarehouseId = if (globalWarehouseVisibility) null else userWarehouseId
        val summaryRequest = async {
            try {
                val response = ApiClient.apiService.getDashboardSummary(warehouseId = readWarehouseId)
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    totalMaterialCount = body.summary?.totalItems
                    pendingCount = body.summary?.pendingApprovals
                } else {
                    summaryErrorMessage = ApiErrorMessage.fromHttpResponse(
                        response.code(),
                        response.errorBody()?.string(),
                        "Ringkasan dashboard belum dapat dimuat."
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                summaryErrorMessage = ApiErrorMessage.fromThrowable(
                    error,
                    "Ringkasan dashboard belum dapat dimuat."
                )
            }
        }
        val transactionsRequest = async {
            try {
                val response = ApiClient.apiService.getTransactions(
                    warehouseId = readWarehouseId,
                    limit = 5,
                    includeItems = false
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    recentTransactions = body.transactions
                } else {
                    transactionsErrorMessage = ApiErrorMessage.fromHttpResponse(
                        response.code(),
                        response.errorBody()?.string(),
                        "Riwayat transaksi belum dapat dimuat."
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                transactionsErrorMessage = ApiErrorMessage.fromThrowable(
                    error,
                    "Riwayat transaksi belum dapat dimuat."
                )
            }
        }
        try {
            summaryRequest.await()
            transactionsRequest.await()
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                val response = ApiClient.apiService.getNotifications(limit = 100)
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    unreadNotificationCount = body.unreadCount
                        ?: body.notifications.count { it.readAt == null }
                } else {
                    Log.e(
                        "LetsGoNotifications",
                        "Could not load unread notification count (HTTP ${response.code()})"
                    )
                }
            } catch (error: Exception) {
                Log.e("LetsGoNotifications", "Could not load unread notification count", error)
            }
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
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge {
                                        Text(
                                            if (unreadNotificationCount > 99) "99+"
                                            else unreadNotificationCount.toString()
                                        )
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onNavigateToNotifications,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f))
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = if (unreadNotificationCount > 0) {
                                        "Notifikasi, $unreadNotificationCount belum dibaca"
                                    } else {
                                        "Notifikasi"
                                    },
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // KPI Card Summary (Real DB)
                    AppCard(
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
                                    text = totalMaterialCount?.let { "%,d".format(it) }
                                        ?: if (isLoading) "…" else "—",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = when {
                                        summaryErrorMessage != null -> "Ringkasan belum tersedia"
                                        isLoading -> "Memuat data dari server…"
                                        isSpecificWarehouse -> "● Terdaftar di $userWarehouse"
                                        else -> "● 6 Unit Layanan Terkoneksi"
                                    },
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
                        Text(
                            text = if (summaryErrorMessage != null) "Status verifikasi belum tersedia" else "Verifikasi TUG Diperlukan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmberText
                        )
                        Text(
                            text = summaryErrorMessage
                                ?: when {
                                    isLoading -> "Memuat ringkasan dokumen TUG…"
                                    pendingCount == null -> "Ringkasan dokumen belum tersedia."
                                    pendingCount!! > 0 -> "$pendingCount dokumen TUG menunggu approval manager & verifikasi fisik."
                                    else -> "Tidak ada dokumen TUG yang menunggu verifikasi."
                                },
                            fontSize = 11.sp,
                            color = StatusAmberText
                        )
                        if (summaryErrorMessage != null) {
                            TextButton(
                                onClick = { refreshKey++ },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Coba lagi", color = StatusAmberText, fontSize = 11.sp)
                            }
                        }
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
                    TextButton(onClick = onNavigateToTransactionList) {
                        Text("Daftar TUG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                quickMenuActions.chunked(2).forEachIndexed { rowIndex, rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowActions.forEach { action ->
                            QuickMenuCard(
                                title = action.title,
                                subtitle = action.subtitle,
                                icon = action.icon,
                                modifier = Modifier.weight(1f),
                                onClick = action.onClick
                            )
                        }
                        if (rowActions.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (rowIndex < quickMenuActions.lastIndex / 2) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }

        // 4. STOCK MANAGEMENT SECTION (Disesuaikan Hak Akses)
        if (!isLapangan) {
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
                            icon = Icons.AutoMirrored.Filled.FactCheck,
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

                AppCard(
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
                                onClick = {
                                    onNavigateToTransactionRecords("TUG5_PERMINTAAN", null)
                                }
                            )
                            TransactionShortcutItem(
                                title = "Penerimaan",
                                subtitle = "TUG 4",
                                icon = Icons.AutoMirrored.Filled.CallReceived,
                                iconColor = PlnDeepCyan,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToMonitoringLogistik("PENERIMAAN") }
                            )
                            TransactionShortcutItem(
                                title = "Pengembalian",
                                subtitle = "TUG 10",
                                icon = Icons.AutoMirrored.Filled.AssignmentReturn,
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
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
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

                if (isLoading) {
                    Text("Memuat riwayat transaksi…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else if (transactionsErrorMessage != null) {
                    Text(
                        text = transactionsErrorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                    TextButton(onClick = { refreshKey++ }) {
                        Text("Coba lagi")
                    }
                } else if (recentTransactions.isEmpty()) {
                    Text("Belum ada transaksi terbaru.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    recentTransactions.forEach { tx ->
                        RecentActivityCard(
                            docNo = tx.docNumber ?: "Draft belum terbit",
                            title = tx.workName ?: (tx.vendors?.name ?: "Transaksi Dokumen"),
                            vendor = tx.targetWarehouse?.name ?: (tx.sourceWarehouse?.name ?: userWarehouse),
                            status = if (tx.status == "NEEDS_CORRECTION") "PERLU KOREKSI" else (tx.status ?: "UNKNOWN"),
                            statusBg = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenBg else StatusAmberBg,
                            statusText = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenText else StatusAmberText,
                            onClick = tx.id.takeIf(String::isNotBlank)?.let { transactionId ->
                                { onOpenRecentTransaction(transactionId) }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

}

private data class QuickMenuAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun QuickMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AppCard(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp)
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
    AppCard(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp)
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
                fontSize = 10.sp,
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
    statusText: Color,
    onClick: (() -> Unit)? = null
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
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
                Text(status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusText)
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
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
