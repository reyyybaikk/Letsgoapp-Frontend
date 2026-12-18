package com.example.letsgoapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.util.UUID
import com.example.letsgoapp.core.session.SessionStore
import com.example.letsgoapp.core.notifications.PushNotificationManager
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.presentation.components.AppBottomNavBar
import com.example.letsgoapp.presentation.screens.account.AccountScreen
import com.example.letsgoapp.presentation.screens.auth.LoginScreen
import com.example.letsgoapp.presentation.screens.catalog.ReorderPointScreen
import com.example.letsgoapp.presentation.screens.home.HomeScreen
import com.example.letsgoapp.presentation.screens.master.MasterDataScreen
import com.example.letsgoapp.presentation.screens.monitoring.DashboardMonitoringScreen
import com.example.letsgoapp.presentation.screens.opname.StockOpnameScreen
import com.example.letsgoapp.presentation.screens.scanner.QrPrintScreen
import com.example.letsgoapp.presentation.screens.scanner.ScannerScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionListScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionRecordsScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionDetailScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionWorkspaceScreen
import com.example.letsgoapp.presentation.screens.transaction.ManagerApprovalScreen
import com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan.Tug4Screen
import com.example.letsgoapp.presentation.screens.transaction.tug8_mutasi.Tug8Screen
import com.example.letsgoapp.presentation.screens.transaction.tug9_pemakaian.Tug9Screen
import com.example.letsgoapp.presentation.screens.transaction.tug10_return.Tug10Screen
import com.example.letsgoapp.presentation.screens.monitoring.MonitoringLogistikScreen
import com.example.letsgoapp.presentation.screens.notifications.NotificationInboxScreen
import com.example.letsgoapp.ui.theme.LetsGoAppTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_TRANSACTION_ID = "notification_transaction_id"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }

    private var notificationTarget by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Pulihkan sesi tersimpan sebelum UI dijalankan agar token hasil login
        // sebelumnya langsung terpasang dan pengguna tidak perlu login ulang.
        SessionStore.init(applicationContext)
        notificationTarget = notificationTargetFrom(intent)
        setContent {
            var isDarkMode by rememberSaveable { mutableStateOf(false) }

            LetsGoAppTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { isDarkMode = it },
                        notificationTarget = notificationTarget,
                        onNotificationHandled = { notificationTarget = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationTarget = notificationTargetFrom(intent)
    }

    private fun notificationTargetFrom(intent: android.content.Intent): NotificationTarget? {
        val transactionId = intent.getStringExtra(EXTRA_TRANSACTION_ID)
            ?: intent.getStringExtra("transaction_id")
        if (transactionId.isNullOrBlank() || !isUuid(transactionId)) return null
        val notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID)
            ?: intent.getStringExtra("notification_id")
        return NotificationTarget(
            transactionId = transactionId,
            notificationId = notificationId?.takeIf(::isUuid)
        )
    }

    private fun isUuid(value: String): Boolean =
        try {
            UUID.fromString(value)
            true
        } catch (_: IllegalArgumentException) {
            false
        }
}

data class NotificationTarget(
    val transactionId: String,
    val notificationId: String?
)

@Composable
private fun SessionRestoreScreen(
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage == null) {
                    CircularProgressIndicator()
                    Text("Memulihkan sesi...")
                } else {
                    Text(errorMessage)
                    Button(onClick = onRetry) {
                        Text("Coba lagi")
                    }
                }
            }
        }
    }
}

