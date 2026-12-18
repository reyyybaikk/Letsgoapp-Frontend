package com.example.letsgoapp.presentation.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.letsgoapp.R
import com.example.letsgoapp.core.network.ApiClient
import com.example.letsgoapp.core.network.ApiErrorMessage
import com.example.letsgoapp.core.session.SessionStore
import com.example.letsgoapp.data.remote.dto.LoginRequest
import com.example.letsgoapp.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: (
        roleKey: String,
        fullName: String,
        warehouseId: String?,
        warehouseName: String,
        globalWarehouseVisibility: Boolean
    ) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val isDarkMode = LocalIsDarkMode.current

    val doLogin = {
        if (username.isBlank() || password.isBlank()) {
            errorMessage = "Username dan Kata Sandi wajib diisi"
        } else {
            isLoading = true
            errorMessage = null
            SessionStore.clear()
            coroutineScope.launch {
                try {
                    val res = ApiClient.apiService.login(LoginRequest(username.trim(), password))
                    if (res.isSuccessful && res.body()?.success == true) {
                        val response = res.body()
                        val token = response?.token
                        val user = response?.user
                        if (token.isNullOrBlank() || user == null || user.role.isBlank()) {
                            errorMessage = "Respons login server tidak lengkap."
                        } else {
                            SessionStore.saveSession(
                                token = token,
                                session = SessionStore.UserSession(
                                    role = user.role,
                                    fullName = user.fullName,
                                    warehouseId = user.warehouse?.id,
                                    warehouseName = user.warehouse?.name
                                        ?.takeIf(String::isNotBlank)
                                        ?: "Semua Unit",
                                    globalWarehouseVisibility = user.globalWarehouseVisibility
                                )
                            )
                            onLoginSuccess(
                                user.role,
                                user.fullName,
                                user.warehouse?.id,
                                user.warehouse?.name ?: "Semua Unit",
                                user.globalWarehouseVisibility
                            )
                        }
                    } else {
                        errorMessage = res.body()?.message?.takeIf(String::isNotBlank)
                            ?: ApiErrorMessage.fromHttpResponse(
                                res.code(),
                                res.errorBody()?.string(),
                                "Gagal masuk, periksa Username dan Sandi Anda"
                            )
                    }
                } catch (e: Exception) {
                    errorMessage = ApiErrorMessage.fromThrowable(
                        e,
                        "Gagal masuk. Periksa koneksi lalu coba lagi."
                    )
                } finally {
                    isLoading = false
                }
            }
        }
    }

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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // ── 1. TOP BAR LOGO: DANANTARA (KIRI) & PLN SERVICES (KANAN) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Logo Danantara Indonesia (Kiri Atas)
                    Surface(
                        modifier = Modifier
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp)),
                        color = Color.White
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.danantara_logo),
                            contentDescription = "Logo Danantara Indonesia",
                            modifier = Modifier
                                .height(40.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    // Logo PLN Services (Kanan Atas)
                    Surface(
                        modifier = Modifier
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp)),
                        color = Color.White
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.pln_services_logo),
                            contentDescription = "Logo PLN Services",
                            modifier = Modifier
                                .height(40.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // ── 2. HERO BRANDING SECTION ──
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "LETS GO",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "Logistics Enterprise Tracking System",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDarkMode) PlnDarkCard else PlnIceBlue
                    ) {
                        Text(
                            text = "PT PLN Services Kalimantan 2",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // ── 3. CARD FORM LOGIN ELEGAN ──
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(18.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "Masuk ke Sistem",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) PlnDarkTextPrimary else PlnTextDark
                            )
                            Text(
                                text = "Gunakan username dan kata sandi Anda",
                                fontSize = 12.sp,
                                color = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                            )
                        }

                        // Username Field
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                errorMessage = null
                            },
                            label = { Text("Username", fontSize = 12.sp) },
                            placeholder = { Text("Contoh: admin, akbar.kurnia.octavianto", fontSize = 11.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = if (isDarkMode) PlnDarkBorder else PlnGrayBorder
                            )
                        )

                        // Password Field
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                errorMessage = null
                            },
                            label = { Text("Kata Sandi", fontSize = 12.sp) },
                            placeholder = { Text("Masukkan kata sandi", fontSize = 11.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    doLogin()
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PlnVibrantCyan,
                                unfocusedBorderColor = if (isDarkMode) PlnDarkBorder else PlnGrayBorder
                            )
                        )

                        // Info Hak Akses / Role Terintegrasi
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDarkMode) PlnDarkCard else PlnIceBlue,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Role dan unit layanan kerja otomatis terdeteksi saat login.",
                                    fontSize = 11.sp,
                                    color = if (isDarkMode) PlnDarkTextPrimary else PlnDeepCyan,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Pesan Error (jika ada)
                        errorMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusRedBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = StatusRedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = msg,
                                        color = StatusRedText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tombol Masuk dengan Desain Modern
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                doLogin()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkMode) PlnVibrantCyan else PlnDeepCyan
                            ),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "Memverifikasi...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            } else {
                                Text(
                                    "Masuk ke Aplikasi  ➔",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── 4. FOOTER APLIKASI RESMI ──
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "PT PLN Services Kalimantan 2",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) PlnDarkTextMuted else PlnTextMuted
                    )
                    Text(
                        text = "Versi 2.0.0 Native Edition • Sistem Logistik Terintegrasi",
                        fontSize = 10.sp,
                        color = if (isDarkMode) PlnDarkBorder else Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
