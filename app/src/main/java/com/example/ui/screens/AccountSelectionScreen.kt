package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloBoundedWidth
import com.example.ui.components.qiloDialogBounds
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.BiometricAuthHelper
import com.example.util.BiometricAvailability
import com.example.util.findFragmentActivity
import com.example.util.rememberCachedResourcePainter
import kotlinx.coroutines.launch

private const val SHOW_SKIP_LOGIN_BUTTON = false

private enum class AccountLoginModal {
    CREATE_OWNER_PIN,
    OWNER_LOGIN,
    FORGOT_OWNER_PIN,
    KARYAWAN_LOGIN
}

@Composable
fun AccountSelectionScreen(
    pengaturan: PengaturanToko,
    activeKaryawanList: List<Karyawan>,
    onCreateOwnerPin: suspend (pin: String, namaToko: String, securityQuestion: String, securityAnswer: String) -> Boolean,
    onVerifyOwnerPin: suspend (String) -> Boolean,
    onVerifySecurityAnswer: suspend (String) -> Boolean,
    onResetOwnerPinWithAnswer: suspend (answer: String, newPin: String) -> Boolean,
    onLoginOwnerBiometric: suspend () -> Boolean,
    onVerifyKaryawanPin: suspend (Karyawan, String) -> Boolean,
    onSkipLogin: suspend () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasOwnerPin = pengaturan.hasOwnerPin()
    val ownerPinLength = pengaturan.ownerPin.length.coerceIn(5, 6)
    val biometricAvailability = remember(context) {
        BiometricAuthHelper.checkAvailability(context)
    }

    var activeModal by rememberSaveable { mutableStateOf<AccountLoginModal?>(null) }
    var isSkippingLogin by rememberSaveable { mutableStateOf(false) }

    val backdropGlowInner = MintContainer.copy(alpha = 0.55f)
    val backdropGlowOuter = EmeraldPrimary.copy(alpha = 0.06f)
    val backdropBase = SubtleGrayBg

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBase)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(backdropGlowInner, Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.2f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(backdropGlowOuter, Color.Transparent),
                        center = Offset(size.width * 0.8f, size.height * 0.85f),
                        radius = size.maxDimension * 0.5f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("account_selection_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
            val safeMaxHeight = maxHeight.coerceAtLeast(1.dp)
            val isTabletOrWide = safeMaxWidth >= 560.dp
            val isShortHeight = safeMaxHeight < 560.dp
            val isCompactHeight = safeMaxHeight < 640.dp || isTabletOrWide
            val storeDisplayName = pengaturan.namaToko.ifBlank { "Qilo POS" }

            if (isTabletOrWide) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 24.dp,
                            vertical = if (isShortHeight) 8.dp else 16.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isShortHeight) 8.dp else 14.dp)
                ) {
                    Image(
                        painter = rememberCachedResourcePainter(resId = R.drawable.img_qilo_splash),
                        contentDescription = "Logo Qilo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = if (isShortHeight) 200.dp else 250.dp)
                            .height(if (isShortHeight) 60.dp else 80.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CanvasWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .widthIn(max = 568.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = if (isShortHeight) 14.dp else 20.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isShortHeight) 10.dp else 14.dp)
                        ) {

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pilih Akun",
                                    fontSize = if (isShortHeight) 19.sp else 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    textAlign = TextAlign.Center
                                )
                                if (hasOwnerPin) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MintContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Storefront,
                                                contentDescription = null,
                                                tint = EmeraldDeep,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = storeDisplayName,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldDeep,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Buat PIN Pemilik terlebih dahulu untuk memulai",
                                        fontSize = 13.sp,
                                        color = InkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = BorderLight.copy(alpha = 0.75f),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (hasOwnerPin) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AccountRoleTabletTile(
                                        title = pengaturan.resolvedNamaPemilik(),
                                        subtitle = if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                            "Pemilik • Sidik jari / PIN"
                                        } else {
                                            "Pemilik • PIN $ownerPinLength digit"
                                        },
                                        actionLabel = "Masuk Pemilik",
                                        icon = Icons.Outlined.AdminPanelSettings,
                                        iconBg = MintContainer,
                                        iconTint = EmeraldDeep,
                                        accentBorder = EmeraldPrimary.copy(alpha = 0.28f),
                                        pillBg = MintContainer.copy(alpha = 0.65f),
                                        pillTint = EmeraldDeep,
                                        trailingIcon = if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                            Icons.Filled.Fingerprint
                                        } else {
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        },
                                        isCompactHeight = isShortHeight,
                                        onClick = { activeModal = AccountLoginModal.OWNER_LOGIN },
                                        testTag = "account_option_pemilik",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                    AccountRoleTabletTile(
                                        title = "Karyawan",
                                        subtitle = if (activeKaryawanList.isNotEmpty()) {
                                            "${activeKaryawanList.size} kasir aktif • PIN"
                                        } else {
                                            "Belum ada kasir aktif"
                                        },
                                        actionLabel = "Pilih Kasir",
                                        icon = Icons.Outlined.Badge,
                                        iconBg = AmberWarningContainer,
                                        iconTint = AmberWarning,
                                        accentBorder = AmberWarning.copy(alpha = 0.30f),
                                        pillBg = AmberWarningContainer.copy(alpha = 0.75f),
                                        pillTint = AmberWarning,
                                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        isCompactHeight = isShortHeight,
                                        onClick = { activeModal = AccountLoginModal.KARYAWAN_LOGIN },
                                        testTag = "account_option_karyawan",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            } else {
                                AccountRoleOptionCard(
                                    title = pengaturan.resolvedNamaPemilik(),
                                    subtitle = "Buat PIN Pemilik 6 digit",
                                    icon = Icons.Outlined.AdminPanelSettings,
                                    iconBg = MintContainer,
                                    iconTint = EmeraldDeep,
                                    trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    onClick = { activeModal = AccountLoginModal.CREATE_OWNER_PIN },
                                    testTag = "account_option_pemilik"
                                )
                            }

                            if (hasOwnerPin) {
                                TextButton(
                                    onClick = { activeModal = AccountLoginModal.FORGOT_OWNER_PIN },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("account_forgot_pin_link")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.HelpOutline,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Lupa PIN Pemilik?",
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldPrimary
                                    )
                                }
                            }

                            if (SHOW_SKIP_LOGIN_BUTTON) {
                                HorizontalDivider(
                                    color = BorderLight,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                OutlinedButton(
                                    onClick = {
                                        if (!isSkippingLogin) {
                                            isSkippingLogin = true
                                            scope.launch {
                                                try {
                                                    onSkipLogin()
                                                } finally {
                                                    isSkippingLogin = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSkippingLogin,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MintContainer.copy(alpha = 0.3f),
                                        contentColor = EmeraldDeep
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("skip_login_button")
                                ) {
                                    Text(
                                        text = if (isSkippingLogin) "Memasuki Aplikasi..." else "Skip Login (Sementara)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Text(
                                    text = "Masuk langsung dengan akun default admin (PIN: 000000) & kasir Test (PIN: 000000)",
                                    fontSize = 11.sp,
                                    color = InkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .qiloBoundedWidth(QiloResponsiveTokens.AccountGridMaxWidth)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 20.dp,
                            vertical = if (isCompactHeight) 10.dp else 16.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
                ) {
                    Image(
                        painter = rememberCachedResourcePainter(resId = R.drawable.img_qilo_splash),
                        contentDescription = "Logo Qilo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .height(if (isCompactHeight) 64.dp else 74.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pilih Akun",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            textAlign = TextAlign.Center
                        )
                        if (hasOwnerPin) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MintContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Storefront,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = storeDisplayName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Buat PIN Pemilik terlebih dahulu untuk memulai",
                                fontSize = 13.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccountRoleOptionCard(
                            title = pengaturan.resolvedNamaPemilik(),
                            subtitle = when {
                                !hasOwnerPin -> "Buat PIN Pemilik 6 digit"
                                biometricAvailability == BiometricAvailability.AVAILABLE ->
                                    "Pemilik • Masuk dengan sidik jari atau PIN"
                                else -> "Pemilik • Masuk dengan PIN $ownerPinLength digit"
                            },
                            icon = Icons.Outlined.AdminPanelSettings,
                            iconBg = MintContainer,
                            iconTint = EmeraldDeep,
                            trailingIcon = if (hasOwnerPin && biometricAvailability == BiometricAvailability.AVAILABLE) {
                                Icons.Filled.Fingerprint
                            } else {
                                Icons.AutoMirrored.Filled.KeyboardArrowRight
                            },
                            onClick = {
                                activeModal = if (hasOwnerPin) {
                                    AccountLoginModal.OWNER_LOGIN
                                } else {
                                    AccountLoginModal.CREATE_OWNER_PIN
                                }
                            },
                            testTag = "account_option_pemilik"
                        )

                        if (hasOwnerPin) {
                            AccountRoleOptionCard(
                                title = "Karyawan",
                                subtitle = if (activeKaryawanList.isNotEmpty()) {
                                    "${activeKaryawanList.size} karyawan aktif • Pilih akun & masukkan PIN"
                                } else {
                                    "Belum ada karyawan aktif terdaftar"
                                },
                                icon = Icons.Outlined.Badge,
                                iconBg = AmberWarningContainer,
                                iconTint = AmberWarning,
                                trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                onClick = { activeModal = AccountLoginModal.KARYAWAN_LOGIN },
                                testTag = "account_option_karyawan"
                            )

                            TextButton(
                                onClick = { activeModal = AccountLoginModal.FORGOT_OWNER_PIN },
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .heightIn(min = 48.dp)
                                    .testTag("account_forgot_pin_link")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.HelpOutline,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Lupa PIN Pemilik?",
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldPrimary
                                )
                            }
                        }

                        if (SHOW_SKIP_LOGIN_BUTTON) {
                            HorizontalDivider(
                                color = BorderLight,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            OutlinedButton(
                                onClick = {
                                    if (!isSkippingLogin) {
                                        isSkippingLogin = true
                                        scope.launch {
                                            try {
                                                onSkipLogin()
                                            } finally {
                                                isSkippingLogin = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isSkippingLogin,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MintContainer.copy(alpha = 0.3f),
                                    contentColor = EmeraldDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_login_button")
                            ) {
                                Text(
                                    text = if (isSkippingLogin) "Memasuki Aplikasi..." else "Skip Login (Sementara)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = "Masuk langsung dengan akun default admin (PIN: 000000) & kasir Test (PIN: 000000)",
                                fontSize = 11.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        Surface(
            onClick = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://qilopos.web.id/")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            },
            shape = RoundedCornerShape(50),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 1.dp,
            modifier = Modifier
                .padding(top = 4.dp, bottom = 12.dp)
                .heightIn(min = 48.dp)
                .testTag("account_website_link")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = "Website qilopos.web.id",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "qilopos.web.id",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldDeep,
                    maxLines = 1
                )
            }
        }
    }

    when (activeModal) {
        AccountLoginModal.CREATE_OWNER_PIN -> {
            CreateOwnerPinOnboardingDialog(
                initialStoreName = pengaturan.namaToko,
                onCreateOwnerPin = onCreateOwnerPin,
                onDismiss = { activeModal = null }
            )
        }
        AccountLoginModal.OWNER_LOGIN -> {
            OwnerLoginDialog(
                storeName = pengaturan.namaToko.ifBlank { "Qilo" },
                expectedPinLength = ownerPinLength,
                biometricAvailability = biometricAvailability,
                onVerifyOwnerPin = onVerifyOwnerPin,
                onTriggerBiometric = { onError ->
                    val activity = context.findFragmentActivity()
                    if (activity == null) {
                        onError("Autentikasi sidik jari tidak tersedia. Gunakan PIN Pemilik.")
                    } else {
                        BiometricAuthHelper.authenticateOwner(
                            activity = activity,
                            storeName = pengaturan.namaToko.ifBlank { "Qilo" },
                            onSuccess = {
                                scope.launch {
                                    val ok = onLoginOwnerBiometric()
                                    if (!ok) {
                                        onError("Gagal memverifikasi sesi Pemilik.")
                                    }
                                }
                            },
                            onUsePinFallback = {
                                // Tetap di dialog PIN Owner agar pengguna dapat memasukkan PIN
                            },
                            onError = onError
                        )
                    }
                },
                onForgotPin = { activeModal = AccountLoginModal.FORGOT_OWNER_PIN },
                onDismiss = { activeModal = null }
            )
        }
        AccountLoginModal.FORGOT_OWNER_PIN -> {
            ForgotOwnerPinDialog(
                storeName = pengaturan.namaToko.ifBlank { "Qilo" },
                securityQuestion = pengaturan.securityQuestion,
                onVerifySecurityAnswer = onVerifySecurityAnswer,
                onResetOwnerPinWithAnswer = onResetOwnerPinWithAnswer,
                onBackToLogin = { activeModal = AccountLoginModal.OWNER_LOGIN },
                onDismiss = { activeModal = null }
            )
        }
        AccountLoginModal.KARYAWAN_LOGIN -> {
            KaryawanLoginDialog(
                activeKaryawanList = activeKaryawanList,
                onVerifyKaryawanPin = onVerifyKaryawanPin,
                onDismiss = { activeModal = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun AccountRoleTabletTile(
    title: String,
    subtitle: String,
    actionLabel: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    accentBorder: Color,
    pillBg: Color,
    pillTint: Color,
    trailingIcon: ImageVector,
    isCompactHeight: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SubtleGrayBg,
        border = BorderStroke(1.dp, accentBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = 14.dp,
                    vertical = if (isCompactHeight) 12.dp else 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompactHeight) 44.dp else 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(if (isCompactHeight) 24.dp else 26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 10.dp))

                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = pillBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pillTint,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = "Pilih $title",
                        tint = pillTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountRoleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CanvasWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = trailingIcon,
                contentDescription = "Pilih $title",
                tint = EmeraldPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun CreateOwnerPinOnboardingDialog(
    initialStoreName: String,
    onCreateOwnerPin: suspend (pin: String, namaToko: String, securityQuestion: String, securityAnswer: String) -> Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var storeNameInput by remember {
        mutableStateOf(if (initialStoreName == "Qilo" || initialStoreName == "KOPI KASIR") "" else initialStoreName)
    }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var securityQuestionInput by remember { mutableStateOf("") }
    var securityAnswerInput by remember { mutableStateOf("") }
    var showPinText by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val transformation = if (showPinText) VisualTransformation.None else PasswordVisualTransformation()
    val questionSuggestions = listOf(
        "Siapa nama ibu kandung Anda?",
        "Apa nama hewan peliharaan pertama Anda?",
        "Di kota mana Anda lahir?"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 12.dp,
            modifier = Modifier.qiloDialogBounds(480.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberWarningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Registrasi Pemilik & Toko",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = "Atur nama toko, PIN Pemilik, dan pertanyaan Lupa PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = { showPinText = !showPinText },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (showPinText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showPinText) "Sembunyikan PIN" else "Tampilkan PIN",
                            tint = InkMuted
                        )
                    }
                }

                HorizontalDivider(color = BorderLight)

                OutlinedTextField(
                    value = storeNameInput,
                    onValueChange = {
                        storeNameInput = it
                        errorMessage = null
                    },
                    label = { Text("Nama Toko (Ditampilkan di Beranda)") },
                    placeholder = { Text("Misal: Kedai Kopi Nusantara") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_store_name_input")
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMessage = null
                    },
                    label = { Text("PIN Pemilik (6 Digit)") },
                    singleLine = true,
                    visualTransformation = transformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_create_owner_pin_input")
                )

                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = {
                        confirmPinInput = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMessage = null
                    },
                    label = { Text("Konfirmasi PIN Pemilik") },
                    singleLine = true,
                    visualTransformation = transformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_confirm_owner_pin_input")
                )

                HorizontalDivider(color = BorderLight)

                Text(
                    text = "Pertanyaan Keamanan (Untuk Lupa PIN)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = "Buat pertanyaan sendiri sesuka Anda (contoh di bawah, atau ketik bebas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    questionSuggestions.forEachIndexed { idx, suggestion ->
                        Surface(
                            onClick = {
                                securityQuestionInput = suggestion
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(50),
                            color = if (securityQuestionInput == suggestion) MintContainer else NeutralChipSurface,
                            border = BorderStroke(
                                1.dp,
                                if (securityQuestionInput == suggestion) EmeraldPrimary else BorderLight
                            ),
                            modifier = Modifier.testTag("onboarding_question_chip_$idx")
                        ) {
                            Text(
                                text = suggestion,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (securityQuestionInput == suggestion) EmeraldDeep else InkDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = securityQuestionInput,
                    onValueChange = {
                        securityQuestionInput = it
                        errorMessage = null
                    },
                    label = { Text("Pertanyaan Lupa PIN") },
                    placeholder = { Text("Misal: Nama ibu kandung? / Hewan peliharaan?") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_security_question_input")
                )

                OutlinedTextField(
                    value = securityAnswerInput,
                    onValueChange = {
                        securityAnswerInput = it
                        errorMessage = null
                    },
                    label = { Text("Jawaban Pertanyaan") },
                    placeholder = { Text("Jawaban yang akan dipakai saat Lupa PIN") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_security_answer_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = TerracottaRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        when {
                            storeNameInput.isBlank() -> errorMessage = "Nama toko wajib diisi."
                            pinInput.length != 6 -> errorMessage = "PIN Pemilik harus tepat 6 digit angka."
                            pinInput != confirmPinInput -> errorMessage = "Konfirmasi PIN tidak cocok."
                            securityQuestionInput.isBlank() -> errorMessage = "Pertanyaan keamanan wajib diisi."
                            securityAnswerInput.isBlank() -> errorMessage = "Jawaban pertanyaan keamanan wajib diisi."
                            else -> {
                                isSaving = true
                                scope.launch {
                                    val ok = onCreateOwnerPin(
                                        pinInput,
                                        storeNameInput.trim(),
                                        securityQuestionInput.trim(),
                                        securityAnswerInput.trim()
                                    )
                                    isSaving = false
                                    if (!ok) {
                                        errorMessage = "Gagal menyimpan data Pemilik."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isSaving &&
                        storeNameInput.isNotBlank() &&
                        pinInput.length == 6 &&
                        confirmPinInput.length == 6 &&
                        securityQuestionInput.isNotBlank() &&
                        securityAnswerInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_save_owner_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan & Masuk", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerLoginDialog(
    storeName: String,
    expectedPinLength: Int = 6,
    biometricAvailability: BiometricAvailability,
    onVerifyOwnerPin: suspend (String) -> Boolean,
    onTriggerBiometric: (onError: (String) -> Unit) -> Unit,
    onForgotPin: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    fun appendDigit(digit: Char) {
        if (isVerifying || pinInput.length >= expectedPinLength) return
        statusError = null
        val updated = pinInput + digit
        pinInput = updated
        if (updated.length == expectedPinLength) {
            isVerifying = true
            scope.launch {
                val ok = onVerifyOwnerPin(updated)
                isVerifying = false
                if (!ok) {
                    statusError = "PIN Pemilik salah. Silakan coba lagi."
                    pinInput = ""
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 12.dp,
            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.PinDialogMaxWidth)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Login Pemilik",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = storeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                PinDotsIndicator(
                    length = expectedPinLength,
                    filledCount = pinInput.length,
                    hasError = statusError != null
                )

                if (statusError != null) {
                    Text(
                        text = statusError!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = TerracottaRed,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Masukkan $expectedPinLength digit PIN Pemilik",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }

                AccountPinNumpad(
                    enabled = !isVerifying,
                    onDigit = ::appendDigit,
                    onClear = {
                        pinInput = ""
                        statusError = null
                    },
                    onBackspace = {
                        if (pinInput.isNotEmpty()) {
                            pinInput = pinInput.dropLast(1)
                            statusError = null
                        }
                    },
                    tagPrefix = "login_owner_pin"
                )

                if (biometricAvailability != BiometricAvailability.UNAVAILABLE) {
                    OutlinedButton(
                        onClick = {
                            if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                statusError = null
                                onTriggerBiometric { err -> statusError = err }
                            } else {
                                statusError = "Sidik jari belum terdaftar di perangkat. Daftarkan di Pengaturan HP atau gunakan PIN."
                            }
                        },
                        enabled = !isVerifying,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MintContainer.copy(alpha = 0.45f),
                            contentColor = EmeraldDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("owner_biometric_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Masuk dengan Sidik Jari",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onForgotPin,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("owner_forgot_pin_button")
                    ) {
                        Text("Lupa PIN?", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotOwnerPinDialog(
    storeName: String,
    securityQuestion: String,
    onVerifySecurityAnswer: suspend (String) -> Boolean,
    onResetOwnerPinWithAnswer: suspend (answer: String, newPin: String) -> Boolean,
    onBackToLogin: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var answerInput by remember { mutableStateOf("") }
    var isAnswerVerified by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showPinText by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val transformation = if (showPinText) VisualTransformation.None else PasswordVisualTransformation()

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 12.dp,
            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.PinDialogMaxWidth)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberWarningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HelpOutline,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lupa PIN Pemilik",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = storeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAnswerVerified) {
                        IconButton(
                            onClick = { showPinText = !showPinText },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (showPinText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPinText) "Sembunyikan PIN" else "Tampilkan PIN",
                                tint = InkMuted
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderLight)

                if (securityQuestion.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberWarningContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pertanyaan keamanan belum dibuat untuk akun ini. Silakan login menggunakan Sidik Jari lalu atur pertanyaan Lupa PIN di menu Pengaturan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkDark,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Button(
                        onClick = onBackToLogin,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Kembali ke Login Pemilik", fontWeight = FontWeight.Bold)
                    }
                } else if (!isAnswerVerified) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Pertanyaan Keamanan Anda:",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = securityQuestion,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                        }
                    }

                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            errorMessage = null
                        },
                        label = { Text("Jawaban Anda") },
                        placeholder = { Text("Ketik jawaban sesuai saat registrasi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_pin_answer_input")
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = TerracottaRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (answerInput.isBlank()) {
                                errorMessage = "Jawaban wajib diisi."
                            } else {
                                isProcessing = true
                                scope.launch {
                                    val matched = onVerifySecurityAnswer(answerInput.trim())
                                    isProcessing = false
                                    if (matched) {
                                        isAnswerVerified = true
                                        errorMessage = null
                                    } else {
                                        errorMessage = "Jawaban tidak sesuai. Silakan coba lagi."
                                    }
                                }
                            }
                        },
                        enabled = !isProcessing && answerInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("forgot_pin_verify_button")
                    ) {
                        Text("Verifikasi Jawaban", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Jawaban benar! Silakan buat 6 digit PIN Pemilik yang baru.",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            newPinInput = it.filter { ch -> ch.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = { Text("PIN Pemilik Baru (6 Digit)") },
                        singleLine = true,
                        visualTransformation = transformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_pin_new_input")
                    )

                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            confirmPinInput = it.filter { ch -> ch.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = { Text("Konfirmasi PIN Baru") },
                        singleLine = true,
                        visualTransformation = transformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_pin_confirm_input")
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = TerracottaRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                newPinInput.length != 6 -> errorMessage = "PIN Pemilik baru harus tepat 6 digit angka."
                                newPinInput != confirmPinInput -> errorMessage = "Konfirmasi PIN baru tidak cocok."
                                else -> {
                                    isProcessing = true
                                    scope.launch {
                                        val ok = onResetOwnerPinWithAnswer(answerInput.trim(), newPinInput)
                                        isProcessing = false
                                        if (!ok) {
                                            errorMessage = "Gagal memperbarui PIN Pemilik."
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isProcessing && newPinInput.length == 6 && confirmPinInput.length == 6,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("forgot_pin_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan PIN Baru & Masuk", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onBackToLogin,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Kembali ke PIN", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun KaryawanLoginDialog(
    activeKaryawanList: List<Karyawan>,
    onVerifyKaryawanPin: suspend (Karyawan, String) -> Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedKaryawan by remember { mutableStateOf<Karyawan?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        val currentKaryawan = selectedKaryawan
        val modalMaxWidth = if (currentKaryawan == null) {
            QiloResponsiveTokens.AccountGridMaxWidth
        } else {
            QiloResponsiveTokens.PinDialogMaxWidth
        }
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 12.dp,
            modifier = Modifier.qiloDialogBounds(modalMaxWidth)
        ) {
            if (currentKaryawan == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberWarningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Login Karyawan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            Text(
                                text = "Pilih username karyawan Anda",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    if (activeKaryawanList.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeutralChipSurface,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Belum ada karyawan aktif yang terdaftar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Masuk sebagai Pemilik lalu tambahkan username & PIN karyawan di menu Pengaturan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(activeKaryawanList, key = { it.id }) { karyawan ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NeutralChipSurface,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedKaryawan = karyawan
                                            pinInput = ""
                                            pinError = null
                                        }
                                        .testTag("login_karyawan_item_${karyawan.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MintContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = EmeraldDeep,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = karyawan.nama,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = InkDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Ketuk untuk masukkan PIN",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Pilih ${karyawan.nama}",
                                            tint = EmeraldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
                        }
                    }
                }
            } else {
                val targetPinLength = currentKaryawan.pin.length.coerceIn(4, 6)

                fun appendDigit(digit: Char) {
                    if (isVerifying || pinInput.length >= targetPinLength) return
                    pinError = null
                    val updated = pinInput + digit
                    pinInput = updated
                    if (updated.length == targetPinLength) {
                        isVerifying = true
                        scope.launch {
                            val ok = onVerifyKaryawanPin(currentKaryawan, updated)
                            isVerifying = false
                            if (!ok) {
                                pinError = "PIN Karyawan salah. Silakan coba lagi."
                                pinInput = ""
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (!isVerifying) {
                                    selectedKaryawan = null
                                    pinInput = ""
                                    pinError = null
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Ganti Karyawan",
                                tint = InkDark
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentKaryawan.nama,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Masukkan $targetPinLength digit PIN Karyawan",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    PinDotsIndicator(
                        length = targetPinLength,
                        filledCount = pinInput.length,
                        hasError = pinError != null
                    )

                    if (pinError != null) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = TerracottaRed,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "PIN Kasir untuk masuk ke aplikasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    AccountPinNumpad(
                        enabled = !isVerifying,
                        onDigit = ::appendDigit,
                        onClear = {
                            pinInput = ""
                            pinError = null
                        },
                        onBackspace = {
                            if (pinInput.isNotEmpty()) {
                                pinInput = pinInput.dropLast(1)
                                pinError = null
                            }
                        },
                        tagPrefix = "login_karyawan_pin"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (!isVerifying) {
                                    selectedKaryawan = null
                                    pinInput = ""
                                    pinError = null
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Ganti Akun", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDotsIndicator(
    length: Int,
    filledCount: Int,
    hasError: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(length) { index ->
            val filled = index < filledCount
            val isCurrent = index == filledCount
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    hasError -> TerracottaContainer.copy(alpha = 0.55f)
                    filled -> MintContainer
                    else -> NeutralChipSurface
                },
                border = BorderStroke(
                    width = if (isCurrent || filled) 1.5.dp else 1.dp,
                    color = when {
                        hasError -> TerracottaRed
                        filled -> EmeraldPrimary
                        isCurrent -> EmeraldPrimary.copy(alpha = 0.65f)
                        else -> BorderLight
                    }
                ),
                modifier = Modifier.size(width = 38.dp, height = 42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (filled) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(EmeraldDeep)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountPinNumpad(
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    tagPrefix: String
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(
        modifier = Modifier
            .widthIn(max = QiloResponsiveTokens.PinKeypadMaxWidth)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowDigits.forEach { digit ->
                    Surface(
                        onClick = { onDigit(digit[0]) },
                        enabled = enabled,
                        shape = RoundedCornerShape(14.dp),
                        color = NeutralChipSurface,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("${tagPrefix}_$digit")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = InkDark
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { if (enabled) onClear() },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NeutralChipSurface,
                    contentColor = TerracottaRed
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("${tagPrefix}_clear")
            ) {
                Text(
                    text = "C",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            Surface(
                onClick = { onDigit('0') },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                color = NeutralChipSurface,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("${tagPrefix}_0")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "0",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = InkDark
                    )
                }
            }

            OutlinedButton(
                onClick = { if (enabled) onBackspace() },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NeutralChipSurface,
                    contentColor = InkDark
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("${tagPrefix}_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Hapus 1 digit",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
