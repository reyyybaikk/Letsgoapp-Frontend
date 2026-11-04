package com.example.letsgoapp.presentation.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.data.remote.dto.ChangePasswordRequest
import com.example.letsgoapp.data.remote.dto.LoginRequest
import com.example.letsgoapp.data.remote.dto.UserDto
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: (roleKey: String, fullName: String, warehouseId: String?, warehouseName: String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingUser by remember { mutableStateOf<UserDto?>(null) }
    var temporaryPassword by remember { mutableStateOf<String?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var passwordChangeError by remember { mutableStateOf<String?>(null) }
    var isChangingPassword by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. BRAND HEADER SECTION
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 28.dp, bottom = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(PlnDeepCyan),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "⚡", fontSize = 36.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "LETS GO",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = PlnDeepCyan,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Sistem Monitoring Logistik • UPKAL 2",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 2. FORM SECTION (HANYA USERNAME & PASSWORD)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Username Field
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username / NIK", fontSize = 12.sp) },
                        placeholder = { Text("Contoh: admin, pic_bjm, yantek_bjm", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = PlnDeepCyan) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PlnVibrantCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Kata Sandi", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = PlnDeepCyan) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = PlnTextMuted
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PlnVibrantCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    // Role Detection Note Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PlnIceBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("🔐", fontSize = 14.sp)
                            Text(
                                text = "Hak akses & unit penugasan otomatis terdeteksi dari akun terdaftar.",
                                fontSize = 11.sp,
                                color = PlnDeepCyan,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Error Message (jika ada)
                    errorMessage?.let { msg ->
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Tombol Masuk
                    Button(
                        onClick = {
                            if (username.isBlank() || password.isBlank()) {
                                errorMessage = "Username dan Kata Sandi wajib diisi"
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            ApiClient.setAccessToken(null)
                            coroutineScope.launch {
                                try {
                                    val res = ApiClient.apiService.login(LoginRequest(username.trim(), password))
                                    if (res.isSuccessful && res.body()?.success == true) {
                                        val response = res.body()
                                        val token = response?.token
                                        val user = response?.user
                                        if (token.isNullOrBlank() || user == null || user.role.isBlank()) {
                                            errorMessage = "Respons login server tidak lengkap."
                                        } else if (response?.mustChangePassword == true) {
                                            ApiClient.setAccessToken(token)
                                            pendingUser = user
                                            temporaryPassword = password
                                            passwordChangeError = null
                                        } else {
                                            ApiClient.setAccessToken(token)
                                            onLoginSuccess(user.role, user.fullName, user.warehouse?.id, user.warehouse?.name ?: "Semua Unit")
                                        }
                                    } else {
                                        errorMessage = res.body()?.message ?: "Gagal masuk, periksa Username dan Sandi Anda"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = "Koneksi ke server gagal: ${e.localizedMessage ?: "Cek server backend"}"
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlnDeepCyan),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Masuk ke Sistem ➔", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 3. FOOTER
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text(
                        text = "PT PLN (Persero) Unit Pelaksana Kalimantan 2",
                        fontSize = 10.sp,
                        color = PlnTextMuted
                    )
                }
            }
        }

        pendingUser?.let { user ->
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Buat kata sandi baru") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Kata sandi sementara hanya untuk aktivasi. Buat kata sandi baru minimal 12 karakter untuk melanjutkan.",
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it.take(256) },
                            label = { Text("Kata sandi baru") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            enabled = !isChangingPassword,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmNewPassword,
                            onValueChange = { confirmNewPassword = it.take(256) },
                            label = { Text("Ulangi kata sandi baru") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            enabled = !isChangingPassword,
                            modifier = Modifier.fillMaxWidth()
                        )
                        passwordChangeError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isChangingPassword && newPassword.length >= 12 &&
                            newPassword == confirmNewPassword,
                        onClick = {
                            val temporary = temporaryPassword
                            if (temporary.isNullOrBlank()) {
                                passwordChangeError = "Sesi aktivasi berakhir. Silakan login kembali."
                                return@Button
                            }
                            isChangingPassword = true
                            passwordChangeError = null
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.apiService.changePassword(
                                        ChangePasswordRequest(temporary, newPassword)
                                    )
                                    val freshToken = response.body()?.token
                                    if (response.isSuccessful && response.body()?.success == true &&
                                        !freshToken.isNullOrBlank()
                                    ) {
                                        ApiClient.setAccessToken(freshToken)
                                        pendingUser = null
                                        temporaryPassword = null
                                        password = ""
                                        newPassword = ""
                                        confirmNewPassword = ""
                                        onLoginSuccess(
                                            user.role,
                                            user.fullName,
                                            user.warehouse?.id,
                                            user.warehouse?.name ?: "Semua Unit"
                                        )
                                    } else {
                                        passwordChangeError = response.body()?.message
                                            ?: "Kata sandi belum dapat diperbarui. Silakan coba kembali."
                                    }
                                } catch (error: Exception) {
                                    passwordChangeError = error.localizedMessage
                                        ?: "Koneksi ke server gagal."
                                } finally {
                                    isChangingPassword = false
                                }
                            }
                        }
                    ) {
                        Text(if (isChangingPassword) "Menyimpan..." else "Simpan dan lanjutkan")
                    }
                }
            )
        }
    }
}
