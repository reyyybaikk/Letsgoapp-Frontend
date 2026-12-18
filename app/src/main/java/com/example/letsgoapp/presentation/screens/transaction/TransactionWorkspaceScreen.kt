package com.example.letsgoapp.presentation.screens.transaction

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.letsgoapp.presentation.screens.transaction.tug10_return.Tug10Screen
import com.example.letsgoapp.presentation.screens.transaction.tug4_penerimaan.Tug4Screen
import com.example.letsgoapp.presentation.screens.transaction.tug8_mutasi.Tug8Screen
import com.example.letsgoapp.presentation.screens.transaction.tug9_pemakaian.Tug9Screen
import com.example.letsgoapp.ui.theme.PlnDeepCyan
import kotlin.math.roundToInt

private enum class WorkspacePage {
    Drafts,
    Create
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionWorkspaceScreen(
    docType: String,
    warehouseId: String?,
    globalWarehouseVisibility: Boolean = false,
    refreshToken: Long,
    onNavigateBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onNavigateToScan: () -> Unit
) {
    var selectedPage by rememberSaveable(docType) {
        mutableStateOf(WorkspacePage.Drafts)
    }
    var hasOpenedCreate by rememberSaveable(docType) { mutableStateOf(false) }
    var localRefreshKey by rememberSaveable(docType) { mutableIntStateOf(0) }
    val slideProgress by animateFloatAsState(
        targetValue = if (selectedPage == WorkspacePage.Create) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "transaction-workspace-slide"
    )
    val screenTitle = when (docType) {
        "TUG3_4_PENERIMAAN" -> "Penerimaan • TUG 3/4"
        "TUG8_MUTASI_KELUAR" -> "Transfer / Mutasi • TUG 8"
        "TUG9_PEMAKAIAN" -> "Pemakaian • TUG 9"
        "TUG10_RETURN" -> "Pengembalian • TUG 10"
        else -> "Transaksi"
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(screenTitle) },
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
                TabRow(
                    selectedTabIndex = selectedPage.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = TugUiBlue
                ) {
                    Tab(
                        selected = selectedPage == WorkspacePage.Drafts,
                        onClick = { selectedPage = WorkspacePage.Drafts },
                        text = { Text("Draft & Tanda Tangan") }
                    )
                    Tab(
                        selected = selectedPage == WorkspacePage.Create,
                        onClick = {
                            hasOpenedCreate = true
                            selectedPage = WorkspacePage.Create
                        },
                        text = { Text("Buat TUG Baru") }
                    )
                }
            }
        },
        containerColor = TugPageBackground()
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clipToBounds()
        ) {
            val pageWidth = (maxWidth.value * LocalDensity.current.density).roundToInt()
            val recordsModifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .offset {
                    IntOffset((-slideProgress * pageWidth).roundToInt(), 0)
                }

            TransactionRecordsScreen(
                docType = docType,
                warehouseId = warehouseId,
                globalWarehouseVisibility = globalWarehouseVisibility,
                pendingOnly = true,
                refreshToken = refreshToken + localRefreshKey,
                onNavigateBack = onNavigateBack,
                onOpenTransaction = onOpenTransaction,
                onCreateTransaction = {
                    hasOpenedCreate = true
                    selectedPage = WorkspacePage.Create
                },
                showTopBar = false,
                modifier = recordsModifier
            )

            if (hasOpenedCreate) {
                val createModifier = Modifier
                    .fillMaxSize()
                    .offset {
                        IntOffset(((1f - slideProgress) * pageWidth).roundToInt(), 0)
                    }
                val returnToRecords = {
                    localRefreshKey++
                    selectedPage = WorkspacePage.Drafts
                }

                when (docType) {
                    "TUG3_4_PENERIMAAN" -> Tug4Screen(
                        userWarehouseId = warehouseId,
                        onNavigateBack = returnToRecords,
                        onNavigateToScan = onNavigateToScan,
                        showTopBar = false,
                        modifier = createModifier
                    )
                    "TUG8_MUTASI_KELUAR" -> Tug8Screen(
                        userWarehouseId = warehouseId,
                        onNavigateBack = returnToRecords,
                        onNavigateToScan = onNavigateToScan,
                        showTopBar = false,
                        modifier = createModifier
                    )
                    "TUG9_PEMAKAIAN" -> Tug9Screen(
                        userWarehouseId = warehouseId,
                        onNavigateBack = returnToRecords,
                        onNavigateToScan = onNavigateToScan,
                        showTopBar = false,
                        modifier = createModifier
                    )
                    "TUG10_RETURN" -> Tug10Screen(
                        userWarehouseId = warehouseId,
                        onNavigateBack = returnToRecords,
                        onNavigateToScan = onNavigateToScan,
                        showTopBar = false,
                        modifier = createModifier
                    )
                    else -> Text(
                        text = "Jenis transaksi tidak didukung.",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
}
