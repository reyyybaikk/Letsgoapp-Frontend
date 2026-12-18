package com.example.letsgoapp.presentation.screens.transaction

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.DateRange
import com.example.letsgoapp.ui.theme.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.core.network.CancelTransactionRequest
import com.example.letsgoapp.core.network.RecipientSigningLinkRequest
import com.example.letsgoapp.data.remote.dto.TransactionDetailDto
import com.example.letsgoapp.data.remote.dto.TransactionDetailItemDto
import com.example.letsgoapp.data.remote.dto.TransactionItemDto
import com.example.letsgoapp.presentation.screens.scanner.generateQrBitmap
import com.example.letsgoapp.presentation.screens.transaction.photo.PhotoCaptureDialog
import com.example.letsgoapp.presentation.screens.transaction.photo.PhotoEvidenceProcessor
import com.example.letsgoapp.presentation.screens.transaction.workflow.TugWorkflowRouter
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.ZonedDateTime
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
fun TransactionRecordsScreen(
    docType: String,
    warehouseId: String?,
    globalWarehouseVisibility: Boolean = false,
    initialStatus: String? = null,
    pendingOnly: Boolean = false,
    refreshToken: Long = 0L,
    onNavigateBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onCreateTransaction: () -> Unit,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val entry = tugMenuEntries.firstOrNull { it.docType == docType }
    var status by remember(docType, initialStatus, pendingOnly) {
        mutableStateOf(if (pendingOnly) null else initialStatus)
    }
    var searchText by remember { mutableStateOf("") }
    var appliedSearch by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var appliedStartDate by remember { mutableStateOf("") }
    var appliedEndDate by remember { mutableStateOf("") }
    var dateValidationError by remember { mutableStateOf<String?>(null) }
    var showDateFilters by remember(docType) { mutableStateOf(false) }
    var page by remember { mutableStateOf(1) }
    var refreshKey by remember { mutableStateOf(0) }
    var transactions by remember { mutableStateOf<List<TransactionItemDto>>(emptyList()) }
    var currentPage by remember { mutableStateOf(1) }
    var totalPages by remember { mutableStateOf(1) }
    var totalCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(docType, warehouseId, globalWarehouseVisibility, status, appliedSearch, appliedStartDate, appliedEndDate, page, refreshKey, refreshToken) {
        isLoading = true
        errorMessage = null
        try {
            val response = ApiClient.apiService.getTransactions(
                docType = docType,
                status = status,
                statuses = if (pendingOnly) "DRAFT,SUBMITTED" else null,
                warehouseId = if (globalWarehouseVisibility) null else warehouseId,
                limit = 20,
                page = page,
                startDate = appliedStartDate.takeIf(String::isNotBlank),
                endDate = appliedEndDate.takeIf(String::isNotBlank),
                query = appliedSearch.takeIf(String::isNotBlank),
                includeItems = false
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
            errorMessage = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
        } finally {
            isLoading = false
        }
    }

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
                    title = { Text("Riwayat transaksi", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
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
                        containerColor = TugUiBlue,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            }
        },
        containerColor = TugPageBackground()
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(TugPageBackground())
                .padding(padding)
        ) {
            TugHeroCard(
                title = entry?.title ?: "Transaksi TUG",
                subtitle = entry?.subtitle ?: "Kelola dokumen dan proses transaksi",
                icon = entry?.icon ?: Icons.Default.SwapHoriz,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                compact = true
            )
            if (pendingOnly) {
                Text(
                    text = "Status: Pending (Draft & Diajukan)",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TugUiBlue
                )
            } else {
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showDateFilters || appliedStartDate.isNotBlank() || appliedEndDate.isNotBlank(),
                    onClick = { showDateFilters = !showDateFilters },
                    label = {
                        Text(
                            if (appliedStartDate.isNotBlank() || appliedEndDate.isNotBlank()) {
                                "Rentang tanggal aktif"
                            } else {
                                "Rentang tanggal"
                            },
                            fontSize = 11.sp
                        )
                    }
                )
                Text("$totalCount dokumen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            AnimatedVisibility(visible = showDateFilters) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val datePickerContext = LocalContext.current
                    val openDatePicker: (String, (String) -> Unit) -> Unit = { currentValue, onSelected ->
                        val cal = java.util.Calendar.getInstance()
                        val parts = currentValue.split("-")
                        if (parts.size == 3) {
                            val y = parts[0].toIntOrNull()
                            val m = parts[1].toIntOrNull()
                            val d = parts[2].toIntOrNull()
                            if (y != null && m != null && d != null) {
                                cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
                            }
                        }
                        android.app.DatePickerDialog(
                            datePickerContext,
                            { _, year, month, dayOfMonth ->
                                onSelected(String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth))
                            },
                            cal.get(java.util.Calendar.YEAR),
                            cal.get(java.util.Calendar.MONTH),
                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Dari Tanggal", fontSize = 11.sp) },
                                placeholder = { Text("YYYY-MM-DD", fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = "Pilih tanggal mulai",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { openDatePicker(startDate) { startDate = it } }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Sampai Tanggal", fontSize = 11.sp) },
                                placeholder = { Text("YYYY-MM-DD", fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = "Pilih tanggal akhir",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { openDatePicker(endDate) { endDate = it } }
                            )
                        }
                    }
                    dateValidationError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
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
                                showDateFilters = false
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                        colors = ButtonDefaults.buttonColors(containerColor = TugUiBlue)
                    ) {
                        Text("Terapkan filter")
                    }
                }
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TugUiBlue)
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val formattedDate = remember(transaction.transactionDate) {
        formatShortDisplayDate(transaction.transactionDate)
    }
    val unitName = transaction.targetWarehouse?.name ?: transaction.sourceWarehouse?.name ?: "-"
    val showRecipient = transaction.docType != "TUG3_4_PENERIMAAN"

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: No. TUG di kiri, Status badge di kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = transaction.docNumber ?: "Draft belum terbit",
                    color = TugUiBlue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                StatusLabel(transaction.status)
            }

            // Judul Pekerjaan / Dokumen
            Text(
                text = transaction.workName
                    ?: transaction.recipientName?.takeIf { showRecipient }
                    ?: transaction.vendors?.name
                    ?: "Dokumen ${transaction.docType}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )

            // Metadata tanggal dan gudang.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tanggal: $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor
                )
                Text(
                    text = unitName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = mutedColor
                )
            }

            if (showRecipient) {
                Text(
                    text = "Penerima: ${transaction.recipientName ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor
                )
            }
        }
    }
}

