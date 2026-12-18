package com.example.letsgoapp.presentation.screens.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.ui.theme.*
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.data.remote.dto.OfficerTemporaryCredential
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    userName: String,
    userRole: String,
    userWarehouse: String = "Unit Layanan Banjarmasin",
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showProvisionConfirmation by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }
    var isProvisioning by remember { mutableStateOf(false) }
    var isResettingPasswords by remember { mutableStateOf(false) }
    var credentialMessage by remember { mutableStateOf<String?>(null) }
    var credentialError by remember { mutableStateOf<String?>(null) }
    var generatedCredentials by remember { mutableStateOf<List<OfficerTemporaryCredential>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil Pengguna", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDarkMode) PlnDarkSurface else PlnDeepCyan,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(PlnDeepCyan),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.take(2).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }

                    Column {
                        Text(
                            text = userName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
                        )
                        Text(
                            text = "Peran: $userRole",
                            fontSize = 12.sp,
                            color = PlnVibrantCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = userWarehouse,
                            fontSize = 11.sp,
                            color = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                        )
                    }
                }
            }

            // Tampilan / Tema Mode Gelap & Terang
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tampilan Aplikasi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlnVibrantCyan
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDarkMode) Color(0xFF334155) else PlnIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = if (isDarkMode) PlnYellow else PlnDeepCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isDarkMode) "Mode Gelap (Dark Mode)" else "Mode Terang (Light Mode)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
                                )
                                Text(
                                    text = if (isDarkMode) "Menghemat baterai & ramah di mata" else "Tampilan cerah standar PLN",
                                    fontSize = 11.sp,
                                    color = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                                )
                            }
                        }

                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { onToggleDarkMode(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PlnVibrantCyan,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1)
                            )
                        )
                    }
                }
            }

            // Information Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pengaturan & Sistem",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlnVibrantCyan
                    )
                    AccountMenuRow(
                        icon = Icons.Default.LocationOn,
                        label = "Koordinat Gudang",
                        value = "Valid",
                        isDarkMode = isDarkMode
                    )
                    AccountMenuRow(
                        icon = Icons.Default.Sync,
                        label = "Sinkronisasi Data",
                        value = "Online",
                        isDarkMode = isDarkMode
                    )
                    AccountMenuRow(
                        icon = Icons.Default.Security,
                        label = "Versi Aplikasi",
                        value = "v2.0.0 Mobile",
                        isDarkMode = isDarkMode
                    )
                }
            }

            if (userRole == "admin") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Akun Petugas Gudang",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlnVibrantCyan
                        )
                        Text(
                            "Buat akun untuk petugas aktif yang belum terhubung, atau terbitkan ulang password sementara untuk akun yang belum aktivasi. Password sementara hanya tampil sekali.",
                            fontSize = 11.sp,
                            color = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                        )
                        credentialError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { showProvisionConfirmation = true },
                            enabled = !isProvisioning && !isResettingPasswords,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isProvisioning) "Membuat akun..." else "Buat akun petugas aktif")
                        }
                        OutlinedButton(
                            onClick = { showResetConfirmation = true },
                            enabled = !isProvisioning && !isResettingPasswords,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isResettingPasswords) "Menerbitkan ulang..." else "Terbitkan ulang password belum aktivasi")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Logout Button
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = StatusRedBg, contentColor = StatusRedText),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Keluar dari Akun (Logout)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        if (showProvisionConfirmation) {
            AlertDialog(
                onDismissRequest = { if (!isProvisioning) showProvisionConfirmation = false },
                title = { Text("Buat akun petugas?") },
                text = {
                    Text(
                        "Akun yang belum terhubung akan dibuat untuk semua petugas aktif berposisi PEMERIKSA dan PIC_GUDANG. Kredensial hanya ditampilkan setelah proses berhasil. Pastikan Anda dapat menyampaikan kata sandi sementara secara pribadi."
                    )
                },
                confirmButton = {
                    Button(
                        enabled = !isProvisioning,
                        onClick = {
                            showProvisionConfirmation = false
                            isProvisioning = true
                            credentialError = null
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.apiService.provisionWarehouseOfficerAccounts()
                                    val body = response.body()
                                    if (response.isSuccessful && body?.success == true) {
                                        credentialMessage = body.message
                                        generatedCredentials = body.accounts
                                    } else {
                                        credentialError = body?.message
                                            ?: "Akun belum dapat dibuat. Pastikan migrasi akun petugas sudah diterapkan."
                                    }
                                } catch (error: Exception) {
                                    credentialError = ApiErrorMessage.fromThrowable(
                                        error,
                                        "Akun belum dapat dibuat. Periksa koneksi lalu coba lagi."
                                    )
                                } finally {
                                    isProvisioning = false
                                }
                            }
                        }
                    ) { Text("Lanjutkan") }
                },
                dismissButton = {
                    TextButton(onClick = { showProvisionConfirmation = false }, enabled = !isProvisioning) {
                        Text("Batal")
                    }
                }
            )
        }

        if (showResetConfirmation) {
            AlertDialog(
                onDismissRequest = { if (!isResettingPasswords) showResetConfirmation = false },
                title = { Text("Terbitkan ulang password sementara?") },
                text = {
                    Text(
                        "Password akan direset hanya untuk akun petugas yang belum mengganti password saat login pertama. Password akun yang sudah diaktifkan tidak berubah. Kredensial baru ditampilkan satu kali."
                    )
                },
                confirmButton = {
                    Button(
                        enabled = !isResettingPasswords,
                        onClick = {
                            showResetConfirmation = false
                            isResettingPasswords = true
                            credentialError = null
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.apiService.resetPendingWarehouseOfficerPasswords()
                                    val body = response.body()
                                    if (response.isSuccessful && body?.success == true) {
                                        credentialMessage = body.message
                                        generatedCredentials = body.accounts
                                    } else {
                                        credentialError = body?.message
                                            ?: "Password sementara belum dapat diterbitkan ulang."
                                    }
                                } catch (error: Exception) {
                                    credentialError = ApiErrorMessage.fromThrowable(
                                        error,
                                        "Password sementara belum dapat diterbitkan ulang."
                                    )
                                } finally {
                                    isResettingPasswords = false
                                }
                            }
                        }
                    ) { Text("Terbitkan ulang") }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirmation = false }, enabled = !isResettingPasswords) {
                        Text("Batal")
                    }
                }
            )
        }

        generatedCredentials?.let { accounts ->
            AlertDialog(
                onDismissRequest = {
                    generatedCredentials = null
                    credentialMessage = null
                },
                title = { Text("Kredensial sementara") },
                text = {
                    Column(
                        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(credentialMessage.orEmpty(), fontSize = 12.sp)
                        if (accounts.isEmpty()) {
                            Text("Tidak ada kredensial baru untuk ditampilkan.", fontSize = 12.sp)
                        } else {
                            Text(
                                "Simpan atau salin sekarang. Kata sandi tidak dapat ditampilkan kembali setelah layar ini ditutup.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            accounts.forEach { account ->
                                Text(
                                    "${account.fullName} • ${account.role}\nUsername: ${account.username}\nPassword sementara: ${account.temporaryPassword}",
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (accounts.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = accounts.joinToString("\n") {
                                    "${it.fullName}\t${it.role}\t${it.username}\t${it.temporaryPassword}"
                                }
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kredensial petugas", text))
                            }
                        ) { Text("Salin semua") }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            generatedCredentials = null
                            credentialMessage = null
                        }
                    ) { Text("Tutup dan hapus dari layar") }
                }
            )
        }
    }
}

@Composable
fun AccountMenuRow(icon: ImageVector, label: String, value: String, isDarkMode: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 12.sp, color = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark)
        }
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PlnVibrantCyan)
    }
}
