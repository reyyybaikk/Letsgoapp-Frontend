package com.example.letsgoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.letsgoapp.presentation.screens.transaction.TransactionServicesScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionRecordsScreen
import com.example.letsgoapp.presentation.screens.transaction.TransactionDetailScreen
import com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan.Tug4Screen
import com.example.letsgoapp.presentation.screens.transaction.tug5_permintaan.Tug5Screen
import com.example.letsgoapp.presentation.screens.transaction.tug8_mutasi.Tug8Screen
import com.example.letsgoapp.presentation.screens.transaction.tug9_pemakaian.Tug9Screen
import com.example.letsgoapp.presentation.screens.transaction.tug10_return.Tug10Screen
import com.example.letsgoapp.presentation.screens.monitoring.MonitoringLogistikScreen
import com.example.letsgoapp.ui.theme.LetsGoAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkMode by rememberSaveable { mutableStateOf(false) }

            LetsGoAppTheme(darkTheme = isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { isDarkMode = it }
                    )
                }
            }
        }
    }
}

@Composable
fun AppNavigation(
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()
    var currentUserName by remember { mutableStateOf("") }
    var currentUserRole by remember { mutableStateOf("") }
    var currentUserWarehouseId by remember { mutableStateOf<String?>(null) }
    var currentUserWarehouse by remember { mutableStateOf("") }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "login"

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
            startDestination = "login",
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 1. Rute Login
            composable("login") {
                LoginScreen(
                    onLoginSuccess = { roleKey, fullName, warehouseId, warehouseName ->
                        currentUserRole = roleKey
                        currentUserName = fullName
                        currentUserWarehouseId = warehouseId
                        currentUserWarehouse = warehouseName
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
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
                    onNavigateToScan = { navController.navigate("scanner") },
                    onNavigateToTug4 = { navController.navigate("tug4") },
                    onNavigateToTug5 = { navController.navigate("tug5") },
                    onNavigateToTug8 = { navController.navigate("tug8") },
                    onNavigateToTug9 = { navController.navigate("tug9") },
                    onNavigateToTug10 = { navController.navigate("tug10") },
                    onNavigateToOpname = { navController.navigate("opname") },
                    onNavigateToReorderPoint = { navController.navigate("reorder_point") },
                    onNavigateToQrPrint = { navController.navigate("qr_print") },
                    onNavigateToTransactionList = { navController.navigate("transaction_list") },
                    onNavigateToTransactions = { navController.navigate("transaction_services") },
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
                    onNavigateToTug4 = { navController.navigate("tug4") },
                    onNavigateToTug5 = { navController.navigate("tug5") }
                )
            }

            composable("transaction_services") {
                TransactionServicesScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onSelectTug = { docType -> navController.navigate("transaction_records/$docType") }
                )
            }

            composable(
                route = "transaction_records/{docType}",
                arguments = listOf(navArgument("docType") { type = NavType.StringType })
            ) { backStackEntry ->
                val docType = backStackEntry.arguments?.getString("docType").orEmpty()
                val refreshToken by backStackEntry.savedStateHandle
                    .getStateFlow("refreshRecords", 0L)
                    .collectAsState()
                TransactionRecordsScreen(
                    docType = docType,
                    warehouseId = currentUserWarehouseId,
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
                        com.example.letsgoapp.core.network.ApiClient.setAccessToken(null)
                        currentUserRole = ""
                        currentUserName = ""
                        currentUserWarehouseId = null
                        currentUserWarehouse = ""
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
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

            // 7. Rute Formulir TUG 5 (Permintaan)
            composable("tug5") {
                Tug5Screen(
                    userName = currentUserName,
                    onNavigateBack = { navController.popBackStack() }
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
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
