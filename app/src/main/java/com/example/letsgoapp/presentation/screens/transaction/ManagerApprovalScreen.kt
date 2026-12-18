package com.example.letsgoapp.presentation.screens.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerApprovalScreen(
    warehouseId: String? = null,
    globalWarehouseVisibility: Boolean = false,
    onNavigateBack: () -> Unit,
    onOpenTransaction: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var transactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Menunggu Approval", "Semua TUG", "Selesai")

    fun loadPendingTugs() {
        isLoading = true
        errorMessage = null
        coroutineScope.launch {
            try {
                val statusFilter = when (selectedTab) {
                    0 -> "VERIFIED"
                    1 -> null
                    2 -> "APPROVED"
                    else -> null
                }
                val res = ApiClient.apiService.getTransactions(
                    status = statusFilter,
                    warehouseId = if (globalWarehouseVisibility) null else warehouseId,
                    limit = 50,
                    includeItems = false
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val allTx = res.body()?.transactions ?: emptyList()
                    transactions = if (selectedTab == 0) {
                        allTx.filter { tx ->
                            tx.status.equals("VERIFIED", true) || 
                            tx.status.equals("PENDING", true) || 
                            tx.status.equals("WAITING_APPROVAL", true) ||
                            tx.status.isNullOrBlank()
                        }
                    } else {
                        allTx
                    }
                } else {
                    errorMessage = "Gagal memuat daftar dokumen TUG"
                }
            } catch (e: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(e, "Gagal memuat daftar dokumen TUG.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(selectedTab, warehouseId, globalWarehouseVisibility) {
        loadPendingTugs()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Approval Dokumen TUG Menunggu", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { loadPendingTugs() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PlnDeepCyan,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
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

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PlnVibrantCyan)
                }
            } else if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage ?: "", color = StatusRedText, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { loadPendingTugs() }, colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan)) {
                            Text("Coba Lagi", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (transactions.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tidak ada dokumen TUG yang memerlukan approval saat ini.",
                                    color = PlnTextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        items(transactions) { tx ->
                            Card(
                                onClick = { onOpenTransaction(tx.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                                            text = tx.docNumber ?: "Nomor TUG Belum Terbit",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    when (tx.status) {
                                                        "APPROVED", "COMPLETED" -> StatusGreenBg
                                                        "VERIFIED" -> PlnIceBlue
                                                        else -> StatusAmberBg
                                                    }
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = when (tx.status) {
                                                    "VERIFIED" -> "MENUNGGU APPROVAL"
                                                    "APPROVED" -> "DISETUJUI"
                                                    "COMPLETED" -> "SELESAI"
                                                    else -> tx.status ?: "PENDING"
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (tx.status) {
                                                    "APPROVED", "COMPLETED" -> StatusGreenText
                                                    "VERIFIED" -> PlnDeepCyan
                                                    else -> StatusAmberText
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = tx.workName ?: (tx.vendors?.name ?: "Dokumen TUG Transaksi Gudang"),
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
                                        Text(
                                            text = "Tanggal: ${tx.transactionDate ?: "-"}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
