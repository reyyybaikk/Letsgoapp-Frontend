package com.example.letsgoapp.presentation.screens.transaction.tug9_pemakaian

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan.SelectedItem
import com.example.letsgoapp.presentation.screens.transaction.OperationalUnitsFetchResult
import com.example.letsgoapp.presentation.screens.transaction.fetchMasterData
import com.example.letsgoapp.presentation.screens.transaction.fetchOperationalUnitsFresh
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.text.SimpleDateFormat
import java.util.*
import com.example.letsgoapp.presentation.components.TransactionSuccessDialog
import com.example.letsgoapp.presentation.screens.transaction.TugHeroCard
import com.example.letsgoapp.presentation.screens.transaction.TugPageBackground
import com.example.letsgoapp.presentation.screens.transaction.TugUiBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tug9Screen(
    userWarehouseId: String?,
    onNavigateBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDarkMode = LocalIsDarkMode.current
    val textColor = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
    val mutedColor = if (isDarkMode) PlnDarkTextMuted else Color(0xFF64748B)
    val cardColor = MaterialTheme.colorScheme.surface
    val borderColor = if (isDarkMode) PlnDarkBorder else PlnGrayBorder
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TugUiBlue,
        unfocusedBorderColor = borderColor,
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedLabelColor = TugUiBlue,
        unfocusedLabelColor = mutedColor,
        focusedPlaceholderColor = mutedColor,
        unfocusedPlaceholderColor = mutedColor,
        focusedContainerColor = cardColor,
        unfocusedContainerColor = cardColor
    )
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val calendar = Calendar.getInstance()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // --- State Master Data dari Supabase ---
    var realWarehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var realUnits by remember { mutableStateOf<List<UnitItemDto>>(emptyList()) }
    var realContracts by remember { mutableStateOf<List<ContractItemDto>>(emptyList()) }
    var realOfficers by remember { mutableStateOf<List<OfficerItemDto>>(emptyList()) }
    var realInspectors by remember { mutableStateOf<List<OfficerItemDto>>(emptyList()) }
    var realCategories by remember { mutableStateOf<List<CategoryItemDto>>(emptyList()) }
    var realFunctions by remember { mutableStateOf<List<String>>(emptyList()) }
    var realWorks by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingUnits by remember { mutableStateOf(false) }
    var unitLoadError by remember { mutableStateOf<String?>(null) }

    // State Katalog Material Real dengan Live Search Filter
    var realItemsKatalog by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var isSearchingItems by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    suspend fun refreshOperationalUnits() {
        isLoadingUnits = true
        unitLoadError = null
        try {
            when (val result = fetchOperationalUnitsFresh()) {
                is OperationalUnitsFetchResult.Loaded -> {
                    realUnits = result.units
                    if (result.units.isEmpty()) {
                        unitLoadError = "Belum ada unit operasional aktif di master data."
                    }
                }
                is OperationalUnitsFetchResult.Failed -> unitLoadError = result.message
            }
        } finally {
            isLoadingUnits = false
        }
    }

    // Fetch Master Data saat layar dibuka
    LaunchedEffect(Unit) {
        supervisorScope {
            listOf(
                async {
                    fetchMasterData("warehouses") { ApiClient.apiService.getWarehouses() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.warehouses?.let { warehouses ->
                            realWarehouses = if (userWarehouseId.isNullOrBlank()) warehouses
                            else warehouses.filter { it.id == userWarehouseId }
                        }
                },
                async {
                    refreshOperationalUnits()
                },
                async {
                    fetchMasterData("contracts") { ApiClient.apiService.getContracts() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.contracts
                        ?.let { realContracts = it }
                },
                async {
                    fetchMasterData("warehouse officers") { ApiClient.apiService.getOfficers() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.officers
                        ?.let { realOfficers = it }
                },
                async {
                    fetchMasterData("inspectors") { ApiClient.apiService.getOfficers(position = "PEMERIKSA") }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.officers
                        ?.let { realInspectors = it }
                },
                async {
                    fetchMasterData("item categories") { ApiClient.apiService.getCategories() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.categories
                        ?.let { realCategories = it }
                },
                async {
                    fetchMasterData("functions and works") { ApiClient.apiService.getFunctionsWorks() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.let {
                            realFunctions = it.functions ?: emptyList()
                            realWorks = it.works ?: emptyList()
                        }
                },
                async {
                    fetchMasterData("initial item catalog") { ApiClient.apiService.searchItems(limit = 30) }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.items
                        ?.let { realItemsKatalog = it }
                }
            ).awaitAll()
        }
    }

    // ==========================================
    // 1. Pilihan Mode Dasar Permintaan
    // ==========================================
    val modeOptions = listOf("Isi Manual", "Ambil Dari TUG 5", "Ambil dari Kontrak Rinci")
    var selectedMode by remember { mutableStateOf(modeOptions[0]) }

    // ==========================================
    // 2. Tanggal Pemakaian (Kalender DatePicker, Default Kosong)
    // ==========================================
    var tglPakai by remember { mutableStateOf("") }
    val datePickerPakai = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                tglPakai = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // ==========================================
    // 3. Dikeluarkan Dari Gudang (Dropdown Real DB, Default Kosong)
    // ==========================================
    var selectedGudangAsal by remember { mutableStateOf<WarehouseItemDto?>(null) }
    LaunchedEffect(userWarehouseId, realWarehouses) {
        if (!userWarehouseId.isNullOrBlank()) {
            selectedGudangAsal = realWarehouses.firstOrNull { it.id == userWarehouseId }
        }
    }
    var expandedGudangAsal by remember { mutableStateOf(false) }

    // ==========================================
    // 4. Dasar Permintaan TUG 5 (Sesuai Pilihan Mode)
    // ==========================================
    var dasarManualText by remember { mutableStateOf("") }
    var selectedUlpTug5 by remember { mutableStateOf<UnitItemDto?>(null) }
    var expandedUlpTug5 by remember { mutableStateOf(false) }
    var selectedContractRinci by remember { mutableStateOf<ContractItemDto?>(null) }
    var expandedContractRinci by remember { mutableStateOf(false) }

    // ==========================================
    // 5. Ke Unit (Pilih Unit Tujuan / Gudang, Default Kosong)
    // ==========================================
    var selectedKeUnit by remember { mutableStateOf<UnitItemDto?>(null) }
    var expandedKeUnit by remember { mutableStateOf(false) }

    // ==========================================
    // 6. Fungsi / Bidang (Dropdown Real DB, Default Kosong)
    // ==========================================
    val fallbackFunctions = listOf("DISTRIBUSI", "TRANSMISI DAN GARDU INDUK", "PEMBANGKITAN", "PELAYANAN PELANGGAN", "BEYOND KWH")
    val listFunctions = if (realFunctions.isNotEmpty()) realFunctions else fallbackFunctions
    var selectedFungsi by remember { mutableStateOf<String?>(null) }
    var expandedFungsi by remember { mutableStateOf(false) }

    // ==========================================
    // 7. Pekerjaan (Dropdown Real DB, Default Kosong)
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
    // 8. Diserahkan Oleh (Dropdown PIC, Default Kosong)
    // ==========================================
    var selectedDiserahkanOleh by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedDiserahkanOleh by remember { mutableStateOf(false) }
    var selectedPemeriksa by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedPemeriksa by remember { mutableStateOf(false) }
    var inputPenerima by remember { mutableStateOf("") }

    // ==========================================
    // CARD 2: INPUT ITEM / MATERIAL PEMAKAIAN
    // ==========================================
    // 1. Scan / Jenis (Kategori)
    var selectedKategori by remember { mutableStateOf<CategoryItemDto?>(null) }
    var expandedKategori by remember { mutableStateOf(false) }

    // 2. Nama Barang (Dropdown + Search Filtering)
    var itemSearchQuery by remember { mutableStateOf("") }
    var selectedBarangItem by remember { mutableStateOf<MaterialItemDto?>(null) }
    var expandedBarangDropdown by remember { mutableStateOf(false) }

    // 3. Stok Tersedia (Simulasi/Real dari master item)
    val stokTersedia = remember(selectedBarangItem) {
        selectedBarangItem?.totalStock?.toInt() ?: 0
    }

    // 4. Qty Keluar
    var inputQtyKeluar by remember { mutableStateOf("") }

    // 5. Keterangan
    var inputKeterangan by remember { mutableStateOf("") }

    // Daftar Material Terlampir
    val itemsList = remember { mutableStateListOf<SelectedItem>() }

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

    // Logika Validasi: Seluruh Input Wajib Terisi Sebelum Submit
    val isHeaderValid = tglPakai.isNotBlank() &&
            selectedGudangAsal != null &&
            (when (selectedMode) {
                "Isi Manual" -> dasarManualText.isNotBlank()
                "Ambil Dari TUG 5" -> selectedUlpTug5 != null
                "Ambil dari Kontrak Rinci" -> selectedContractRinci != null
                else -> false
            }) &&
            selectedKeUnit != null &&
            selectedFungsi != null &&
            selectedPekerjaan != null &&
            selectedDiserahkanOleh != null &&
            selectedPemeriksa != null &&
            inputPenerima.isNotBlank()

    val isFormComplete = isHeaderValid && itemsList.isNotEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (showTopBar) {
            ScaffoldDefaults.contentWindowInsets
        } else {
            WindowInsets(0, 0, 0, 0)
        },
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = { Text("Buat transaksi", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = TugUiBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    )
                )
            }
        },
        containerColor = TugPageBackground(),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isFormComplete) {
                        Text(
                            text = if (itemsList.isEmpty() && isHeaderValid) {
                                "ℹ Tambahkan minimal 1 material barang sebelum mengajukan draft."
                            } else {
                                "⚠ Lengkapi semua input 1 s/d 8 dan tambahkan barang agar tombol aktif."
                            },
                            color = StatusRedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            // Aturan Validasi Berurutan
                            if (tglPakai.isBlank()) {
                                Toast.makeText(context, "Harap tentukan 2. Tanggal Pemakaian!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudangAsal == null) {
                                Toast.makeText(context, "Harap pilih 3. Dikeluarkan dari Gudang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            when (selectedMode) {
                                "Isi Manual" -> {
                                    if (dasarManualText.isBlank()) {
                                        Toast.makeText(context, "Harap isi 4. Dasar Permintaan Manual!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                }
                                "Ambil Dari TUG 5" -> {
                                    if (selectedUlpTug5 == null) {
                                        Toast.makeText(context, "Harap pilih 4. ULP Dasar Permintaan TUG 5!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                }
                                "Ambil dari Kontrak Rinci" -> {
                                    if (selectedContractRinci == null) {
                                        Toast.makeText(context, "Harap pilih 4. Kontrak Rinci Dasar Permintaan!", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                }
                            }
                            if (selectedKeUnit == null) {
                                Toast.makeText(context, "Harap pilih 5. Ke Unit / Gudang Tujuan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedFungsi == null) {
                                Toast.makeText(context, "Harap pilih 6. Fungsi / Bidang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPekerjaan == null) {
                                Toast.makeText(context, "Harap pilih 7. Pekerjaan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedDiserahkanOleh == null) {
                                Toast.makeText(context, "Harap pilih 8. Diserahkan Oleh!", Toast.LENGTH_SHORT).show()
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
                            if (itemsList.isEmpty()) {
                                Toast.makeText(context, "Harap tambahkan minimal 1 material barang yang dikeluarkan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val referenceNote = when (selectedMode) {
                                        "Isi Manual" -> dasarManualText
                                        "Ambil Dari TUG 5" -> "Dasar TUG 5 ULP: ${selectedUlpTug5?.unitName}"
                                        "Ambil dari Kontrak Rinci" -> "Kontrak: ${selectedContractRinci?.contractNumber}"
                                        else -> null
                                    }

                                    val req = CreateTransactionRequest(
                                        docType = "TUG9_PEMAKAIAN",
                                        transactionDate = tglPakai,
                                        sourceWarehouseId = selectedGudangAsal?.id,
                                        targetUnitId = selectedKeUnit?.id,
                                        contractId = selectedContractRinci?.id,
                                        workName = selectedPekerjaan,
                                        functionName = selectedFungsi,
                                        handedOverBy = selectedDiserahkanOleh?.officerName,
                                        recipientName = inputPenerima.trim(),
                                        inspectorName = selectedPemeriksa?.officerName,
                                        items = itemsList.map {
                                            TransactionItemRequest(
                                                itemId = it.id,
                                                quantity = it.quantity,
                                                unitPrice = 0.0,
                                                condition = "BAIK",
                                                remarks = if (it.remarks.isNotBlank()) it.remarks else referenceNote
                                            )
                                        }
                                    )

                                    val res = ApiClient.apiService.createTransaction(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        successMessage = "Draft TUG 9 berhasil tersimpan. Dokumen menunggu tanda tangan dan approval."
                                        showSuccessDialog = true
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal submit pemakaian material"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = ApiErrorMessage.fromThrowable(e, "Gagal mengirim pemakaian material.")
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TugUiBlue),
                        enabled = !isLoading && isFormComplete
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Simpan Draft Pemakaian (TUG 9) ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                .background(TugPageBackground())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Banner Notifikasi Sukses / Error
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
            // CARD 1: INFORMASI HEADER PEMAKAIAN (TUG 9)
            // ==========================================
            item {
                TugHeroCard(
                    title = "Pemakaian Material",
                    subtitle = "TUG 9 • Catat pengeluaran barang",
                    icon = Icons.Default.Bolt
                )
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "1. Informasi Header Pemakaian (TUG 9)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TugUiBlue
                        )

                        // 1. Pilihan Mode
                        Text("1. Metode Dasar Pengeluaran:", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modeOptions.forEach { mode ->
                                val isSelected = selectedMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedMode = mode },
                                    label = { Text(mode, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TugUiBlue,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        // 2. Tanggal Pemakaian (DatePicker)
                        OutlinedTextField(
                            value = tglPakai,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("2. Tanggal Pemakaian", fontSize = 11.sp) },
                            placeholder = { Text("Pilih Tanggal Pemakaian Material...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                IconButton(onClick = { datePickerPakai.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Kalender", tint = PlnVibrantCyan)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { datePickerPakai.show() }
                        )

                        // 3. Dikeluarkan dari Gudang (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedGudangAsal,
                            onExpandedChange = { expandedGudangAsal = !expandedGudangAsal }
                        ) {
                            OutlinedTextField(
                                value = selectedGudangAsal?.let { "${it.name} (${it.code})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("3. Dikeluarkan dari Gudang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Gudang Asal Pengeluaran...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGudangAsal) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedGudangAsal,
                                onDismissRequest = { expandedGudangAsal = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realWarehouses.forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text("${g.name} (${g.code})", fontSize = 12.sp) },
                                        onClick = {
                                            selectedGudangAsal = g
                                            expandedGudangAsal = false
                                        }
                                    )
                                }
                            }
                        }

                        // 4. Dasar Permintaan TUG 5 (Kondisional sesuai Pilihan 1)
                        when (selectedMode) {
                            "Isi Manual" -> {
                                OutlinedTextField(
                                    value = dasarManualText,
                                    onValueChange = { dasarManualText = it },
                                    label = { Text("4. Dasar Permintaan (Input Manual)", fontSize = 11.sp) },
                                    placeholder = { Text("Contoh: Nota Dinas / Permintaan Lapangan...", fontSize = 11.sp) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "Ambil Dari TUG 5" -> {
                                ExposedDropdownMenuBox(
                                    expanded = expandedUlpTug5,
                                    onExpandedChange = {
                                        if (realUnits.isNotEmpty()) expandedUlpTug5 = !expandedUlpTug5
                                    }
                                ) {
                                    OutlinedTextField(
                                        value = selectedUlpTug5?.unitName ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("4. Dasar Permintaan TUG 5 (Pilih ULP)", fontSize = 11.sp) },
                                        placeholder = { Text("Pilih ULP Pemohon TUG 5...", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUlpTug5) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedUlpTug5,
                                        onDismissRequest = { expandedUlpTug5 = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        realUnits.forEach { u ->
                                            DropdownMenuItem(
                                                text = { Text(u.unitName, fontSize = 12.sp) },
                                                onClick = {
                                                    selectedUlpTug5 = u
                                                    if (selectedKeUnit == null) selectedKeUnit = u
                                                    u.functionName?.let { selectedFungsi = it }
                                                    u.jobType?.let { selectedPekerjaan = it }
                                                    expandedUlpTug5 = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            "Ambil dari Kontrak Rinci" -> {
                                ExposedDropdownMenuBox(
                                    expanded = expandedContractRinci,
                                    onExpandedChange = { expandedContractRinci = !expandedContractRinci }
                                ) {
                                    OutlinedTextField(
                                        value = selectedContractRinci?.let { "${it.contractNumber} (${it.contractType})" } ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("4. Dasar Kontrak Rinci (Pilih Kontrak)", fontSize = 11.sp) },
                                        placeholder = { Text("Pilih Dokumen Kontrak...", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedContractRinci) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedContractRinci,
                                        onDismissRequest = { expandedContractRinci = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        realContracts.forEach { c ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(c.contractNumber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                        c.contractDate?.let { Text("Tanggal: $it", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                                    }
                                                },
                                                onClick = {
                                                    selectedContractRinci = c
                                                    expandedContractRinci = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isLoadingUnits || unitLoadError != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isLoadingUnits) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (isLoadingUnits) "Memuat unit operasional..." else unitLoadError.orEmpty(),
                                    modifier = Modifier.weight(1f),
                                    color = if (isLoadingUnits) mutedColor else MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp
                                )
                                if (!isLoadingUnits) {
                                    TextButton(onClick = { coroutineScope.launch { refreshOperationalUnits() } }) {
                                        Text("Coba lagi")
                                    }
                                }
                            }
                        }

                        // 5. Ke Unit (Pilih Unit Tujuan / Gudang)
                        ExposedDropdownMenuBox(
                            expanded = expandedKeUnit,
                            onExpandedChange = {
                                if (realUnits.isNotEmpty()) expandedKeUnit = !expandedKeUnit
                            }
                        ) {
                            OutlinedTextField(
                                value = selectedKeUnit?.unitName ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("5. Ke Unit (Pilih Unit Tujuan / Gudang)", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Unit Penerima Material...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKeUnit) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedKeUnit,
                                onDismissRequest = { expandedKeUnit = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realUnits.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u.unitName, fontSize = 12.sp) },
                                        onClick = {
                                            selectedKeUnit = u
                                            u.functionName?.let { selectedFungsi = it }
                                            u.jobType?.let { selectedPekerjaan = it }
                                            expandedKeUnit = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = inputPenerima,
                            onValueChange = { inputPenerima = it },
                            label = { Text("Nama Penerima", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan nama orang yang menerima material...", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 6. Fungsi / Bidang (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedFungsi,
                            onExpandedChange = { expandedFungsi = !expandedFungsi }
                        ) {
                            OutlinedTextField(
                                value = selectedFungsi ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("6. Fungsi / Bidang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Fungsi / Bidang...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFungsi) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedFungsi,
                                onDismissRequest = { expandedFungsi = false },
                                modifier = Modifier.heightIn(max = 240.dp)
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

                        // 7. Pekerjaan (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedPekerjaan,
                            onExpandedChange = { expandedPekerjaan = !expandedPekerjaan }
                        ) {
                            OutlinedTextField(
                                value = selectedPekerjaan ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("7. Pekerjaan / Proyek", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Uraian Pekerjaan...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPekerjaan) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPekerjaan,
                                onDismissRequest = { expandedPekerjaan = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                listWorks.forEach { w ->
                                    DropdownMenuItem(
                                        text = { Text(w, fontSize = 12.sp) },
                                        onClick = {
                                            selectedPekerjaan = w
                                            expandedPekerjaan = false
                                        }
                                    )
                                }
                            }
                        }

                        // 8. Diserahkan Oleh (Dropdown Real DB PIC)
                        ExposedDropdownMenuBox(
                            expanded = expandedDiserahkanOleh,
                            onExpandedChange = { expandedDiserahkanOleh = !expandedDiserahkanOleh }
                        ) {
                            OutlinedTextField(
                                value = selectedDiserahkanOleh?.let { "${it.officerName} (${it.roleTitle ?: "PIC"})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("8. Diserahkan Oleh (Pilih PIC Gudang)", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Petugas yang Menyerahkan...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDiserahkanOleh) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedDiserahkanOleh,
                                onDismissRequest = { expandedDiserahkanOleh = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realOfficers.forEach { off ->
                                    DropdownMenuItem(
                                        text = { Text("${off.officerName} - ${off.roleTitle ?: "Petugas Gudang"}", fontSize = 12.sp) },
                                        onClick = {
                                            selectedDiserahkanOleh = off
                                            expandedDiserahkanOleh = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = expandedPemeriksa,
                            onExpandedChange = { expandedPemeriksa = !expandedPemeriksa }
                        ) {
                            OutlinedTextField(
                                value = selectedPemeriksa?.let { "${it.officerName} (${it.roleTitle ?: "Pemeriksa"})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Tim Pemeriksa", fontSize = 11.sp) },
                                placeholder = { Text("Pilih pemeriksa aktif...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPemeriksa) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPemeriksa,
                                onDismissRequest = { expandedPemeriksa = false }
                            ) {
                                realInspectors.forEach { officer ->
                                    DropdownMenuItem(
                                        text = { Text(officer.officerName) },
                                        onClick = {
                                            selectedPemeriksa = officer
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
            // CARD 2: INPUT ITEM / MATERIAL KELUAR
            // ==========================================
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "2. Input Item / Material Keluar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TugUiBlue
                        )

                        // 1. Scan QR dengan Memilih Jenis Barang (Dropdown Kategori)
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
                                        value = selectedKategori?.name ?: "Semua Jenis / Kategori",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("1. Scan / Jenis Barang", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKategori) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedKategori,
                                        onDismissRequest = { expandedKategori = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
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
                                label = { Text("2. Nama Barang (Cari / Ketik)", fontSize = 11.sp) },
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
                                        Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )

                            ExposedDropdownMenu(
                                expanded = expandedBarangDropdown && realItemsKatalog.isNotEmpty(),
                                onDismissRequest = { expandedBarangDropdown = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realItemsKatalog.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(item.itemCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnVibrantCyan)
                                                Text(item.name, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                                Text("Stok: ${(item.totalStock ?: 0.0).toInt()} ${item.unitOfMeasure}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = {
                                            selectedBarangItem = item
                                            itemSearchQuery = ""
                                            expandedBarangDropdown = false
                                        }
                                    )
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                }
                            }
                        }

                        // 3. Info Stok Tersedia saat Barang Terpilih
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
                                        Text("3. Stok Tersedia:", fontSize = 10.sp, color = TugUiBlue, fontWeight = FontWeight.Bold)
                                        Text("${item.itemCode} - ${item.name}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Sisa Stok Gudang: ${stokTersedia} ${item.unitOfMeasure}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (stokTersedia > 0) StatusGreenText else StatusRedText)
                                    }
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreenText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // 4. Qty Keluar
                        OutlinedTextField(
                            value = inputQtyKeluar,
                            onValueChange = { inputQtyKeluar = it },
                            label = { Text("4. Qty Keluar (${selectedBarangItem?.unitOfMeasure ?: "satuan"})", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan jumlah material yang keluar...", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 5. Keterangan
                        OutlinedTextField(
                            value = inputKeterangan,
                            onValueChange = { inputKeterangan = it },
                            label = { Text("5. Keterangan Pemakaian", fontSize = 11.sp) },
                            placeholder = { Text("Catatan keperluan pemakaian (opsional)...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Tombol: (+ Tambah Barang)
                        Button(
                            onClick = {
                                val item = selectedBarangItem
                                if (item == null) {
                                    Toast.makeText(context, "Pilih barang terlebih dahulu!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val qty = inputQtyKeluar.toDoubleOrNull()
                                if (qty == null || qty <= 0.0) {
                                    Toast.makeText(context, "Qty keluar harus lebih dari 0!", Toast.LENGTH_SHORT).show()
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
                                        remarks = inputKeterangan.ifBlank { "Pemakaian ${selectedPekerjaan ?: "Operasional"}" }
                                    )
                                )

                                // Reset form material input
                                selectedBarangItem = null
                                itemSearchQuery = ""
                                inputQtyKeluar = ""
                                inputKeterangan = ""
                                Toast.makeText(context, "Material berhasil ditambahkan ke daftar!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PlnIceBlue, contentColor = TugUiBlue)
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
                        "Daftar Barang yang Dikeluarkan (${itemsList.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                itemsIndexed(itemsList) { index, item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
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
                                Text("Qty Keluar: ${item.quantity.toInt()} ${item.uom}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TugUiBlue)
                                if (item.remarks.isNotBlank()) {
                                    Text("Ket: ${item.remarks}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSuccessDialog) {
        TransactionSuccessDialog(
            title = "Pemakaian Berhasil Disimpan!",
            message = "Draft dokumen TUG 9 telah berhasil terkirim dan tersimpan di sistem. Dokumen menunggu verifikasi dan persetujuan.",
            onDismiss = {
                showSuccessDialog = false
                onNavigateBack()
            },
            onPrimaryAction = {
                showSuccessDialog = false
                onNavigateBack()
            },
            primaryButtonText = "Kembali ke Beranda",
            secondaryButtonText = "Buat TUG 9 Baru",
            onSecondaryAction = {
                showSuccessDialog = false
                itemsList.clear()
                inputPenerima = ""
                dasarManualText = ""
                successMessage = null
            }
        )
    }
}
