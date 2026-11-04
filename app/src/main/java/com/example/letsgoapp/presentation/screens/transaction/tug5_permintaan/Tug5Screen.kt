package com.example.letsgoapp.presentation.screens.transaction.tug5_permintaan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import com.example.letsgoapp.data.remote.dto.CreateTransactionRequest
import com.example.letsgoapp.data.remote.dto.MaterialItemDto
import com.example.letsgoapp.data.remote.dto.TransactionItemRequest
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tug5Screen(
    userName: String,
    onNavigateBack: () -> Unit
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
    val coroutineScope = rememberCoroutineScope()
    var pemohonName by remember(userName) { mutableStateOf(userName) }
    var workName by remember { mutableStateOf("Pelayanan Teknik (Yantek)") }
    var notes by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf(1.0) }
    var itemQuery by remember { mutableStateOf("") }
    var itemResults by remember { mutableStateOf<List<MaterialItemDto>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<MaterialItemDto?>(null) }
    var itemMenuExpanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(itemQuery) {
        delay(300)
        try {
            val response = ApiClient.apiService.searchItems(query = itemQuery, limit = 30)
            if (response.isSuccessful && response.body()?.success == true) {
                itemResults = response.body()?.items ?: emptyList()
                if (selectedItem == null && itemQuery.isNotBlank()) {
                    itemMenuExpanded = itemResults.isNotEmpty()
                }
            } else {
                errorMessage = "Katalog barang belum dapat dimuat."
            }
        } catch (error: Exception) {
            errorMessage = error.localizedMessage ?: "Katalog barang belum dapat dimuat."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permintaan Barang (TUG 5)", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                try {
                                    val req = CreateTransactionRequest(
                                        docType = "TUG5_PERMINTAAN",
                                        recipientName = pemohonName,
                                        workName = workName,
                                        items = listOf(
                                            TransactionItemRequest(
                                                itemId = selectedItem?.id ?: return@launch,
                                                quantity = quantity,
                                                unitPrice = selectedItem?.standardPrice ?: 0.0,
                                                remarks = notes
                                            )
                                        )
                                    )
                                    val res = ApiClient.apiService.createTransaction(req)
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        successMessage = res.body()?.message ?: "Permintaan TUG 5 terkirim ke Gudang!"
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal submit permintaan"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = "Error koneksi: ${e.localizedMessage}"
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlnVibrantCyan),
                        enabled = !isLoading && selectedItem != null && quantity > 0
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Kirim Pengajuan Permintaan ➔", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status Feedback
            item {
                successMessage?.let { msg ->
                    Card(colors = CardDefaults.cardColors(containerColor = StatusGreenBg), shape = RoundedCornerShape(10.dp)) {
                        Text("✓ $msg", color = StatusGreenText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    }
                }
                errorMessage?.let { err ->
                    Card(colors = CardDefaults.cardColors(containerColor = StatusRedBg), shape = RoundedCornerShape(10.dp)) {
                        Text("✕ $err", color = StatusRedText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // Identitas Pemohon
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Identitas Pemohon Lapangan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)

                        OutlinedTextField(
                            value = pemohonName,
                            onValueChange = { pemohonName = it },
                            label = { Text("Nama Pemohon", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = textFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = workName,
                            onValueChange = { workName = it },
                            label = { Text("Peruntukan Pekerjaan", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = textFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Material yang Diminta
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Material yang Diajukan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PlnDeepCyan)

                        ExposedDropdownMenuBox(
                            expanded = itemMenuExpanded,
                            onExpandedChange = { itemMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedItem?.name ?: itemQuery,
                                onValueChange = {
                                    selectedItem = null
                                    itemQuery = it
                                    itemMenuExpanded = true
                                },
                                label = { Text("Cari material", fontSize = 11.sp) },
                                placeholder = { Text("Kode atau nama material") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemMenuExpanded) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = textFieldColors,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = itemMenuExpanded,
                                onDismissRequest = { itemMenuExpanded = false }
                            ) {
                                itemResults.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(item.itemCode, fontWeight = FontWeight.Bold)
                                                Text(item.name, fontSize = 12.sp)
                                            }
                                        },
                                        onClick = {
                                            selectedItem = item
                                            itemQuery = item.itemCode
                                            itemMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        selectedItem?.let { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PlnIceBlue)
                                    .padding(12.dp)
                            ) {
                                Text(item.itemCode, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlnVibrantCyan)
                                Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("Estimasi Biaya: Rp ${item.standardPrice} / ${item.unitOfMeasure}", fontSize = 11.sp, color = PlnTextMuted)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Jumlah Pengajuan (pcs):", fontSize = 12.sp, color = PlnTextMuted)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(
                                    onClick = { if (quantity > 1) quantity -= 1 },
                                    modifier = Modifier.size(30.dp)
                                ) { Text("-") }
                                Text(quantity.toInt().toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PlnDeepCyan)
                                FilledTonalIconButton(
                                    onClick = { quantity += 1 },
                                    modifier = Modifier.size(30.dp)
                                ) { Text("+") }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Catatan Keperluan Lapangan", fontSize = 11.sp) },
                            placeholder = { Text("Contoh: Kebutuhan darurat penyulang...", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
