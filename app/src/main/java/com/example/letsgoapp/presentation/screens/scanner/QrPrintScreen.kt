package com.example.letsgoapp.presentation.screens.scanner

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.ui.theme.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// Model Data untuk Antrean Cetak QR Koli
data class QrPrintQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val warehouseId: String,
    val warehouseName: String,
    val receiveDate: String,
    val functionName: String,
    val vendorId: String,
    val vendorName: String,
    val contractNumber: String,
    val contractDate: String,
    val itemId: String,
    val itemCode: String,
    val itemName: String,
    val uom: String,
    val totalQty: Double,
    val qrPayload: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrPrintScreen(
    onNavigateBack: () -> Unit
) {
    val isDarkMode = LocalIsDarkMode.current
    val textColor = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
    val mutedColor = if (isDarkMode) PlnDarkTextMuted else Color(0xFF64748B)
    val cardColor = MaterialTheme.colorScheme.surface
    val borderColor = if (isDarkMode) PlnDarkBorder else PlnGrayBorder
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PlnVibrantCyan,
        unfocusedBorderColor = borderColor,
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedLabelColor = PlnVibrantCyan,
        unfocusedLabelColor = mutedColor,
        focusedPlaceholderColor = mutedColor,
        unfocusedPlaceholderColor = mutedColor,
        focusedContainerColor = cardColor,
        unfocusedContainerColor = cardColor
    )
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val calendar = Calendar.getInstance()
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    // State Master Data dari Real Supabase Database
    var warehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var vendors by remember { mutableStateOf<List<VendorItemDto>>(emptyList()) }
    var functionOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var itemsList by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }

    // State Input Form
    var selectedWarehouse by remember { mutableStateOf<WarehouseItemDto?>(null) }
    var isWarehouseExpanded by remember { mutableStateOf(false) }

    var receiveDate by remember { mutableStateOf("") }

    var selectedFunction by remember { mutableStateOf("") }
    var isFunctionExpanded by remember { mutableStateOf(false) }

    var selectedVendor by remember { mutableStateOf<VendorItemDto?>(null) }
    var isVendorExpanded by remember { mutableStateOf(false) }

    var contractNumber by remember { mutableStateOf("") }
    var contractDate by remember { mutableStateOf("") }

    // Detail Item
    var selectedItem by remember { mutableStateOf<MaterialItemDto?>(null) }
    var isItemExpanded by remember { mutableStateOf(false) }
    var itemSearchQuery by remember { mutableStateOf("") }

    var totalQtyText by remember { mutableStateOf("") }

    // List Antrean Cetak Multi-Dokumen
    val printQueue = remember { mutableStateListOf<QrPrintQueueItem>() }

    // Dialog Pratinjau Cetak
    var showPreviewDialog by remember { mutableStateOf(false) }

    // Fungsi Bersihkan Form
    fun clearForm(includeHeader: Boolean = true) {
        if (includeHeader) {
            selectedWarehouse = warehouses.firstOrNull()
            receiveDate = ""
            selectedFunction = ""
            selectedVendor = null
            contractNumber = ""
            contractDate = ""
        }
        selectedItem = null
        itemSearchQuery = ""
        totalQtyText = ""
    }

    // Load Master Data saat pertama kali dibuka
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                // 1. Gudang
                val whRes = ApiClient.apiService.getWarehouses()
                if (whRes.isSuccessful) {
                    warehouses = whRes.body()?.warehouses ?: emptyList()
                    if (warehouses.isNotEmpty() && selectedWarehouse == null) {
                        selectedWarehouse = warehouses.first()
                    }
                }
                // 2. Vendors / Mitra
                val venRes = ApiClient.apiService.getVendors()
                if (venRes.isSuccessful) {
                    vendors = venRes.body()?.vendors ?: emptyList()
                }
                // 3. Fungsi / Bidang
                val funcRes = ApiClient.apiService.getFunctionsWorks()
                if (funcRes.isSuccessful) {
                    functionOptions = funcRes.body()?.functions ?: listOf(
                        "Pelayanan Teknik (Yantek)", "Pemeliharaan Distribusi (HarDist)",
                        "Operasi Distribusi (OpDist)", "Konstruksi & Gardu", "K3L & Logistik"
                    )
                }
                // 4. Data Item
                val itemRes = ApiClient.apiService.searchItems(query = "", limit = 200)
                if (itemRes.isSuccessful) {
                    itemsList = itemRes.body()?.items ?: emptyList()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    ApiErrorMessage.fromThrowable(e, "Data barang belum dapat dimuat."),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Date Picker Dialogs
    val receiveDatePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val sel = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
            receiveDate = dateFormat.format(sel.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val contractDatePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val sel = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
            contractDate = dateFormat.format(sel.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    // Filter Items berdasarkan Search Query
    val filteredItems = remember(itemSearchQuery, itemsList) {
        if (itemSearchQuery.isBlank()) itemsList
        else itemsList.filter {
            it.name.contains(itemSearchQuery, ignoreCase = true) ||
                    it.itemCode.contains(itemSearchQuery, ignoreCase = true)
        }
    }

    // Validasi & Masukkan Antrean Cetak
    fun addToQueue() {
        val wh = selectedWarehouse
        val ven = selectedVendor
        val itm = selectedItem
        val qty = totalQtyText.toDoubleOrNull()

        if (wh == null) {
            Toast.makeText(context, "Pilih Gudang Penyimpanan terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }
        if (receiveDate.isBlank()) {
            Toast.makeText(context, "Pilih Tanggal Terima!", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedFunction.isBlank()) {
            Toast.makeText(context, "Pilih Fungsi / Bidang!", Toast.LENGTH_SHORT).show()
            return
        }
        if (ven == null) {
            Toast.makeText(context, "Pilih Mitra / Vendor Penerima!", Toast.LENGTH_SHORT).show()
            return
        }
        if (contractNumber.isBlank()) {
            Toast.makeText(context, "Isi Nomor Kontrak!", Toast.LENGTH_SHORT).show()
            return
        }
        if (itm == null) {
            Toast.makeText(context, "Pilih Nama Barang (Item Description)!", Toast.LENGTH_SHORT).show()
            return
        }
        if (qty == null || qty <= 0) {
            Toast.makeText(context, "Isi Total Qty dengan angka valid lebih dari 0!", Toast.LENGTH_SHORT).show()
            return
        }

        // Format Payload Standar QR Koli PLN UPKAL 2
        val payload = "PLN-KOLI|${itm.itemCode.orEmpty()}|QTY:$qty|${itm.unitOfMeasure.orEmpty()}|CTR:$contractNumber|WH:${wh.code.orEmpty()}|DATE:$receiveDate"

        val queueItem = QrPrintQueueItem(
            warehouseId = wh.id.orEmpty(),
            warehouseName = wh.name.orEmpty(),
            receiveDate = receiveDate,
            functionName = selectedFunction,
            vendorId = ven.id.orEmpty(),
            vendorName = ven.name.orEmpty(),
            contractNumber = contractNumber,
            contractDate = contractDate,
            itemId = itm.id.orEmpty(),
            itemCode = itm.itemCode.orEmpty(),
            itemName = itm.name.orEmpty(),
            uom = itm.unitOfMeasure.orEmpty(),
            totalQty = qty,
            qrPayload = payload
        )

        printQueue.add(queueItem)
        Toast.makeText(context, "Material '${itm.name.orEmpty()}' masuk ke antrean cetak!", Toast.LENGTH_SHORT).show()
        clearForm(includeHeader = false) // Bersihkan field item, header tetap bisa dipakai kembali
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Alat Cetak QR Koli Mandiri", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Multi-Dokumen & Multi-Material", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                },
                actions = {
                    TextButton(onClick = { clearForm(includeHeader = true) }) {
                        Text("Bersihkan Form", color = PlnYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PlnDeepCyan)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { showPreviewDialog = true },
                        enabled = printQueue.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlnDeepCyan,
                            disabledContainerColor = PlnGrayBorder
                        )
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (printQueue.isEmpty()) "CETAK QR SEKARANG (Antrean Kosong)" else "CETAK QR SEKARANG (${printQueue.size} Label Koli)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION 1: HEADER PENERIMAAN & KONTRAK
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Detail Penerimaan & Kontrak", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)

                        // 1. Gudang Penyimpanan
                        ExposedDropdownMenuBox(
                            expanded = isWarehouseExpanded,
                            onExpandedChange = { isWarehouseExpanded = !isWarehouseExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedWarehouse?.name ?: "Pilih Gudang Penyimpanan",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Gudang Penyimpanan *", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, tint = PlnDeepCyan) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isWarehouseExpanded) },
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
                                        text = { Text(wh.name.orEmpty(), fontSize = 13.sp) },
                                        onClick = {
                                            selectedWarehouse = wh
                                            isWarehouseExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // 2. Tanggal Terima
                        OutlinedTextField(
                            value = receiveDate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal Terima *", fontSize = 12.sp) },
                            placeholder = { Text("Pilih Tanggal Terima", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = PlnDeepCyan) },
                            trailingIcon = {
                                IconButton(onClick = { receiveDatePicker.show() }) {
                                    Icon(Icons.Default.EditCalendar, contentDescription = "Pilih Tanggal", tint = PlnVibrantCyan)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        // 3. Fungsi / Bidang
                        ExposedDropdownMenuBox(
                            expanded = isFunctionExpanded,
                            onExpandedChange = { isFunctionExpanded = !isFunctionExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFunction.ifBlank { "Pilih Bidang / Fungsi" },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Fungsi / Bidang *", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, tint = PlnDeepCyan) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isFunctionExpanded) },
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
                                expanded = isFunctionExpanded,
                                onDismissRequest = { isFunctionExpanded = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                functionOptions.forEach { func ->
                                    DropdownMenuItem(
                                        text = { Text(func, fontSize = 13.sp) },
                                        onClick = {
                                            selectedFunction = func
                                            isFunctionExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // 4. Diterima Dari (Mitra)
                        ExposedDropdownMenuBox(
                            expanded = isVendorExpanded,
                            onExpandedChange = { isVendorExpanded = !isVendorExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedVendor?.name ?: "Pilih Mitra / Vendor",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Diterima Dari (Mitra) *", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, tint = PlnDeepCyan) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isVendorExpanded) },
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
                                expanded = isVendorExpanded,
                                onDismissRequest = { isVendorExpanded = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                vendors.forEach { ven ->
                                    DropdownMenuItem(
                                        text = { Text(ven.name.orEmpty(), fontSize = 13.sp) },
                                        onClick = {
                                            selectedVendor = ven
                                            isVendorExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // 5. No. Kontrak (Input Manual) & Tanggal Kontrak
                        OutlinedTextField(
                            value = contractNumber,
                            onValueChange = { contractNumber = it },
                            label = { Text("No. Kontrak (Manual) *", fontSize = 12.sp) },
                            placeholder = { Text("Contoh: 002.PJ/DAN.01.01/BJM/2026", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = PlnDeepCyan) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        OutlinedTextField(
                            value = contractDate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal Kontrak", fontSize = 12.sp) },
                            placeholder = { Text("Pilih Tanggal Kontrak (Opsional)", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = PlnDeepCyan) },
                            trailingIcon = {
                                IconButton(onClick = { contractDatePicker.show() }) {
                                    Icon(Icons.Default.EditCalendar, contentDescription = "Pilih Tanggal", tint = PlnVibrantCyan)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
            }

            // SECTION 2: DETAIL ITEM BARANG
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Input Detail Item Barang", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)

                        // 1. Nama Barang (Item Description) Dropdown dengan Pencarian
                        ExposedDropdownMenuBox(
                            expanded = isItemExpanded,
                            onExpandedChange = { isItemExpanded = !isItemExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedItem?.name ?: itemSearchQuery,
                                onValueChange = {
                                    itemSearchQuery = it
                                    selectedItem = null
                                    isItemExpanded = true
                                },
                                label = { Text("Nama Barang (Item Description) *", fontSize = 12.sp) },
                                placeholder = { Text("Ketik nama / kode material...", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null, tint = PlnDeepCyan) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isItemExpanded) },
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
                                expanded = isItemExpanded,
                                onDismissRequest = { isItemExpanded = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                if (filteredItems.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Material tidak ditemukan", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        onClick = {}
                                    )
                                } else {
                                    filteredItems.take(40).forEach { itm ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(itm.name.orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                                    Text("${itm.itemCode.orEmpty()} • Satuan: ${itm.unitOfMeasure.orEmpty()}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            },
                                            onClick = {
                                                selectedItem = itm
                                                itemSearchQuery = itm.name.orEmpty()
                                                isItemExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 2. No. Item / Satuan (Info Card Terpilih)
                        if (selectedItem != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = PlnIceBlue),
                                shape = RoundedCornerShape(10.dp),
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
                                        Text("NO. ITEM / KODE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                                        Text(selectedItem!!.itemCode, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("SATUAN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                                        Text(selectedItem!!.unitOfMeasure.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                                    }
                                }
                            }
                        }

                        // 3. Total Qty
                        OutlinedTextField(
                            value = totalQtyText,
                            onValueChange = { totalQtyText = it },
                            label = { Text("Total Qty *", fontSize = 12.sp) },
                            placeholder = { Text("Jumlah barang koli...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Numbers, contentDescription = null, tint = PlnDeepCyan) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tombol Tambah Antrean Cetak
                        Button(
                            onClick = { addToQueue() },
                            colors = ButtonDefaults.buttonColors(containerColor = PlnVibrantCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Masukkan Antrean Cetak", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // SECTION 3: DAFTAR ANTREAN CETAK
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Antrean Cetak (${printQueue.size} Item)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (printQueue.isNotEmpty()) {
                        TextButton(onClick = { printQueue.clear() }) {
                            Text("Kosongkan", color = Color(0xFFD32F2F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (printQueue.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Belum ada item dalam antrean cetak.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Isi form di atas lalu tekan '+ Masukkan Antrean Cetak'", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                itemsIndexed(printQueue, key = { _, item -> item.id }) { index, item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Badge Nomor
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PlnIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                            }

                            // Detail Info
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${item.itemCode} • Qty: ${item.totalQty} ${item.uom}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PlnDeepCyan)
                                Text("Gudang: ${item.warehouseName} | Mitra: ${item.vendorName}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Kontrak: ${item.contractNumber}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            // Tombol Hapus
                            IconButton(onClick = { printQueue.removeAt(index) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = Color(0xFFD32F2F))
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // DIALOG PREVIEW DAN CETAK QR CODE
    if (showPreviewDialog) {
        Dialog(
            onDismissRequest = { showPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pratinjau Label QR Koli", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                            Text("Siap dicetak: ${printQueue.size} Label", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { showPreviewDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(printQueue) { idx, item ->
                            val qrBitmap = remember(item.qrPayload) {
                                generateQrBitmap(item.qrPayload, 300, 300)
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "QR Code",
                                            modifier = Modifier
                                                .size(90.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "LABEL KOLI #${idx + 1}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PlnDeepCyan
                                        )
                                        Text(
                                            text = item.itemName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Kode: ${item.itemCode}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "QTY: ${item.totalQty} ${item.uom}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = PlnDeepCyan
                                        )
                                        Text(
                                            text = "Gudang: ${item.warehouseName}",
                                            fontSize = 9.sp,
                                            color = PlnTextMuted
                                        )
                                        Text(
                                            text = "Kontrak: ${item.contractNumber}",
                                            fontSize = 9.sp,
                                            color = PlnTextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tombol Print Eksekusi ke Android Print Manager
                    Button(
                        onClick = {
                            executePrint(context, printQueue)
                            showPreviewDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kirim ke Printer / Simpan PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// Helper Generator QR Code Bitmap menggunakan ZXing
fun generateQrBitmap(content: String, width: Int, height: Int): Bitmap? {
    return try {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, width, height)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        for (x in 0 until width) {
            for (y in 0 until height) {
                bmp.setPixel(x, y, if (bitMatrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    } catch (e: Exception) {
        null
    }
}

// Android Native Print Manager: Mencetak seluruh label antrean ke PDF / Printer Fisik
fun executePrint(context: Context, items: List<QrPrintQueueItem>) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: run {
        Toast.makeText(context, "Layanan Cetak tidak didukung pada perangkat ini.", Toast.LENGTH_SHORT).show()
        return
    }

    val printAdapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }

            val pdi = PrintDocumentInfo.Builder("Label_QR_Koli_${System.currentTimeMillis()}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(items.size)
                .build()

            callback?.onLayoutFinished(pdi, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            val pdfDoc = PdfDocument()
            val paint = Paint()
            val titlePaint = Paint().apply {
                isFakeBoldText = true
                textSize = 14f
                color = AndroidColor.BLACK
            }
            val textPaint = Paint().apply {
                textSize = 10f
                color = AndroidColor.DKGRAY
            }
            val boldPaint = Paint().apply {
                isFakeBoldText = true
                textSize = 11f
                color = AndroidColor.BLACK
            }

            try {
                items.forEachIndexed { index, item ->
                    // Page A6 Standard Label Size (300 x 420 pt)
                    val pageInfo = PdfDocument.PageInfo.Builder(300, 420, index + 1).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas: Canvas = page.canvas

                    // Border Kotak Label
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2f
                    paint.color = AndroidColor.BLACK
                    canvas.drawRect(15f, 15f, 285f, 405f, paint)

                    // Header PLN
                    canvas.drawText("⚡ PT PLN (PERSERO) UPKAL 2", 25f, 40f, titlePaint)
                    canvas.drawText("LABEL IDENTITAS KOLI / MATERIAL", 25f, 55f, textPaint)

                    paint.strokeWidth = 1f
                    canvas.drawLine(20f, 65f, 280f, 65f, paint)

                    // Gambar QR Code
                    val qrBmp = generateQrBitmap(item.qrPayload, 150, 150)
                    if (qrBmp != null) {
                        canvas.drawBitmap(qrBmp, 75f, 75f, null)
                    }

                    // Teks Detail Barang
                    var currentY = 245f
                    canvas.drawText("NAMA BARANG:", 25f, currentY, textPaint)
                    currentY += 14f
                    val displayName = if (item.itemName.length > 32) item.itemName.substring(0, 30) + ".." else item.itemName
                    canvas.drawText(displayName, 25f, currentY, boldPaint)

                    currentY += 18f
                    canvas.drawText("KODE: ${item.itemCode}", 25f, currentY, textPaint)
                    canvas.drawText("TOTAL QTY: ${item.totalQty} ${item.uom}", 160f, currentY, boldPaint)

                    currentY += 16f
                    canvas.drawText("GUDANG: ${item.warehouseName}", 25f, currentY, textPaint)

                    currentY += 16f
                    canvas.drawText("NO. KONTRAK: ${item.contractNumber}", 25f, currentY, textPaint)

                    currentY += 16f
                    canvas.drawText("TGL TERIMA: ${item.receiveDate} | MITRA: ${item.vendorName}", 25f, currentY, textPaint)

                    pdfDoc.finishPage(page)
                }

                destination?.fileDescriptor?.let { fd ->
                    FileOutputStream(fd).use { out ->
                        pdfDoc.writeTo(out)
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.message)
            } finally {
                pdfDoc.close()
            }
        }
    }

    printManager.print("Cetak_Label_Koli_PLN", printAdapter, PrintAttributes.Builder().build())
}
