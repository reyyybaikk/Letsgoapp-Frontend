package com.example.letsgoapp.presentation.screens.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.cache.ScreenSnapshotCache
import com.example.letsgoapp.core.cache.TransactionListSnapshot
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    userWarehouseId: String? = null,
    onNavigateToTug4: () -> Unit,
    onNavigateToTug5: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var transactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(1) }
    var totalTransactions by remember { mutableIntStateOf(0) }
    val tabs = listOf("Semua", "Penerimaan", "Permintaan")
    val cacheKey = "transactions:${userWarehouseId.orEmpty()}:$selectedTab"

    suspend fun loadData(reset: Boolean) {
        val targetPage = if (reset) 1 else currentPage + 1
        if (!reset && (isLoadingMore || targetPage > totalPages)) return
        if (reset) {
            isLoading = transactions.isEmpty()
        } else {
            isLoadingMore = true
        }
        errorMessage = null
        try {
            val docType = when (selectedTab) {
                1 -> "TUG3_4_PENERIMAAN"
                2 -> "TUG5_PERMINTAAN"
                else -> null
            }
            val response = ApiClient.apiService.getTransactions(
                docType = docType,
                warehouseId = userWarehouseId,
                limit = 30,
                page = targetPage,
                includeItems = false
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val pageItems = body.transactions
                transactions = if (reset) {
                    pageItems
                } else {
                    (transactions + pageItems).distinctBy(TransactionItemDto::id)
                }
                currentPage = body.pagination?.page ?: targetPage
                totalPages = (body.pagination?.totalPages ?: currentPage).coerceAtLeast(currentPage)
                totalTransactions = body.pagination?.total ?: transactions.size
                ScreenSnapshotCache.putTransaction(
                    cacheKey,
                    TransactionListSnapshot(transactions, currentPage, totalPages, totalTransactions, pageSize = 30)
                )
            } else {
                errorMessage = "Gagal memuat data transaksi"
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            errorMessage = "Koneksi gagal: ${error.localizedMessage}"
        } finally {
            isLoading = false
            isLoadingMore = false
        }
    }

    LaunchedEffect(selectedTab, userWarehouseId) {
        listState.scrollToItem(0)
        val cached = ScreenSnapshotCache.transaction(cacheKey)
        transactions = cached?.items.orEmpty()
        currentPage = cached?.page ?: 0
        totalPages = cached?.totalPages ?: 1
        totalTransactions = cached?.total ?: 0
        isLoading = transactions.isEmpty()
        loadData(reset = true)
    }

    LaunchedEffect(listState, transactions.size, currentPage, totalPages) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect { lastVisibleItem ->
                if (
                    lastVisibleItem >= transactions.size - 3 &&
                    transactions.isNotEmpty() &&
                    currentPage < totalPages
                ) {
                    loadData(reset = false)
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daftar Transaksi TUG", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PlnDeepCyan,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Filter Bar
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // Body List
            if (isLoading && transactions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PlnVibrantCyan)
                }
            } else if (errorMessage != null && transactions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage ?: "", color = StatusRedText, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { coroutineScope.launch { loadData(reset = true) } },
                            colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan)
                        ) {
                            Text("Coba Lagi", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            "$totalTransactions transaksi",
                            color = PlnTextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    if (errorMessage != null) {
                        item {
                            Text(
                                errorMessage ?: "",
                                color = StatusRedText,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    if (transactions.isEmpty()) {
                        item {
                            Text(
                                "Belum ada riwayat transaksi pada kategori ini.",
                                color = PlnTextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 20.dp)
                            )
                        }
                    } else {
                        items(transactions) { tx ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                                        Text(tx.docNumber ?: "Draft belum terbit", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenBg else StatusAmberBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (tx.status == "NEEDS_CORRECTION") "PERLU KOREKSI" else tx.status,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (tx.status == "APPROVED" || tx.status == "COMPLETED") StatusGreenText else StatusAmberText
                                            )
                                        }
                                    }

                                    Text(
                                        text = tx.workName ?: (tx.vendors?.name ?: "Transaksi TUG"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Gudang: ${tx.targetWarehouse?.name ?: (tx.sourceWarehouse?.name ?: "-")}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(text = tx.transactionDate ?: "-", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    CircularProgressIndicator(color = PlnVibrantCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
