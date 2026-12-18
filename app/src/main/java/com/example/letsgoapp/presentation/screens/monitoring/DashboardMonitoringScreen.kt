package com.example.letsgoapp.presentation.screens.monitoring

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardMonitoringScreen(
    userRole: String,
    userWarehouseId: String?,
    userWarehouse: String,
    globalWarehouseVisibility: Boolean = false,
    onNavigateBack: () -> Unit
) {
    val isDarkMode = LocalIsDarkMode.current
    val textColor = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
    val mutedColor = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
    val cardColor = MaterialTheme.colorScheme.surface
    val borderColor = if (isDarkMode) PlnDarkBorder else PlnGrayBorder
    val coroutineScope = rememberCoroutineScope()
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    // Role rules: Hanya Admin / Global yang dapat mengubah unit. Manager Unit terkunci ke unitnya.
    val canChangeUnit = globalWarehouseVisibility ||
        userRole.equals("admin", ignoreCase = true) || userWarehouseId.isNullOrBlank()

    // State
    var selectedWarehouseId by remember(userWarehouseId, globalWarehouseVisibility) {
        mutableStateOf(if (globalWarehouseVisibility) null else userWarehouseId)
    }
    var selectedWarehouseName by remember(userWarehouse, globalWarehouseVisibility) {
        mutableStateOf(if (globalWarehouseVisibility) "Semua Unit" else userWarehouse)
    }
    var warehousesList by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var warehouseErrorMessage by remember { mutableStateOf<String?>(null) }
    var analyticsData by remember { mutableStateOf<MonitoringAnalyticsResponse?>(null) }

    // Fetch warehouse list jika admin/global
    LaunchedEffect(canChangeUnit) {
        if (canChangeUnit) {
            warehouseErrorMessage = null
            try {
                val res = ApiClient.apiService.getWarehouses()
                if (res.isSuccessful && res.body()?.success == true) {
                    warehousesList = res.body()?.warehouses ?: emptyList()
                } else {
                    warehouseErrorMessage = ApiErrorMessage.fromHttpResponse(
                        res.code(),
                        res.errorBody()?.string(),
                        "Daftar gudang belum dapat dimuat."
                    )
                }
            } catch (error: Exception) {
                warehouseErrorMessage = ApiErrorMessage.fromThrowable(
                    error,
                    "Daftar gudang belum dapat dimuat."
                )
            }
        }
    }

    // Function load analytics
    fun loadAnalytics(whId: String?) {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val res = ApiClient.apiService.getMonitoringAnalytics(whId)
                if (res.isSuccessful && res.body()?.success == true) {
                    analyticsData = res.body()
                } else {
                    errorMessage = ApiErrorMessage.fromHttpResponse(
                        res.code(),
                        res.errorBody()?.string(),
                        "Gagal memuat analitik data"
                    )
                }
            } catch (e: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(e, "Gagal memuat analitik data.")
            } finally {
                isLoading = false
            }
        }
    }

    // Trigger load saat warehouse berubah
    LaunchedEffect(selectedWarehouseId) {
        loadAnalytics(selectedWarehouseId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Dashboard Monitoring",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Analitik Logistik & Tren Pemakaian",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PlnDeepCyan),
                actions = {
                    IconButton(onClick = { loadAnalytics(selectedWarehouseId) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isLoading && analyticsData == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PlnDeepCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                // 1. UNIT / GUDANG FILTER SELECTION
                item {
                    WarehouseFilterCard(
                        canChangeUnit = canChangeUnit,
                        selectedWarehouseName = selectedWarehouseName,
                        warehousesList = warehousesList,
                        isExpanded = isDropdownExpanded,
                        onExpandChange = { isDropdownExpanded = it },
                        onSelectWarehouse = { wh ->
                            if (wh == null) {
                                selectedWarehouseId = null
                                selectedWarehouseName = "Konsolidasi Semua Unit UPKAL 2"
                            } else {
                                selectedWarehouseId = wh.id
                                selectedWarehouseName = wh.name.ifBlank { "Konsolidasi Semua Unit UPKAL 2" }
                            }
                            isDropdownExpanded = false
                        }
                    )
                }

                // 2. ERROR BANNER (JIKA ADA)
                if (errorMessage != null || warehouseErrorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage ?: warehouseErrorMessage.orEmpty(),
                                    color = Color.Red,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 3. KPI SUMMARY CARDS
                item {
                    val summary = analyticsData?.summary
                    KpiSummarySection(
                        userRole = userRole,
                        totalItems = summary?.totalItems ?: 0,
                        totalAssetValue = summary?.totalAssetValue ?: 0.0,
                        criticalStockCount = summary?.criticalStockCount ?: 0,
                        numberFormat = numberFormat
                    )
                }

                // 4. CHART: TREN PEMAKAIAN BULANAN (CANVAS BAR CHART)
                item {
                    val monthlyList = analyticsData?.monthlyUsage ?: emptyList()
                    MonthlyUsageChartCard(
                        monthlyUsage = monthlyList,
                        numberFormat = numberFormat
                    )
                }

                // 5. TOP 5 FAST MOVING MATERIAL
                item {
                    val fastMoving = analyticsData?.fastMovingItems ?: emptyList()
                    FastMovingItemsCard(
                        items = fastMoving,
                        numberFormat = numberFormat
                    )
                }

                // 6. ALOKASI PEMAKAIAN PER BIDANG OPERASIONAL
                item {
                    val functionUsage = analyticsData?.usageByFunction ?: emptyList()
                    UsageByFunctionCard(
                        functionUsage = functionUsage,
                        numberFormat = numberFormat
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

// ── COMPONENT 1: FILTER WAREHOUSE ───────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WarehouseFilterCard(
    canChangeUnit: Boolean,
    selectedWarehouseName: String,
    warehousesList: List<WarehouseItemDto>,
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelectWarehouse: (WarehouseItemDto?) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warehouse,
                        contentDescription = null,
                        tint = PlnDeepCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lokasi Monitoring",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (canChangeUnit) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PlnIceBlue,
                            modifier = Modifier.clickable { onExpandChange(true) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ubah Unit",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlnDeepCyan
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = PlnDeepCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isExpanded,
                            onDismissRequest = { onExpandChange(false) }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Konsolidasi UPKAL 2 (Semua Unit)", fontWeight = FontWeight.Bold) },
                                onClick = { onSelectWarehouse(null) }
                            )
                            HorizontalDivider()
                            warehousesList.forEach { wh ->
                                DropdownMenuItem(
                                    text = { Text(wh.name.ifBlank { "-" }) },
                                    onClick = { onSelectWarehouse(wh) }
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Unit Terkunci",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = selectedWarehouseName.ifBlank { "Konsolidasi Semua Unit UPKAL 2" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PlnDeepCyan
            )
        }
    }
}

// ── COMPONENT 2: KPI SUMMARY CARDS ──────────────────────────────────────────
@Composable
private fun KpiSummarySection(
    userRole: String,
    totalItems: Int,
    totalAssetValue: Double,
    criticalStockCount: Int,
    numberFormat: NumberFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card 1: Total SKU
        KpiCard(
            modifier = Modifier.weight(1f),
            title = "Total SKU",
            value = numberFormat.format(totalItems),
            subtitle = "Item Terdaftar",
            icon = Icons.Default.Inventory2,
            iconColor = PlnDeepCyan,
            bgColor = MaterialTheme.colorScheme.surface
        )

        // Card 2: Stok Kritis
        KpiCard(
            modifier = Modifier.weight(1f),
            title = "Stok Kritis",
            value = "${numberFormat.format(criticalStockCount)} SKU",
            subtitle = "Perlu Reorder",
            icon = Icons.Default.Warning,
            iconColor = if (criticalStockCount > 0) Color(0xFFE53935) else Color(0xFF43A047),
            bgColor = if (criticalStockCount > 0) Color(0xFFFFF5F5) else Color.White
        )

        // Card 3: Nilai Aset (Khusus Admin/Manager/PIC)
        if (userRole != "lapangan" && userRole != "pemeriksa") {
            val formattedValue = when {
                totalAssetValue >= 1_000_000_000 -> "Rp ${String.format(Locale.US, "%.1f", totalAssetValue / 1_000_000_000)} M"
                totalAssetValue >= 1_000_000 -> "Rp ${String.format(Locale.US, "%.1f", totalAssetValue / 1_000_000)} Jt"
                else -> "Rp ${numberFormat.format(totalAssetValue)}"
            }
            KpiCard(
                modifier = Modifier.weight(1f),
                title = "Nilai Aset",
                value = formattedValue,
                subtitle = "Total Estimasi",
                icon = Icons.Default.MonetizationOn,
                iconColor = Color(0xFF0288D1),
                bgColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    bgColor: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── COMPONENT 3: NATIVE COMPOSE CANVAS BAR CHART ─────────────────────────────
@Composable
private fun MonthlyUsageChartCard(
    monthlyUsage: List<MonthlyUsageDto>,
    numberFormat: NumberFormat
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Tren Pemakaian Material",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Total kuantitas barang keluar (TUG 8 & 9) tahun 2026",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PlnIceBlue)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("2026", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (monthlyUsage.none { it.qty > 0 }) {
                Text(
                    text = "Belum ada transaksi pemakaian tercatat untuk gudang ini pada 2026.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val maxQty = (monthlyUsage.maxOfOrNull { it.qty } ?: 1.0).coerceAtLeast(100.0)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height - 30.dp.toPx()
                        val barCount = 12
                        val barWidth = (canvasWidth / barCount) * 0.55f
                        val spacing = (canvasWidth - (barWidth * barCount)) / (barCount + 1)

                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(0f, canvasHeight),
                            end = Offset(canvasWidth, canvasHeight),
                            strokeWidth = 2f
                        )

                        monthlyUsage.forEachIndexed { index, item ->
                            if (item.qty <= 0) return@forEachIndexed
                            val barHeight = ((item.qty / maxQty) * canvasHeight).toFloat()
                            val x = spacing + index * (barWidth + spacing)
                            val y = canvasHeight - barHeight

                            val brush = Brush.verticalGradient(
                                colors = listOf(PlnVibrantCyan, PlnDeepCyan)
                            )

                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        monthlyUsage.forEach { item ->
                            Text(
                                text = item.label,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Total Ringkasan Pemakaian Setahun
            val annualTotal = monthlyUsage.sumOf { it.qty }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Akumulasi Pemakaian:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${numberFormat.format(annualTotal.toLong())} Unit / Item",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlnDeepCyan
                )
            }
        }
    }
}

// ── COMPONENT 4: TOP 5 FAST MOVING ITEMS ────────────────────────────────────
@Composable
private fun FastMovingItemsCard(
    items: List<FastMovingItemDto>,
    numberFormat: NumberFormat
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = PlnDeepCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Top 5 Material Fast-Moving",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = "Material dengan rotasi perputaran tercepat",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (items.isEmpty()) {
                Text(
                    text = "Belum ada transaksi pemakaian tercatat",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val maxQty = (items.maxOfOrNull { it.totalQty } ?: 1.0).coerceAtLeast(1.0)
                items.forEachIndexed { index, item ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (index == 0) PlnDeepCyan else PlnIceBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (index == 0) Color.White else PlnDeepCyan
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = item.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.itemCode,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = "${numberFormat.format(item.totalQty.toLong())} ${item.uom}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlnDeepCyan
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        // Progress Bar Rasio
                        LinearProgressIndicator(
                            progress = { (item.totalQty / maxQty).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (index == 0) PlnDeepCyan else PlnVibrantCyan,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    if (index < items.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ── COMPONENT 5: ALOKASI PEMAKAIAN PER BIDANG ───────────────────────────────
@Composable
private fun UsageByFunctionCard(
    functionUsage: List<UsageByFunctionDto>,
    numberFormat: NumberFormat
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PieChart,
                        contentDescription = null,
                        tint = PlnDeepCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Alokasi per Bidang Pekerjaan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = "Distribusi material berdasarkan peruntukan pekerjaan",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (functionUsage.isEmpty()) {
                Text(
                    text = "Belum ada alokasi data pekerjaan",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val functionColors = listOf(
                    PlnDeepCyan,
                    Color(0xFF00897B),
                    Color(0xFFFB8C00),
                    Color(0xFF8E24AA),
                    Color(0xFF546E7A)
                )

                functionUsage.forEachIndexed { index, item ->
                    val color = functionColors[index % functionColors.size]
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.functionName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${numberFormat.format(item.totalQty.toLong())} unit",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${item.percentage.toInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (item.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}