@Composable
fun AppNavigation(
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    notificationTarget: NotificationTarget? = null,
    onNotificationHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val savedToken = remember { SessionStore.loadToken() }
    val savedSession = remember { SessionStore.loadSession() }
    val startDestination = remember(savedToken, savedSession) {
        when {
            savedToken == null -> "login"
            savedSession == null -> "session_restore"
            else -> "home"
        }
    }
    var sessionRestoreAttempt by rememberSaveable { mutableStateOf(0) }
    var sessionRestoreError by remember { mutableStateOf<String?>(null) }
    var currentUserName by remember { mutableStateOf(savedSession?.fullName.orEmpty()) }
    var currentUserRole by remember { mutableStateOf(savedSession?.role.orEmpty()) }
    var currentUserWarehouseId by remember { mutableStateOf(savedSession?.warehouseId) }
    var currentUserWarehouse by remember {
        mutableStateOf(savedSession?.warehouseName.orEmpty())
    }
    var currentUserGlobalWarehouseVisibility by remember {
        mutableStateOf(savedSession?.globalWarehouseVisibility ?: false)
    }
    var pendingTransactionId by rememberSaveable {
        mutableStateOf(notificationTarget?.transactionId)
    }
    var pendingNotificationId by rememberSaveable {
        mutableStateOf(notificationTarget?.notificationId)
    }
    var pendingTransactionIdFromTarget by rememberSaveable {
        mutableStateOf(notificationTarget?.transactionId)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) PushNotificationManager.registerAfterLogin(context)
    }

    LaunchedEffect(currentUserRole) {
        if (currentUserRole.isBlank()) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PushNotificationManager.registerAfterLogin(context)
        }
    }

    LaunchedEffect(notificationTarget) {
        val target = notificationTarget ?: return@LaunchedEffect
        if (currentUserRole.isBlank()) {
            pendingTransactionId = target.transactionId
            pendingNotificationId = target.notificationId
            pendingTransactionIdFromTarget = target.transactionId
            return@LaunchedEffect
        }
        navController.navigate("transaction_detail/${target.transactionId}")
        target.notificationId?.let { id ->
            try {
                val response = ApiClient.apiService.markNotificationRead(id)
                if (!response.isSuccessful) {
                    android.util.Log.e(
                        "LetsGoNotifications",
                        "Could not mark opened notification as read (HTTP ${response.code()})"
                    )
                }
            } catch (error: Exception) {
                android.util.Log.e(
                    "LetsGoNotifications",
                    "Could not mark opened notification as read",
                    error
                )
            }
        }
        pendingTransactionId = null
        pendingNotificationId = null
        pendingTransactionIdFromTarget = null
        onNotificationHandled()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "login"

    LaunchedEffect(savedToken, sessionRestoreAttempt) {
        val token = savedToken ?: return@LaunchedEffect
        sessionRestoreError = null
        try {
            val response = ApiClient.apiService.getCurrentSession()
            if (SessionStore.loadToken() != token) return@LaunchedEffect

            if (response.isSuccessful && response.body()?.success == true) {
                val user = response.body()?.user
                if (user == null || user.role.isNullOrBlank()) {
                    sessionRestoreError = "Respons pemulihan sesi dari server tidak lengkap."
                    return@LaunchedEffect
                }

                val warehouseId = user.warehouseId?.takeIf(String::isNotBlank)
                val existingSession = SessionStore.loadSession()
                val warehouseName = existingSession
                    ?.takeIf { it.warehouseId == warehouseId }
                    ?.warehouseName
                    ?: if (warehouseId == null) "Semua Unit" else "Unit kerja"
                val restoredSession = SessionStore.UserSession(
                    role = user.role,
                    fullName = user.fullName?.takeIf(String::isNotBlank)
                        ?: existingSession?.fullName
                        ?: "Pengguna",
                    warehouseId = warehouseId,
                    warehouseName = warehouseName,
                    globalWarehouseVisibility = user.globalWarehouseVisibility
                )
                SessionStore.saveSession(token, restoredSession)
                currentUserRole = restoredSession.role
                currentUserName = restoredSession.fullName
                currentUserWarehouseId = restoredSession.warehouseId
                currentUserWarehouse = restoredSession.warehouseName
                currentUserGlobalWarehouseVisibility = restoredSession.globalWarehouseVisibility

                if (currentRoute == "session_restore") {
                    navController.navigate("home") {
                        popUpTo("session_restore") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else if (response.code() == 401 || response.code() == 403) {
                SessionStore.clear()
                currentUserRole = ""
                currentUserName = ""
                currentUserWarehouseId = null
                currentUserWarehouse = ""
                currentUserGlobalWarehouseVisibility = false
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                }
            } else if (savedSession == null) {
                sessionRestoreError =
                    "Sesi tersimpan, tetapi belum dapat diperiksa (HTTP ${response.code()}). Periksa koneksi server lalu coba lagi."
            } else {
                android.util.Log.w(
                    "SessionRestore",
                    "Could not verify the saved session (HTTP ${response.code()}); keeping the local session."
                )
            }
        } catch (error: Exception) {
            if (SessionStore.loadToken() != token) return@LaunchedEffect
            android.util.Log.w(
                "SessionRestore",
                "Could not verify the saved session; keeping it for the next retry.",
                error
            )
            if (savedSession == null) {
                sessionRestoreError =
                    "Tidak dapat menghubungi server untuk memulihkan sesi. Periksa koneksi lalu coba lagi."
            }
        }
    }

    // Tampilkan Bottom Bar hanya di layar utama (5 Tab: Beranda, Monitoring, Scanner, Master Data, Akun)
    val showBottomBar = currentRoute in listOf("home", "monitoring", "master_data", "account")

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { targetRoute ->
                        navController.navigate(targetRoute) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
                composable("session_restore") {
                    SessionRestoreScreen(
                        errorMessage = sessionRestoreError,
                        onRetry = {
                            sessionRestoreError = null
                            sessionRestoreAttempt++
                        }
                    )
                }

            // 1. Rute Login
            composable("login") {
                LoginScreen(
                    onLoginSuccess = { roleKey, fullName, warehouseId, warehouseName, globalWarehouseVisibility ->
                        currentUserRole = roleKey
                        currentUserName = fullName
                        currentUserWarehouseId = warehouseId
                        currentUserWarehouse = warehouseName
                        currentUserGlobalWarehouseVisibility = globalWarehouseVisibility
                        val targetTransactionId = pendingTransactionIdFromTarget ?: pendingTransactionId
                        val targetNotificationId = pendingNotificationId
                        pendingTransactionId = null
                        pendingNotificationId = null
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                        if (!targetTransactionId.isNullOrBlank()) {
                            navController.navigate("transaction_detail/$targetTransactionId")
                            if (!targetNotificationId.isNullOrBlank()) {
                                coroutineScope.launch {
                                    try {
                                        val response = ApiClient.apiService.markNotificationRead(targetNotificationId)
                                        if (!response.isSuccessful) {
                                            android.util.Log.e(
                                                "LetsGoNotifications",
                                                "Could not mark opened notification as read (HTTP ${response.code()})"
                                            )
                                        }
                                    } catch (error: Exception) {
                                        android.util.Log.e(
                                            "LetsGoNotifications",
                                            "Could not mark opened notification as read",
                                            error
                                        )
                                    }
                                }
                            }
                            pendingTransactionIdFromTarget = null
                            onNotificationHandled()
                        }
                    }
                )
            }

            // 2. Rute Beranda (Dashboard Real Database)
            composable("home") {
                HomeScreen(
                    userName = currentUserName,
                    userRole = currentUserRole,
                    userWarehouseId = currentUserWarehouseId,
                    userWarehouse = currentUserWarehouse,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    onNavigateToScan = { navController.navigate("scanner") },
                    onNavigateToWorkspace = { docType ->
                        navController.navigate("transaction_workspace/$docType")
                    },
                    onNavigateToTransactionRecords = { docType, initialStatus ->
                        val route = initialStatus?.let {
                            "transaction_records/$docType?initialStatus=$it"
                        } ?: "transaction_records/$docType"
                        navController.navigate(route)
                    },
                    onNavigateToOpname = { navController.navigate("opname") },
                    onNavigateToReorderPoint = { navController.navigate("reorder_point") },
                    onNavigateToQrPrint = { navController.navigate("qr_print") },
                    onNavigateToTransactionList = { navController.navigate("transaction_list") },
                    onOpenRecentTransaction = { id ->
                        navController.navigate("transaction_detail/$id")
                    },
                    onNavigateToManagerApproval = { navController.navigate("manager_approval") },
                    onNavigateToNotifications = { navController.navigate("notification_inbox") },
                    onNavigateToMonitoringLogistik = { category ->
                        navController.navigate("monitoring_logistik/$category")
                    }
                )
            }

            // 2b. Rute Dashboard Monitoring (Tab Kedua Bottom Bar)
            composable("monitoring") {
                DashboardMonitoringScreen(
                    userRole = currentUserRole,
                    userWarehouseId = currentUserWarehouseId,
                    userWarehouse = currentUserWarehouse,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 2c. Rute Master Data (Tab Keempat Bottom Bar)
            composable("master_data") {
                MasterDataScreen(
                    userRole = currentUserRole,
                    userWarehouseId = currentUserWarehouseId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 3. Rute Transaksi List (Sub-Screen Riwayat Dokumen Lengkap)
            composable("transaction_list") {
                TransactionListScreen(
                    userWarehouseId = currentUserWarehouseId,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    onNavigateToTug4 = { navController.navigate("tug4") }
                )
            }

            composable("manager_approval") {
                ManagerApprovalScreen(
                    warehouseId = currentUserWarehouseId,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTransaction = { id -> navController.navigate("transaction_detail/$id") }
                )
            }

            composable("notification_inbox") {
                NotificationInboxScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTransaction = { transactionId, notificationId ->
                        coroutineScope.launch {
                            try {
                                val response = ApiClient.apiService.markNotificationRead(notificationId)
                                if (!response.isSuccessful) {
                                    android.util.Log.e(
                                        "LetsGoNotifications",
                                        "Could not mark notification as read (HTTP ${response.code()})"
                                    )
                                }
                            } catch (error: Exception) {
                                android.util.Log.e(
                                    "LetsGoNotifications",
                                    "Could not mark notification as read",
                                    error
                                )
                            }
                        }
                        navController.navigate("transaction_detail/$transactionId")
                    }
                )
            }

            composable(
                route = "transaction_workspace/{docType}",
                arguments = listOf(navArgument("docType") { type = NavType.StringType })
            ) { backStackEntry ->
                val docType = backStackEntry.arguments?.getString("docType").orEmpty()
                val refreshToken by backStackEntry.savedStateHandle
                    .getStateFlow("refreshRecords", 0L)
                    .collectAsState()
                TransactionWorkspaceScreen(
                    docType = docType,
                    warehouseId = currentUserWarehouseId,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    refreshToken = refreshToken,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTransaction = { id -> navController.navigate("transaction_detail/$id") },
                    onNavigateToScan = { navController.navigate("scanner") }
                )
            }

            composable(
                route = "transaction_records/{docType}?initialStatus={initialStatus}",
                arguments = listOf(
                    navArgument("docType") { type = NavType.StringType },
                    navArgument("initialStatus") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val docType = backStackEntry.arguments?.getString("docType").orEmpty()
                val initialStatus = backStackEntry.arguments?.getString("initialStatus")
                    ?.takeIf(String::isNotBlank)
                val refreshToken by backStackEntry.savedStateHandle
                    .getStateFlow("refreshRecords", 0L)
                    .collectAsState()
                TransactionRecordsScreen(
                    docType = docType,
                    warehouseId = currentUserWarehouseId,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    initialStatus = initialStatus,
                    refreshToken = refreshToken,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTransaction = { id -> navController.navigate("transaction_detail/$id") },
                    onCreateTransaction = {
                        when (docType) {
                            "TUG3_4_PENERIMAAN" -> navController.navigate("tug4")
                            "TUG8_MUTASI_KELUAR" -> navController.navigate("tug8")
                            "TUG9_PEMAKAIAN" -> navController.navigate("tug9")
                            "TUG10_RETURN" -> navController.navigate("tug10")
                        }
                    }
                )
            }

            composable("transaction_detail/{transactionId}") { backStackEntry ->
                val transactionId = backStackEntry.arguments?.getString("transactionId").orEmpty()
                TransactionDetailScreen(
                    transactionId = transactionId,
                    warehouseId = currentUserWarehouseId,
                    userRole = currentUserRole,
                    userName = currentUserName,
                    onNavigateBack = { navController.popBackStack() },
                    onTransactionChanged = {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("refreshRecords", System.currentTimeMillis())
                    }
                )
            }

            // 4. Rute Akun Profil (Tab Keempat Bottom Bar)
            composable("account") {
                AccountScreen(
                    userName = currentUserName,
                    userRole = currentUserRole,
                    userWarehouse = currentUserWarehouse,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onLogout = {
                        coroutineScope.launch {
                            PushNotificationManager.unregisterCurrentDevice(context)
                            SessionStore.clear()
                            currentUserRole = ""
                            currentUserName = ""
                            currentUserWarehouseId = null
                            currentUserWarehouse = ""
                            currentUserGlobalWarehouseVisibility = false
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }

            // 5. Rute Scanner QR / Barcode Kamera Asli (CameraX + ML Kit)
            composable("scanner") {
                ScannerScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onUseItemInTug = { _ ->
                        navController.navigate("tug4")
                    }
                )
            }

            // 6. Rute Formulir TUG 4 (Penerimaan)
            composable("tug4") {
                Tug4Screen(
                    userWarehouseId = currentUserWarehouseId,
                    onNavigateBack = {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("refreshRecords", System.currentTimeMillis())
                        navController.popBackStack()
                    },
                    onNavigateToScan = { navController.navigate("scanner") }
                )
            }

            // 7b. Rute Formulir TUG 8 (Mutasi Gudang)
            composable("tug8") {
                Tug8Screen(
                    userWarehouseId = currentUserWarehouseId,
                    onNavigateBack = {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("refreshRecords", System.currentTimeMillis())
                        navController.popBackStack()
                    },
                    onNavigateToScan = { navController.navigate("scanner") }
                )
            }

            // 7c. Rute Formulir TUG 9 (Pemakaian)
            composable("tug9") {
                Tug9Screen(
                    userWarehouseId = currentUserWarehouseId,
                    onNavigateBack = {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("refreshRecords", System.currentTimeMillis())
                        navController.popBackStack()
                    },
                    onNavigateToScan = { navController.navigate("scanner") }
                )
            }

            // 7d. Rute Formulir TUG 10 (Pengembalian / Return)
            composable("tug10") {
                Tug10Screen(
                    userWarehouseId = currentUserWarehouseId,
                    onNavigateBack = {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("refreshRecords", System.currentTimeMillis())
                        navController.popBackStack()
                    },
                    onNavigateToScan = { navController.navigate("scanner") }
                )
            }

            // 8. Rute Stok Opname Fisik
            composable("opname") {
                StockOpnameScreen(
                    userRole = currentUserRole,
                    userWarehouseId = currentUserWarehouseId,
                    userWarehouseName = currentUserWarehouse,
                    userName = currentUserName,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 9. Rute Reorder Point (Rencana Pengadaan Barang)
            composable("reorder_point") {
                ReorderPointScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 10. Rute Alat Cetak QR Koli Mandiri (Multi-Dokumen)
            composable("qr_print") {
                QrPrintScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 11. Rute Monitoring Logistik (7 Kategori: Permintaan, Penerimaan, Pengembalian, Pemakaian, Transfer, Persediaan, Alker)
            composable("monitoring_logistik/{category}") { backStackEntry ->
                val category = backStackEntry.arguments?.getString("category") ?: "PERSEDIAAN"
                MonitoringLogistikScreen(
                    categoryKey = category,
                    userRole = currentUserRole,
                    userWarehouseId = currentUserWarehouseId,
                    userWarehouseName = currentUserWarehouse,
                    globalWarehouseVisibility = currentUserGlobalWarehouseVisibility,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
