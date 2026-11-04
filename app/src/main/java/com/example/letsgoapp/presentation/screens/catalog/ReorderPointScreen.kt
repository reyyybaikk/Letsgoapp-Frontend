package com.example.letsgoapp.presentation.screens.catalog

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.WarehouseItemDto
import com.example.letsgoapp.data.remote.dto.ReorderPointItemDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderPointScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var warehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var selectedWarehouse by remember { mutableStateOf<WarehouseItemDto?>(null) }
    var isWarehouseExpanded by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var ropList by remember { mutableStateOf<List<ReorderPointItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val localeID = remember { Locale("in", "ID") }
    val rupiahFormatter = remember { NumberFormat.getCurrencyInstance(localeID).apply { maximumFractionDigits = 0 } }

    fun loadRopData(whId: String? = selectedWarehouse?.id, query: String = searchQuery) {
        isLoading = true
        errorMessage = null
        coroutineScope.launch {
            try {
                val res = ApiClient.apiService.getReorderPoint(
                    warehouseId = whId,
                    query = query.ifBlank { null }
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    ropList = res.body()?.data ?: emptyList()
                } else {
                    errorMessage = "Gagal memuat rencana pengadaan"
                }
            } catch (e: Exception) {
                errorMessage = "Koneksi bermasalah: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    // Load Master Warehouse saat pertama buka
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val whRes = ApiClient.apiService.getWarehouses()
                if (whRes.isSuccessful && whRes.body()?.success == true) {
                    val list = whRes.body()?.warehouses ?: emptyList()
                    warehouses = list
                    if (list.isNotEmpty()) {
                        selectedWarehouse = list.first()
                        loadRopData(whId = list.first().id)
                    } else {
                        loadRopData()
                    }
                } else {
                    loadRopData()
                }
            } catch (e: Exception) {
                loadRopData()
            }
        }
    }

    fun exportToExcel() {
        isExporting = true
        coroutineScope.launch {
            try {
                val res = ApiClient.apiService.exportReorderPointXlsx(
                    warehouseId = selectedWarehouse?.id,
                    query = searchQuery.ifBlank { null }
                )
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    val filename = "Rencana_Pengadaan_${selectedWarehouse?.name?.replace(" ", "_") ?: "Semua"}_${System.currentTimeMillis()}.xlsx"
                    val saved = withContext(Dispatchers.IO) {
                        saveFileToDownloads(context, body.byteStream(), filename)
                    }
                    if (saved) {
                        Toast.makeText(context, "Export Berhasil! Disimpan di folder Download:\n$filename", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Gagal menyimpan file Excel", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Gagal mengunduh file Excel dari server", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Terjadi kesalahan: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    // Hitung Ringkasan
    val totalPengajuanItem = ropList.count { it.pengajuan > 0 }
    val totalRpPengajuan = ropList.sumOf { it.rpPengajuan }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Rencana Pengadaan Barang",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Reorder Point & Buffer Stock Monitoring",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { exportToExcel() },
                        enabled = !isExporting && !isLoading
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export Excel",
                                tint = Color.White
                            )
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
            // FILTER & SEARCH SECTION
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Pilihan Unit / Gudang
                    ExposedDropdownMenuBox(
                        expanded = isWarehouseExpanded,
                        onExpandedChange = { isWarehouseExpanded = !isWarehouseExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWarehouse?.name ?: "Semua Unit Layanan",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pilihan Unit / Gudang", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isWarehouseExpanded)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        ExposedDropdownMenu(
                            expanded = isWarehouseExpanded,
                            onDismissRequest = { isWarehouseExpanded = false },
                            modifier = Modifier.heightIn(max = 240.dp)
                        ) {
                            warehouses.forEach { wh ->
                                DropdownMenuItem(
                                    text = { Text(wh.name, fontSize = 13.sp) },
                                    onClick = {
                                        selectedWarehouse = wh
                                        isWarehouseExpanded = false
                                        loadRopData(whId = wh.id)
                                    }
                                )
                            }
                        }
                    }

                    // 2. Cari Data Rencana
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            loadRopData(query = it)
                        },
                        label = { Text("Cari Data Rencana (Nama/Kode Material)", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = PlnVibrantCyan)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    loadRopData(query = "")
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = PlnTextMuted)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PlnVibrantCyan,
                            unfocusedBorderColor = PlnGrayBorder
                        )
                    )

                    // 3. Tombol Cepat Export XLSX
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Menampilkan ${ropList.size} Material",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = PlnTextMuted
                        )

                        Button(
                            onClick = { exportToExcel() },
                            colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            enabled = !isExporting && ropList.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExporting) "Mengekspor..." else "Export .XLSX",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // SUMMARY KPI CARDS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (totalPengajuanItem > 0) StatusAmberBg else StatusGreenBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("PERLU PENGAJUAN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (totalPengajuanItem > 0) StatusAmberText else StatusGreenText)
                        Text("$totalPengajuanItem Material", fontSize = 16.sp, fontWeight = FontWeight.Black, color = if (totalPengajuanItem > 0) StatusAmberText else StatusGreenText)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = PlnIceBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TOTAL ESTIMASI PENGAJUAN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                        Text(rupiahFormatter.format(totalRpPengajuan), fontSize = 14.sp, fontWeight = FontWeight.Black, color = PlnDeepCyan)
                    }
                }
            }

            // DAFTAR ITEM ROP
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PlnDeepCyan)
                }
            } else if (!errorMessage.isNullOrEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = errorMessage ?: "", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            } else if (ropList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Tidak ada data rencana pengadaan ditemukan.", color = PlnTextMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ropList, key = { it.id }) { item ->
                        RopItemCard(item = item, rupiahFormatter = rupiahFormatter)
                    }
                }
            }
        }
    }
}

