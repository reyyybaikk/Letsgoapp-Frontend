package com.example.letsgoapp.presentation.screens.master

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.*
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterDataScreen(
    userRole: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }

    var selectedTab by remember { mutableStateOf(0) }
    val tabTitles = listOf("Data Barang", "Data Unit", "Data Mitra")

    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Data List Real dari Database
    var itemsList by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var unitsList by remember { mutableStateOf<List<UnitItemDto>>(emptyList()) }
    var vendorsList by remember { mutableStateOf<List<VendorItemDto>>(emptyList()) }

    // Dialog state tambah data
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var showAddVendorDialog by remember { mutableStateOf(false) }

    // Fungsi fetch data
    fun loadData() {
        isLoading = true
        errorMessage = null
        coroutineScope.launch {
            try {
                when (selectedTab) {
                    0 -> {
                        val res = ApiClient.apiService.searchItems(query = searchQuery, limit = 50)
                        if (res.isSuccessful && res.body()?.success == true) {
                            itemsList = res.body()?.items ?: emptyList()
                        } else {
                            errorMessage = "Gagal memuat katalog barang"
                        }
                    }
                    1 -> {
                        val res = ApiClient.apiService.getUnits()
                        if (res.isSuccessful && res.body()?.success == true) {
                            unitsList = res.body()?.units ?: emptyList()
                        } else {
                            errorMessage = "Gagal memuat data unit"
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
            } catch (e: Exception) {
                errorMessage = "Gagal memuat data: ${e.localizedMessage ?: "Cek koneksi internet"}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(selectedTab) {
        searchQuery = ""
        loadData()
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
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PlnDeepCyan)
                }
            } else if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage ?: "Terjadi kesalahan",
                        color = Color.Red,
                        fontSize = 12.sp
                    )
                }
            } else {
                when (selectedTab) {
                    // TAB 0: DATA BARANG
                    0 -> {
                        val filteredItems = itemsList.filter {
                            it.name.contains(searchQuery, ignoreCase = true) ||
                                    it.itemCode.contains(searchQuery, ignoreCase = true)
                        }

                        if (filteredItems.isEmpty()) {
                            EmptyStateNotice("Barang tidak ditemukan dalam katalog.")
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredItems) { item ->
                                    ItemMaterialCard(item = item, numberFormat = numberFormat)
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
                            EmptyStateNotice("Unit operasional tidak ditemukan.")
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredUnits) { unit ->
                                    UnitItemCard(unit = unit)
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
                    text = "Harga: Rp ${numberFormat.format(item.standardPrice.toLong())} / ${item.unitOfMeasure}",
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
            Text(text = message, fontSize = 12.sp, color = PlnTextMuted)
        }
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
                        Text("Batal", color = PlnTextMuted)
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
                                    errorText = "Error: ${e.localizedMessage}"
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
                        Text("Batal", color = PlnTextMuted)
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
                                    errorText = "Error: ${e.localizedMessage}"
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
                        Text("Batal", color = PlnTextMuted)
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
                                    errorText = "Error: ${e.localizedMessage}"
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
