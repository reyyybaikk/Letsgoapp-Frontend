package com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan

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
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

data class SelectedItem(
    val id: String,
    val itemCode: String,
    val name: String,
    val uom: String,
    var quantity: Double,
    val unitPrice: Double,
    val remarks: String = "Kondisi Baik"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tug4Screen(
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
    var realContractsKR by remember { mutableStateOf<List<ContractItemDto>>(emptyList()) }
    var realContractsSPK by remember { mutableStateOf<List<ContractItemDto>>(emptyList()) }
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

                // 2. Kontrak KHS (KR) Real
                val krRes = ApiClient.apiService.getContracts(type = "KR")
                if (krRes.isSuccessful && krRes.body()?.success == true) {
                    realContractsKR = krRes.body()?.contracts ?: emptyList()
                }

                // 3. Kontrak SPK Real
                val spkRes = ApiClient.apiService.getContracts(type = "SPK")
                if (spkRes.isSuccessful && spkRes.body()?.success == true) {
                    realContractsSPK = spkRes.body()?.contracts ?: emptyList()
                }

                // 4. Pejabat / Pemeriksa Gudang Real
                val offRes = ApiClient.apiService.getOfficers(position = "PEMERIKSA")
                if (offRes.isSuccessful && offRes.body()?.success == true) {
                    realOfficers = offRes.body()?.officers ?: emptyList()
                }

                // 5. Kategori Barang Real
                val catRes = ApiClient.apiService.getCategories()
                if (catRes.isSuccessful && catRes.body()?.success == true) {
                    realCategories = catRes.body()?.categories ?: emptyList()
                }

                // 6. Fungsi/Bidang & Pekerjaan Real
                val fwRes = ApiClient.apiService.getFunctionsWorks()
                if (fwRes.isSuccessful && fwRes.body()?.success == true) {
                    realFunctions = fwRes.body()?.functions ?: emptyList()
                    realWorks = fwRes.body()?.works ?: emptyList()
                }

                // 7. Load Katalog Barang Awal
                val itemRes = ApiClient.apiService.searchItems(limit = 30)
                if (itemRes.isSuccessful && itemRes.body()?.success == true) {
                    realItemsKatalog = itemRes.body()?.items ?: emptyList()
                }
            } catch (e: Exception) {
                // Ignore silent
            }
        }
    }

    // --- 1. Pilihan Jenis Pengadaan (Default: null / belum dipilih) ---
    val pengadaanOptions = listOf("Pembelian Langsung", "Pengadaan KHS", "Pengadaan SPK")
    var selectedPengadaan by remember { mutableStateOf<String?>(null) }

    // --- 2. Tanggal Terima (Default: Kosong "") ---
    var tglTerima by remember { mutableStateOf("") }
    val datePickerTerima = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                tglTerima = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // --- 3. Diterima di Gudang (Default: null) ---
    var selectedGudang by remember { mutableStateOf<WarehouseItemDto?>(null) }
    LaunchedEffect(userWarehouseId, realWarehouses) {
        if (!userWarehouseId.isNullOrBlank()) {
            selectedGudang = realWarehouses.firstOrNull { it.id == userWarehouseId }
        }
    }
    var expandedGudang by remember { mutableStateOf(false) }

    // --- 4. No Dokumen Referensi (Live Search untuk KHS & SPK) ---
    var noDokumenRef by remember { mutableStateOf("") }
    var selectedContractId by remember { mutableStateOf<String?>(null) }
    var expandedKontrak by remember { mutableStateOf(false) }

    // Filter daftar kontrak secara realtime saat user mengetik
    val filteredContractsKR = remember(noDokumenRef, realContractsKR) {
        if (noDokumenRef.isBlank()) realContractsKR
        else realContractsKR.filter { it.contractNumber.contains(noDokumenRef, ignoreCase = true) }
    }

    val filteredContractsSPK = remember(noDokumenRef, realContractsSPK) {
        if (noDokumenRef.isBlank()) realContractsSPK
        else realContractsSPK.filter { it.contractNumber.contains(noDokumenRef, ignoreCase = true) }
    }

    // --- 5. Tanggal Kontrak (Default: Kosong "") ---
    var tglKontrak by remember { mutableStateOf("") }
    val datePickerKontrak = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                tglKontrak = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    // --- 6. Fungsi / Bidang (Default: null) ---
    val fallbackFunctions = listOf("DISTRIBUSI", "PEMBANGKITAN", "TRANSMISI DAN GARDU INDUK", "PELAYANAN PELANGGAN", "BEYOND KWH")
    val listFunctions = if (realFunctions.isNotEmpty()) realFunctions else fallbackFunctions
    var selectedFungsi by remember { mutableStateOf<String?>(null) }
    var expandedFungsi by remember { mutableStateOf(false) }

    // --- 7. Pekerjaan (Default: null) ---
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

    // --- 8. Pemeriksa Gudang (Default: null) ---
    var selectedPemeriksa by remember { mutableStateOf<OfficerItemDto?>(null) }
    var expandedPemeriksa by remember { mutableStateOf(false) }
    var namaPenerima by remember { mutableStateOf("") }

    // --- CARD LANJUTAN: INPUT ITEM MATERIAL ---
    var selectedKategori by remember { mutableStateOf<CategoryItemDto?>(null) }
    var expandedKategori by remember { mutableStateOf(false) }

    // Live Searching & Autocomplete Material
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

    var inputQuantity by remember { mutableStateOf("") }
    var inputKeterangan by remember { mutableStateOf("") }

    // List Barang Terlampir
    val itemsList = remember { mutableStateListOf<SelectedItem>() }

    val totalRupiah = itemsList.sumOf { it.quantity * it.unitPrice }
    val rupiahFormatter = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Penerimaan Barang (TUG 4)", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total Nilai Penerimaan:", fontSize = 12.sp, color = mutedColor)
                        Text(
                            text = rupiahFormatter.format(totalRupiah),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnDeepCyan
                        )
                    }

                    Button(
                        onClick = {
                            if (selectedPengadaan == null) {
                                Toast.makeText(context, "Harap pilih Jenis Pengadaan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (tglTerima.isBlank()) {
                                Toast.makeText(context, "Harap tentukan Tanggal Terima!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedGudang == null) {
                                Toast.makeText(context, "Harap pilih Gudang Penerima!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (namaPenerima.isBlank()) {
                                Toast.makeText(context, "Harap isi nama Penerima!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPemeriksa == null) {
                                Toast.makeText(context, "Harap pilih Pemeriksa Gudang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (noDokumenRef.isBlank()) {
                                Toast.makeText(context, "Harap lengkapi Nomor Kontrak / PL!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedPekerjaan.isNullOrBlank()) {
                                Toast.makeText(context, "Harap pilih Pekerjaan!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (selectedFungsi.isNullOrBlank()) {
                                Toast.makeText(context, "Harap pilih Fungsi / Bidang!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (itemsList.isEmpty()) {
                                Toast.makeText(context, "Tambahkan minimal 1 barang material!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateTransactionRequest(
                                        docType = "TUG3_4_PENERIMAAN",
                                        transactionDate = tglTerima,
                                        targetWarehouseId = selectedGudang?.id,
                                        contractId = selectedContractId,
                                        workName = selectedPekerjaan,
                                        functionName = selectedFungsi,
                                        inspectorName = selectedPemeriksa?.officerName,
                                        recipientName = namaPenerima.trim(),
                                        items = itemsList.map {
                                            TransactionItemRequest(
                                                itemId = it.id,
                                                quantity = it.quantity,
                                                unitPrice = it.unitPrice,
                                                condition = "BAIK",
                                                remarks = it.remarks
                                            )
                                        }
                                    )
                                    val res = ApiClient.apiService.createTransaction(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        successMessage = "Draft TUG 3/4 tersimpan. Dokumen menunggu tanda tangan dan approval sebelum terbit."
                                        Toast.makeText(context, "Draft TUG 3/4 tersimpan", Toast.LENGTH_LONG).show()
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal submit transaksi"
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
                            Text("Simpan Draft TUG 3/4 ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            // CARD 1: INFORMASI HEADER PENGADAAN & GUDANG
            // ==========================================
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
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
                            "1. Informasi Header TUG 4",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnDeepCyan
                        )

                        // 1. Pilihan Jenis Pengadaan (Default: Kosong / Belum dipilih)
                        Text("Pilihan Pengadaan:", fontSize = 11.sp, color = mutedColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pengadaanOptions.forEach { opt ->
                                FilterChip(
                                    selected = selectedPengadaan == opt,
                                    onClick = {
                                        selectedPengadaan = opt
                                        noDokumenRef = ""
                                        selectedContractId = null
                                        tglKontrak = ""
                                        expandedKontrak = false
                                    },
                                    label = { Text(opt, fontSize = 10.sp) }
                                )
                            }
                        }

                        // 2. Tanggal Terima (Kalender Interaktif, Default Kosong)
                        OutlinedTextField(
    colors = textFieldColors,
                            value = tglTerima,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal Terima", fontSize = 11.sp) },
                            placeholder = { Text("Pilih Tanggal Terima...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                IconButton(onClick = { datePickerTerima.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Kalender", tint = PlnVibrantCyan)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { datePickerTerima.show() }
                        )

                        // 3. Diterima di Gudang (Dropdown Real Database, Default Kosong)
                        ExposedDropdownMenuBox(
                            expanded = expandedGudang,
                            onExpandedChange = { expandedGudang = !expandedGudang }
                        ) {
                            OutlinedTextField(
    colors = textFieldColors,
                                value = selectedGudang?.let { "${it.name} (${it.code})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Diterima di Gudang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Gudang Penerima...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGudang) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedGudang,
                                onDismissRequest = { expandedGudang = false },
                                modifier = Modifier.heightIn(max = 240.dp)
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

                        // 4. No Dokumen Referensi (Live Search Otomatis untuk KHS & SPK)
                        when (selectedPengadaan) {
                            "Pembelian Langsung" -> {
                                OutlinedTextField(
    colors = textFieldColors,
                                    value = noDokumenRef,
                                    onValueChange = { noDokumenRef = it },
                                    label = { Text("No. Pembelian Langsung (No PL)", fontSize = 11.sp) },
                                    placeholder = { Text("Contoh: PL/2026/PLN/0091", fontSize = 11.sp) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "Pengadaan KHS" -> {
                                ExposedDropdownMenuBox(
                                    expanded = expandedKontrak && filteredContractsKR.isNotEmpty(),
                                    onExpandedChange = { expandedKontrak = it }
                                ) {
                                    OutlinedTextField(
    colors = textFieldColors,
                                        value = noDokumenRef,
                                        onValueChange = { query ->
                                            noDokumenRef = query
                                            selectedContractId = null
                                            expandedKontrak = true
                                        },
                                        label = { Text("No. Kontrak KHS (Cari / Ketik Nomor)", fontSize = 11.sp) },
                                        placeholder = { Text("Ketik nomor kontrak KHS / KR...", fontSize = 11.sp) },
                                        trailingIcon = {
                                            if (noDokumenRef.isNotEmpty()) {
                                                IconButton(onClick = {
                                                    noDokumenRef = ""
                                                    selectedContractId = null
                                                    tglKontrak = ""
                                                    expandedKontrak = false
                                                }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                                }
                                            } else {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKontrak)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedKontrak && filteredContractsKR.isNotEmpty(),
                                        onDismissRequest = { expandedKontrak = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        filteredContractsKR.forEach { k ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(k.contractNumber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                        k.contractDate?.let { Text("Tanggal: $it", fontSize = 10.sp, color = mutedColor) }
                                                    }
                                                },
                                                onClick = {
                                                    noDokumenRef = k.contractNumber
                                                    selectedContractId = k.id
                                                    k.contractDate?.let { tglKontrak = it }
                                                    expandedKontrak = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            "Pengadaan SPK" -> {
                                ExposedDropdownMenuBox(
                                    expanded = expandedKontrak && filteredContractsSPK.isNotEmpty(),
                                    onExpandedChange = { expandedKontrak = it }
                                ) {
                                    OutlinedTextField(
    colors = textFieldColors,
                                        value = noDokumenRef,
                                        onValueChange = { query ->
                                            noDokumenRef = query
                                            selectedContractId = null
                                            expandedKontrak = true
                                        },
                                        label = { Text("No. SPK (Cari / Ketik Nomor)", fontSize = 11.sp) },
                                        placeholder = { Text("Ketik nomor SPK...", fontSize = 11.sp) },
                                        trailingIcon = {
                                            if (noDokumenRef.isNotEmpty()) {
                                                IconButton(onClick = {
                                                    noDokumenRef = ""
                                                    selectedContractId = null
                                                    tglKontrak = ""
                                                    expandedKontrak = false
                                                }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                                }
                                            } else {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKontrak)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedKontrak && filteredContractsSPK.isNotEmpty(),
                                        onDismissRequest = { expandedKontrak = false },
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        filteredContractsSPK.forEach { s ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(s.contractNumber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                        s.contractDate?.let { Text("Tanggal: $it", fontSize = 10.sp, color = mutedColor) }
                                                    }
                                                },
                                                onClick = {
                                                    noDokumenRef = s.contractNumber
                                                    selectedContractId = s.id
                                                    s.contractDate?.let { tglKontrak = it }
                                                    expandedKontrak = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                OutlinedTextField(
    colors = textFieldColors,
                                    value = "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("No. Referensi Kontrak / Dokumen", fontSize = 11.sp) },
                                    placeholder = { Text("Pilih Jenis Pengadaan di atas terlebih dahulu", fontSize = 11.sp) },
                                    enabled = false,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // 5. Tanggal Kontrak (Kalender Interaktif, Default Kosong)
                        OutlinedTextField(
    colors = textFieldColors,
                            value = tglKontrak,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal Kontrak", fontSize = 11.sp) },
                            placeholder = { Text("Pilih Tanggal Kontrak...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                IconButton(onClick = { datePickerKontrak.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Kalender", tint = PlnVibrantCyan)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { datePickerKontrak.show() }
                        )

                        // 6. Fungsi / Bidang (Dropdown Real Database, Default Kosong)
                        ExposedDropdownMenuBox(
                            expanded = expandedFungsi,
                            onExpandedChange = { expandedFungsi = !expandedFungsi }
                        ) {
                            OutlinedTextField(
    colors = textFieldColors,
                                value = selectedFungsi ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Fungsi / Bidang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Fungsi / Bidang...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFungsi) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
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

                        // 7. Pekerjaan (Dropdown Real Database, Default Kosong)
                        ExposedDropdownMenuBox(
                            expanded = expandedPekerjaan,
                            onExpandedChange = { expandedPekerjaan = !expandedPekerjaan }
                        ) {
                            OutlinedTextField(
    colors = textFieldColors,
                                value = selectedPekerjaan ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pekerjaan", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Uraian Pekerjaan...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPekerjaan) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPekerjaan,
                                onDismissRequest = { expandedPekerjaan = false },
                                modifier = Modifier.heightIn(max = 240.dp)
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
                            value = namaPenerima,
                            onValueChange = { namaPenerima = it },
                            label = { Text("Nama Penerima", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 8. Pemeriksa Gudang (warehouse_officers position_type PEMERIKSA)
                        ExposedDropdownMenuBox(
                            expanded = expandedPemeriksa,
                            onExpandedChange = { expandedPemeriksa = !expandedPemeriksa }
                        ) {
                            OutlinedTextField(
    colors = textFieldColors,
                                value = selectedPemeriksa?.let { "${it.officerName} (${it.roleTitle ?: "Pemeriksa"})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pemeriksa Gudang", fontSize = 11.sp) },
                                placeholder = { Text("Pilih Tim Pemeriksa...", fontSize = 11.sp) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPemeriksa) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPemeriksa,
                                onDismissRequest = { expandedPemeriksa = false },
                                modifier = Modifier.heightIn(max = 240.dp)
                            ) {
                                realOfficers.forEach { pm ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(pm.officerName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(pm.roleTitle ?: "Tim Pemeriksa", fontSize = 10.sp, color = mutedColor)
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
            // CARD 2: CARD LANJUTAN INPUT ITEM MATERIAL
            // ==========================================
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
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
                            "2. Input Item Material Masuk",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnDeepCyan
                        )

                        // 1. Dropdown Jenis/Kategori Real Database (Default: Semua Kategori)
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
    colors = textFieldColors,
                                        value = selectedKategori?.name ?: "Semua Kategori",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Jenis / Kategori Barang", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKategori) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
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

                            // Tombol Scan QR Kamera
                            FilledTonalIconButton(
                                onClick = onNavigateToScan,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = PlnVibrantCyan)
                            }
                        }

                        // 2. NAMA BARANG DENGAN LIVE SEARCH & FILTERING HALUS (SMOOTH AUTOCOMPLETE)
                        ExposedDropdownMenuBox(
                            expanded = expandedBarangDropdown && realItemsKatalog.isNotEmpty(),
                            onExpandedChange = { expandedBarangDropdown = it }
                        ) {
                            OutlinedTextField(
    colors = textFieldColors,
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
                                label = { Text("Cari & Pilih Nama Barang / Kode Material", fontSize = 11.sp) },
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
                                        Icon(Icons.Default.Search, contentDescription = "Search", tint = mutedColor)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().menuAnchor()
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
                                                Text(
                                                    text = item.itemCode,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PlnVibrantCyan
                                                )
                                                Text(
                                                    text = item.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Satuan: ${item.unitOfMeasure} • Rp %,.0f".format(item.standardPrice ?: 0.0),
                                                    fontSize = 9.sp,
                                                    color = mutedColor
                                                )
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

                        // Badge Konfirmasi Item Terpilih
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
                                        Text("Satuan: ${item.unitOfMeasure} | Harga: Rp %,.0f".format(item.standardPrice ?: 0.0), fontSize = 10.sp, color = mutedColor)
                                    }
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreenText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // 3. Jumlah (Quantity) - Default Kosong
                        OutlinedTextField(
    colors = textFieldColors,
                            value = inputQuantity,
                            onValueChange = { inputQuantity = it },
                            label = { Text("Jumlah (${selectedBarangItem?.unitOfMeasure ?: "satuan"})", fontSize = 11.sp) },
                            placeholder = { Text("Masukkan jumlah...", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 4. Keterangan - Default Kosong
                        OutlinedTextField(
    colors = textFieldColors,
                            value = inputKeterangan,
                            onValueChange = { inputKeterangan = it },
                            label = { Text("Keterangan", fontSize = 11.sp) },
                            placeholder = { Text("Contoh: Kondisi Baik, Siap Dipasang", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Button: (+ Tambah Barang)
                        Button(
                            onClick = {
                                val item = selectedBarangItem
                                if (item == null) {
                                    Toast.makeText(context, "Pilih barang dari hasil pencarian terlebih dahulu!", Toast.LENGTH_SHORT).show()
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
                                        unitPrice = item.standardPrice ?: 0.0,
                                        remarks = inputKeterangan.ifBlank { "Kondisi Baik" }
                                    )
                                )

                                // Reset form input material setelah ditambahkan
                                selectedBarangItem = null
                                itemSearchQuery = ""
                                inputQuantity = ""
                                inputKeterangan = ""
                                Toast.makeText(context, "Barang ditambahkan ke daftar!", Toast.LENGTH_SHORT).show()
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
                        "Daftar Barang Diterima (${itemsList.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                itemsIndexed(itemsList) { index, item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardColor),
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
                                Text("Ket: ${item.remarks}", fontSize = 10.sp, color = mutedColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
