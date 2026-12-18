package com.example.letsgoapp.presentation.screens.monitoring

import android.app.DatePickerDialog
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.core.cache.InventoryListSnapshot
import com.example.letsgoapp.core.cache.ScreenSnapshotCache
import com.example.letsgoapp.core.cache.TransactionListSnapshot
import com.example.letsgoapp.core.storage.DownloadFileWriter
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitoringLogistikScreen(
    categoryKey: String, // PERMINTAAN, PENERIMAAN, PENGEMBALIAN, PEMAKAIAN, TRANSFER, PERSEDIAAN, ALKER
    userRole: String = "",
    userWarehouseId: String? = null,
    userWarehouseName: String = "Unit Layanan Banjarmasin",
    globalWarehouseVisibility: Boolean = false,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val calendar = Calendar.getInstance()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    // Role Rules: Hanya Admin Global (tanpa unit tetap) yang dapat melihat/memilih seluruh unit.
    // Manager Unit dan staf lainnya terkunci ke unit tugas mereka masing-masing.
    val canSelectAllUnits = globalWarehouseVisibility ||
        ((userRole.equals("admin", ignoreCase = true) ||
            userRole.contains("super", ignoreCase = true)) && userWarehouseId.isNullOrBlank())

    var selectedWarehouseId by remember(userWarehouseId, userRole, globalWarehouseVisibility) {
        mutableStateOf<String?>(if (canSelectAllUnits) null else userWarehouseId)
    }
    var selectedWarehouseName by remember(userWarehouseName, userRole, globalWarehouseVisibility) {
        mutableStateOf(if (canSelectAllUnits) "Semua Unit" else userWarehouseName)
    }
    var warehousesList by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var isWarehouseDropdownExpanded by remember { mutableStateOf(false) }

    // Fetch warehouse list if admin or manager
    LaunchedEffect(canSelectAllUnits) {
        if (canSelectAllUnits) {
            try {
                val res = ApiClient.apiService.getWarehouses()
                if (res.isSuccessful && res.body()?.success == true) {
                    warehousesList = res.body()?.warehouses ?: emptyList()
                } else {
                    Log.w(
                        "MonitoringLogistik",
                        ApiErrorMessage.fromHttpResponse(
                            res.code(),
                            res.errorBody()?.string(),
                            "Daftar gudang belum dapat dimuat."
                        )
                    )
                }
            } catch (error: Exception) {
                ApiErrorMessage.fromThrowable(error, "Daftar gudang belum dapat dimuat.")
                    .also { Log.e("MonitoringLogistik", it, error) }
            }
        }
    }
    // Judul & Tipe Dokumen Mapping
    val (titleHeader, docType) = when (categoryKey.uppercase()) {
        "PERMINTAAN" -> Pair("Monitoring Permintaan (TUG 5)", "TUG5_PERMINTAAN")
        "PENERIMAAN" -> Pair("Monitoring Penerimaan (TUG 4)", "TUG3_4_PENERIMAAN")
        "PENGEMBALIAN" -> Pair("Monitoring Pengembalian (TUG 10)", "TUG10_RETURN")
        "PEMAKAIAN" -> Pair("Monitoring Pemakaian (TUG 9)", "TUG9_PEMAKAIAN")
        "TRANSFER" -> Pair("Monitoring Mutasi Antar Gudang (TUG 8)", "TUG8_MUTASI_KELUAR")
        "PERSEDIAAN" -> Pair("Monitoring Persediaan Gudang", null)
        "ALKER" -> Pair("Monitoring Alker & APD Petugas", null)
        else -> Pair("Monitoring Logistik", null)
    }

    val isStockCategory = categoryKey.equals("PERSEDIAAN", ignoreCase = true) || categoryKey.equals("ALKER", ignoreCase = true)

    // Filter States
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPage by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(1) }
    var totalRows by remember { mutableIntStateOf(0) }
    var dataLoadJob by remember { mutableStateOf<Job?>(null) }
    var dataLoadGeneration by remember { mutableIntStateOf(0) }

    // Data States
    var transactionsList by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var inventoryList by remember { mutableStateOf<List<InventoryStockItemDto>>(emptyList()) }

    // DatePicker Dialogs
    val startDatePicker = remember(context) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val sel = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                startDate = sdf.format(sel.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    val endDatePicker = remember(context) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val sel = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                endDate = sdf.format(sel.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    val cacheKey = listOf(
        categoryKey.uppercase(),
        selectedWarehouseId.orEmpty(),
        startDate,
        endDate,
        searchQuery.trim()
    ).joinToString("|")

    fun fetchData(reset: Boolean = true) {
        if (!reset && isLoadingMore) return
        val targetPage = if (reset) 1 else currentPage + 1
        if (!reset && targetPage > totalPages) return

        if (reset) {
            dataLoadGeneration++
            dataLoadJob?.cancel()
            val cached = if (isStockCategory) {
                ScreenSnapshotCache.inventory(cacheKey)?.also { snapshot ->
                    inventoryList = snapshot.items
                    currentPage = snapshot.page
                    totalPages = snapshot.totalPages
                    totalRows = snapshot.total
                }
            } else {
                ScreenSnapshotCache.transaction(cacheKey)?.also { snapshot ->
                    transactionsList = snapshot.items
                    currentPage = snapshot.page
                    totalPages = snapshot.totalPages
                    totalRows = snapshot.total
                }
            }
            if (cached == null) {
                inventoryList = emptyList()
                transactionsList = emptyList()
                currentPage = 0
                totalPages = 1
                totalRows = 0
            }
            isLoading = if (isStockCategory) inventoryList.isEmpty() else transactionsList.isEmpty()
        } else {
            dataLoadGeneration++
        }
        val generation = dataLoadGeneration
        if (!reset) {
            isLoadingMore = true
        }
        errorMessage = null
        dataLoadJob = coroutineScope.launch {
            try {
                if (isStockCategory) {
                    val res = ApiClient.apiService.getInventories(
                        warehouseId = selectedWarehouseId,
                        query = searchQuery.ifBlank { null },
                        limit = 50,
                        page = targetPage
                    )
                    val body = res.body()
                    if (res.isSuccessful && body?.success == true) {
                        val pageItems = body.inventories
                        inventoryList = if (reset) pageItems else
                            (inventoryList + pageItems).distinctBy(InventoryStockItemDto::id)
                        currentPage = body.page
                        totalRows = body.total
                        totalPages = if (body.total == 0) 1 else (body.total + body.limit - 1) / body.limit
                        ScreenSnapshotCache.putInventory(
                            cacheKey,
                            InventoryListSnapshot(inventoryList, currentPage, totalPages, totalRows, pageSize = 50)
                        )
                    } else {
                        errorMessage = ApiErrorMessage.fromHttpResponse(
                            res.code(),
                            res.errorBody()?.string(),
                            "Gagal memuat persediaan logistik."
                        )
                    }
                } else {
                    val res = ApiClient.apiService.getTransactions(
                        docType = docType,
                        warehouseId = selectedWarehouseId,
                        startDate = startDate.ifBlank { null },
                        endDate = endDate.ifBlank { null },
                        query = searchQuery.ifBlank { null },
                        limit = 50,
                        page = targetPage,
                        includeItems = false
                    )
                    val body = res.body()
                    if (res.isSuccessful && body?.success == true) {
                        val pageItems = body.transactions
                        transactionsList = if (reset) pageItems else
                            (transactionsList + pageItems).distinctBy(TransactionItemDto::id)
                        currentPage = body.pagination?.page ?: targetPage
                        totalRows = body.pagination?.total ?: transactionsList.size
                        totalPages = (body.pagination?.totalPages ?: currentPage).coerceAtLeast(currentPage)
                        ScreenSnapshotCache.putTransaction(
                            cacheKey,
                            TransactionListSnapshot(transactionsList, currentPage, totalPages, totalRows, pageSize = 50)
                        )
                    } else {
                        errorMessage = ApiErrorMessage.fromHttpResponse(
                            res.code(),
                            res.errorBody()?.string(),
                            "Gagal memuat data transaksi."
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Gagal memuat data monitoring.")
            } finally {
                if (generation == dataLoadGeneration) {
                    isLoading = false
                    isLoadingMore = false
                }
            }
        }
    }

    LaunchedEffect(startDate, endDate, selectedWarehouseId) {
        listState.scrollToItem(0)
        fetchData()
    }

    LaunchedEffect(searchQuery) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState, inventoryList.size, transactionsList.size, currentPage, totalPages, isStockCategory) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect {
                val loadedCount = if (isStockCategory) inventoryList.size else transactionsList.size
                if (loadedCount > 0 && it >= loadedCount - 3 && currentPage < totalPages) {
                    fetchData(reset = false)
                }
            }
    }

    // Fungsi Export XLSX
    fun exportToExcel() {
        isExporting = true
        coroutineScope.launch {
            try {
                val res = if (isStockCategory) {
                    ApiClient.apiService.exportStockXlsx(
                        warehouseId = selectedWarehouseId,
                        query = searchQuery.ifBlank { null }
                    )
                } else {
                    ApiClient.apiService.exportTransactionsXlsx(
                        docType = docType,
                        warehouseId = selectedWarehouseId,
                        startDate = startDate.ifBlank { null },
                        endDate = endDate.ifBlank { null },
                        query = searchQuery.ifBlank { null }
                    )
                }

                if (res.isSuccessful && res.body() != null) {
                    val unitLabel = if (selectedWarehouseId != null) selectedWarehouseName.replace(" ", "_") else "SEMUA_UNIT"
                    val filename = "${categoryKey.uppercase()}_${unitLabel}_${System.currentTimeMillis()}.xlsx"
                    withContext(Dispatchers.IO) {
                        DownloadFileWriter.saveXlsxToDownloads(context, res.body()!!.byteStream(), filename)
                    }
                    Toast.makeText(context, "Export Berhasil! Disimpan di Download:\n$filename", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(
                        context,
                        ApiErrorMessage.fromHttpResponse(
                            res.code(),
                            res.errorBody()?.string(),
                            "Gagal mengunduh file Excel dari server."
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    ApiErrorMessage.fromThrowable(e, "Gagal mengunduh atau menyimpan berkas Excel."),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                isExporting = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = titleHeader,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Filter Tanggal, Pencarian & Export Excel",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                },
                actions = {
                    // Tombol Export XLSX
                    IconButton(
                        onClick = { exportToExcel() },
                        enabled = !isExporting && !isLoading
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = "Export Excel", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── 0. ROLE-BASED UNIT GUDANG SELECTOR / BADGE ──────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                text = if (canSelectAllUnits) "Filter Unit Layanan / Gudang" else "Unit Tugas Pengguna",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedWarehouseName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (canSelectAllUnits) {
                        Box {
                            OutlinedButton(
                                onClick = { isWarehouseDropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Ganti", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }

                            DropdownMenu(
                                expanded = isWarehouseDropdownExpanded,
                                onDismissRequest = { isWarehouseDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "🌐 Semua Unit (Nasional/Wilayah)",
                                            fontWeight = if (selectedWarehouseId == null) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedWarehouseId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        selectedWarehouseId = null
                                        selectedWarehouseName = "Semua Unit"
                                        isWarehouseDropdownExpanded = false
                                    }
                                )
                                warehousesList.forEach { wh ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = wh.name.ifBlank { "-" },
                                                fontWeight = if (selectedWarehouseId == wh.id) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selectedWarehouseId == wh.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            selectedWarehouseId = wh.id
                                            selectedWarehouseName = wh.name.ifBlank { "Semua Unit" }
                                            isWarehouseDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Badge role terkunci untuk petugas operasional
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Terkunci Unit Sendiri",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // ── 1. FILTER TANGGAL (SEJAK & SAMPAI) + TOMBOL EXPORT BANNER ──────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (!isStockCategory) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Tanggal Sejak
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { startDatePicker.show() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text("Sejak", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (startDate.isNotBlank()) startDate else "Semua",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Tanggal Sampai
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { endDatePicker.show() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text("Sampai", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (endDate.isNotBlank()) endDate else "Hari Ini",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Tombol Reset Tanggal
                            if (startDate.isNotBlank() || endDate.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        startDate = ""
                                        endDate = ""
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Reset", tint = Color.Red)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Kolom Pencarian Kata Kunci
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                        },
                        placeholder = {
                            Text(
                                text = if (isStockCategory) "Cari nama material, kode SKU..." else "Cari no dokumen, pekerjaan, penerima...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            IconButton(onClick = { fetchData() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Cari", tint = PlnVibrantCyan)
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PlnVibrantCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Action Bar Cepat Export XLSX
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isStockCategory) "$totalRows Material terdata" else "$totalRows Dokumen ditemukan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(
                            onClick = { exportToExcel() },
                            enabled = !isExporting && !isLoading
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF2E7D32))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export XLSX", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                    }
                }
            }

            // ── 2. DATA LIST ITEM ───────────────────────────────────────────
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PlnDeepCyan)
                }
            } else if (errorMessage != null && inventoryList.isEmpty() && transactionsList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(errorMessage ?: "", color = Color.Red, fontSize = 12.sp)
                }
            } else if (isStockCategory) {
                // Tampilan List Persediaan & Alker
                if (inventoryList.isEmpty()) {
                    EmptyMonitoringNotice("Tidak ada data material persediaan yang cocok.")
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(inventoryList, key = { it.id }) { inv ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PlnIceBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = PlnDeepCyan)
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inv.items?.name.orEmpty().ifBlank { "Material" },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = inv.items?.itemCode.orEmpty().ifBlank { "-" },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PlnVibrantCyan
                                        )
                                        Text(
                                            text = "Gudang: ${inv.warehouses?.name.orEmpty().ifBlank { "UPKAL 2" }}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${numberFormat.format(inv.currentStock.toLong())} ${inv.items?.unitOfMeasure ?: "pcs"}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (inv.currentStock <= inv.safetyStock) Color(0xFFE53935) else StatusGreenText
                                        )
                                        Text(
                                            text = "Safety: ${inv.safetyStock.toInt()}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = PlnDeepCyan)
                                }
                            }
                        }
                        if (errorMessage != null) {
                            item {
                                Text(
                                    errorMessage ?: "",
                                    color = Color.Red,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Tampilan List Transaksi (Permintaan, Penerimaan, Return, Pemakaian, Mutasi)
                if (transactionsList.isEmpty()) {
                    EmptyMonitoringNotice("Tidak ada riwayat dokumen transaksi untuk periode ini.")
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(transactionsList, key = { it.id }) { tx ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tx.docNumber.orEmpty().ifBlank { "Draft belum terbit" },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenBg else StatusAmberBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (tx.status == "NEEDS_CORRECTION") "PERLU KOREKSI" else (tx.status.orEmpty().ifBlank { "UNKNOWN" }),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenText else StatusAmberText
                                            )
                                        }
                                    }

                                    Text(
                                        text = tx.workName.takeIf { !it.isNullOrBlank() } ?: tx.vendors?.name.takeIf { !it.isNullOrBlank() } ?: "Transaksi Dokumen",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Gudang: ${tx.targetWarehouse?.name.takeIf { !it.isNullOrBlank() } ?: (tx.sourceWarehouse?.name.takeIf { !it.isNullOrBlank() } ?: "UPKAL 2")}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = tx.transactionDate.orEmpty().ifBlank { "-" },
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = PlnDeepCyan)
                                }
                            }
                        }
                        if (errorMessage != null) {
                            item {
                                Text(
                                    errorMessage ?: "",
                                    color = Color.Red,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMonitoringNotice(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.FilterListOff, contentDescription = null, tint = PlnTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = text, fontSize = 12.sp, color = PlnTextMuted)
        }
    }
}
