package com.example.letsgoapp.presentation.screens.transaction

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.CancelTransactionRequest
import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.data.remote.dto.TransactionDetailItemDto
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.presentation.screens.scanner.generateQrBitmap
import com.example.letsgoapp.ui.theme.PlnDeepCyan
import com.example.letsgoapp.ui.theme.PlnVibrantCyan
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Canvas as AndroidCanvas
import java.io.ByteArrayOutputStream

private data class TugMenuEntry(
    val docType: String,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val tugMenuEntries = listOf(
    TugMenuEntry("TUG3_4_PENERIMAAN", "TUG 3/4", "Penerimaan material", Icons.AutoMirrored.Filled.CallReceived),
    TugMenuEntry("TUG8_MUTASI_KELUAR", "TUG 8", "Mutasi keluar", Icons.Default.SwapHoriz),
    TugMenuEntry("TUG9_PEMAKAIAN", "TUG 9", "Pemakaian material", Icons.Default.Bolt),
    TugMenuEntry("TUG10_RETURN", "TUG 10", "Pengembalian material", Icons.AutoMirrored.Filled.AssignmentReturn)
)

private val transactionStatuses = listOf(
    "Semua status" to null,
    "Pending" to "SUBMITTED",
    "Draft" to "DRAFT",
    "Diverifikasi" to "VERIFIED",
    "Disetujui" to "APPROVED",
    "Perlu koreksi" to "NEEDS_CORRECTION",
    "Ditolak" to "REJECTED",
    "Selesai" to "COMPLETED",
    "Dibatalkan" to "CANCELLED"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionServicesScreen(
    onNavigateBack: () -> Unit,
    onSelectTug: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Layanan Cepat • Transaksi", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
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
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Pilih jenis dokumen untuk melihat daftar transaksi atau membuat dokumen baru.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            items(tugMenuEntries) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTug(entry.docType) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(entry.icon, contentDescription = null, tint = PlnDeepCyan, modifier = Modifier.size(30.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(entry.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Text("›", color = PlnVibrantCyan, fontSize = 28.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionRecordsScreen(
    docType: String,
    warehouseId: String?,
    refreshToken: Long = 0L,
    onNavigateBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onCreateTransaction: () -> Unit
) {
    val entry = tugMenuEntries.firstOrNull { it.docType == docType }
    var status by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var appliedSearch by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var appliedStartDate by remember { mutableStateOf("") }
    var appliedEndDate by remember { mutableStateOf("") }
    var dateValidationError by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf(1) }
    var refreshKey by remember { mutableStateOf(0) }
    var transactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var currentPage by remember { mutableStateOf(1) }
    var totalPages by remember { mutableStateOf(1) }
    var totalCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(docType, warehouseId, status, appliedSearch, appliedStartDate, appliedEndDate, page, refreshKey, refreshToken) {
        isLoading = true
        errorMessage = null
        try {
            val response = ApiClient.apiService.getTransactions(
                docType = docType,
                status = status,
                warehouseId = warehouseId,
                limit = 20,
                page = page,
                startDate = appliedStartDate.takeIf(String::isNotBlank),
                endDate = appliedEndDate.takeIf(String::isNotBlank),
                query = appliedSearch.takeIf(String::isNotBlank)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                transactions = body.transactions
                currentPage = body.pagination?.page ?: page
                totalPages = (body.pagination?.totalPages ?: 1).coerceAtLeast(1)
                totalCount = body.pagination?.total ?: body.transactions.size
            } else {
                errorMessage = responseError(response.code(), response.errorBody()?.string(), "Daftar transaksi belum dapat dimuat.")
            }
        } catch (error: Exception) {
            errorMessage = error.localizedMessage ?: "Koneksi ke server gagal."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${entry?.title ?: "TUG"} • Daftar", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { refreshKey++ }) {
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
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                transactionStatuses.forEach { (label, statusCode) ->
                    FilterChip(
                        selected = status == statusCode,
                        onClick = {
                            status = statusCode
                            page = 1
                        },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                label = { Text("Cari nomor, penerima, pekerjaan") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        appliedSearch = searchText.trim()
                        page = 1
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = {
                        appliedSearch = searchText.trim()
                        page = 1
                    }) { Icon(Icons.Default.Search, contentDescription = "Cari") }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Dari (YYYY-MM-DD)", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Sampai (YYYY-MM-DD)", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                )
            }
            dateValidationError?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Button(
                onClick = {
                    val rangeError = validateDateRange(startDate.trim(), endDate.trim())
                    dateValidationError = rangeError
                    if (rangeError == null) {
                        appliedSearch = searchText.trim()
                        appliedStartDate = startDate.trim()
                        appliedEndDate = endDate.trim()
                        page = 1
                        refreshKey++
                    }
                },
                modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan)
            ) {
                Text("Terapkan filter")
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$totalCount dokumen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onCreateTransaction) { Text("Buat ${entry?.title ?: "TUG"}") }
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PlnVibrantCyan)
                }
                errorMessage != null -> Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { refreshKey++ }) { Text("Coba lagi") }
                }
                transactions.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada dokumen untuk filter ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(transactions, key = { it.id }) { transaction ->
                            TransactionRow(transaction = transaction, onClick = { onOpenTransaction(transaction.id) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { page = (page - 1).coerceAtLeast(1) }, enabled = currentPage > 1) {
                            Text("Sebelumnya")
                        }
                        Text("$currentPage / $totalPages", fontSize = 12.sp)
                        TextButton(onClick = { page = (page + 1).coerceAtMost(totalPages) }, enabled = currentPage < totalPages) {
                            Text("Berikutnya")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(transaction: TransactionItemDto, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    transaction.docNumber ?: "Draft belum terbit",
                    color = PlnDeepCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusLabel(transaction.status)
            }
            Text(
                transaction.workName ?: transaction.recipientName ?: transaction.vendors?.name ?: "Dokumen ${transaction.docType}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Tanggal: ${transaction.transactionDate ?: "-"} • Unit: ${transaction.targetWarehouse?.name ?: transaction.sourceWarehouse?.name ?: "-"}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Penerima: ${transaction.recipientName ?: "-"}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusLabel(status: String) {
    val isDark = isSystemInDarkTheme()
    val background = when (status) {
        "APPROVED", "COMPLETED" -> if (isDark) Color(0xFF1B382B) else Color(0xFFE8F5E9)
        "CANCELLED", "REJECTED" -> if (isDark) Color(0xFF3B2222) else Color(0xFFFFEBEE)
        "NEEDS_CORRECTION" -> if (isDark) Color(0xFF3B2E1E) else Color(0xFFFFF3E0)
        else -> if (isDark) Color(0xFF3B2E1E) else Color(0xFFFFF3E0)
    }
    val foreground = when (status) {
        "APPROVED", "COMPLETED" -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
        "CANCELLED", "REJECTED" -> if (isDark) Color(0xFFE57373) else Color(0xFFC62828)
        "NEEDS_CORRECTION" -> if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100)
        else -> if (isDark) Color(0xFFFFB74D) else Color(0xFFEF6C00)
    }
    val label = when (status) {
        "SUBMITTED" -> "PENDING"
        "DRAFT" -> "DRAFT"
        "VERIFIED" -> "DIVERIFIKASI"
        "APPROVED" -> "DISETUJUI"
        "NEEDS_CORRECTION" -> "PERLU KOREKSI"
        "REJECTED" -> "DITOLAK"
        "COMPLETED" -> "SELESAI"
        "CANCELLED" -> "DIBATALKAN"
        else -> status
    }
    Text(
        label,
        modifier = Modifier.background(background, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
        color = foreground,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transactionId: String,
    warehouseId: String?,
    userRole: String,
    onNavigateBack: () -> Unit,
    onTransactionChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var transaction by remember(transactionId) { mutableStateOf<TransactionDetailDto?>(null) }
    var isLoading by remember(transactionId) { mutableStateOf(true) }
    var errorMessage by remember(transactionId) { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showCorrectionDialog by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var previewImageLabel by remember { mutableStateOf<String?>(null) }
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var qrError by remember { mutableStateOf<String?>(null) }
    var qrLoading by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var isUploadingSignature by remember { mutableStateOf(false) }
    var isUpdatingWorkflow by remember { mutableStateOf(false) }
    var signaturePadStage by remember { mutableStateOf<String?>(null) }
    var digitalSignatureStage by remember { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current
    val canUploadInspectionPhoto = userRole == "pemeriksa"

    fun performWorkflowAction(
        action: String,
        reason: String? = null,
        onSuccess: (() -> Unit)? = null
    ) {
        scope.launch {
            isUpdatingWorkflow = true
            errorMessage = null
            try {
                val request = mutableMapOf<String, Any>("action" to action)
                reason?.let { request["reason"] = it }
                val response = ApiClient.apiService.advanceTransactionWorkflow(
                    transactionId,
                    warehouseId,
                    request
                )
                if (response.isSuccessful && response.body()?.success == true) {
                    onSuccess?.invoke()
                    refreshKey++
                    onTransactionChanged()
                } else {
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Tahap dokumen belum dapat diperbarui."
                    )
                }
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "Koneksi ke server gagal."
            } finally {
                isUpdatingWorkflow = false
            }
        }
    }

    fun uploadSignature(stage: String, imageBytes: ByteArray) {
        scope.launch {
            isUploadingSignature = true
            errorMessage = null
            try {
                val part = MultipartBody.Part.createFormData(
                    "file",
                    "$stage-$transactionId.png",
                    imageBytes.toRequestBody("image/png".toMediaType())
                )
                val response = ApiClient.apiService.uploadTransactionSignature(
                    transactionId = transactionId,
                    stage = stage,
                    warehouseId = warehouseId,
                    file = part
                )
                if (response.isSuccessful && response.body()?.success == true) {
                    signaturePadStage = null
                    refreshKey++
                    onTransactionChanged()
                } else {
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Tanda tangan belum dapat disimpan."
                    )
                }
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "Tanda tangan belum dapat disimpan."
            } finally {
                isUploadingSignature = false
            }
        }
    }

    fun confirmDigitalSignature(stage: String) {
        scope.launch {
            isUploadingSignature = true
            errorMessage = null
            try {
                val response = ApiClient.apiService.confirmTransactionSignature(
                    transactionId = transactionId,
                    stage = stage,
                    warehouseId = warehouseId
                )
                if (response.isSuccessful && response.body()?.success == true) {
                    digitalSignatureStage = null
                    refreshKey++
                    onTransactionChanged()
                } else {
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Konfirmasi tanda tangan digital belum dapat disimpan."
                    )
                }
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "Konfirmasi tanda tangan digital belum dapat disimpan."
            } finally {
                isUploadingSignature = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                isUploadingPhoto = true
                errorMessage = null
                try {
                    val mimeType = context.contentResolver.getType(uri)
                        ?.takeIf { it in setOf("image/jpeg", "image/png", "image/webp") }
                        ?: throw IllegalArgumentException("Pilih foto berformat JPEG, PNG, atau WebP.")
                    val fileBytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("File foto tidak dapat dibaca.")
                    }
                    if (fileBytes.isEmpty() || fileBytes.size > 10 * 1024 * 1024) {
                        throw IllegalArgumentException("Foto harus berukuran maksimal 10 MB.")
                    }
                    val extension = when (mimeType) {
                        "image/jpeg" -> "jpg"
                        "image/png" -> "png"
                        else -> "webp"
                    }
                    val part = MultipartBody.Part.createFormData(
                        "file",
                        "inspection-$transactionId.$extension",
                        fileBytes.toRequestBody(mimeType.toMediaType())
                    )
                    val response = ApiClient.apiService.uploadTransactionPhoto(
                        transactionId = transactionId,
                        warehouseId = warehouseId,
                        file = part
                    )
                    val body = response.body()
                    if (response.isSuccessful && body?.success == true) {
                        refreshKey++
                        onTransactionChanged()
                    } else {
                        errorMessage = responseError(
                            response.code(),
                            response.errorBody()?.string(),
                            "Foto pemeriksaan belum dapat disimpan."
                        )
                    }
                } catch (error: Exception) {
                    errorMessage = error.localizedMessage ?: "Foto pemeriksaan belum dapat disimpan."
                } finally {
                    isUploadingPhoto = false
                }
            }
        }
    }

    LaunchedEffect(transactionId, warehouseId, refreshKey) {
        isLoading = true
        errorMessage = null
        try {
            val response = ApiClient.apiService.getTransactionDetail(transactionId, warehouseId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.transaction != null) {
                transaction = body.transaction
            } else {
                errorMessage = responseError(response.code(), response.errorBody()?.string(), "Detail transaksi belum dapat dimuat.")
            }
        } catch (error: Exception) {
            errorMessage = error.localizedMessage ?: "Koneksi ke server gagal."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(transaction?.docNumber ?: "Draft transaksi", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (transaction?.status == "COMPLETED") {
                    IconButton(onClick = {
                        qrPayload = null
                        qrError = null
                        qrLoading = true
                        scope.launch {
                            try {
                                val response = ApiClient.apiService.getTransactionQr(transactionId, warehouseId)
                                if (response.isSuccessful && response.body()?.success == true) {
                                    qrPayload = response.body()?.qr?.payload
                                    if (qrPayload == null) qrError = "Referensi QR tidak tersedia."
                                } else {
                                    qrError = responseError(response.code(), response.errorBody()?.string(), "QR transaksi belum dapat dimuat.")
                                }
                            } catch (error: Exception) {
                                qrError = error.localizedMessage ?: "Koneksi ke server gagal."
                            } finally {
                                qrLoading = false
                            }
                        }
                    }) { Icon(Icons.Default.QrCode2, contentDescription = "Tampilkan QR") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PlnDeepCyan,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PlnVibrantCyan)
            }
            errorMessage != null && transaction == null -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { refreshKey++ }) { Text("Coba lagi") }
            }
            transaction != null -> {
                val detail = transaction!!
                val usesStagedWorkflow = detail.docType in setOf(
                    "TUG3_4_PENERIMAAN",
                    "TUG8_MUTASI_KELUAR",
                    "TUG9_PEMAKAIAN",
                    "TUG10_RETURN"
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        item {
                            Text(
                                errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }
                    }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(detail.docNumber ?: "Nomor dokumen terbit setelah tanda tangan lengkap", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PlnDeepCyan)
                                    StatusLabel(detail.status)
                                }
                                DetailLine("Jenis dokumen", tugMenuEntries.firstOrNull { it.docType == detail.docType }?.title ?: detail.docType)
                                DetailLine("Tanggal", detail.transactionDate)
                                DetailLine("Gudang asal", detail.sourceWarehouse?.name)
                                DetailLine("Gudang tujuan", detail.targetWarehouse?.name)
                                DetailLine("Unit kerja", detail.operationalUnit?.name)
                                DetailLine("Pekerjaan", detail.workName)
                                DetailLine("Fungsi", detail.functionName)
                                DetailLine("Pemeriksa", detail.inspectorName)
                                DetailLine("Penerima", detail.recipientName)
                                DetailLine("Diserahkan oleh", detail.handedOverBy)
                                DetailLine("Referensi permintaan", detail.requestReference)
                                DetailLine("Catatan", detail.notes)
                            }
                        }
                    }
                    item {
                        Text("Rincian barang (${detail.items.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    items(detail.items.sortedBy { it.itemIndex }, key = { it.id }) { item ->
                        TransactionDetailItemCard(item)
                    }
                    item {
                        val inspectionPhotoUrl = detail.photoItemSignedUrl
                            ?: detail.photoItemUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                        val photos = listOf(
                            "Foto pemeriksaan" to inspectionPhotoUrl,
                            "Surat jalan" to detail.photoDeliveryOrderUrl,
                            "Tanda tangan pemeriksa" to (detail.inspectorSignatureSignedUrl
                                ?: detail.inspectorSignatureUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }),
                            "Tanda tangan penerima" to (detail.recipientSignatureSignedUrl
                                ?: detail.recipientSignatureUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }),
                            "Tanda tangan Kepala Gudang" to (detail.warehouseHeadSignatureSignedUrl
                                ?: detail.warehouseHeadSignatureUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }),
                            "Tanda tangan verifikasi" to (detail.verificationSignatureSignedUrl
                                ?: detail.verificationSignatureUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }),
                            "Tanda tangan approval" to (detail.approvalSignatureSignedUrl
                                ?: detail.approvalSignatureUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") })
                        ).filter { !it.second.isNullOrBlank() }
                        if (photos.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Foto dan tanda tangan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Ketuk gambar untuk memperbesar", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                photos.forEach { (label, url) ->
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    AsyncImage(
                                        model = url,
                                        contentDescription = label,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                previewImageUrl = url
                                                previewImageLabel = label
                                            }
                                    )
                                }
                            }
                        }
                    }
                    if (usesStagedWorkflow) {
                        item {
                            TransactionSignatureWorkflow(
                                transaction = detail,
                                userRole = userRole,
                                isUploading = isUploadingSignature,
                                isUpdating = isUpdatingWorkflow,
                                onSign = { stage ->
                                    if (detail.docType == "TUG10_RETURN") {
                                        digitalSignatureStage = stage
                                    } else {
                                        signaturePadStage = stage
                                    }
                                },
                                onAdvance = { action -> performWorkflowAction(action) },
                                onReturnForCorrection = { showCorrectionDialog = true },
                                onOpenPdf = {
                                    detail.pdfSignedUrl?.let(uriHandler::openUri)
                                }
                            )
                        }
                    }
                    if (detail.status in setOf("DRAFT", "SUBMITTED") && canUploadInspectionPhoto) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { photoPicker.launch("image/*") },
                                    enabled = !isUploadingPhoto,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan)
                                ) {
                                    if (isUploadingPhoto) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Menyimpan foto...")
                                    } else {
                                        Text(if (detail.photoItemUrl.isNullOrBlank()) "Unggah foto pemeriksaan" else "Ganti foto pemeriksaan")
                                    }
                                }
                                Text(
                                    "Foto disimpan privat di Supabase Storage dan hanya dapat dilihat pengguna yang berhak atas dokumen.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (detail.auditEvents.isNotEmpty()) {
                        item { Text("Riwayat perubahan", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                        items(detail.auditEvents, key = { it.id }) { event ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${event.eventType} • ${event.createdAt}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text("Oleh: ${event.actor?.fullName ?: "-"}", fontSize = 11.sp)
                                    if (!event.reason.isNullOrBlank()) Text("Alasan: ${event.reason}", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (detail.status == "COMPLETED") {
                        item {
                            Button(
                                onClick = {
                                    val pdfUrl = detail.pdfSignedUrl
                                    if (!pdfUrl.isNullOrBlank()) {
                                        uriHandler.openUri(pdfUrl)
                                    } else {
                                        refreshKey++
                                    }
                                },
                                enabled = !isUpdatingWorkflow && !isUploadingSignature
                            ) {
                                Text(
                                    if (detail.pdfSignedUrl.isNullOrBlank())
                                        "Muat PDF resmi"
                                    else
                                        "Buka / unduh PDF resmi"
                                )
                            }
                        }
                    }
                    val tug9DraftIsEditable = detail.docType != "TUG9_PEMAKAIAN" ||
                        detail.tug9WorkflowVersion != 2 ||
                        detail.tug9WorkflowStage == "approval"
                    if (detail.status in setOf("DRAFT", "SUBMITTED") &&
                        tug9DraftIsEditable &&
                        (!usesStagedWorkflow || userRole == "pic_gudang")
                    ) {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { showEditDialog = true }, modifier = Modifier.weight(1f)) {
                                    Text("Edit")
                                }
                                Button(
                                    onClick = { showCancelDialog = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) { Text("Batalkan") }
                            }
                        }
                    }
                }

                if (showCorrectionDialog) {
                    ReturnForCorrectionDialog(
                        isSubmitting = isUpdatingWorkflow,
                        onDismiss = { if (!isUpdatingWorkflow) showCorrectionDialog = false },
                        onConfirm = { reason ->
                            performWorkflowAction("RETURN_FOR_CORRECTION", reason) {
                                showCorrectionDialog = false
                            }
                        }
                    )
                }

                if (showEditDialog) {
                    EditTransactionDialog(
                        transaction = detail,
                        onDismiss = { showEditDialog = false },
                        onSave = { changes ->
                            scope.launch {
                                try {
                                    val response = ApiClient.apiService.updateTransaction(
                                        transactionId = transactionId,
                                        warehouseId = warehouseId,
                                        request = mapOf("changes" to changes)
                                    )
                                    val body = response.body()
                                    if (response.isSuccessful && body?.success == true) {
                                        showEditDialog = false
                                        refreshKey++
                                        onTransactionChanged()
                                    } else {
                                        errorMessage = responseError(response.code(), response.errorBody()?.string(), "Perubahan transaksi gagal disimpan.")
                                    }
                                } catch (error: Exception) {
                                    errorMessage = error.localizedMessage ?: "Koneksi ke server gagal."
                                }
                            }
                        }
                    )
                }

                if (showCancelDialog) {
                    CancelTransactionDialog(
                        onDismiss = { showCancelDialog = false },
                        onConfirm = { reason ->
                            scope.launch {
                                try {
                                    val response = ApiClient.apiService.cancelTransaction(
                                        transactionId,
                                        warehouseId,
                                        CancelTransactionRequest(reason)
                                    )
                                    val body = response.body()
                                    if (response.isSuccessful && body?.success == true) {
                                        showCancelDialog = false
                                        refreshKey++
                                        onTransactionChanged()
                                    } else {
                                        errorMessage = responseError(response.code(), response.errorBody()?.string(), "Transaksi gagal dibatalkan.")
                                    }
                                } catch (error: Exception) {
                                    errorMessage = error.localizedMessage ?: "Koneksi ke server gagal."
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (qrPayload != null || qrLoading || qrError != null) {
        val bitmap = remember(qrPayload) { qrPayload?.let { generateQrBitmap(it, 640, 640) } }
        AlertDialog(
            onDismissRequest = {
                qrPayload = null
                qrError = null
            },
            title = { Text("QR ${transaction?.docNumber.orEmpty()}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        qrLoading -> CircularProgressIndicator()
                        qrError != null -> Text(qrError.orEmpty(), color = MaterialTheme.colorScheme.error)
                        bitmap != null -> {
                            Image(bitmap.asImageBitmap(), contentDescription = "QR referensi transaksi", modifier = Modifier.size(240.dp))
                            Text("QR berisi referensi dokumen.", fontSize = 12.sp)
                        }
                        else -> Text("QR tidak dapat dirender.")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { qrPayload = null; qrError = null }) { Text("Tutup") } }
        )
    }

    digitalSignatureStage?.let { stage ->
        val stageLabel = when (stage) {
            "inspector" -> "Pemeriksa"
            "recipient" -> "Penerima"
            "verification" -> "Verifikasi"
            "approval" -> "Manager"
            else -> "dokumen"
        }
        AlertDialog(
            onDismissRequest = { if (!isUploadingSignature) digitalSignatureStage = null },
            title = { Text("Konfirmasi tanda tangan digital") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Anda akan menandatangani TUG 10 sebagai $stageLabel.")
                    Text(
                        "Identitas akun aktif dan waktu akan dicatat tanpa gambar tanda tangan. QR unik untuk memverifikasi tanda tangan ini akan disertakan pada PDF final.",
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { confirmDigitalSignature(stage) },
                    enabled = !isUploadingSignature && !isUpdatingWorkflow
                ) {
                    Text(if (isUploadingSignature) "Menyimpan..." else "Konfirmasi TTD")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { digitalSignatureStage = null },
                    enabled = !isUploadingSignature && !isUpdatingWorkflow
                ) { Text("Batal") }
            }
        )
    }

    signaturePadStage?.takeIf { transaction?.docType != "TUG10_RETURN" }?.let { stage ->
        TransactionSignaturePadDialog(
            stage = stage,
            isUploading = isUploadingSignature,
            onDismiss = { if (!isUploadingSignature) signaturePadStage = null },
            onConfirm = { imageBytes -> uploadSignature(stage, imageBytes) }
        )
    }

    if (previewImageUrl != null) {
        AlertDialog(
            onDismissRequest = { previewImageUrl = null },
            title = { Text(previewImageLabel ?: "Pratinjau Gambar") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = previewImageUrl,
                        contentDescription = previewImageLabel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewImageUrl = null }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun TransactionSignatureWorkflow(
    transaction: TransactionDetailDto,
    userRole: String,
    isUploading: Boolean,
    isUpdating: Boolean,
    onSign: (String) -> Unit,
    onAdvance: (String) -> Unit,
    onReturnForCorrection: () -> Unit,
    onOpenPdf: () -> Unit
) {
    val isTug9V2 = transaction.docType == "TUG9_PEMAKAIAN" &&
        transaction.tug9WorkflowVersion == 2
    val isTug9 = transaction.docType == "TUG9_PEMAKAIAN"
    val stages = if (isTug9V2) {
        listOf(
            Triple("approval", "TTD Manager Unit", transaction.approvalSignatureUrl),
            Triple("warehouse_head", "TTD Kepala Gudang", transaction.warehouseHeadSignatureUrl),
            Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
            Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl)
        )
    } else {
        listOf(
            Triple("inspector", "TTD Pemeriksa", transaction.inspectorSignatureUrl),
            Triple("recipient", "TTD Penerima", transaction.recipientSignatureUrl),
            Triple("verification", "TTD Verifikasi", transaction.verificationSignatureUrl),
            Triple("approval", "TTD Approval", transaction.approvalSignatureUrl)
        )
    }
    val stageOwners = mapOf(
        "inspector" to "Pemeriksa",
        "recipient" to if (isTug9V2) "Penerima Unit Pemohon (Lapangan)" else "Penerima (PIC Gudang/Lapangan)",
        "verification" to if (isTug9 && !isTug9V2) "Verifikator (Sofyan Hartopo)" else "Pemeriksa",
        "approval" to if (isTug9V2) "Manager Unit" else "Manager",
        "warehouse_head" to "Kepala Gudang (Team Leader Administrasi Logistik)"
    )
    val activeStage = if (isTug9V2) {
        if (transaction.status in setOf("DRAFT", "NEEDS_CORRECTION")) {
            setOfNotNull(transaction.tug9WorkflowStage)
        } else {
            emptySet()
        }
    } else {
        when (transaction.status) {
            "DRAFT" -> setOf("inspector", "recipient")
            "SUBMITTED" -> setOf("verification")
            "VERIFIED" -> setOf("approval")
            "NEEDS_CORRECTION" -> setOfNotNull(transaction.correctionStage)
            else -> emptySet()
        }
    }
    val missingSignatures = stages.filter { it.third.isNullOrBlank() }
    val latestCorrectionReason = transaction.auditEvents
        .filter { it.reason?.startsWith("RETURN_FOR_CORRECTION:") == true }
        .maxByOrNull { it.createdAt }
        ?.reason
        ?.substringAfter("RETURN_FOR_CORRECTION:")
        ?.trim()

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Alur dokumen", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                when (transaction.status) {
                    "DRAFT" -> if (isTug9V2) {
                        "Draft TUG 9 menunggu persetujuan Manager Unit sebelum diteruskan ke gudang."
                    } else {
                        "Lengkapi tanda tangan Pemeriksa dan Penerima sebelum pengajuan."
                    }
                    "SUBMITTED" -> if (isTug9 && !isTug9V2) {
                        "Dokumen menunggu tanda tangan dan verifikasi Sofyan Hartopo."
                    } else {
                        "Dokumen menunggu tanda tangan dan verifikasi Pemeriksa."
                    }
                    "VERIFIED" -> "Verifikasi selesai. Dokumen menunggu tanda tangan Manager."
                    "APPROVED" -> if (missingSignatures.isEmpty()) {
                        "Persetujuan lengkap. Dokumen siap diterbitkan."
                    } else {
                        "Persetujuan belum dapat diterbitkan karena ada tanda tangan yang belum lengkap."
                    }
                    "NEEDS_CORRECTION" -> if (isTug9V2) {
                        "Dokumen dikembalikan untuk ditandatangani ulang mulai dari Manager Unit."
                    } else {
                        "Dokumen dikembalikan Manager untuk melengkapi tahap yang ditandai."
                    }
                    "COMPLETED" -> "Dokumen resmi telah diterbitkan."
                    else -> "Status dokumen: ${transaction.status}."
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (transaction.status == "NEEDS_CORRECTION") {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Perlu koreksi", color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                        Text(
                            latestCorrectionReason?.takeIf { it.isNotBlank() }
                                ?: "Lengkapi tanda tangan yang diminta, lalu lanjutkan kembali alur dokumen.",
                            fontSize = 12.sp
                        )
                    }
                }
            }

            stages.forEach { (stage, label, reference) ->
                val complete = !reference.isNullOrBlank()
                val isActive = stage in activeStage
                val canSign = if (isTug9) {
                    transaction.tug9CanSignStage == stage
                } else {
                    when (stage) {
                        "inspector", "verification" -> userRole == "pemeriksa"
                        "recipient" -> userRole in setOf("pic_gudang", "lapangan")
                        "approval" -> userRole == "manager"
                        else -> false
                    }
                }
                val stageStatus = when {
                    complete -> "Selesai"
                    isActive && canSign -> "Tugas Anda"
                    isActive -> "Menunggu ${stageOwners.getValue(stage)}"
                    else -> "Menunggu tahap sebelumnya"
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive && !complete) Color(0xFFEAF7FA)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (complete) "✓" else if (isActive) "●" else "○",
                            color = if (complete) Color(0xFF2E7D32)
                            else if (isActive) PlnDeepCyan
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                if (complete) "Sudah ditandatangani" else "$stageStatus • ${stageOwners.getValue(stage)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!complete && isActive && canSign) {
                            OutlinedButton(
                                onClick = { onSign(stage) },
                                enabled = !isUploading && !isUpdating
                            ) { Text("Tanda tangan") }
                        }
                    }
                }
            }

            when (transaction.status) {
                "DRAFT" -> {
                    if (isTug9V2) {
                        Text(
                            "Alur TUG 9 dimulai dari Manager Unit. Tanda tangan berikutnya hanya aktif sesuai urutan.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (userRole == "pic_gudang") {
                        val missingRequiredData = buildList {
                            if (transaction.inspectorName.isNullOrBlank()) add("Nama Pemeriksa")
                            if (transaction.recipientName.isNullOrBlank()) add("Nama Penerima")
                            if (transaction.inspectorSignatureUrl.isNullOrBlank()) add("TTD Pemeriksa")
                            if (transaction.recipientSignatureUrl.isNullOrBlank()) add("TTD Penerima")
                        }
                        Button(
                            onClick = { onAdvance("SUBMIT") },
                            enabled = !isUpdating && !isUploading &&
                                missingRequiredData.isEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isUpdating) "Mengajukan..." else "Ajukan ke tahap Verifikasi")
                        }
                        if (missingRequiredData.isNotEmpty()) {
                            Text(
                                "Lengkapi: ${missingRequiredData.joinToString()}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                "SUBMITTED" -> {
                    if (if (isTug9 && !isTug9V2) transaction.tug9CanVerify else userRole == "pemeriksa") {
                        Button(
                            onClick = { onAdvance("VERIFY") },
                            enabled = !isUpdating && !isUploading && !transaction.verificationSignatureUrl.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isUpdating) "Memverifikasi..." else "Verifikasi dokumen") }
                    }
                }
                "VERIFIED" -> {
                    if (userRole == "manager") {
                        Button(
                            onClick = { onAdvance("APPROVE") },
                            enabled = !isUpdating && !isUploading && !transaction.approvalSignatureUrl.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isUpdating) "Menyetujui..." else "Setujui dokumen") }
                    }
                }
                "APPROVED" -> {
                    if (userRole == "manager") {
                        if (missingSignatures.isEmpty()) {
                            Button(
                                onClick = { onAdvance("PUBLISH") },
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isUpdating) "Menerbitkan PDF..." else "Terbitkan nomor dan PDF resmi") }
                        } else {
                            Text(
                                "Belum lengkap: ${missingSignatures.joinToString { it.second }}.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (isTug9V2 || missingSignatures.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onReturnForCorrection,
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Kembalikan untuk koreksi") }
                        }
                    }
                }
                "NEEDS_CORRECTION" -> {
                    if (isTug9V2) {
                        Text(
                            "Tanda tangan harus diulang sesuai tahap yang sedang aktif.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (transaction.correctionStage == null) {
                        val resumeRole = when (transaction.correctionResumeStatus) {
                            "DRAFT" -> "pic_gudang"
                            "SUBMITTED" -> if (isTug9 && !isTug9V2 && transaction.tug9CanVerify) {
                                "pic_gudang"
                            } else {
                                "pemeriksa"
                            }
                            "VERIFIED" -> "manager"
                            else -> ""
                        }
                        if (userRole == resumeRole && resumeRole.isNotEmpty()) {
                            val actionLabel = when (transaction.correctionResumeStatus) {
                                "DRAFT" -> "Kirim ulang ke Verifikasi"
                                "SUBMITTED" -> if (isTug9 && !isTug9V2) {
                                    "Lanjutkan setelah Verifikasi"
                                } else {
                                    "Lanjutkan ke Approval"
                                }
                                else -> "Lanjutkan ke penerbitan"
                            }
                            Button(
                                onClick = { onAdvance("RESUME_CORRECTION") },
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isUpdating) "Memproses koreksi..." else actionLabel) }
                        }
                    } else if (transaction.correctionStage !in stages.map { it.first }) {
                        Text("Tahap koreksi tidak dikenali. Hubungi administrator.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
                "COMPLETED" -> {
                    OutlinedButton(onClick = onOpenPdf, modifier = Modifier.fillMaxWidth()) {
                        Text("Buka / unduh PDF resmi")
                    }
                }
            }

            if (userRole == "admin") {
                Text(
                    "Mode pemantauan: role Admin tidak dapat mengisi tanda tangan atau mengubah tahapan workflow.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TransactionSignaturePadDialog(
    stage: String,
    isUploading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ByteArray) -> Unit
) {
    val strokes = remember(stage) { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember(stage) { mutableStateOf(emptyList<Offset>()) }
    var canvasSize by remember(stage) { mutableStateOf(IntSize.Zero) }
    val label = when (stage) {
        "approval" -> "Manager Unit"
        "warehouse_head" -> "Kepala Gudang"
        "inspector" -> "Pemeriksa"
        "recipient" -> "Penerima"
        "verification" -> "Verifikasi"
        else -> "Tanda tangan"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tanda tangan $label") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bubuhkan tanda tangan pada area putih.", fontSize = 12.sp)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(stage) {
                            detectDragGestures(
                                onDragStart = { currentStroke = listOf(it) },
                                onDrag = { change, _ ->
                                    currentStroke = currentStroke + change.position
                                    change.consume()
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                },
                                onDragCancel = { currentStroke = emptyList() }
                            )
                        }
                ) {
                    val allStrokes = strokes + listOf(currentStroke).filter { it.isNotEmpty() }
                    allStrokes.forEach { points ->
                        if (points.size == 1) {
                            drawCircle(Color.Black, radius = 2.5.dp.toPx(), center = points.first())
                        } else {
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                points.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path,
                                Color.Black,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                TextButton(
                    onClick = {
                        strokes.clear()
                        currentStroke = emptyList()
                    },
                    enabled = !isUploading
                ) { Text("Hapus tanda tangan") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = strokes.isNotEmpty() && canvasSize.width > 0 && !isUploading,
                onClick = { onConfirm(encodeSignaturePng(strokes.toList(), canvasSize)) }
            ) {
                Text(if (isUploading) "Menyimpan..." else "Simpan TTD")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isUploading) { Text("Batal") } }
    )
}

private fun encodeSignaturePng(strokes: List<List<Offset>>, canvasSize: IntSize): ByteArray {
    val bitmapWidth = 1200
    val bitmapHeight = 500
    val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val scaleX = bitmapWidth.toFloat() / canvasSize.width
    val scaleY = bitmapHeight.toFloat() / canvasSize.height
    strokes.forEach { points ->
        if (points.size == 1) {
            canvas.drawCircle(points.first().x * scaleX, points.first().y * scaleY, 4f, paint)
        } else if (points.size > 1) {
            val path = AndroidPath().apply {
                moveTo(points.first().x * scaleX, points.first().y * scaleY)
                points.drop(1).forEach { lineTo(it.x * scaleX, it.y * scaleY) }
            }
            canvas.drawPath(path, paint)
        }
    }
    return ByteArrayOutputStream().use { output ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        bitmap.recycle()
        output.toByteArray()
    }
}

@Composable
private fun DetailLine(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.weight(0.9f))
        Text(value?.takeIf(String::isNotBlank) ?: "-", fontSize = 12.sp, modifier = Modifier.weight(1.1f))
    }
}

@Composable
private fun ReturnForCorrectionDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val normalizedReason = reason.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kembalikan untuk koreksi?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Tanda tangan tahap setelah titik koreksi akan diminta ulang. Alasan dan perubahan tahap dicatat pada riwayat transaksi.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(1000) },
                    label = { Text("Alasan koreksi") },
                    placeholder = { Text("Contoh: TTD Pemeriksa dan Penerima belum tersedia") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${reason.length}/1000 • minimal 3 karakter",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(normalizedReason) },
                enabled = normalizedReason.length in 3..1000 && !isSubmitting
            ) {
                Text(if (isSubmitting) "Memproses..." else "Kembalikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        }
    )
}

