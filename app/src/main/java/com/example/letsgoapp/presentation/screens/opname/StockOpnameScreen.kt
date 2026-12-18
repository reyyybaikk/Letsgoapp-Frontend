package com.example.letsgoapp.presentation.screens.opname

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.letsgoapp.data.remote.dto.OpnameItemRequest
import com.example.letsgoapp.data.remote.dto.SubmitOpnameRequest
import com.example.letsgoapp.data.remote.dto.WarehouseItemDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch

data class OpnameAuditItem(
    val id: String,
    val itemCode: String,
    val name: String,
    val uom: String,
    val systemQty: Double,
    var physicalQty: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockOpnameScreen(
    userRole: String,
    userWarehouseId: String?,
    userWarehouseName: String,
    userName: String,
    onNavigateBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val isGlobalRole = userRole.equals("admin", ignoreCase = true) ||
        (userRole.equals("manager", ignoreCase = true) && userWarehouseId.isNullOrBlank())
    var selectedWarehouseId by remember { mutableStateOf<String?>(null) }
    var selectedWarehouseName by remember { mutableStateOf<String?>(null) }
    var warehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var warehouseMenuExpanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val auditItems = remember { mutableStateListOf<OpnameAuditItem>() }

    suspend fun loadInventory(warehouseId: String) {
        isLoading = true
        errorMessage = null
        auditItems.clear()
        try {
            val loadedItems = mutableListOf<OpnameAuditItem>()
            val pageSize = 500
            var page = 1
            var total = 0
            do {
                val response = ApiClient.apiService.getInventories(
                    warehouseId = warehouseId,
                    limit = pageSize,
                    page = page
                )
                val body = response.body()
                if (!response.isSuccessful || body?.success != true) {
                    throw IllegalStateException(body?.let { "Gagal memuat stok gudang." } ?: "Gagal memuat stok gudang.")
                }

                total = body.total
                body.inventories.forEach { inventory ->
                    val item = inventory.items ?: return@forEach
                    loadedItems.add(
                        OpnameAuditItem(
                            id = item.id,
                            itemCode = item.itemCode,
                            name = item.name,
                            uom = item.unitOfMeasure,
                            systemQty = inventory.currentStock,
                            physicalQty = inventory.currentStock
                        )
                    )
                }
                page += 1
            } while ((page - 1) * pageSize < total)

            auditItems.addAll(loadedItems)
            if (auditItems.isEmpty()) errorMessage = "Tidak ada item persediaan pada gudang ini."
        } catch (error: Exception) {
            errorMessage = ApiErrorMessage.fromThrowable(error, "Gagal memuat stok gudang.")
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(userRole, userWarehouseId) {
        if (isGlobalRole) {
            try {
                val response = ApiClient.apiService.getWarehouses()
                if (response.isSuccessful && response.body()?.success == true) {
                    warehouses = response.body()?.warehouses ?: emptyList()
                } else {
                    errorMessage = "Daftar gudang belum dapat dimuat."
                }
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Daftar gudang belum dapat dimuat.")
            }
        } else if (!userWarehouseId.isNullOrBlank()) {
            selectedWarehouseId = userWarehouseId
            selectedWarehouseName = userWarehouseName
            loadInventory(userWarehouseId)
        } else {
            errorMessage = "Akun ini belum terhubung ke gudang."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stok Opname Fisik", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PlnDeepCyan,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            val warehouseId = selectedWarehouseId ?: return@Button
                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val request = SubmitOpnameRequest(
                                        warehouseId = warehouseId,
                                        auditorName = userName,
                                        items = auditItems.map {
                                            OpnameItemRequest(
                                                itemId = it.id,
                                                systemQty = it.systemQty,
                                                physicalQty = it.physicalQty
                                            )
                                        }
                                    )
                                    val response = ApiClient.apiService.submitOpname(request)
                                    if (response.isSuccessful && response.body()?.success == true) {
                                        successMessage = response.body()?.message ?: "Laporan stok opname tersimpan."
                                    } else {
                                        errorMessage = response.body()?.message ?: "Gagal mengirim laporan opname."
                                    }
                                } catch (error: Exception) {
                                    errorMessage = ApiErrorMessage.fromThrowable(error, "Gagal mengirim laporan opname.")
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                        enabled = !isLoading && selectedWarehouseId != null && auditItems.isNotEmpty()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Finalisasi & Kirim Laporan Opname ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                successMessage?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = StatusGreenBg), shape = RoundedCornerShape(10.dp)) {
                        Text("✓ $message", color = StatusGreenText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    }
                }
                errorMessage?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = StatusRedBg), shape = RoundedCornerShape(10.dp)) {
                        Text("✕ $message", color = StatusRedText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Lokasi Gudang", fontSize = 10.sp, color = PlnTextMuted)
                            if (isGlobalRole) {
                                Box {
                                    TextButton(onClick = { warehouseMenuExpanded = true }) {
                                        Text(selectedWarehouseName ?: "Pilih gudang")
                                    }
                                    DropdownMenu(
                                        expanded = warehouseMenuExpanded,
                                        onDismissRequest = { warehouseMenuExpanded = false }
                                    ) {
                                        warehouses.forEach { warehouse ->
                                            DropdownMenuItem(
                                                text = { Text(warehouse.name.orEmpty()) },
                                                onClick = {
                                                    selectedWarehouseId = warehouse.id.orEmpty()
                                                    selectedWarehouseName = warehouse.name.orEmpty()
                                                    warehouseMenuExpanded = false
                                                    successMessage = null
                                                    coroutineScope.launch { loadInventory(warehouse.id.orEmpty()) }
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    selectedWarehouseName ?: "Gudang penugasan",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlnDeepCyan
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Status Audit", fontSize = 10.sp, color = PlnTextMuted)
                            Text(
                                "${auditItems.size} Item Diaudit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlnVibrantCyan
                            )
                        }
                    }
                }
            }

            if (isLoading && auditItems.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            itemsIndexed(auditItems) { index, item ->
                val variance = item.physicalQty - item.systemQty
                val isMatch = variance == 0.0
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(item.itemCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnVibrantCyan)
                            Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isMatch) PlnIceBlue else StatusRedBg.copy(alpha = 0.5f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Stok Sistem", fontSize = 10.sp, color = PlnTextMuted)
                                Text("${item.systemQty.toInt()} ${item.uom}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Fisik:", fontSize = 11.sp, color = PlnTextMuted)
                                FilledTonalIconButton(
                                    onClick = {
                                        if (item.physicalQty > 0) {
                                            auditItems[index] = item.copy(physicalQty = item.physicalQty - 1)
                                        }
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("-", fontSize = 12.sp) }
                                Text(item.physicalQty.toInt().toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                                FilledTonalIconButton(
                                    onClick = { auditItems[index] = item.copy(physicalQty = item.physicalQty + 1) },
                                    modifier = Modifier.size(26.dp)
                                ) { Text("+", fontSize = 12.sp) }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isMatch) StatusGreenBg else StatusRedBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isMatch) "Sesuai (0)" else "Selisih (${variance.toInt()})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMatch) StatusGreenText else StatusRedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
