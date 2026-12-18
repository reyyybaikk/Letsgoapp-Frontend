package com.example.letsgoapp.presentation.screens.transaction.tug8_mutasi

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
import com.example.letsgoapp.presentation.screens.transaction.fetchMasterData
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
fun Tug8Screen(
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

    // --- State Master Data Real dari Supabase ---
    var realWarehouses by remember { mutableStateOf<List<WarehouseItemDto>>(emptyList()) }
    var realTug5List by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var realOfficers by remember { mutableStateOf<List<OfficerItemDto>>(emptyList()) }
    var realInspectors by remember { mutableStateOf<List<OfficerItemDto>>(emptyList()) }
    var realCategories by remember { mutableStateOf<List<CategoryItemDto>>(emptyList()) }
    var realFunctions by remember { mutableStateOf<List<String>>(emptyList()) }
    var realWorks by remember { mutableStateOf<List<String>>(emptyList()) }

    // State Katalog Material Real dengan Live Search Filter
    var realItemsKatalog by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var isSearchingItems by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    // Fetch Master Data saat layar dibuka
    LaunchedEffect(Unit) {
        supervisorScope {
            listOf(
                async {
                    fetchMasterData("warehouses") { ApiClient.apiService.getWarehouses() }
                        ?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.warehouses
                        ?.let { realWarehouses = it }
                },
                async {
                    fetchMasterData("TUG 5 requests") {
                        ApiClient.apiService.getTransactions(
                            docType = "TUG5_PERMINTAAN",
                            limit = 100,
                            includeItems = true
                        )
                    }?.takeIf { it.isSuccessful && it.body()?.success == true }?.body()?.transactions
                        ?.let { realTug5List = it }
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
    val modeOptions = listOf("Isi Manual", "Ambil dari TUG 5")
    var selectedMode by remember { mutableStateOf(modeOptions[0]) }

    // ==========================================
    // 2. Tanggal Mutasi (DatePicker, Default Kosong)
    // ==========================================
    var tglMutasi by remember { mutableStateOf("") }
    val datePickerMutasi = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                tglMutasi = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // ==========================================
    // 3. Dikeluarkan Dari Gudang (Gudang Asal)
    // ==========================================
    var selectedGudangAsal by remember { mutableStateOf<WarehouseItemDto?>(null) }
    LaunchedEffect(userWarehouseId, realWarehouses) {
        if (!userWarehouseId.isNullOrBlank()) {
            selectedGudangAsal = realWarehouses.firstOrNull { it.id == userWarehouseId }
        }
    }
    var expandedGudangAsal by remember { mutableStateOf(false) }

    // ==========================================
    // 4. Dasar Permintaan
    // ==========================================
    var dasarManualText by remember { mutableStateOf("") }
    var selectedTug5Doc by remember { mutableStateOf<TransactionItemDto?>(null) }
    var expandedTug5Dropdown by remember { mutableStateOf(false) }

    // ==========================================
    // 5. Gudang Tujuan (Dropdown Real DB)
    // ==========================================
    var selectedGudangTujuan by remember { mutableStateOf<WarehouseItemDto?>(null) }
    var expandedGudangTujuan by remember { mutableStateOf(false) }

    // ==========================================
    // 6. Pekerjaan (Dropdown Real DB)
    // ==========================================
    val fallbackWorks = listOf(
        "Pelayanan Teknik",
        "Pemeliharaan Distribusi",
        "Operasi Gardu Induk & Transmisi",
        "Ground Patrol & Inspeksi",
        "Rabas-Rabas Pohon (ROW)",
        "Operasi Pembangkit Tersebar",
        "Mutasi Antar Gudang"
    )
    val listWorks = if (realWorks.isNotEmpty()) realWorks else fallbackWorks
    var selectedPekerjaan by remember { mutableStateOf<String?>(null) }
    var expandedPekerjaan by remember { mutableStateOf(false) }

    // ==========================================
    // 7. Fungsi / Bidang (Dropdown Real DB)
    // ==========================================
    val fallbackFunctions = listOf("DISTRIBUSI", "TRANSMISI DAN GARDU INDUK", "PEMBANGKITAN", "PELAYANAN PELANGGAN", "BEYOND KWH")
    val listFunctions = if (realFunctions.isNotEmpty()) realFunctions else fallbackFunctions
    var selectedFungsi by remember { mutableStateOf<String?>(null) }
    var expandedFungsi by remember { mutableStateOf(false) }

    // ==========================================
    // 8. Diserahkan Oleh (Dropdown Real DB PIC)
    // ==========================================
    var selectedDiserahkanOleh by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedDiserahkanOleh by remember { mutableStateOf(false) }
    var selectedPemeriksa by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedPemeriksa by remember { mutableStateOf(false) }

    // ==========================================
    // 9. Penerima (Input Teks Varchar)
    // ==========================================
    var inputPenerima by remember { mutableStateOf("") }

    // ==========================================
    // CARD 2: INPUT ITEM / MATERIAL MUTASI
    // ==========================================
    // 1. Scan / Jenis (Kategori)
    var selectedKategori by remember { mutableStateOf<CategoryItemDto?>(null) }
    var expandedKategori by remember { mutableStateOf(false) }

    // 2. Nama Barang (Dropdown + Search Filtering)
    var itemSearchQuery by remember { mutableStateOf("") }
    var selectedBarangItem by remember { mutableStateOf<MaterialItemDto?>(null) }
    var expandedBarangDropdown by remember { mutableStateOf(false) }

    // 3. Stok Tersedia
    val stokTersedia = remember(selectedBarangItem) {
        selectedBarangItem?.totalStock?.toInt() ?: 0
    }

    // 4. Qty TUG 8
    var inputQtyTug8 by remember { mutableStateOf("") }

    // 5. Keterangan
    var inputKeteranganItem by remember { mutableStateOf("") }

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

    // Validasi Header Lengkap
    val isHeaderValid = tglMutasi.isNotBlank() &&
            selectedGudangAsal != null &&
            selectedGudangTujuan != null &&
            (if (selectedMode == "Ambil dari TUG 5") selectedTug5Doc != null else true) &&
            selectedPekerjaan != null &&
            selectedFungsi != null &&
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
                                "ℹ Tambahkan minimal 1 item material sebelum mengajukan draft."
                            } else {
                                "⚠ Lengkapi semua input header dan tambahkan material agar tombol aktif."
                            },
                            color = StatusRedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            // Validasi Berurutan
                            if (tglMutasi.isBlank()) {
                                Toast.makeText(context, "Harap tentukan Tanggal Mutasi!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudangAsal == null) {
                                Toast.makeText(context, "Harap pilih Dikeluarkan Dari Gudang (Gudang Asal)!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedMode == "Ambil dari TUG 5" && selectedTug5Doc == null) {
                                Toast.makeText(context, "Harap pilih Nomor TUG 5 Dasar Permintaan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudangTujuan == null) {
                                Toast.makeText(context, "Harap pilih Gudang Tujuan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudangAsal?.id == selectedGudangTujuan?.id) {
                                Toast.makeText(context, "Gudang Tujuan tidak boleh sama dengan Gudang Asal!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPekerjaan == null) {
                                Toast.makeText(context, "Harap pilih Pekerjaan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedFungsi == null) {
                                Toast.makeText(context, "Harap pilih Fungsi / Bidang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedDiserahkanOleh == null) {
                                Toast.makeText(context, "Harap pilih Diserahkan Oleh!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPemeriksa == null) {
                                Toast.makeText(context, "Harap pilih Tim Pemeriksa!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (inputPenerima.isBlank()) {
                                Toast.makeText(context, "Harap isi Nama Penerima!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (itemsList.isEmpty()) {
                                Toast.makeText(context, "Tambahkan minimal 1 material yang dimutasi!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val reference = if (selectedMode == "Ambil dari TUG 5") {
                                        selectedTug5Doc?.docNumber
                                    } else {
                                        dasarManualText.ifBlank { "Mutasi Antar Gudang" }
                                    }

                                    val req = CreateTransactionRequest(
                                        docType = "TUG8_MUTASI_KELUAR",
                                        transactionDate = tglMutasi,
                                        sourceWarehouseId = selectedGudangAsal?.id,
                                        targetWarehouseId = selectedGudangTujuan?.id,
                                        requestReference = reference,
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
                                                remarks = it.remarks.ifBlank { "Transfer ke ${selectedGudangTujuan?.name}" }
                                            )
                                        }
                                    )

                                    val res = ApiClient.apiService.createTransaction(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        successMessage = "Draft TUG 8 berhasil tersimpan. Dokumen menunggu tanda tangan dan approval."
                                        showSuccessDialog = true
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal submit transfer mutasi"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = ApiErrorMessage.fromThrowable(e, "Gagal mengirim transfer mutasi.")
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
                            Text("Simpan Draft Mutasi (TUG 8) ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            // CARD 1: INFORMASI HEADER MUTASI (TUG 8)
            // ==========================================
            item {
                TugHeroCard(
                    title = "Transfer Antar Gudang",
                    subtitle = "TUG 8 • Atur asal, tujuan, dan material",
                    icon = Icons.Default.SwapHoriz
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
                            "1. Form Input Transfer Antar Gudang (TUG-8)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TugUiBlue
                        )

                        // 1. Pilihan Mode
                        Text("Pilihan Metode Mutasi:", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            modeOptions.forEach { mode ->
                                val isSelected = selectedMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedMode = mode },
                                    label = { Text(mode, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TugUiBlue,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        // 2. Tanggal Mutasi (DatePicker)
                        OutlinedTextField(
                            value = tglMutasi,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal Mutasi", fontSize = 11.sp) },
                            placeholder = { Text("Pilih Tanggal Mutasi...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                IconButton(onClick = { datePickerMutasi.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Kalender", tint = PlnVibrantCyan)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { datePickerMutasi.show() }
                        )

                        // 3. Dikeluarkan Dari Gudang (Gudang Asal)
                        ExposedDropdownMenuBox(
                            expanded = expandedGudangAsal,
                            onExpandedChange = { expandedGudangAsal = !expandedGudangAsal }
                        ) {
                            OutlinedTextField(
                                value = selectedGudangAsal?.let { "${it.name} (${it.code})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Dikeluarkan Dari Gudang (Gudang Asal)", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Gudang Asal Pengirim...", fontSize = 11.sp) },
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
                                realWarehouses.filter { userWarehouseId.isNullOrBlank() || it.id == userWarehouseId }.forEach { g ->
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

                        // 4. Dasar Permintaan
                        when (selectedMode) {
                            "Isi Manual" -> {
                                OutlinedTextField(
                                    value = dasarManualText,
                                    onValueChange = { dasarManualText = it },
                                    label = { Text("Dasar Permintaan (Manual - Opsional)", fontSize = 11.sp) },
                                    placeholder = { Text("Nomor Nota Dinas / Permintaan Mutasi...", fontSize = 11.sp) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "Ambil dari TUG 5" -> {
                                ExposedDropdownMenuBox(
                                    expanded = expandedTug5Dropdown,
                                    onExpandedChange = { expandedTug5Dropdown = !expandedTug5Dropdown }
                                ) {
                                    OutlinedTextField(
                                        value = selectedTug5Doc?.let { "${it.docNumber} - ${it.recipientName ?: it.workName ?: "Permintaan"}" } ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Dasar Permintaan (Pilih No TUG 5)", fontSize = 11.sp) },
                                        placeholder = { Text("Pilih Dokumen TUG 5 Referensi...", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTug5Dropdown) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedTug5Dropdown,
                                        onDismissRequest = { expandedTug5Dropdown = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        if (realTug5List.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Tidak ada dokumen TUG 5", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                onClick = { expandedTug5Dropdown = false }
                                            )
                                        } else {
                                            realTug5List.forEach { doc ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text(doc.docNumber ?: "TUG 5 tanpa nomor", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                            Text("Pemohon: ${doc.recipientName ?: "-"} | ${doc.workName ?: "Operasional"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            doc.transactionDate?.let { Text("Tanggal: $it", fontSize = 9.sp, color = PlnVibrantCyan) }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedTug5Doc = doc
                                                        doc.workName?.let { selectedPekerjaan = it }
                                                        expandedTug5Dropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 5. Gudang Tujuan
                        ExposedDropdownMenuBox(
                            expanded = expandedGudangTujuan,
                            onExpandedChange = { expandedGudangTujuan = !expandedGudangTujuan }
                        ) {
                            OutlinedTextField(
                                value = selectedGudangTujuan?.let { "${it.name} (${it.code})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Gudang Tujuan", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Gudang Tujuan Penerima...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGudangTujuan) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedGudangTujuan,
                                onDismissRequest = { expandedGudangTujuan = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realWarehouses.forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text("${g.name} (${g.code})", fontSize = 12.sp) },
                                        onClick = {
                                            selectedGudangTujuan = g
                                            expandedGudangTujuan = false
                                        }
                                    )
                                }
                            }
                        }

                        // 6. Pekerjaan (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedPekerjaan,
                            onExpandedChange = { expandedPekerjaan = !expandedPekerjaan }
                        ) {
                            OutlinedTextField(
                                value = selectedPekerjaan ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pekerjaan", fontSize = 11.sp) },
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

                        // 7. Fungsi / Bidang (Dropdown Real DB)
                        ExposedDropdownMenuBox(
                            expanded = expandedFungsi,
                            onExpandedChange = { expandedFungsi = !expandedFungsi }
                        ) {
                            OutlinedTextField(
                                value = selectedFungsi ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Fungsi / Bidang", fontSize = 11.sp) },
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

                        // 8. Diserahkan Oleh (Dropdown Real DB PIC)
                        ExposedDropdownMenuBox(
                            expanded = expandedDiserahkanOleh,
                            onExpandedChange = { expandedDiserahkanOleh = !expandedDiserahkanOleh }
                        ) {
                            OutlinedTextField(
                                value = selectedDiserahkanOleh?.let { "${it.officerName} (${it.roleTitle ?: "Petugas Gudang"})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Diserahkan Oleh (PIC Gudang)", fontSize = 11.sp) },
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
                                        text = { Text("${off.officerName} - ${off.roleTitle ?: "PIC"}", fontSize = 12.sp) },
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

                        // 9. Penerima (Input Varchar)
                        OutlinedTextField(
                            value = inputPenerima,
                            onValueChange = { inputPenerima = it },
                            label = { Text("Penerima (Nama Penerima / Driver / PIC Tujuan)", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan nama orang/petugas yang menerima...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // ==========================================
            // CARD 2: INPUT ITEM / MATERIAL MUTASI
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
                            "2. Input Item / Material Mutasi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TugUiBlue
                        )

                        // 1. Pilih Jenis Barang / Scan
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
                                        label = { Text("Jenis / Kategori Barang", fontSize = 11.sp) },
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
                                label = { Text("Nama Barang (Cari / Ketik)", fontSize = 11.sp) },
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

                        // 3. Stok Tersedia saat Barang Terpilih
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
                                        Text("Stok Tersedia:", fontSize = 10.sp, color = TugUiBlue, fontWeight = FontWeight.Bold)
                                        Text("${item.itemCode} - ${item.name}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Sisa Stok Gudang Asal: ${stokTersedia} ${item.unitOfMeasure}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (stokTersedia > 0) StatusGreenText else StatusRedText)
                                    }
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreenText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // 4. Qty TUG 8
                        OutlinedTextField(
                            value = inputQtyTug8,
                            onValueChange = { inputQtyTug8 = it },
                            label = { Text("Qty TUG 8 (${selectedBarangItem?.unitOfMeasure ?: "satuan"})", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan jumlah yang ditransfer...", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 5. Keterangan
                        OutlinedTextField(
                            value = inputKeteranganItem,
                            onValueChange = { inputKeteranganItem = it },
                            label = { Text("Keterangan Mutasi", fontSize = 11.sp) },
                            placeholder = { Text("Catatan keperluan mutasi (opsional)...", fontSize = 11.sp) },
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
                                val qty = inputQtyTug8.toDoubleOrNull()
                                if (qty == null || qty <= 0.0) {
                                    Toast.makeText(context, "Qty TUG 8 harus lebih dari 0!", Toast.LENGTH_SHORT).show()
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
                                        remarks = inputKeteranganItem.ifBlank { "Mutasi ke ${selectedGudangTujuan?.name ?: "Gudang Tujuan"}" }
                                    )
                                )

                                // Reset form material input
                                selectedBarangItem = null
                                itemSearchQuery = ""
                                inputQtyTug8 = ""
                                inputKeteranganItem = ""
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
            // CARD 3: DAFTAR BARANG YANG TELAH DITAMBAHKAN
            // ==========================================
            if (itemsList.isNotEmpty()) {
                item {
                    Text(
                        "Daftar Barang yang Dimutasi (${itemsList.size})",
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
                                Text("Qty TUG 8: ${item.quantity.toInt()} ${item.uom}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TugUiBlue)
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
            title = "Mutasi Berhasil Disimpan!",
            message = "Draft dokumen TUG 8 Pengeluaran Antar Gudang telah berhasil terkirim dan tersimpan di sistem.",
            onDismiss = {
                showSuccessDialog = false
                onNavigateBack()
            },
            onPrimaryAction = {
                showSuccessDialog = false
                onNavigateBack()
            },
            primaryButtonText = "Kembali ke Beranda",
            secondaryButtonText = "Buat Mutasi Baru",
            onSecondaryAction = {
                showSuccessDialog = false
                itemsList.clear()
                successMessage = null
            }
        )
    }
}
