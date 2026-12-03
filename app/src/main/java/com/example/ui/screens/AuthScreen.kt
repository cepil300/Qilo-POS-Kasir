package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.AuthResultData
import com.example.data.remote.PasswordRecoveryState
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
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import kotlinx.coroutines.launch

private enum class AuthTab {
    LOGIN,
    REGISTER
}

private const val SHOW_SKIP_LOGIN_BUTTON = false

@Composable
fun AuthScreen(
    onLoginSuccess: suspend (userId: String, email: String, username: String) -> Unit,
    onRegisterSuccess: suspend (userId: String, email: String, namaToko: String, username: String) -> Unit,
    onSkipLogin: suspend () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(AuthTab.LOGIN) }
    var loginIdentifier by rememberSaveable { mutableStateOf("") }
    var storeName by rememberSaveable { mutableStateOf("") }
    var registerUsername by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isSkipping by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val isSupabaseConfigured = remember { SupabaseManager.isConfigured() }

    fun submitAuth() {
        if (isLoading) return
        focusManager.clearFocus()
        val cleanIdentifier = loginIdentifier.trim()
        val cleanEmail = email.trim()
        val cleanStore = storeName.trim()
        val cleanUsername = registerUsername.trim().lowercase()

        if (selectedTab == AuthTab.LOGIN) {
            if (cleanIdentifier.isBlank()) {
                errorMessage = "Username atau email wajib diisi."
                return
            }
            if (cleanIdentifier.contains("@") && !cleanIdentifier.contains(".")) {
                errorMessage = "Masukkan alamat email yang valid."
                return
            }
        } else {
            if (cleanStore.isBlank()) {
                errorMessage = "Nama Toko / Kedai wajib diisi."
                return
            }
            if (!cleanUsername.matches(Regex("^[a-z0-9._-]{3,30}$"))) {
                errorMessage = "Username minimal 3 karakter (huruf, angka, titik, _ atau -, tanpa spasi)."
                return
            }
            if (cleanEmail.isNotBlank() && (!cleanEmail.contains("@") || !cleanEmail.contains("."))) {
                errorMessage = "Masukkan alamat email yang valid atau kosongkan."
                return
            }
        }
        if (password.length < 6) {
            errorMessage = "Password minimal 6 karakter."
            return
        }

        val resolvedRegisterEmail = if (selectedTab == AuthTab.REGISTER && cleanEmail.isBlank()) {
            "${cleanUsername}@qilopos.app"
        } else {
            cleanEmail
        }

        errorMessage = null
        infoMessage = null
        isLoading = true
        statusMessage = if (selectedTab == AuthTab.LOGIN) {
            "Memverifikasi akun & menyinkronkan data toko..."
        } else {
            "Mendaftarkan akun toko baru..."
        }

        scope.launch {
            if (selectedTab == AuthTab.LOGIN) {
                val res = SupabaseManager.login(
                    identifier = cleanIdentifier,
                    password = password,
                    context = context
                )
                res.onSuccess { authData ->
                    if (!authData.hasActiveSession) {
                        errorMessage = "Sesi login belum aktif. Periksa konfirmasi email lalu coba masuk kembali."
                    } else {
                        onLoginSuccess(authData.userId, authData.email, authData.username)
                    }
                }.onFailure { err ->
                    errorMessage = err.message ?: "Gagal masuk. Periksa username/email dan password Anda."
                }
            } else {
                val res = SupabaseManager.register(
                    email = resolvedRegisterEmail,
                    password = password,
                    namaToko = cleanStore,
                    username = cleanUsername,
                    context = context
                )
                res.onSuccess { authData ->
                    if (!authData.hasActiveSession) {
                        selectedTab = AuthTab.LOGIN
                        loginIdentifier = authData.email.ifBlank { cleanUsername }
                        password = ""
                        infoMessage = "Pendaftaran berhasil! Verifikasi email '${authData.email}' terlebih dahulu sebelum masuk."
                    } else {
                        onRegisterSuccess(authData.userId, authData.email, cleanStore, authData.username)
                    }
                }.onFailure { err ->
                    errorMessage = err.message ?: "Gagal mendaftar toko baru."
                }
            }
            isLoading = false
            statusMessage = null
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(selectedTab) {
        scrollState.scrollTo(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("auth_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            val isRegister = selectedTab == AuthTab.REGISTER
            val isCompactHeight = maxHeight < 640.dp
            val verticalPad = if (isRegister || isCompactHeight) 12.dp else 20.dp
            val minContentHeight = (maxHeight - (verticalPad * 2)).coerceAtLeast(0.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = if (isRegister) 20.dp else 24.dp,
                        vertical = verticalPad
                    )
                    .heightIn(min = minContentHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        if (isRegister) {
                            if (isCompactHeight) 8.dp else 12.dp
                        } else {
                            if (isCompactHeight) 14.dp else 18.dp
                        }
                    )
                ) {
                    // Bagian Atas: Logo Qilo Kasir & POS menyesuaikan mode agar muat di layar HP
                    Image(
                        painter = painterResource(id = R.drawable.img_qilo_splash),
                        contentDescription = "Logo Qilo Kasir & POS",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(if (isRegister) 0.50f else 0.68f)
                            .widthIn(max = if (isRegister) 176.dp else 240.dp)
                            .height(
                                when {
                                    isRegister && isCompactHeight -> 44.dp
                                    isRegister -> 56.dp
                                    isCompactHeight -> 78.dp
                                    else -> 104.dp
                                }
                            )
                    )

                    // Kartu Utama Minimalis (Login & Register)
                    AuthHeroFormCard(
                        selectedTab = selectedTab,
                        loginIdentifier = loginIdentifier,
                        onLoginIdentifierChange = {
                            loginIdentifier = it
                            errorMessage = null
                        },
                        storeName = storeName,
                        onStoreNameChange = {
                            storeName = it
                            errorMessage = null
                        },
                        username = registerUsername,
                        onUsernameChange = { input ->
                            registerUsername = input.filter { !it.isWhitespace() }.lowercase()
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
                        infoMessage = infoMessage,
                        errorMessage = errorMessage,
                        isSupabaseConfigured = isSupabaseConfigured,
                        onSubmit = ::submitAuth,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Tautan di Bawah Kartu: "Lupa Password ?" (khusus Login) dan tombol pindah mode
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (selectedTab == AuthTab.LOGIN) {
                            TextButton(
                                onClick = { showForgotPasswordDialog = true },
                                enabled = !isLoading && !isSkipping,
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
                        }

                        TextButton(
                            onClick = {
                                selectedTab = if (selectedTab == AuthTab.LOGIN) {
                                    AuthTab.REGISTER
                                } else {
                                    AuthTab.LOGIN
                                }
                                errorMessage = null
                                infoMessage = null
                            },
                            enabled = !isLoading && !isSkipping,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auth_toggle_mode_button")
                        ) {
                            if (selectedTab == AuthTab.LOGIN) {
                                Text(
                                    text = "Register",
                                    color = EmeraldPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = InkMuted, fontWeight = FontWeight.Medium)) {
                                            append("Sudah punya akun? ")
                                        }
                                        withStyle(SpanStyle(color = EmeraldPrimary, fontWeight = FontWeight.Bold)) {
                                            append("Masuk")
                                        }
                                    },
                                    fontSize = 15.sp
                                )
                            }
                        }

                        if (SHOW_SKIP_LOGIN_BUTTON) {
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = {
                                    if (!isLoading && !isSkipping) {
                                        isSkipping = true
                                        scope.launch {
                                            try {
                                                onSkipLogin()
                                            } finally {
                                                isSkipping = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isLoading && !isSkipping,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = InkDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_skip_login_button")
                            ) {
                                Text(
                                    text = if (isSkipping) "Memasuki Aplikasi..." else "Skip Login (Sementara)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = "Masuk sementara dengan admin (PIN: 000000) & kasir Test (PIN: 000000)",
                                fontSize = 11.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, start = 8.dp, end = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForgotPasswordDialog && selectedTab == AuthTab.LOGIN) {
        ForgotPasswordDialog(
            initialIdentifier = loginIdentifier,
            onDismiss = { showForgotPasswordDialog = false }
        )
    }
}

@Composable
private fun AuthHeroFormCard(
    selectedTab: AuthTab,
    loginIdentifier: String,
    onLoginIdentifierChange: (String) -> Unit,
    storeName: String,
    onStoreNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    isLoading: Boolean,
    statusMessage: String?,
    infoMessage: String?,
    errorMessage: String?,
    isSupabaseConfigured: Boolean,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    val isRegister = selectedTab == AuthTab.REGISTER

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = SubtleGrayBg,
        disabledContainerColor = SubtleGrayBg,
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
        disabledTextColor = InkMuted,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = BorderLight,
        focusedLabelColor = EmeraldPrimary,
        unfocusedLabelColor = InkMuted,
        cursorColor = EmeraldPrimary,
        focusedPlaceholderColor = InkMuted,
        unfocusedPlaceholderColor = InkMuted
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isRegister) 16.dp else 20.dp,
                    vertical = if (isRegister) 14.dp else 22.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isRegister) 10.dp else 14.dp)
        ) {
            if (isRegister) {
                Text(
                    text = "Register",
                    color = InkDark,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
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

            if (isRegister) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = onStoreNameChange,
                    enabled = !isLoading,
                    singleLine = true,
                    label = { Text("Nama Toko / Kedai") },
                    placeholder = { Text("Contoh: Kopi Qilo Nusantara") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = EmeraldPrimary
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

                OutlinedTextField(
                    value = username,
                    onValueChange = onUsernameChange,
                    enabled = !isLoading,
                    singleLine = true,
                    label = { Text("Username") },
                    placeholder = { Text("Contoh: kopiqilo") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AlternateEmail,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_username_input")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    enabled = !isLoading,
                    singleLine = true,
                    label = { Text("Email (Opsional)") },
                    placeholder = {
                        val fallbackPreview = if (username.isNotBlank()) "${username}@qilopos.app" else "owner@kedaianda.com"
                        Text(fallbackPreview)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = EmeraldPrimary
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

                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    enabled = !isLoading,
                    singleLine = true,
                    label = { Text("Password") },
                    placeholder = { Text("Minimal 6 karakter") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = EmeraldPrimary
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
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Username / Email",
                        color = InkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = onLoginIdentifierChange,
                        enabled = !isLoading,
                        singleLine = true,
                        placeholder = { Text("Username") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = EmeraldPrimary
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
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
                        color = InkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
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
                                tint = EmeraldPrimary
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

            val visibleStatusBanner = when {
                isLoading && !statusMessage.isNullOrBlank() -> statusMessage
                !isLoading && !infoMessage.isNullOrBlank() -> infoMessage
                else -> null
            }
            if (!visibleStatusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = visibleStatusBanner,
                        color = EmeraldDeep,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Button(
                onClick = onSubmit,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.55f),
                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("auth_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (selectedTab == AuthTab.LOGIN) "Memproses Login..." else "Mendaftarkan Toko...",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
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
                        text = if (selectedTab == AuthTab.LOGIN) "Masuk" else "Buat Akun",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialIdentifier: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var resetIdentifier by remember { mutableStateOf(initialIdentifier.trim()) }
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
                    text = "Masukkan username atau email akun yang terdaftar untuk menerima tautan reset password.",
                    fontSize = 13.sp,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = resetIdentifier,
                    onValueChange = {
                        resetIdentifier = it
                        feedbackError = null
                        feedbackSuccess = null
                    },
                    enabled = !isSending,
                    singleLine = true,
                    label = { Text("Username / Email Terdaftar") },
                    placeholder = { Text("Username") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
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
                    val clean = resetIdentifier.trim()
                    if (clean.isBlank() || (clean.contains("@") && !clean.contains("."))) {
                        feedbackError = "Masukkan username atau alamat email yang valid."
                        return@Button
                    }
                    isSending = true
                    feedbackError = null
                    feedbackSuccess = null
                    scope.launch {
                        val res = SupabaseManager.sendPasswordResetEmail(clean, context)
                        res.onSuccess { sentToEmail ->
                            feedbackSuccess = "Tautan reset password telah dikirim ke $sentToEmail. Periksa kotak masuk atau folder spam."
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

@Composable
fun ResetNewPasswordDialog(
    recoveryState: PasswordRecoveryState,
    onSubmitNewPassword: (newPassword: String, onError: (String) -> Unit) -> Unit,
    onBackToLogin: () -> Unit,
    onDismiss: () -> Unit = onBackToLogin
) {
    val focusManager = LocalFocusManager.current

    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showNewPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassword by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = SubtleGrayBg,
        disabledContainerColor = SubtleGrayBg,
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = BorderLight,
        cursorColor = EmeraldPrimary
    )

    fun submitNewPassword() {
        if (isSaving || recoveryState.isVerifyingLink) return
        focusManager.clearFocus()
        if (newPassword.length < 6) {
            errorMessage = "Password baru minimal 6 karakter."
            return
        }
        if (newPassword != confirmPassword) {
            errorMessage = "Konfirmasi password baru tidak cocok."
            return
        }
        errorMessage = null
        isSaving = true
        onSubmitNewPassword(newPassword) { errMsg ->
            isSaving = false
            errorMessage = errMsg
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!recoveryState.isVerifyingLink && !isSaving) {
                onDismiss()
            }
        },
        containerColor = CanvasWhite,
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MintContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.LockReset,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Buat Password Baru",
                fontWeight = FontWeight.Bold,
                color = InkDark,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    recoveryState.isVerifyingLink -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = EmeraldPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Memverifikasi tautan reset password...",
                                fontSize = 13.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    !recoveryState.isSessionReady -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TerracottaContainer,
                            border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = TerracottaRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = recoveryState.errorMessage
                                        ?: "Tautan reset password tidak valid atau sudah kedaluwarsa. Silakan minta tautan baru.",
                                    color = TerracottaRed,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Masukkan password baru Anda (minimal 6 karakter) untuk mengamankan akun Qilo.",
                            fontSize = 13.sp,
                            color = InkMuted,
                            lineHeight = 18.sp
                        )

                        if (recoveryState.email.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MintContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Akun: ${recoveryState.email}",
                                    color = EmeraldDeep,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                errorMessage = null
                            },
                            enabled = !isSaving,
                            singleLine = true,
                            label = { Text("Password Baru") },
                            placeholder = { Text("Minimal 6 karakter") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showNewPassword = !showNewPassword },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reset_new_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (showNewPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showNewPassword) "Sembunyikan password" else "Tampilkan password",
                                        tint = InkMuted
                                    )
                                }
                            },
                            visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_new_password_input")
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMessage = null
                            },
                            enabled = !isSaving,
                            singleLine = true,
                            isError = confirmPassword.isNotEmpty() && confirmPassword != newPassword,
                            supportingText = if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) {
                                { Text("Konfirmasi password tidak cocok.") }
                            } else null,
                            label = { Text("Konfirmasi Password Baru") },
                            placeholder = { Text("Ulangi password baru") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showConfirmPassword = !showConfirmPassword },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reset_confirm_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showConfirmPassword) "Sembunyikan konfirmasi password" else "Tampilkan konfirmasi password",
                                        tint = InkMuted
                                    )
                                }
                            },
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitNewPassword() }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_confirm_password_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TerracottaContainer,
                                border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = TerracottaRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                recoveryState.isVerifyingLink -> Unit
                !recoveryState.isSessionReady -> {
                    Button(
                        onClick = onBackToLogin,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_back_to_login_button")
                    ) {
                        Text("Kembali ke Login", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = ::submitNewPassword,
                        enabled = !isSaving && newPassword.length >= 6 && confirmPassword == newPassword,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_save_password_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Menyimpan...")
                        } else {
                            Text("Simpan Password Baru", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!recoveryState.isVerifyingLink && recoveryState.isSessionReady) {
                TextButton(
                    onClick = onBackToLogin,
                    enabled = !isSaving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_back_to_login_button")
                ) {
                    Text(
                        text = "Kembali ke Login",
                        color = InkMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}