private fun formatShortDisplayDate(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) return "-"
    val datePart = rawDate.substringBefore("T").trim()
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale("id", "ID"))
        val parsed = parser.parse(datePart)
        if (parsed != null) formatter.format(parsed) else datePart
    } catch (_: Exception) {
        datePart
    }
}

@Composable
internal fun StatusLabel(status: String?) {
    val effectiveStatus = status ?: "UNKNOWN"
    val isDark = LocalIsDarkMode.current
    val background = when (effectiveStatus) {
        "APPROVED", "COMPLETED" -> if (isDark) Color(0xFF143D28) else StatusGreenBg
        "CANCELLED", "REJECTED" -> if (isDark) Color(0xFF421A1D) else StatusRedBg
        "VERIFIED" -> if (isDark) Color(0xFF1E3A47) else PlnIceBlue
        "DRAFT" -> if (isDark) Color(0xFF243248) else Color(0xFFF1F5F9)
        else -> if (isDark) Color(0xFF3E2A14) else StatusAmberBg
    }
    val foreground = when (effectiveStatus) {
        "APPROVED", "COMPLETED" -> if (isDark) Color(0xFF6EE7B7) else StatusGreenText
        "CANCELLED", "REJECTED" -> if (isDark) Color(0xFFFCA5A5) else StatusRedText
        "VERIFIED" -> if (isDark) PlnIceBlue else PlnDeepCyan
        "DRAFT" -> if (isDark) PlnDarkTextMuted else PlnTextMuted
        else -> if (isDark) Color(0xFFFCD34D) else StatusAmberText
    }
    val label = when (effectiveStatus) {
        "SUBMITTED" -> "PENDING"
        "DRAFT" -> "DRAFT"
        "VERIFIED" -> "DIVERIFIKASI"
        "APPROVED" -> "DISETUJUI"
        "NEEDS_CORRECTION" -> "PERLU KOREKSI"
        "REJECTED" -> "DITOLAK"
        "COMPLETED" -> "SELESAI"
        "CANCELLED" -> "DIBATALKAN"
        else -> effectiveStatus
    }
    Text(
        text = label,
        modifier = Modifier
            .background(background, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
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
    userName: String,
    onNavigateBack: () -> Unit,
    onTransactionChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    var transaction by remember(transactionId) { mutableStateOf<TransactionDetailDto?>(null) }
    var isLoading by remember(transactionId) { mutableStateOf(true) }
    var errorMessage by remember(transactionId) { mutableStateOf<String?>(null) }
    var preserveWorkflowErrorOnRefresh by remember(transactionId) { mutableStateOf(false) }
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
    var showPublishConfirmation by remember { mutableStateOf(false) }
    var isPublishingDocument by remember { mutableStateOf(false) }
    var showRecipientSigningLinkDialog by remember { mutableStateOf(false) }
    var recipientPhone by remember { mutableStateOf("") }
    var isCreatingRecipientSigningLink by remember { mutableStateOf(false) }
    var signatureConfirmationStage by remember { mutableStateOf<String?>(null) }
    var signaturePadStage by remember { mutableStateOf<String?>(null) }
    var signatureSuccessStage by remember { mutableStateOf<String?>(null) }
    var signatureSuccessMessage by remember { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current
    val canUploadInspectionPhoto = userRole == "pemeriksa" || userRole == "pic_gudang"

    fun performWorkflowAction(
        action: String,
        reason: String? = null,
        onSuccess: (() -> Unit)? = null
    ) {
        scope.launch {
            isUpdatingWorkflow = true
            isPublishingDocument = action == "PUBLISH"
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
                    if (action == "PUBLISH") {
                        preserveWorkflowErrorOnRefresh = true
                        refreshKey++
                    }
                }
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
            } finally {
                isUpdatingWorkflow = false
                isPublishingDocument = false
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
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    signaturePadStage = null
                    refreshKey++
                    onTransactionChanged()
                } else {
                    if (response.code() == 409) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Reject)
                    }
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Tanda tangan belum dapat disimpan."
                    )
                }
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Tanda tangan belum dapat disimpan.")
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
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    signatureSuccessStage = stage
                    val versionTwoFlow = transaction?.let {
                        (it.docType == "TUG9_PEMAKAIAN" && it.tug9WorkflowVersion == 2) ||
                            (it.docType == "TUG8_MUTASI_KELUAR" && it.tug8WorkflowVersion == 2) ||
                            (it.docType == "TUG3_4_PENERIMAAN" && it.tug9WorkflowVersion == 2)
                    } == true
                    signatureSuccessMessage = body.message.takeIf { it.isNotBlank() } ?: if (stage == "approval" && versionTwoFlow) {
                        if (transaction?.docType == "TUG3_4_PENERIMAAN") {
                            "Persetujuan final dicatat dan PDF TUG-3 telah diterbitkan. Lengkapi tanda tangan TUG-4."
                        } else {
                            "Tanda tangan digital berhasil dicatat dan PDF resmi telah diterbitkan."
                        }
                    } else if (stage == "approval") {
                        "Tanda tangan digital berhasil dicatat. Dokumen siap dipublikasikan."
                    } else {
                        "Tanda tangan digital berhasil dicatat. Silakan lanjutkan ke tahap berikutnya."
                    }

                    refreshKey++
                    onTransactionChanged()
                } else {
                    if (response.code() == 409) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Reject)
                    }
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Konfirmasi tanda tangan QR belum dapat disimpan."
                    )
                    if (response.code() == 409) {
                        preserveWorkflowErrorOnRefresh = true
                        refreshKey++
                    }
                }
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Konfirmasi tanda tangan belum dapat disimpan.")
            } finally {
                isUploadingSignature = false
            }
        }
    }

    fun createRecipientSigningLink() {
        var phone = recipientPhone.trim()
        if (phone.isBlank()) {
            errorMessage = "Nomor telepon penerima wajib diisi."
            return
        }
        // Otomatis konversi format lokal '08...' menjadi '+628...'
        if (phone.startsWith("0")) {
            phone = "+62" + phone.substring(1)
        } else if (!phone.startsWith("+")) {
            phone = "+62" + phone
        }
        // Bersihkan karakter spasi atau strip jika ada
        phone = phone.replace(" ", "").replace("-", "")

        val finalPhone = phone
        scope.launch {
            isCreatingRecipientSigningLink = true
            errorMessage = null
            try {
                val response = ApiClient.apiService.createRecipientSigningLink(
                    transactionId = transactionId,
                    warehouseId = warehouseId,
                    request = RecipientSigningLinkRequest(finalPhone)
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true && !body.url.isNullOrBlank()) {
                    showRecipientSigningLinkDialog = false
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Silakan buka tautan pribadi untuk konfirmasi penerimaan dokumen ${transaction?.docNumber.orEmpty()}: ${body.url}"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan tautan tanda tangan penerima"))
                } else {
                    errorMessage = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Tautan tanda tangan penerima belum dapat dibuat."
                    )
                }
            } catch (error: Exception) {
                errorMessage = ApiErrorMessage.fromThrowable(error, "Tautan tanda tangan penerima belum dapat dibuat.")
            } finally {
                isCreatingRecipientSigningLink = false
            }
        }
    }

    var photoUploadTarget by remember { mutableStateOf<String>("item") }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showPhotoCaptureDialog by remember { mutableStateOf(false) }
    var isPreparingPhoto by remember { mutableStateOf(false) }
    var photoPreviewBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoUploadError by remember { mutableStateOf<String?>(null) }
    var pendingPhotoSource by remember { mutableStateOf<String?>(null) }
    var pendingPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    val photoProcessor = remember(context) { PhotoEvidenceProcessor(context) }

    suspend fun preparePhoto(
        sourceBytes: ByteArray,
        capturedAt: ZonedDateTime? = null,
        locationAtCapture: Location? = null
    ) {
        isPreparingPhoto = true
        errorMessage = null
        photoUploadError = null
        try {
            photoPreviewBytes = photoProcessor.process(sourceBytes, capturedAt, locationAtCapture)
        } catch (error: Exception) {
            errorMessage = error.message
                ?: ApiErrorMessage.fromThrowable(error, "Foto belum dapat diberi timestamp.")
        } finally {
            isPreparingPhoto = false
        }
    }

    fun uploadPhoto(fileBytes: ByteArray) {
        scope.launch {
            isUploadingPhoto = true
            errorMessage = null
            photoUploadError = null
            try {
                val part = MultipartBody.Part.createFormData(
                    "file",
                    "${photoUploadTarget}-$transactionId.jpg",
                    fileBytes.toRequestBody("image/jpeg".toMediaType())
                )
                val response = ApiClient.apiService.uploadTransactionPhoto(
                    transactionId = transactionId,
                    warehouseId = warehouseId,
                    photoType = photoUploadTarget,
                    file = part
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    photoPreviewBytes = null
                    refreshKey++
                    onTransactionChanged()
                } else {
                    val message = responseError(
                        response.code(),
                        response.errorBody()?.string(),
                        "Foto belum dapat disimpan."
                    )
                    errorMessage = message
                    photoUploadError = message
                }
            } catch (error: Exception) {
                val message = ApiErrorMessage.fromThrowable(error, "Foto belum dapat disimpan.")
                errorMessage = message
                photoUploadError = message
            } finally {
                isUploadingPhoto = false
            }
        }
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val source = pendingPhotoSource
        pendingPhotoSource = null
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val cameraGranted = source != "camera" ||
            permissions[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (!locationGranted) {
            pendingPhotoBytes = null
            errorMessage = "Izin lokasi diperlukan untuk menampilkan koordinat dan peta pada foto."
        } else if (!cameraGranted) {
            errorMessage = "Izin kamera diperlukan untuk mengambil foto langsung."
        } else {
            when (source) {
                "camera" -> showPhotoCaptureDialog = true
                "gallery-location" -> {
                    val bytes = pendingPhotoBytes
                    pendingPhotoBytes = null
                    if (bytes != null) {
                        scope.launch { preparePhoto(bytes) }
                    } else {
                        errorMessage = "Foto dari galeri tidak tersedia. Pilih ulang foto."
                    }
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val sourceBytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("File foto tidak dapat dibaca.")
                    }
                    val hasEmbeddedLocation = withContext(Dispatchers.IO) {
                        photoProcessor.hasEmbeddedLocation(sourceBytes)
                    }
                    if (hasEmbeddedLocation) {
                        preparePhoto(sourceBytes)
                    } else {
                        val hasLocationPermission =
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                        if (hasLocationPermission) {
                            preparePhoto(sourceBytes)
                        } else {
                            pendingPhotoSource = "gallery-location"
                            pendingPhotoBytes = sourceBytes
                            photoPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                } catch (error: Exception) {
                    errorMessage = error.message
                        ?: ApiErrorMessage.fromThrowable(error, "Foto dari galeri belum dapat dibaca.")
                }
            }
        }
    }

    fun choosePhotoSource(source: String) {
        showPhotoSourceDialog = false
        if (source == "gallery") {
            photoPicker.launch("image/*")
            return
        }
        pendingPhotoSource = source
        val permissions = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
                PackageManager.PERMISSION_GRANTED
            ) add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) !=
                PackageManager.PERMISSION_GRANTED
            ) add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (source == "camera" &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
            ) add(Manifest.permission.CAMERA)
        }
        if (permissions.isEmpty()) {
            when (source) {
                "camera" -> showPhotoCaptureDialog = true
                "gallery" -> photoPicker.launch("image/*")
            }
            pendingPhotoSource = null
        } else {
            photoPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    LaunchedEffect(transactionId, warehouseId, refreshKey) {
        isLoading = true
        if (preserveWorkflowErrorOnRefresh) {
            preserveWorkflowErrorOnRefresh = false
        } else {
            errorMessage = null
        }
        try {
            val response = ApiClient.apiService.getTransactionDetail(transactionId, warehouseId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.transaction != null) {
                transaction = body.transaction
            } else {
                errorMessage = responseError(response.code(), response.errorBody()?.string(), "Detail transaksi belum dapat dimuat.")
            }
        } catch (error: Exception) {
            errorMessage = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail transaksi", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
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
                                qrError = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
                            } finally {
                                qrLoading = false
                            }
                        }
                    }) { Icon(Icons.Default.QrCode2, contentDescription = "Tampilkan QR") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TugUiBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        containerColor = TugPageBackground()
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TugUiBlue)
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
                val isTug5Monitoring = detail.docType == "TUG5_PERMINTAAN"
                val usesStagedWorkflow = detail.docType in setOf(
                    "TUG3_4_PENERIMAAN",
                    "TUG8_MUTASI_KELUAR",
                    "TUG9_PEMAKAIAN",
                    "TUG10_RETURN"
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TugPageBackground())
                        .padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        val entry = tugMenuEntries.firstOrNull { it.docType == detail.docType }
                        val detailTitle = if (detail.docType == "TUG5_PERMINTAAN") {
                            "TUG 5"
                        } else {
                            entry?.title ?: "Detail transaksi"
                        }
                        TugHeroCard(
                            title = detailTitle,
                            subtitle = detail.docNumber ?: "Nomor dokumen belum terbit",
                            icon = entry?.icon ?: Icons.Default.SwapHoriz
                        )
                    }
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
                        TransactionDetailSection(title = "Dokumen") {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Status", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StatusLabel(detail.status)
                            }
                            DetailLine(
                                "Jenis dokumen",
                                if (detail.docType == "TUG5_PERMINTAAN") {
                                    "TUG 5"
                                } else {
                                    tugMenuEntries.firstOrNull { it.docType == detail.docType }?.title ?: detail.docType
                                }
                            )
                            DetailLine("Tanggal", detail.transactionDate)
                        }
                    }
                    item {
                        TransactionDetailSection(title = "Lokasi & pekerjaan") {
                            DetailLine("Gudang asal", detail.sourceWarehouse?.name)
                            DetailLine("Gudang tujuan", detail.targetWarehouse?.name)
                            DetailLine("Unit kerja", detail.operationalUnit?.name)
                            DetailLine("Pekerjaan", detail.workName)
                            DetailLine("Fungsi", detail.functionName)
                            DetailLine("Referensi permintaan", detail.requestReference)
                        }
                    }
                    item {
                        TransactionDetailSection(title = "Pihak terkait") {
                            DetailLine("Pemeriksa", detail.inspectorName)
                            if (detail.docType != "TUG3_4_PENERIMAAN") {
                                DetailLine("Penerima barang", detail.recipientName)
                                detail.recipientSignerSnapshot?.let { signer ->
                                    DetailLine("Penerima terverifikasi", signer.name)
                                    DetailLine("Jabatan penerima", signer.roleTitle)
                                    DetailLine("Tempat kerja penerima", signer.workplace)
                                    DetailLine("Waktu konfirmasi penerima", signer.signedAt)
                                }
                            }
                            DetailLine("Diserahkan oleh", detail.handedOverBy)
                            DetailLine("Catatan", detail.notes)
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
                        val photos = buildList {
                            inspectionPhotoUrl?.let { add("Foto pemeriksaan" to it) }
                            detail.photoDeliveryOrderUrl?.takeIf { it.isNotBlank() }?.let {
                                add("Surat jalan" to it)
                            }
                        }
                        if (photos.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Foto dokumen", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                                userWarehouseId = warehouseId,
                                isUploading = isUploadingSignature,
                                isUpdating = isUpdatingWorkflow,
                                onSign = { stage -> signatureConfirmationStage = stage },
                                onCreateRecipientLink = { showRecipientSigningLinkDialog = true },
                                onAdvance = { action ->
                                    if (action == "PUBLISH") {
                                        showPublishConfirmation = true
                                    } else {
                                        performWorkflowAction(action)
                                    }
                                },
                                onReturnForCorrection = { showCorrectionDialog = true },
                                onOpenPdf = {
                                    detail.pdfSignedUrl?.let(uriHandler::openUri)
                                }
                            )
                        }
                    }
                    if (!isTug5Monitoring &&
                        detail.status in setOf("DRAFT", "SUBMITTED") &&
                        canUploadInspectionPhoto
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        photoUploadTarget = "item"
                                        showPhotoSourceDialog = true
                                    },
                                    enabled = !isUploadingPhoto && !isPreparingPhoto,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = TugUiBlue)
                                ) {
                                    if ((isUploadingPhoto || isPreparingPhoto) && photoUploadTarget == "item") {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isPreparingPhoto) "Menyiapkan foto..." else "Menyimpan foto...")
                                    } else {
                                        Text(if (detail.photoItemUrl.isNullOrBlank()) "Unggah foto pemeriksaan fisik" else "Ganti foto pemeriksaan fisik")
                                    }
                                }

                                if (detail.docType == "TUG3_4_PENERIMAAN") {
                                    OutlinedButton(
                                        onClick = {
                                            photoUploadTarget = "delivery_order"
                                            showPhotoSourceDialog = true
                                        },
                                        enabled = !isUploadingPhoto && !isPreparingPhoto,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if ((isUploadingPhoto || isPreparingPhoto) && photoUploadTarget == "delivery_order") {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = TugUiBlue,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                if (isPreparingPhoto) "Menyiapkan surat jalan..."
                                                else "Menyimpan surat jalan..."
                                            )
                                        } else {
                                            Text(if (detail.photoDeliveryOrderUrl.isNullOrBlank()) "Unggah foto surat jalan" else "Ganti foto surat jalan")
                                        }
                                    }
                                }

                                Text(
                                    "Foto disimpan privat di Supabase Storage dan hanya dapat dilihat pengguna yang berhak atas dokumen.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (detail.docType == "TUG3_4_PENERIMAAN") {
                                    Text(
                                        if (!detail.tug34StockPostedAt.isNullOrBlank()) {
                                            "Stok penerimaan sudah dicatat setelah foto barang dan surat jalan tersedia."
                                        } else {
                                            "Stok akan dicatat satu kali setelah foto barang dan surat jalan tersedia."
                                        },
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        when (detail.waNotificationStatus?.uppercase()) {
                                            "SENT" -> "WhatsApp terkirim${detail.waLastSentAt?.let { " • $it" } ?: ""}"
                                            "FAILED" -> "WhatsApp gagal dikirim; periksa konfigurasi Whacenter."
                                            else -> "WhatsApp akan dikirim setelah PDF TUG-3 dan TUG-4 terbit."
                                        },
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
                    if (detail.status == "COMPLETED" || !detail.pdfSignedUrl.isNullOrBlank()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            "Muat ulang status PDF"
                                        else if (detail.docType == "TUG3_4_PENERIMAAN")
                                            "Unduh PDF TUG-4"
                                        else
                                            "Unduh PDF resmi"
                                    )
                                }
                                if (detail.docType == "TUG3_4_PENERIMAAN" &&
                                    !detail.pdfTug3SignedUrl.isNullOrBlank()
                                ) {
                                    OutlinedButton(
                                        onClick = { uriHandler.openUri(detail.pdfTug3SignedUrl) },
                                        enabled = !isUpdatingWorkflow && !isUploadingSignature,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Unduh PDF TUG-3")
                                    }
                                }
                            }
                        }
                    }
                    val tug9DraftIsEditable = detail.docType != "TUG9_PEMAKAIAN" ||
                        detail.tug9WorkflowVersion != 2 ||
                        detail.tug9WorkflowStage == "approval"
                    if (!isTug5Monitoring &&
                        detail.status in setOf("DRAFT", "SUBMITTED") &&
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

                if (showRecipientSigningLinkDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            if (!isCreatingRecipientSigningLink) showRecipientSigningLinkDialog = false
                        },
                        title = { Text("Tautan Tanda Tangan Penerima") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("OTP akan dikirim ke nomor ini. Tautan berlaku 24 jam dan hanya dapat digunakan satu kali.")
                                OutlinedTextField(
                                    value = recipientPhone,
                                    onValueChange = { recipientPhone = it },
                                    label = { Text("Nomor Telepon / WhatsApp") },
                                    placeholder = { Text("081234567890 atau +6281234567890") },
                                    supportingText = { Text("Bisa diawali 08... atau +62...") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    enabled = !isCreatingRecipientSigningLink
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = ::createRecipientSigningLink,
                                enabled = !isCreatingRecipientSigningLink && recipientPhone.isNotBlank()
                            ) {
                                Text(if (isCreatingRecipientSigningLink) "Membuat..." else "Buat & bagikan")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showRecipientSigningLinkDialog = false },
                                enabled = !isCreatingRecipientSigningLink
                            ) { Text("Batal") }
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
                                    errorMessage = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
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
                                    errorMessage = ApiErrorMessage.fromThrowable(error, "Koneksi ke server gagal.")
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

    signatureConfirmationStage?.let { stage ->
        val usesDigitalSignature = transaction?.let {
            it.docType == "TUG9_PEMAKAIAN" ||
                it.docType == "TUG8_MUTASI_KELUAR" ||
                it.docType == "TUG3_4_PENERIMAAN" ||
                it.docType == "TUG10_RETURN"
        } == true
        val stageLabel = when (stage) {
            "approval" -> "Manager Unit"
            "warehouse_head" -> "Kepala Gudang"
            "inspector" -> "Pemeriksa"
            "recipient" -> if (
                transaction?.docType == "TUG8_MUTASI_KELUAR" &&
                transaction?.tug8WorkflowVersion == 2
            ) "PIC Gudang Tujuan (Penerima)" else "Penerima"
            "verification" -> "Verifikasi"
            else -> "dokumen"
        }
        AlertDialog(
            onDismissRequest = { signatureConfirmationStage = null },
            title = { Text("Konfirmasi tanda tangan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Akun ${userName.ifBlank { "yang sedang login" }} akan menandatangani sebagai $stageLabel."
                    )
                    Text(
                        if (usesDigitalSignature) {
                            "Tidak diperlukan tanda tangan gambar. Server mencatat identitas akun dan waktu; QR unik untuk memverifikasi tanda tangan ini akan disertakan pada PDF final."
                        } else {
                            "Tanda tangan gambar, identitas akun, dan waktu akan dicatat. QR unik untuk memverifikasi tanda tangan ini akan disertakan pada PDF final."
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        signatureConfirmationStage = null
                        if (usesDigitalSignature) {
                            confirmDigitalSignature(stage)
                        } else {
                            signaturePadStage = stage
                        }
                    },
                    enabled = !isUploadingSignature && !isUpdatingWorkflow
                ) {
                    Text("Konfirmasi & lanjutkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { signatureConfirmationStage = null },
                    enabled = !isUploadingSignature && !isUpdatingWorkflow
                ) {
                    Text("Batal")
                }
            }
        )
    }

    signaturePadStage?.takeIf {
        transaction?.docType != "TUG8_MUTASI_KELUAR" &&
            transaction?.docType != "TUG3_4_PENERIMAAN" &&
            transaction?.docType != "TUG10_RETURN"
    }?.let { stage ->
        TransactionSignaturePadDialog(
            stage = stage,
            isUploading = isUploadingSignature,
            onDismiss = { if (!isUploadingSignature) signaturePadStage = null },
            onConfirm = { imageBytes -> uploadSignature(stage, imageBytes) }
        )
    }

    signatureSuccessStage?.let {
        AlertDialog(
            onDismissRequest = { signatureSuccessStage = null },
            title = { Text("Berhasil ditandatangani") },
            text = { Text(signatureSuccessMessage.orEmpty()) },
            confirmButton = {
                TextButton(
                    onClick = {
                        signatureSuccessStage = null
                        signatureSuccessMessage = null
                    }
                ) { Text("OK") }
            }
        )
    }

    if (showPublishConfirmation) {
        AlertDialog(
            onDismissRequest = { showPublishConfirmation = false },
            title = { Text("Tandatangani & Publikasikan?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Anda akan menerbitkan PDF resmi untuk dokumen ${transaction?.docNumber ?: transactionId}."
                    )
                    Text(
                        "Server akan membuat fingerprint SHA-256 dan QR unik untuk setiap tanda tangan, lalu menyimpan catatan penerbitan. Pastikan seluruh data dan tanda tangan sudah benar."
                    )
                    Text(
                        "Dengan melanjutkan, Anda menyetujui penerbitan dokumen ini.",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPublishConfirmation = false
                        performWorkflowAction("PUBLISH")
                    },
                    enabled = !isUpdatingWorkflow && !isUploadingSignature
                ) {
                    Text("Tandatangani & Publikasikan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPublishConfirmation = false },
                    enabled = !isUpdatingWorkflow
                ) {
                    Text("Periksa kembali")
                }
            }
        )
    }

    if (isPublishingDocument) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Menerbitkan dokumen") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        "Server sedang menyiapkan PDF final, membuat fingerprint SHA-256 dan QR unik untuk setiap tanda tangan, serta menyimpan catatan penerbitan. Jangan tutup aplikasi."
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Pilih sumber foto") },
            text = {
                Text(
                    "Pilih kamera untuk mengambil bukti sekarang atau galeri untuk memilih foto. " +
                        "Koordinat foto akan dikirim ke OpenStreetMap untuk mencari alamat dan memuat peta mini."
                )
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { choosePhotoSource("camera") }) {
                        Text("Ambil dari kamera")
                    }
                    TextButton(onClick = { choosePhotoSource("gallery") }) {
                        Text("Pilih dari galeri")
                    }
                    TextButton(onClick = { showPhotoSourceDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    if (showPhotoCaptureDialog) {
        PhotoCaptureDialog(
            getLocation = { photoProcessor.currentLocation() },
            onCaptured = { bytes, capturedAt, location ->
                showPhotoCaptureDialog = false
                scope.launch { preparePhoto(bytes, capturedAt, location) }
            },
            onDismiss = { showPhotoCaptureDialog = false }
        )
    }

    photoPreviewBytes?.let { stampedPhoto ->
        AlertDialog(
            onDismissRequest = {
                if (!isUploadingPhoto) photoPreviewBytes = null
            },
            title = { Text("Pratinjau foto bertimestamp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = stampedPhoto,
                        contentDescription = "Foto dengan timestamp dan peta OpenStreetMap",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                    )
                    Text(
                        "Periksa waktu, koordinat, alamat, dan peta sebelum mengunggah.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    photoUploadError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { uploadPhoto(stampedPhoto) },
                    enabled = !isUploadingPhoto
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isUploadingPhoto) "Mengunggah..." else "Unggah foto")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { photoPreviewBytes = null },
                    enabled = !isUploadingPhoto
                ) {
                    Text("Pilih ulang")
                }
            }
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
    userWarehouseId: String?,
    isUploading: Boolean,
    isUpdating: Boolean,
    onSign: (String) -> Unit,
    onCreateRecipientLink: () -> Unit,
    onAdvance: (String) -> Unit,
    onReturnForCorrection: () -> Unit,
    onOpenPdf: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val isTug9V2 = transaction.docType == "TUG9_PEMAKAIAN" &&
        transaction.tug9WorkflowVersion == 2
    val isTug8V2 = transaction.docType == "TUG8_MUTASI_KELUAR" &&
        transaction.tug8WorkflowVersion == 2
    val isTug34V2 = transaction.docType == "TUG3_4_PENERIMAAN" &&
        transaction.tug9WorkflowVersion == 2
    val isTug10V2 = transaction.docType == "TUG10_RETURN" &&
        transaction.tug10WorkflowVersion == 2
    val usesManagerLastWorkflow = isTug9V2 || isTug8V2 || isTug34V2
    val isTug9 = transaction.docType == "TUG9_PEMAKAIAN"
    val workflow = TugWorkflowRouter.resolve(transaction)
    val stages = workflow.stages
    val stageOwners = workflow.stageOwners
    val activeStage = if (isTug10V2) {
        when (transaction.status) {
            "DRAFT" -> when {
                transaction.inspectorSignatureUrl.isNullOrBlank() -> setOf("inspector")
                transaction.warehouseHeadSignatureUrl.isNullOrBlank() -> setOf("warehouse_head")
                else -> emptySet()
            }
            "VERIFIED" -> setOf("approval")
            else -> emptySet()
        }
    } else if (usesManagerLastWorkflow) {
        if (transaction.status in setOf("DRAFT", "NEEDS_CORRECTION")) {
            setOfNotNull(if (isTug8V2) transaction.tug8WorkflowStage else transaction.tug9WorkflowStage)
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
    val signerStages = stages.map { it.first }.toSet()
    val signerNamesByStage = if (isTug34V2) {
        transaction.auditEvents
            .filter { it.eventType == "SIGNED" }
            .mapNotNull { event ->
                val stage = event.reason?.takeIf { it in signerStages }
                val signerName = event.actor?.fullName?.trim()?.takeIf { it.isNotBlank() }
                if (stage != null && signerName != null) stage to signerName else null
            }
            .toMap()
    } else {
        emptyMap()
    }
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
                    "DRAFT" -> if (usesManagerLastWorkflow) {
                        if (isTug8V2) {
                            "Draft menunggu sofyan.hartopo (PIC Gudang gudang asal), Pemeriksa gudang asal, Penerima eksternal melalui tautan OTP, lalu Manager gudang tujuan."
                        } else if (isTug34V2) {
                            "Draft menunggu tanda tangan Kepala Gudang, Pemeriksa gudang penerima, lalu Manager Unit."
                        } else {
                            "Draft menunggu PIC Gudang (gudang asal), Pemeriksa, Penerima eksternal melalui tautan OTP, lalu Manager Unit (gudang tujuan)."
                        }
                    } else if (isTug10V2) {
                        "Draft menunggu satu tanda tangan Penerima/Pemeriksa, lalu Kepala Gudang (Sofyan Hartopo). Setelah itu Manager menandatangani persetujuan."
                    } else {
                        "Lengkapi tanda tangan Pemeriksa dan Penerima sebelum pengajuan."
                    }
                    "SUBMITTED" -> if (isTug9 && !isTug9V2) {
                        "Dokumen menunggu tanda tangan dan verifikasi Sofyan Hartopo."
                    } else {
                        "Dokumen menunggu tanda tangan dan verifikasi Pemeriksa."
                    }
                    "VERIFIED" -> if (isTug10V2) {
                        "Tanda tangan Penerima/Pemeriksa dan Kepala Gudang lengkap. Dokumen menunggu tanda tangan Manager."
                    } else {
                        "Verifikasi selesai. Dokumen menunggu tanda tangan Manager."
                    }
                    "APPROVED" -> if (isTug34V2 && !transaction.pdfTug3Url.isNullOrBlank()) {
                        "PDF TUG-3 telah terbit. Lengkapi tanda tangan anggota yang belum terwakili dari TUG-3; Manager menerbitkan PDF TUG-4."
                    } else if (isTug34V2 && !transaction.approvalSignatureUrl.isNullOrBlank()) {
                        "Tanda tangan Manager tercatat. PDF TUG-3 belum terbit; publikasi dapat dicoba kembali."
                    } else if (missingSignatures.isEmpty()) {
                        if (isTug34V2) "Tanda tangan Manager selesai. PDF TUG-3 diterbitkan otomatis."
                        else "Persetujuan lengkap. Dokumen siap diterbitkan."
                    } else {
                        "Persetujuan belum dapat diterbitkan karena ada tanda tangan yang belum lengkap."
                    }
                    "NEEDS_CORRECTION" -> if (usesManagerLastWorkflow) {
                        "Dokumen dikembalikan untuk ditandatangani ulang mulai dari tahap koreksi."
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
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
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

            val isUnitAuthorized = when {
                userRole == "admin" -> false
                isTug8V2 && userRole == "manager" -> transaction.tug8CanManage
                userWarehouseId.isNullOrBlank() -> true
                else -> {
                    val srcId = transaction.sourceWarehouseId ?: transaction.sourceWarehouse?.id.orEmpty()
                    val tgtId = transaction.targetWarehouseId ?: transaction.targetWarehouse?.id.orEmpty()
                    userWarehouseId.equals(srcId, ignoreCase = true) || userWarehouseId.equals(tgtId, ignoreCase = true)
                }
            }

            stages.forEach { (stage, label, reference) ->
                val complete = !reference.isNullOrBlank()
                val isActive = stage in activeStage
                val canSign = (if (isTug8V2) {
                    transaction.tug8CanSignStage
                } else {
                    transaction.tug9CanSignStage
                }) == stage
                val canCreateRecipientLink = !isTug34V2 && stage == "recipient" &&
                    transaction.recipientSigningLinkAvailable
                val stageStatus = when {
                    complete -> "Selesai"
                    isActive && canSign -> "Tugas Anda"
                    isActive && canCreateRecipientLink -> "Buat tautan penerima"
                    isActive -> "Menunggu ${stageOwners.getValue(stage)}"
                    else -> "Menunggu tahap sebelumnya"
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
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
                            else if (isActive) TugUiBlue
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            signerNamesByStage[stage]?.let { signerName ->
                                Text(
                                    "Penanda tangan: $signerName",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                if (complete) "Sudah ditandatangani" else "$stageStatus • ${stageOwners.getValue(stage)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!complete && isActive && canSign) {
                            OutlinedButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSign(stage)
                                },
                                enabled = !isUploading && !isUpdating
                            ) { Text(if (isUploading) "Mencatat..." else "Tandatangani") }
                        }
                        if (!complete && isActive && canCreateRecipientLink) {
                            OutlinedButton(
                                onClick = onCreateRecipientLink,
                                enabled = !isUploading && !isUpdating
                            ) { Text("Buat tautan") }
                        }
                    }
                }
            }

            if (isTug34V2 && !transaction.pdfTug3Url.isNullOrBlank()) {
                val tug4Tasks = transaction.tug34Tug4Signatures
                val signedCount = tug4Tasks.count { it.signed }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TugUiBlue
                            ) {
                                Text(
                                    "T4",
                                    Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Tanda tangan TUG-4", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    if (tug4Tasks.isEmpty()) {
                                        transaction.tug34Tug4SignaturesError
                                            ?: "Daftar anggota TUG-4 belum tersedia. Muat ulang transaksi."
                                    } else {
                                        "Persetujuan lima anggota komite"
                                    },
                                    fontSize = 12.sp,
                                    color = if (tug4Tasks.isEmpty()) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (tug4Tasks.isNotEmpty()) {
                            transaction.tug34Tug4SignaturesError
                                ?.takeIf(String::isNotBlank)
                                ?.let { message ->
                                    Text(
                                        message,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Kemajuan", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (tug4Tasks.isEmpty()) "Belum tersedia"
                                    else "$signedCount dari ${tug4Tasks.size} selesai",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TugUiBlue
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    if (tug4Tasks.isEmpty()) 0f else signedCount.toFloat() / tug4Tasks.size
                                },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = TugUiBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "TTD Kepala Gudang digunakan untuk Anggota 2. Jika Pemeriksa, PIC Gudang, atau Manager TUG-3 tercantum di roster, tanda tangannya digunakan kembali.",
                                Modifier.fillMaxWidth().padding(12.dp),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        tug4Tasks.forEachIndexed { index, task ->
                            val status = when {
                                task.signed -> "Selesai"
                                task.canSign -> "Giliran Anda"
                                else -> "Menunggu"
                            }
                            val statusColor = when {
                                task.signed -> Color(0xFF237A48)
                                task.canSign -> TugUiBlue
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val statusBackground = when {
                                task.signed -> Color(0xFFE7F4EC)
                                task.canSign -> Color(0xFFE5F5F8)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }

                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        "${index + 1}",
                                        Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(task.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        task.roleTitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(color = statusBackground, shape = RoundedCornerShape(50)) {
                                    Text(
                                        status,
                                        Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        color = statusColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (!task.signed && (task.canSign || task.canCreateLink)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                                ) {
                                    if (task.canSign) {
                                        Button(
                                            onClick = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSign(task.stage)
                                            },
                                            enabled = !isUploading && !isUpdating
                                        ) {
                                            Text(if (isUploading) "Menyimpan..." else "Tandatangani")
                                        }
                                    }
                                    if (task.canCreateLink) {
                                        OutlinedButton(
                                            onClick = onCreateRecipientLink,
                                            enabled = !isUploading && !isUpdating
                                        ) { Text("Buat tautan") }
                                    }
                                }
                            }
                            if (index < tug4Tasks.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                    }
                }
            }

            when (transaction.status) {
                "DRAFT" -> {
                    if (usesManagerLastWorkflow) {
                        Text(
                            if (isTug8V2) {
                                "Urutan tanda tangan: sofyan.hartopo (PIC Gudang dengan cakupan gudang asal) → Pemeriksa gudang asal → PIC Gudang tujuan (penerima) → Manager gudang tujuan."
                            } else if (isTug34V2) {
                                "Urutan tanda tangan TUG-3: Kepala Gudang → Pemeriksa → Manager Unit."
                            } else {
                                "Urutan tanda tangan: PIC Gudang (gudang asal) → Pemeriksa → Petugas Lapangan (gudang asal/tujuan) → Manager (gudang tujuan)."
                            } + " Tombol hanya aktif untuk role dan penugasan yang berwenang.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (userRole == "pic_gudang") {
                        val missingRequiredData = buildList {
                            if (transaction.inspectorName.isNullOrBlank()) add("Nama Pemeriksa")
                            if (transaction.recipientName.isNullOrBlank()) add("Nama Penerima")
                            if (transaction.inspectorSignatureUrl.isNullOrBlank()) add("TTD Pemeriksa")
                            if (isTug10V2) {
                                if (transaction.warehouseHeadSignatureUrl.isNullOrBlank()) add("TTD Kepala Gudang")
                            } else if (transaction.recipientSignatureUrl.isNullOrBlank()) {
                                add("TTD Penerima")
                            }
                        }
                        if (isTug10V2) {
                            Text(
                                "Urutan tanda tangan: Penerima/Pemeriksa → Kepala Gudang (Sofyan Hartopo) → Manager Unit.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onAdvance("SUBMIT") },
                            enabled = !isUpdating && !isUploading &&
                                missingRequiredData.isEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isUpdating) "Mengajukan..."
                                else if (isTug10V2) "Ajukan ke Manager Unit"
                                else "Ajukan ke tahap Verifikasi"
                            )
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
                    if (userRole == "pemeriksa") {
                        Button(
                            onClick = { onAdvance("VERIFY") },
                            enabled = !isUpdating && !isUploading && !transaction.verificationSignatureUrl.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isUpdating) "Memverifikasi..." else "Verifikasi dokumen") }
                    }
                }
                "VERIFIED" -> {
                    if (userRole == "manager" && isUnitAuthorized) {
                        Button(
                            onClick = { onAdvance("APPROVE") },
                            enabled = !isUpdating && !isUploading && !transaction.approvalSignatureUrl.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isUpdating) "Menyetujui..." else "Setujui dokumen") }
                    } else if (userRole == "manager" && !isUnitAuthorized) {
                        Text(
                            "Anda tidak berwenang menyetujui dokumen dari unit kerja lain.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                "APPROVED" -> {
                    if (isTug34V2) {
                        if (transaction.pdfTug3Url.isNullOrBlank() &&
                            !transaction.approvalSignatureUrl.isNullOrBlank() &&
                            userRole == "manager" && isUnitAuthorized
                        ) {
                            Button(
                                onClick = { onAdvance("PUBLISH") },
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isUpdating) "Mencoba menerbitkan PDF TUG-3..." else "Coba terbitkan ulang PDF TUG-3") }
                        } else if (transaction.tug34Tug4SignaturesComplete &&
                            userRole == "manager" && isUnitAuthorized) {
                            Button(
                                onClick = { onAdvance("PUBLISH") },
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isUpdating) "Menerbitkan PDF TUG-4..." else "Terbitkan PDF TUG-4") }
                        }
                    } else if (userRole == "manager" && isUnitAuthorized) {
                        if (missingSignatures.isEmpty()) {
                            Button(
                                onClick = { onAdvance("PUBLISH") },
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isUpdating) "Menerbitkan PDF..." else "Tandatangani & Publikasikan") }
                        } else {
                            Text(
                                "Belum lengkap: ${missingSignatures.joinToString { it.second }}.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (!isTug34V2 && (usesManagerLastWorkflow || missingSignatures.isNotEmpty())) {
                            OutlinedButton(
                                onClick = onReturnForCorrection,
                                enabled = !isUpdating && !isUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Kembalikan untuk koreksi") }
                        }
                    } else if (userRole == "manager" && !isUnitAuthorized) {
                        Text(
                            "Anda tidak berwenang menerbitkan / mengubah dokumen dari unit kerja lain.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                "NEEDS_CORRECTION" -> {
                    if (usesManagerLastWorkflow) {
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
private fun TransactionDetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TugUiBlue)
            content()
        }
    }
}

@Composable
private fun TransactionDetailItemCard(item: TransactionDetailItemDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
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
    val showRecipient = transaction.docType != "TUG3_4_PENERIMAAN"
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
                if (showRecipient) {
                    OutlinedTextField(recipient, { recipient = it }, label = { Text("Penerima") }, singleLine = true)
                }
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
                    if (showRecipient && recipient != transaction.recipientName.orEmpty()) {
                        changes["recipient_name"] = recipient
                    }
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
    return ApiErrorMessage.fromHttpResponse(code, errorBody, fallback)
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
