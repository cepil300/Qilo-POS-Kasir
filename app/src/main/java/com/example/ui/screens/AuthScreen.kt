package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.SupabaseManager
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MintContainer
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import kotlinx.coroutines.launch

private enum class AuthTab {
    LOGIN,
    REGISTER
}

@Composable
fun AuthScreen(
    onLoginSuccess: suspend (userId: String, email: String) -> Unit,
    onRegisterSuccess: suspend (userId: String, email: String, namaToko: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(AuthTab.LOGIN) }
    var storeName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isSupabaseConfigured = remember { SupabaseManager.isConfigured() }

    fun submitAuth() {
        if (isLoading) return
        focusManager.clearFocus()
        val cleanEmail = email.trim()
        val cleanStore = storeName.trim()

        if (selectedTab == AuthTab.REGISTER && cleanStore.isBlank()) {
            errorMessage = "Nama Toko / Kedai wajib diisi."
            return
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            errorMessage = "Masukkan alamat email yang valid."
            return
        }
        if (password.length < 6) {
            errorMessage = "Password minimal 6 karakter."
            return
        }

        errorMessage = null
        isLoading = true
        statusMessage = if (selectedTab == AuthTab.LOGIN) {
            "Memverifikasi akun & menyinkronkan data toko..."
        } else {
            "Mendaftarkan akun toko baru..."
        }

        scope.launch {
            if (selectedTab == AuthTab.LOGIN) {
                val res = SupabaseManager.login(cleanEmail, password)
                res.onSuccess { uid ->
                    onLoginSuccess(uid, cleanEmail)
                }.onFailure { err ->
                    errorMessage = err.message ?: "Gagal masuk. Periksa email dan password Anda."
                }
            } else {
                val res = SupabaseManager.register(cleanEmail, password, cleanStore)
                res.onSuccess { uid ->
                    onRegisterSuccess(uid, cleanEmail, cleanStore)
                }.onFailure { err ->
                    errorMessage = err.message ?: "Gagal mendaftar toko baru."
                }
            }
            isLoading = false
            statusMessage = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("auth_screen")
    ) {
        val isCompactHeight = maxHeight < 620.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 16.dp else 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 20.dp)
            ) {
                // Bagian Atas: Logo Qilo Kasir & POS selaras dengan Splash & Beranda
                Image(
                    painter = painterResource(id = R.drawable.img_qilo_splash),
                    contentDescription = "Logo Qilo Kasir & POS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .widthIn(max = 240.dp)
                        .heightIn(max = if (isCompactHeight) 82.dp else 110.dp)
                )

                // Kartu Utama Berwarna Gradien Tema Beranda (Biru Qilo)
                AuthHeroFormCard(
                    selectedTab = selectedTab,
                    storeName = storeName,
                    onStoreNameChange = {
                        storeName = it
                        errorMessage = null
                    },
                    email = email,
                    onEmailChange = {
                        email = it
                        errorMessage = null
                    },
                    password = password,
                    onPasswordChange = {
                        password = it
                        errorMessage = null
                    },
                    showPassword = showPassword,
                    onToggleShowPassword = { showPassword = !showPassword },
                    isLoading = isLoading,
                    statusMessage = statusMessage,
                    errorMessage = errorMessage,
                    isSupabaseConfigured = isSupabaseConfigured,
                    onSubmit = ::submitAuth,
                    modifier = Modifier.fillMaxWidth()
                )

                // Tautan di Bawah Kartu: "Lupa Password ?" dan "Register"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    TextButton(
                        onClick = { showForgotPasswordDialog = true },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_forgot_password_button")
                    ) {
                        Text(
                            text = "Lupa Password ?",
                            color = EmeraldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    TextButton(
                        onClick = {
                            selectedTab = if (selectedTab == AuthTab.LOGIN) {
                                AuthTab.REGISTER
                            } else {
                                AuthTab.LOGIN
                            }
                            errorMessage = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_toggle_mode_button")
                    ) {
                        Text(
                            text = if (selectedTab == AuthTab.LOGIN) {
                                "Register"
                            } else {
                                "Sudah punya akun? Masuk"
                            },
                            color = EmeraldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotPasswordDialog = false }
        )
    }
}

@Composable
private fun AuthHeroFormCard(
    selectedTab: AuthTab,
    storeName: String,
    onStoreNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    isSupabaseConfigured: Boolean,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val heroBrush = Brush.verticalGradient(
        colors = listOf(EmeraldDeep, EmeraldPrimary)
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        disabledContainerColor = Color.White.copy(alpha = 0.85f),
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
        disabledTextColor = InkMuted,
        focusedBorderColor = Color.White,
        unfocusedBorderColor = Color.White.copy(alpha = 0.75f),
        cursorColor = EmeraldDeep,
        focusedPlaceholderColor = InkMuted,
        unfocusedPlaceholderColor = InkMuted
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        color = EmeraldPrimary,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "auth_card_header"
            ) { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (tab == AuthTab.LOGIN) "LOGIN AREA" else "DAFTAR TOKO BARU",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (tab == AuthTab.LOGIN) {
                            "Masuk untuk membuka kasir & sinkronisasi toko"
                        } else {
                            "Buat akun pemilik agar data toko aman di cloud"
                        },
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (!isSupabaseConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberWarningContainer,
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudQueue,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Konfigurasi SUPABASE_URL & SUPABASE_ANON_KEY belum diisi.",
                            color = InkDark,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            if (selectedTab == AuthTab.REGISTER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Nama Toko / Kedai",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = storeName,
                        onValueChange = onStoreNameChange,
                        enabled = !isLoading,
                        singleLine = true,
                        placeholder = { Text("Contoh: Kopi Qilo Nusantara") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = EmeraldDeep
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_store_name_input")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Email",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    enabled = !isLoading,
                    singleLine = true,
                    placeholder = { Text("owner@kedaianda.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = EmeraldDeep
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Password",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    enabled = !isLoading,
                    singleLine = true,
                    placeholder = { Text("Minimal 6 karakter") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = EmeraldDeep
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = onToggleShowPassword,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password",
                                tint = InkMuted
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmit() }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TerracottaContainer,
                    border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = TerracottaRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage,
                            color = TerracottaRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (isLoading && !statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldDeep
                        )
                        Text(
                            text = statusMessage,
                            color = EmeraldDeep,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onSubmit,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = EmeraldDeep,
                    disabledContainerColor = Color.White.copy(alpha = 0.7f),
                    disabledContentColor = EmeraldDeep.copy(alpha = 0.6f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("auth_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = EmeraldDeep
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (selectedTab == AuthTab.LOGIN) "Memproses Login..." else "Mendaftarkan Toko...",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                } else {
                    Icon(
                        imageVector = if (selectedTab == AuthTab.LOGIN) {
                            Icons.AutoMirrored.Filled.Login
                        } else {
                            Icons.Filled.PersonAdd
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedTab == AuthTab.LOGIN) "Masuk ke Kasir" else "Buat Akun & Mulai",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var resetEmail by remember { mutableStateOf(initialEmail.trim()) }
    var isSending by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        containerColor = CanvasWhite,
        title = {
            Text(
                text = "Reset Password Akun",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Masukkan email akun yang terdaftar untuk menerima tautan reset password.",
                    fontSize = 13.sp,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        feedbackError = null
                        feedbackSuccess = null
                    },
                    enabled = !isSending,
                    singleLine = true,
                    label = { Text("Email Terdaftar") },
                    placeholder = { Text("owner@kedaianda.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = BorderLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_password_email_input")
                )
                if (!feedbackError.isNullOrBlank()) {
                    Text(
                        text = feedbackError!!,
                        color = TerracottaRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (!feedbackSuccess.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MintContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = feedbackSuccess!!,
                                color = EmeraldDeep,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = resetEmail.trim()
                    if (clean.isBlank() || !clean.contains("@") || !clean.contains(".")) {
                        feedbackError = "Masukkan alamat email yang valid."
                        return@Button
                    }
                    isSending = true
                    feedbackError = null
                    feedbackSuccess = null
                    scope.launch {
                        val res = SupabaseManager.sendPasswordResetEmail(clean)
                        res.onSuccess {
                            feedbackSuccess = "Tautan reset password telah dikirim ke $clean. Periksa kotak masuk atau folder spam."
                        }.onFailure { err ->
                            feedbackError = err.message ?: "Gagal mengirim email reset password."
                        }
                        isSending = false
                    }
                },
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("forgot_password_submit_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mengirim...")
                } else {
                    Text("Kirim Tautan Reset", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending
            ) {
                Text("Tutup", color = InkMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