@Composable
fun RopItemCard(
    item: ReorderPointItemDto,
    rupiahFormatter: NumberFormat
) {
    val isCritical = item.pengajuan > 0 || item.keterangan.contains("PERLU", ignoreCase = true) || item.keterangan.contains("SEGERA", ignoreCase = true)
    val badgeBg = if (isCritical) StatusAmberBg else StatusGreenBg
    val badgeText = if (isCritical) StatusAmberText else StatusGreenText

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Baris: No & Status Keterangan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(PlnIceBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "${item.no}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                    }
                    Text(text = item.itemCode, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.keterangan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }
            }

            // Nama Barang (Item Description)
            Text(
                text = item.itemDescription,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = PlnGrayBorder.copy(alpha = 0.6f), thickness = 0.8.dp)

            // Grid Metrik: Stock Akhir | Rata2 Pemakaian | Safety Stock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(title = "STOCK AKHIR", value = "${formatNumber(item.stockAkhir)} ${item.unitOfMeasure}")
                MetricColumn(title = "RATA2 PAKAI", value = "${formatNumber(item.rata2Pemakaian)} /bln")
                MetricColumn(title = "SAFETY STOCK", value = "${formatNumber(item.safetyStock)} ${item.unitOfMeasure}")
            }

            HorizontalDivider(color = PlnGrayBorder.copy(alpha = 0.6f), thickness = 0.8.dp)

            // Baris Pengajuan & Nominal Rp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "PENGAJUAN", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = PlnTextMuted)
                    Text(
                        text = "${formatNumber(item.pengajuan)} ${item.unitOfMeasure}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.pengajuan > 0) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "RP. PENGAJUAN", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = PlnTextMuted)
                    Text(
                        text = rupiahFormatter.format(item.rpPengajuan),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = if (item.rpPengajuan > 0) Color(0xFFD32F2F) else PlnDeepCyan
                    )
                }
            }
        }
    }
}

@Composable
fun MetricColumn(title: String, value: String) {
    Column {
        Text(text = title, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = PlnTextMuted)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%,d", value.toLong())
    } else {
        String.format(Locale.US, "%,.2f", value)
    }
}

private fun saveFileToDownloads(context: Context, inputStream: InputStream, filename: String): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            true
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, filename)
            FileOutputStream(file).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            true
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
