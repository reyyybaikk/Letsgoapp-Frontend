package com.example.letsgoapp.presentation.screens.master

import android.widget.Toast
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.core.cache.ItemCatalogSnapshot
import com.example.letsgoapp.core.cache.LocalCatalogCache
import com.example.letsgoapp.core.cache.ScreenSnapshotCache
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterDataScreen(
    userRole: String,
    userWarehouseId: String? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    LocalCatalogCache.initialize(context.applicationContext)
    val coroutineScope = rememberCoroutineScope()
    val itemListState = rememberLazyListState()
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    var selectedTab by remember { mutableStateOf(0) }
    val tabTitles = listOf("Data Barang", "Data Unit", "Data Mitra")

    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var itemPage by remember { mutableIntStateOf(0) }
    var itemTotalPages by remember { mutableIntStateOf(1) }
    var itemTotal by remember { mutableIntStateOf(0) }
    var itemHasMore by remember { mutableStateOf(false) }
    var loadJob by remember { mutableStateOf<Job?>(null) }
    var loadGeneration by remember { mutableIntStateOf(0) }

    // Data List Real dari Database
    var itemsList by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var unitsList by remember { mutableStateOf<List<UnitItemDto>>(emptyList()) }
    var vendorsList by remember { mutableStateOf<List<VendorItemDto>>(emptyList()) }

    // Dialog state tambah data
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var showAddVendorDialog by remember { mutableStateOf(false) }

    // Fungsi fetch data
    fun loadData(reset: Boolean = true) {
        if (!reset && (selectedTab != 0 || isLoadingMore || !itemHasMore)) return
        val tab = selectedTab
        val query = searchQuery.trim()
        val itemCacheKey = "catalog:${userWarehouseId.orEmpty()}:$query"
        val targetPage = if (reset) 1 else itemPage + 1
        if (reset) {
            loadGeneration++
            loadJob?.cancel()
            if (tab == 0) {
                val cached = ScreenSnapshotCache.itemCatalog(itemCacheKey)
                if (cached != null) {
                    itemsList = cached.items
                }
                itemPage = cached?.page ?: 0
                itemTotalPages = cached?.totalPages ?: 1
                itemTotal = cached?.total ?: 0
                itemHasMore = cached?.hasMore ?: false
                isLoading = itemsList.isEmpty()
                isLoadingMore = itemsList.isNotEmpty()
            } else {
                isLoadingMore = false
                isLoading = when (tab) {
                    1 -> unitsList.isEmpty()
                    else -> vendorsList.isEmpty()
                }
            }
        } else {
            loadGeneration++
        }
        val generation = loadGeneration
        if (!reset) {
            isLoadingMore = true
        }
        errorMessage = null
        loadJob = coroutineScope.launch {
            try {
                if (tab == 0 && reset && itemsList.isEmpty()) {
                    val diskSnapshot = try {
                        LocalCatalogCache.read(itemCacheKey)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.w("MasterData", "Local material cache could not be read.", error)
                        null
                    }
                    if (generation == loadGeneration && diskSnapshot != null) {
                        itemsList = diskSnapshot.items
                        itemPage = diskSnapshot.page
                        itemTotalPages = diskSnapshot.totalPages
                        itemTotal = diskSnapshot.total
                        itemHasMore = diskSnapshot.hasMore
                        isLoading = false
                        isLoadingMore = true
                        ScreenSnapshotCache.putItemCatalog(itemCacheKey, diskSnapshot)
                    }
                }
                if (tab == 0) delay(250)
                when (tab) {
                    0 -> {
                        val response = ApiClient.apiService.searchItems(
                            query = query,
                            limit = 50,
                            page = targetPage
                        )
                        val body = response.body()
                        if (response.isSuccessful && body?.success == true) {
                            itemsList = if (reset) body.items else
                                (itemsList + body.items).distinctBy(MaterialItemDto::id)
                            itemPage = body.page
                            if (body.totalPages > 0) {
                                itemTotalPages = body.totalPages.coerceAtLeast(body.page)
                            }
                            if (body.total > 0 || body.page == 1) {
                                itemTotal = body.total
                            }
                            itemHasMore = body.hasMore
                            val snapshot = ItemCatalogSnapshot(
                                itemsList,
                                itemPage,
                                itemTotalPages,
                                itemTotal,
                                pageSize = 50,
                                hasMore = itemHasMore
                            )
                            ScreenSnapshotCache.putItemCatalog(itemCacheKey, snapshot)
                            if (targetPage == 1) {
                                try {
                                    LocalCatalogCache.write(itemCacheKey, snapshot)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.w("MasterData", "Local material cache could not be updated.", error)
                                }
                            }
                        } else {
                            errorMessage = "Gagal memuat katalog barang"
                        }
                    }
                    1 -> {
                        val response = ApiClient.apiService.getUnits(refresh = true)
                        val body = response.body()
                        if (response.isSuccessful && body?.success == true) {
                            unitsList = body.units
                        } else {
                            errorMessage = body?.message?.takeIf(String::isNotBlank)
                                ?: ApiErrorMessage.fromHttpResponse(
                                    response.code(),
                                    response.errorBody()?.string(),
                                    "Gagal memuat data unit."
                                )
                        }
                    }
                    2 -> {
                        val res = ApiClient.apiService.getVendors()
                        if (res.isSuccessful && res.body()?.success == true) {
                            vendorsList = res.body()?.vendors ?: emptyList()
                        } else {
                            errorMessage = "Gagal memuat data mitra"
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Gagal memuat data master.")
            } finally {
                if (generation == loadGeneration) {
                    isLoading = false
                    isLoadingMore = false
                }
            }
        }
    }

    LaunchedEffect(selectedTab) {
        searchQuery = ""
        itemListState.scrollToItem(0)
        loadData()
    }

    LaunchedEffect(searchQuery) {
        itemListState.scrollToItem(0)
    }

    LaunchedEffect(selectedTab, itemListState, itemsList.size, itemPage, itemTotalPages) {
        if (selectedTab != 0) return@LaunchedEffect
        snapshotFlow {
            itemListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect {
                if (itemsList.isNotEmpty() && it >= itemsList.size - 3 && itemHasMore) {
                    loadData(reset = false)
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Master Data PLN",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Katalog Material, Unit Layanan & Mitra Rekanan",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PlnDeepCyan),
                actions = {
                    IconButton(onClick = { loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            )
        },
        floatingActionButton = {
            if (userRole.equals("admin", ignoreCase = true)) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> showAddItemDialog = true
                            1 -> showAddUnitDialog = true
                            2 -> showAddVendorDialog = true
                        }
                    },
                    containerColor = PlnDeepCyan,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Data")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 1. TAB ROW SUB-MENU (BARANG, UNIT, MITRA)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // 2. SEARCH BAR PENCARIAN REALTIME
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (selectedTab == 0) {
                                loadData()
                            }
                        },
                        placeholder = {
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Cari nama barang / kode..."
                                    1 -> "Cari nama unit..."
                                    else -> "Cari nama mitra / rekanan..."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    loadData()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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
                }
            }

            // 3. DAFTAR LIST DATA
            val currentListIsEmpty = when (selectedTab) {
                0 -> itemsList.isEmpty()
                1 -> unitsList.isEmpty()
                else -> vendorsList.isEmpty()
            }
            if (isLoading && currentListIsEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PlnDeepCyan)
                }
            } else if (errorMessage != null && currentListIsEmpty) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errorMessage ?: "Terjadi kesalahan",
                        color = Color.Red,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    TextButton(onClick = { loadData() }) { Text("Coba lagi") }
                }
            } else {
                when (selectedTab) {
                    // TAB 0: DATA BARANG
                    0 -> {
                        val filteredItems = itemsList

                        if (filteredItems.isEmpty()) {
                            EmptyStateNotice("Barang tidak ditemukan dalam katalog.")
                        } else {
                            LazyColumn(
                                state = itemListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    ItemMaterialCard(item = item, numberFormat = numberFormat)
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

                    // TAB 1: DATA UNIT OPERASIONAL
                    1 -> {
                        val filteredUnits = unitsList.filter {
                            it.unitName.contains(searchQuery, ignoreCase = true) ||
                                    (it.functionName?.contains(searchQuery, ignoreCase = true) ?: false)
                        }

                        if (filteredUnits.isEmpty()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (unitsList.isNotEmpty()) {
                                    errorMessage?.let { message ->
                                        MasterDataErrorBanner(message = message, onRetry = { loadData() })
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    if (unitsList.isEmpty()) {
                                        UnitEmptyState(
                                            message = if (searchQuery.isBlank()) {
                                                "Belum ada unit operasional aktif."
                                            } else {
                                                "Belum ada unit yang cocok dengan pencarian."
                                            },
                                            onRetry = { loadData() }
                                        )
                                    } else {
                                        EmptyStateNotice("Unit tidak ditemukan sesuai pencarian.")
                                    }
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                errorMessage?.let { message ->
                                    MasterDataErrorBanner(message = message, onRetry = { loadData() })
                                }
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(filteredUnits) { unit ->
                                        UnitItemCard(unit = unit)
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: DATA MITRA / VENDOR
                    2 -> {
                        val filteredVendors = vendorsList.filter {
                            it.name.contains(searchQuery, ignoreCase = true) ||
                                    (it.address?.contains(searchQuery, ignoreCase = true) ?: false)
                        }

                        if (filteredVendors.isEmpty()) {
                            EmptyStateNotice("Mitra / vendor tidak ditemukan.")
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredVendors) { vendor ->
                                    VendorItemCard(vendor = vendor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── DIALOG OVERVIEW TAMBAH BARANG ──────────────────────────────────────
    if (showAddItemDialog) {
        AddMaterialDialog(
            onDismiss = { showAddItemDialog = false },
            onSuccess = {
                showAddItemDialog = false
                Toast.makeText(context, "Material baru berhasil disimpan!", Toast.LENGTH_SHORT).show()
                ScreenSnapshotCache.clearItemCatalogs()
                LocalCatalogCache.clear()
                loadData()
            }
        )
    }

    // ── DIALOG OVERVIEW TAMBAH UNIT ────────────────────────────────────────
    if (showAddUnitDialog) {
        AddUnitDialog(
            onDismiss = { showAddUnitDialog = false },
            onSuccess = {
                showAddUnitDialog = false
                Toast.makeText(context, "Unit operasional berhasil disimpan!", Toast.LENGTH_SHORT).show()
                loadData()
            }
        )
    }

    // ── DIALOG OVERVIEW TAMBAH MITRA ───────────────────────────────────────
    if (showAddVendorDialog) {
        AddVendorDialog(
            onDismiss = { showAddVendorDialog = false },
            onSuccess = {
                showAddVendorDialog = false
                Toast.makeText(context, "Mitra rekanan berhasil disimpan!", Toast.LENGTH_SHORT).show()
                loadData()
            }
        )
    }
}

// ── COMPONENT ITEM CARDS ────────────────────────────────────────────────────
@Composable
private fun ItemMaterialCard(item: MaterialItemDto, numberFormat: NumberFormat) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PlnIceBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Inventory2, contentDescription = null, tint = PlnDeepCyan)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.itemCode,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlnVibrantCyan
                )
                Text(
                    text = "Harga: Rp ${numberFormat.format((item.standardPrice ?: 0.0).toLong())} / ${item.unitOfMeasure}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = item.unitOfMeasure,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun UnitItemCard(unit: UnitItemDto) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE0F2FE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Business, contentDescription = null, tint = Color(0xFF0288D1))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = unit.unitName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Bidang: ${unit.functionName ?: "Operasional PLN"}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                if (!unit.jobType.isNullOrBlank()) {
                    Text(
                        text = "Jenis Pekerjaan: ${unit.jobType}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VendorItemCard(vendor: VendorItemDto) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Handshake, contentDescription = null, tint = Color(0xFF2E7D32))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vendor.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = vendor.address ?: "Alamat belum dilengkapi",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!vendor.phone.isNullOrBlank()) {
                    Text(
                        text = "Telp: ${vendor.phone}",
                        fontSize = 10.sp,
                        color = PlnVibrantCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateNotice(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.SearchOff, contentDescription = null, tint = PlnTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UnitEmptyState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.SearchOff, contentDescription = null, tint = PlnTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            TextButton(onClick = onRetry) { Text("Muat ulang") }
        }
    }
}

@Composable
private fun MasterDataErrorBanner(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.error,
            fontSize = 12.sp
        )
        TextButton(onClick = onRetry) { Text("Coba lagi") }
    }
}

// ── OVERVIEW DIALOG 1: TAMBAH BARANG ────────────────────────────────────────
@Composable
private fun AddMaterialDialog(onDismiss: () -> Unit, onSuccess: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var itemCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var uom by remember { mutableStateOf("pcs") }
    var price by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tambah Material Baru",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlnDeepCyan
                )

                OutlinedTextField(
                    value = itemCode,
                    onValueChange = { itemCode = it },
                    label = { Text("Kode Material / SKU", fontSize = 11.sp) },
                    placeholder = { Text("MTS-T-...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Barang / Deskripsi", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uom,
                        onValueChange = { uom = it },
                        label = { Text("Satuan (UOM)", fontSize = 11.sp) },
                        placeholder = { Text("pcs, roll, set", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Harga Standar (Rp)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.5f)
                    )
                }

                errorText?.let {
                    Text(it, color = Color.Red, fontSize = 11.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            if (itemCode.isBlank() || name.isBlank()) {
                                errorText = "Kode dan nama barang wajib diisi"
                                return@Button
                            }
                            isSubmitting = true
                            errorText = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateItemRequest(
                                        itemCode = itemCode.trim(),
                                        name = name.trim(),
                                        unitOfMeasure = uom.trim(),
                                        standardPrice = price.toDoubleOrNull() ?: 0.0
                                    )
                                    val res = ApiClient.apiService.createItem(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        onSuccess()
                                    } else {
                                        errorText = res.body()?.message ?: "Gagal menyimpan material"
                                    }
                                } catch (e: Exception) {
                                    errorText = ApiErrorMessage.fromThrowable(e, "Gagal menyimpan material.")
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text("Simpan Material")
                        }
                    }
                }
            }
        }
    }
}

// ── OVERVIEW DIALOG 2: TAMBAH UNIT ──────────────────────────────────────────
@Composable
private fun AddUnitDialog(onDismiss: () -> Unit, onSuccess: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var unitName by remember { mutableStateOf("") }
    var functionName by remember { mutableStateOf("") }
    var jobType by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tambah Unit Operasional",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlnDeepCyan
                )

                OutlinedTextField(
                    value = unitName,
                    onValueChange = { unitName = it },
                    label = { Text("Nama Unit Layanan", fontSize = 11.sp) },
                    placeholder = { Text("Contoh: UL Banjarmasin Timur", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = functionName,
                    onValueChange = { functionName = it },
                    label = { Text("Fungsi / Bidang", fontSize = 11.sp) },
                    placeholder = { Text("Contoh: DISTRIBUSI / YANTEK", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = jobType,
                    onValueChange = { jobType = it },
                    label = { Text("Jenis Pekerjaan", fontSize = 11.sp) },
                    placeholder = { Text("Contoh: Pelayanan Teknik", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let {
                    Text(it, color = Color.Red, fontSize = 11.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            if (unitName.isBlank()) {
                                errorText = "Nama unit wajib diisi"
                                return@Button
                            }
                            isSubmitting = true
                            errorText = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateUnitRequest(
                                        unitName = unitName.trim(),
                                        functionName = functionName.ifBlank { null },
                                        jobType = jobType.ifBlank { null }
                                    )
                                    val res = ApiClient.apiService.createUnit(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        onSuccess()
                                    } else {
                                        errorText = res.body()?.message ?: "Gagal menyimpan unit"
                                    }
                                } catch (e: Exception) {
                                    errorText = ApiErrorMessage.fromThrowable(e, "Gagal menyimpan unit.")
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text("Simpan Unit")
                        }
                    }
                }
            }
        }
    }
}

// ── OVERVIEW DIALOG 3: TAMBAH MITRA ─────────────────────────────────────────
@Composable
private fun AddVendorDialog(onDismiss: () -> Unit, onSuccess: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tambah Mitra / Vendor",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlnDeepCyan
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Perusahaan / Vendor", fontSize = 11.sp) },
                    placeholder = { Text("Contoh: PT. DUTA ENERGI ...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat Kantor", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor Telepon / Kontak", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let {
                    Text(it, color = Color.Red, fontSize = 11.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                errorText = "Nama mitra vendor wajib diisi"
                                return@Button
                            }
                            isSubmitting = true
                            errorText = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateVendorRequest(
                                        name = name.trim(),
                                        address = address.ifBlank { null },
                                        phone = phone.ifBlank { null }
                                    )
                                    val res = ApiClient.apiService.createVendor(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        onSuccess()
                                    } else {
                                        errorText = res.body()?.message ?: "Gagal menyimpan vendor"
                                    }
                                } catch (e: Exception) {
                                    errorText = ApiErrorMessage.fromThrowable(e, "Gagal menyimpan mitra.")
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Text("Simpan Mitra")
                        }
                    }
                }
            }
        }
    }
}
