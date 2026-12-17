package com.example.letsgoapp.presentation.screens.transaction.tug10_return

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan.SelectedItem
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tug10Screen(
    userWarehouseId: String?,
    onNavigateBack: () -> Unit,
    onNavigateToScan: () -> Unit
) {
    val isDarkMode = LocalIsDarkMode.current
    val textColor = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
    val mutedColor = if (isDarkMode) PlnDarkTextMuted else Color(0xFF64748B)
    val cardColor = if (isDarkMode) PlnDarkSurface else Color.White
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
        focusedContainerColor = if (isDarkMode) Color(0xFF151E2E) else Color.White,
        unfocusedContainerColor = if (isDarkMode) Color(0xFF151E2E) else Color.White
    )
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val calendar = Calendar.getInstance()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // --- State Data Real dari Database Supabase ---
    var realWarehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var realUnits by remember { mutableStateOf<List<UnitItemDto>>(emptyList()) }
    var realOfficers by remember { mutableStateOf<List<OfficerItemDto>>(emptyList()) }
    var realCategories by remember { mutableStateOf<List<CategoryItemDto>>(emptyList()) }
    var realFunctions by remember { mutableStateOf<List<String>>(emptyList()) }
    var realWorks by remember { mutableStateOf<List<String>>(emptyList()) }

    // State Katalog Material Real dengan Live Search Filter
    var realItemsKatalog by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var isSearchingItems by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    // Fetch Master Data dari Supabase saat layar dibuka
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                // 1. Gudang Real
                val whRes = ApiClient.apiService.getWarehouses()
                if (whRes.isSuccessful && whRes.body()?.success == true) {
                    val warehouses = whRes.body()?.warehouses ?: emptyList()
                    realWarehouses = if (userWarehouseId.isNullOrBlank()) warehouses
                    else warehouses.filter { it.id == userWarehouseId }
                }

                // 2. Unit Operasional Real
                val unitRes = ApiClient.apiService.getUnits()
                if (unitRes.isSuccessful && unitRes.body()?.success == true) {
                    realUnits = unitRes.body()?.units ?: emptyList()
                }

                // 3. Pejabat / Pemeriksa Gudang Real
                val offRes = ApiClient.apiService.getOfficers(position = "PEMERIKSA")
                if (offRes.isSuccessful && offRes.body()?.success == true) {
                    realOfficers = offRes.body()?.officers ?: emptyList()
                }

                // 4. Kategori Barang Real
                val catRes = ApiClient.apiService.getCategories()
                if (catRes.isSuccessful && catRes.body()?.success == true) {
                    realCategories = catRes.body()?.categories ?: emptyList()
                }

                // 5. Fungsi/Bidang & Pekerjaan Real
                val fwRes = ApiClient.apiService.getFunctionsWorks()
                if (fwRes.isSuccessful && fwRes.body()?.success == true) {
                    realFunctions = fwRes.body()?.functions ?: emptyList()
                    realWorks = fwRes.body()?.works ?: emptyList()
                }

                // 6. Katalog Barang Awal
                val itemRes = ApiClient.apiService.searchItems(limit = 30)
                if (itemRes.isSuccessful && itemRes.body()?.success == true) {
                    realItemsKatalog = itemRes.body()?.items ?: emptyList()
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    // ==========================================
    // 1. Tanggal Return (Kalender DatePicker, Default Kosong)
    // ==========================================
    var tglReturn by remember { mutableStateOf("") }
    val datePickerReturn = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                tglReturn = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // ==========================================
    // 2. Diterima di Gudang (Dropdown Real DB, Default Kosong)
    // ==========================================
    var selectedGudang by remember { mutableStateOf<WarehouseItemDto?>(null) }
    LaunchedEffect(userWarehouseId, realWarehouses) {
        if (!userWarehouseId.isNullOrBlank()) {
            selectedGudang = realWarehouses.firstOrNull { it.id == userWarehouseId }
        }
    }
    var expandedGudang by remember { mutableStateOf(false) }

    // ==========================================
    // 3. Dari Unit (Dropdown Real DB, Default Kosong + Search Filter)
    // ==========================================
    var unitSearchQuery by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf<UnitItemDto?>(null) }
    var expandedUnit by remember { mutableStateOf(false) }

    val filteredUnits = remember(unitSearchQuery, realUnits) {
        if (unitSearchQuery.isBlank()) realUnits
        else realUnits.filter { it.unitName.contains(unitSearchQuery, ignoreCase = true) }
    }

    // ==========================================
    // 4. Fungsi / Bidang (Dropdown Real DB, Default Kosong)
    // ==========================================
    val fallbackFunctions = listOf("DISTRIBUSI", "TRANSMISI DAN GARDU INDUK", "PEMBANGKITAN", "PELAYANAN PELANGGAN", "BEYOND KWH")
    val listFunctions = if (realFunctions.isNotEmpty()) realFunctions else fallbackFunctions
    var selectedFungsi by remember { mutableStateOf<String?>(null) }
    var expandedFungsi by remember { mutableStateOf(false) }

    // ==========================================
    // 5. Pekerjaan / Proyek (Dropdown Real DB, Default Kosong)
    // ==========================================
    val fallbackWorks = listOf(
        "Pelayanan Teknik",
        "Pemeliharaan Distribusi",
        "Operasi Gardu Induk & Transmisi",
        "Ground Patrol & Inspeksi",
        "Rabas-Rabas Pohon (ROW)",
        "Operasi Pembangkit Tersebar"
    )
    val listWorks = if (realWorks.isNotEmpty()) realWorks else fallbackWorks
    var selectedPekerjaan by remember { mutableStateOf<String?>(null) }
    var expandedPekerjaan by remember { mutableStateOf(false) }

    // ==========================================
    // 6. Pilih Pemeriksa (Dropdown Real DB, Default Kosong)
    // ==========================================
    var selectedPemeriksa by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedPemeriksa by remember { mutableStateOf(false) }
    var inputPenerima by remember { mutableStateOf("") }

    // ==========================================
    // CARD LANJUTAN: INPUT ITEM / MATERIAL
    // ==========================================
    // 1. Scan / Jenis (Kategori)
    var selectedKategori by remember { mutableStateOf<CategoryItemDto?>(null) }
    var expandedKategori by remember { mutableStateOf(false) }

    // 2. Nama Barang (Dropdown + Search Filtering)
    var itemSearchQuery by remember { mutableStateOf("") }
    var selectedBarangItem by remember { mutableStateOf<MaterialItemDto?>(null) }
    var expandedBarangDropdown by remember { mutableStateOf(false) }

    fun triggerSmoothSearch(query: String, categoryId: Int?) {
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            isSearchingItems = true
            delay(250)
            try {
                val res = ApiClient.apiService.searchItems(
                    query = query,
                    categoryId = categoryId,
                    limit = 35
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    realItemsKatalog = res.body()?.items ?: emptyList()
                }
            } catch (e: Exception) {
                // Ignore
            } finally {
                isSearchingItems = false
            }
        }
    }

    // 3. Jumlah (Default Kosong)
    var inputQuantity by remember { mutableStateOf("") }

    // 4. Kondisi: Pilihan BAIK / RUSAK saja
    val kondisiOptions = listOf("BAIK", "RUSAK")
    var selectedKondisi by remember { mutableStateOf(kondisiOptions[0]) }
    var expandedKondisi by remember { mutableStateOf(false) }

    // Daftar Material Terlampir
    val itemsList = remember { mutableStateListOf<SelectedItem>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengembalian Barang (TUG 10)", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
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
                color = cardColor,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            // Validasi berurutan agar tidak ada nilai null
                            if (tglReturn.isBlank()) {
                                Toast.makeText(context, "Harap tentukan Tanggal Return!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudang == null) {
                                Toast.makeText(context, "Harap pilih Diterima di Gudang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedUnit == null) {
                                Toast.makeText(context, "Harap pilih Dari Unit!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedFungsi == null) {
                                Toast.makeText(context, "Harap pilih Fungsi / Bidang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPekerjaan == null) {
                                Toast.makeText(context, "Harap pilih Pekerjaan / Proyek!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPemeriksa == null) {
                                Toast.makeText(context, "Harap pilih Tim Pemeriksa!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (inputPenerima.isBlank()) {
                                Toast.makeText(context, "Harap isi nama Penerima!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val inspectorName = selectedPemeriksa?.officerName?.trim().orEmpty()
                            val recipientName = inputPenerima.trim()
                            if (inspectorName.replace(Regex("\\s+"), " ")
                                    .equals(recipientName.replace(Regex("\\s+"), " "), ignoreCase = true)
                            ) {
                                Toast.makeText(
                                    context,
                                    "Pemeriksa dan Penerima harus merupakan orang yang berbeda.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            if (itemsList.isEmpty()) {
                                Toast.makeText(context, "Tambahkan minimal 1 material barang yang dikembalikan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateTransactionRequest(
                                        docType = "TUG10_RETURN",
                                        transactionDate = tglReturn,
                                        targetWarehouseId = selectedGudang?.id,
                                        targetUnitId = selectedUnit?.id,
                                        workName = selectedPekerjaan,
                                        functionName = selectedFungsi,
                                        inspectorName = selectedPemeriksa?.officerName,
                                        recipientName = inputPenerima.trim(),
                                        items = itemsList.map {
                                            TransactionItemRequest(
                                                itemId = it.id,
                                                quantity = it.quantity,
                                                unitPrice = 0.0,
                                                condition = if (it.remarks.contains("RUSAK", ignoreCase = true)) "RUSAK_BERAT" else "BAIK",
                                                remarks = it.remarks
                                            )
                                        }
                                    )
                                    val res = ApiClient.apiService.createTransaction(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        successMessage = "Draft TUG 10 tersimpan. Dokumen menunggu tanda tangan dan approval sebelum terbit."
                                        Toast.makeText(context, "Draft TUG 10 tersimpan", Toast.LENGTH_LONG).show()
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal submit pengembalian"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = "Koneksi backend: ${e.localizedMessage}"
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
                        enabled = !isLoading && itemsList.isNotEmpty()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Simpan Draft Pengembalian (TUG 10) ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                .background(if (isDarkMode) PlnDarkBackground else PlnGraySurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Banner Sukses / Error
            item {
                successMessage?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StatusGreenBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ $msg",
                            color = StatusGreenText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                errorMessage?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StatusRedBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✕ $err",
                            color = StatusRedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // ==========================================
            // CARD 1: INFORMASI HEADER PENGEMBALIAN (BERURUTAN)
            // ==========================================
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "1. Informasi Header Pengembalian (TUG 10)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnDeepCyan
                        )

                        // 1. Tanggal Return (Kalender / DatePicker)
                        OutlinedTextField(
                            value = tglReturn,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("1. Tanggal Return", fontSize = 11.sp) },
                            placeholder = { Text("Pilih Tanggal Pengembalian...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                IconButton(onClick = { datePickerReturn.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Kalender", tint = PlnVibrantCyan)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { datePickerReturn.show() }
                        )

                        // 2. Diterima di Gudang (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedGudang,
                            onExpandedChange = { expandedGudang = !expandedGudang }
                        ) {
                            OutlinedTextField(
                                value = selectedGudang?.let { "${it.name} (${it.code})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("2. Diterima di Gudang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Gudang Penerima...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGudang) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedGudang,
                                onDismissRequest = { expandedGudang = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                realWarehouses.forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text("${g.name} (${g.code})", fontSize = 12.sp) },
                                        onClick = {
                                            selectedGudang = g
                                            expandedGudang = false
                                        }
                                    )
                                }
                            }
                        }

                        // 3. Dari Unit Operasional (Dropdown Real DB, Persis seperti Diterima di Gudang)
                        ExposedDropdownMenuBox(
                            expanded = expandedUnit,
                            onExpandedChange = { expandedUnit = !expandedUnit }
                        ) {
                            OutlinedTextField(
                                value = selectedUnit?.unitName ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("3. Dari Unit Operasional", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Unit Asal Pengembalian...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUnit) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedUnit,
                                onDismissRequest = { expandedUnit = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realUnits.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u.unitName, fontSize = 12.sp) },
                                        onClick = {
                                            selectedUnit = u
                                            u.functionName?.let { selectedFungsi = it }
                                            u.jobType?.let { selectedPekerjaan = it }
                                            expandedUnit = false
                                        }
                                    )
                                }
                            }
                        }

                        // 4. Fungsi / Bidang (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedFungsi,
                            onExpandedChange = { expandedFungsi = !expandedFungsi }
                        ) {
                            OutlinedTextField(
                                value = selectedFungsi ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("4. Fungsi / Bidang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Fungsi / Bidang...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFungsi) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedFungsi,
                                onDismissRequest = { expandedFungsi = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                listFunctions.forEach { f ->
                                    DropdownMenuItem(
                                        text = { Text(f, fontSize = 12.sp) },
                                        onClick = {
                                            selectedFungsi = f
                                            expandedFungsi = false
                                        }
                                    )
                                }
                            }
                        }

                        // 5. Pekerjaan / Proyek (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedPekerjaan,
                            onExpandedChange = { expandedPekerjaan = !expandedPekerjaan }
                        ) {
                            OutlinedTextField(
                                value = selectedPekerjaan ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("5. Pekerjaan / Proyek", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Uraian Pekerjaan / Proyek...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPekerjaan) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPekerjaan,
                                onDismissRequest = { expandedPekerjaan = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                listWorks.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p, fontSize = 12.sp) },
                                        onClick = {
                                            selectedPekerjaan = p
                                            expandedPekerjaan = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = inputPenerima,
                            onValueChange = { inputPenerima = it },
                            label = { Text("Nama Penerima", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan nama petugas penerima...", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 6. Pilih Pemeriksa (warehouse_officers position_type PEMERIKSA)
                        ExposedDropdownMenuBox(
                            expanded = expandedPemeriksa,
                            onExpandedChange = { expandedPemeriksa = !expandedPemeriksa }
                        ) {
                            OutlinedTextField(
                                value = selectedPemeriksa?.let { "${it.officerName} (${it.roleTitle ?: "Pemeriksa"})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("6. Pilih Pemeriksa Gudang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Tim Pemeriksa Pengembalian...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPemeriksa) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPemeriksa,
                                onDismissRequest = { expandedPemeriksa = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                realOfficers.forEach { pm ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(pm.officerName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(pm.roleTitle ?: "Tim Pemeriksa", fontSize = 10.sp, color = PlnTextMuted)
                                            }
                                        },
                                        onClick = {
                                            selectedPemeriksa = pm
                                            expandedPemeriksa = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // CARD 2: INPUT ITEM / MATERIAL MASUK (BERURUTAN)
            // ==========================================
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "2. Input Item Material Dikembalikan",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnDeepCyan
                        )

                        // 1. Scan / Jenis Kategori (Dropdown + Tombol Scan QR)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ExposedDropdownMenuBox(
                                    expanded = expandedKategori,
                                    onExpandedChange = { expandedKategori = !expandedKategori }
                                ) {
                                    OutlinedTextField(
                                        value = selectedKategori?.name ?: "Semua Kategori",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("1. Jenis / Kategori Barang", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKategori) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedKategori,
                                        onDismissRequest = { expandedKategori = false },
                                        modifier = Modifier.heightIn(max = 300.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Semua Kategori (Reset)", fontSize = 12.sp) },
                                            onClick = {
                                                selectedKategori = null
                                                expandedKategori = false
                                                triggerSmoothSearch(itemSearchQuery, null)
                                            }
                                        )
                                        realCategories.forEach { kat ->
                                            DropdownMenuItem(
                                                text = { Text(kat.name, fontSize = 12.sp) },
                                                onClick = {
                                                    selectedKategori = kat
                                                    expandedKategori = false
                                                    triggerSmoothSearch(itemSearchQuery, kat.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            FilledTonalIconButton(
                                onClick = onNavigateToScan,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = PlnVibrantCyan)
                            }
                        }

                        // 2. Nama Barang (Dropdown + Search Filtering)
                        ExposedDropdownMenuBox(
                            expanded = expandedBarangDropdown && realItemsKatalog.isNotEmpty(),
                            onExpandedChange = { expandedBarangDropdown = it }
                        ) {
                            OutlinedTextField(
                                value = if (selectedBarangItem != null && itemSearchQuery.isEmpty()) {
                                    "${selectedBarangItem!!.itemCode} - ${selectedBarangItem!!.name}"
                                } else {
                                    itemSearchQuery
                                },
                                onValueChange = { query ->
                                    itemSearchQuery = query
                                    selectedBarangItem = null
                                    expandedBarangDropdown = true
                                    triggerSmoothSearch(query, selectedKategori?.id)
                                },
                                label = { Text("2. Cari & Pilih Nama Barang", fontSize = 11.sp) },
                                placeholder = { Text("Ketik nama atau kode barang...", fontSize = 11.sp) },
                                trailingIcon = {
                                    if (isSearchingItems) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PlnVibrantCyan)
                                    } else if (itemSearchQuery.isNotEmpty() || selectedBarangItem != null) {
                                        IconButton(onClick = {
                                            itemSearchQuery = ""
                                            selectedBarangItem = null
                                            triggerSmoothSearch("", selectedKategori?.id)
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                        }
                                    } else {
                                        Icon(Icons.Default.Search, contentDescription = "Search", tint = PlnTextMuted)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )

                            ExposedDropdownMenu(
                                expanded = expandedBarangDropdown && realItemsKatalog.isNotEmpty(),
                                onDismissRequest = { expandedBarangDropdown = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                realItemsKatalog.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(item.itemCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnVibrantCyan)
                                                Text(item.name, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                                Text("Satuan: ${item.unitOfMeasure}", fontSize = 9.sp, color = PlnTextMuted)
                                            }
                                        },
                                        onClick = {
                                            selectedBarangItem = item
                                            itemSearchQuery = ""
                                            expandedBarangDropdown = false
                                        }
                                    )
                                    Divider(thickness = 0.5.dp, color = PlnGrayBorder.copy(alpha = 0.5f))
                                }
                            }
                        }

                        // Badge Konfirmasi Barang Terpilih
                        selectedBarangItem?.let { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = PlnIceBlue),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Material Terpilih:", fontSize = 10.sp, color = PlnDeepCyan, fontWeight = FontWeight.Bold)
                                        Text("${item.itemCode} - ${item.name}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Satuan: ${item.unitOfMeasure}", fontSize = 10.sp, color = PlnTextMuted)
                                    }
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreenText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // 3. Jumlah (Quantity)
                        OutlinedTextField(
                            value = inputQuantity,
                            onValueChange = { inputQuantity = it },
                            label = { Text("3. Jumlah (${selectedBarangItem?.unitOfMeasure ?: "satuan"})", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan jumlah yang dikembalikan...", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 4. Kondisi: Dropdown BAIK / RUSAK saja
                        ExposedDropdownMenuBox(
                            expanded = expandedKondisi,
                            onExpandedChange = { expandedKondisi = !expandedKondisi }
                        ) {
                            OutlinedTextField(
                                value = selectedKondisi,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("4. Kondisi Fisik Barang", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKondisi) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedKondisi,
                                onDismissRequest = { expandedKondisi = false },
                                modifier = Modifier.heightIn(max = 120.dp)
                            ) {
                                kondisiOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            selectedKondisi = opt
                                            expandedKondisi = false
                                        }
                                    )
                                }
                            }
                        }

                        // Button: (+ Tambah Barang)
                        Button(
                            onClick = {
                                val item = selectedBarangItem
                                if (item == null) {
                                    Toast.makeText(context, "Pilih barang terlebih dahulu!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val qty = inputQuantity.toDoubleOrNull()
                                if (qty == null || qty <= 0.0) {
                                    Toast.makeText(context, "Jumlah barang harus lebih dari 0!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                itemsList.add(
                                    SelectedItem(
                                        id = item.id,
                                        itemCode = item.itemCode,
                                        name = item.name,
                                        uom = item.unitOfMeasure,
                                        quantity = qty,
                                        unitPrice = 0.0,
                                        remarks = "Kondisi $selectedKondisi"
                                    )
                                )

                                // Reset inputan card material
                                selectedBarangItem = null
                                itemSearchQuery = ""
                                inputQuantity = ""
                                selectedKondisi = "BAIK"
                                Toast.makeText(context, "Barang pengembalian ditambahkan ke daftar!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PlnIceBlue, contentColor = PlnDeepCyan)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Tambah Barang", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // ==========================================
            // LIST BARANG YANG TELAH DITAMBAHKAN
            // ==========================================
            if (itemsList.isNotEmpty()) {
                item {
                    Text(
                        "Daftar Barang Dikembalikan (${itemsList.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                itemsIndexed(itemsList) { index, item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnVibrantCyan)
                                    Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                IconButton(
                                    onClick = { itemsList.removeAt(index) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = StatusRedText, modifier = Modifier.size(16.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Qty: ${item.quantity.toInt()} ${item.uom}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)
                                Text("Status: ${item.remarks}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (item.remarks.contains("RUSAK")) StatusRedText else StatusGreenText)
                            }
                        }
                    }
                }
            }
        }
    }
}