@Composable
private fun TransactionDetailItemCard(item: TransactionDetailItemDto) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.item?.name ?: "Item ${item.itemIndex}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text("Kode: ${item.item?.itemCode ?: "-"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Jumlah: ${item.quantity} ${item.item?.unitOfMeasure.orEmpty()}", fontSize = 12.sp)
            Text("Kondisi: ${item.condition ?: "-"} • Harga satuan: ${item.unitPrice}", fontSize = 11.sp)
            if (!item.remarks.isNullOrBlank()) Text("Catatan: ${item.remarks}", fontSize = 11.sp)
            if (!item.itemPhotoUrl.isNullOrBlank()) {
                AsyncImage(model = item.itemPhotoUrl, contentDescription = "Foto ${item.item?.name}", modifier = Modifier.fillMaxWidth().height(160.dp))
            }
        }
    }
}

@Composable
private fun EditTransactionDialog(
    transaction: TransactionDetailDto,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any>) -> Unit
) {
    var recipient by remember(transaction.id) { mutableStateOf(transaction.recipientName.orEmpty()) }
    var inspector by remember(transaction.id) { mutableStateOf(transaction.inspectorName.orEmpty()) }
    var workName by remember(transaction.id) { mutableStateOf(transaction.workName.orEmpty()) }
    var notes by remember(transaction.id) { mutableStateOf(transaction.notes.orEmpty()) }
    val quantities = remember(transaction.id) {
        mutableStateListOf<String>().apply { addAll(transaction.items.sortedBy { it.itemIndex }.map { it.quantity.toString() }) }
    }
    val invalidQuantity = quantities.any { it.toDoubleOrNull()?.let { value -> value > 0 } != true }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${transaction.docNumber ?: "Draft"}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(recipient, { recipient = it }, label = { Text("Penerima") }, singleLine = true)
                OutlinedTextField(inspector, { inspector = it }, label = { Text("Pemeriksa") }, singleLine = true)
                OutlinedTextField(workName, { workName = it }, label = { Text("Pekerjaan") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan") })
                Text("Kuantitas barang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                transaction.items.sortedBy { it.itemIndex }.forEachIndexed { index, item ->
                    OutlinedTextField(
                        value = quantities[index],
                        onValueChange = { quantities[index] = it },
                        label = { Text(item.item?.name ?: "Item ${item.itemIndex}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = quantities[index].toDoubleOrNull()?.let { it <= 0 } ?: true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !invalidQuantity,
                onClick = {
                    val changes = linkedMapOf<String, Any>()
                    if (recipient != transaction.recipientName.orEmpty()) changes["recipient_name"] = recipient
                    if (inspector != transaction.inspectorName.orEmpty()) changes["inspector_name"] = inspector
                    if (workName != transaction.workName.orEmpty()) changes["work_name"] = workName
                    if (notes != transaction.notes.orEmpty()) changes["notes"] = notes
                    val orderedItems = transaction.items.sortedBy { it.itemIndex }
                    if (quantities.indices.any { quantities[it].toDoubleOrNull() != orderedItems[it].quantity }) {
                        changes["items"] = orderedItems.mapIndexed { index, item ->
                            buildMap<String, Any> {
                                put("item_id", item.itemId)
                                put("quantity", quantities[index].toDouble())
                                put("unit_price", item.unitPrice)
                                item.condition?.let { put("condition", it) }
                                item.remarks?.let { put("remarks", it) }
                                item.itemPhotoUrl?.let { put("item_photo_url", it) }
                            }
                        }
                    }
                    if (changes.isNotEmpty()) onSave(changes) else onDismiss()
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CancelTransactionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batalkan transaksi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pembatalan akan dicatat pada audit dan tidak menghapus dokumen.")
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan pembatalan") },
                    minLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(enabled = reason.trim().length in 3..1000, onClick = { onConfirm(reason.trim()) }) {
                Text("Batalkan dokumen", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kembali") } }
    )
}

private fun responseError(code: Int, errorBody: String?, fallback: String): String {
    val message = try {
        errorBody?.let { JSONObject(it).optString("message").takeIf(String::isNotBlank) }
    } catch (_: org.json.JSONException) {
        null
    }
    return message ?: "$fallback (HTTP $code)"
}

private fun validateDateRange(startDate: String, endDate: String): String? {
    try {
        if (startDate.isNotEmpty()) LocalDate.parse(startDate)
        if (endDate.isNotEmpty()) LocalDate.parse(endDate)
    } catch (_: DateTimeParseException) {
        return "Tanggal harus menggunakan format YYYY-MM-DD yang valid."
    }
    if (startDate.isNotEmpty() && endDate.isNotEmpty() && startDate > endDate) {
        return "Tanggal awal tidak boleh melewati tanggal akhir."
    }
    return null
}
