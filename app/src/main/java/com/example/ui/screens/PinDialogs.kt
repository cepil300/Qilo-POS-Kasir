package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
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
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import kotlinx.coroutines.launch

/**
 * Dialog untuk berpindah antara Mode Owner dan Mode Karyawan:
 * - Jika sedang Mode Owner (tanpa permintaan PIN khusus): menampilkan daftar Karyawan aktif untuk langsung pindah.
 * - Jika sedang Mode Karyawan: menampilkan Numpad 6 Digit PIN Owner untuk kembali ke Mode Owner.
 */
@Composable
fun SwitchModeDialog(
    pengaturan: PengaturanToko,
    activeKaryawanList: List<Karyawan>,
    lockedTargetLabel: String? = null,
    onDismiss: () -> Unit,
    onSelectKaryawan: (Karyawan) -> Unit,
    onVerifyOwnerPin: suspend (String) -> Boolean,
    onCreateOwnerPin: (suspend (pin: String, namaToko: String, securityQuestion: String, securityAnswer: String) -> Boolean)? = null,
    onOpenKaryawanSettings: (() -> Unit)? = null,
    onSwitchToAccountPicker: (() -> Unit)? = null
) {
    val hasOwnerPin = pengaturan.hasOwnerPin()
    val isKaryawanMode = pengaturan.activeRole == "KARYAWAN" && hasOwnerPin

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
        ) {
            when {
                !hasOwnerPin -> {
                    CreateOwnerPinPromptContent(
                        initialStoreName = pengaturan.namaToko,
                        onCreateOwnerPin = onCreateOwnerPin,
                        onOpenKaryawanSettings = onOpenKaryawanSettings,
                        onDismiss = onDismiss
                    )
                }
                !isKaryawanMode && lockedTargetLabel == null -> {
                    OwnerToKaryawanSelectorContent(
                        ownerName = pengaturan.resolvedNamaPemilik(),
                        activeKaryawanList = activeKaryawanList,
                        onSelectKaryawan = onSelectKaryawan,
                        onOpenKaryawanSettings = onOpenKaryawanSettings,
                        onSwitchToAccountPicker = onSwitchToAccountPicker,
                        onDismiss = onDismiss
                    )
                }
                else -> {
                    OwnerPinNumpadContent(
                        activeKaryawanNama = pengaturan.activeKaryawanNama,
                        lockedTargetLabel = lockedTargetLabel,
                        expectedPinLength = pengaturan.ownerPin.length.coerceIn(5, 6),
                        onVerifyOwnerPin = onVerifyOwnerPin,
                        onSwitchToAccountPicker = onSwitchToAccountPicker,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateOwnerPinPromptContent(
    initialStoreName: String,
    onCreateOwnerPin: (suspend (pin: String, namaToko: String, securityQuestion: String, securityAnswer: String) -> Boolean)?,
    onOpenKaryawanSettings: (() -> Unit)?,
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
                    text = "Buat PIN Pemilik Dahulu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = "Wajib dibuat sebelum mengaktifkan Mode Karyawan.",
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

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberWarningContainer.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Belum ada PIN Pemilik. Lengkapi Nama Toko, 6 digit PIN Pemilik, dan pertanyaan Lupa PIN.",
                style = MaterialTheme.typography.bodySmall,
                color = InkDark,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (onCreateOwnerPin != null) {
            OutlinedTextField(
                value = storeNameInput,
                onValueChange = {
                    storeNameInput = it
                    errorMessage = null
                },
                label = { Text("Nama Toko (Ditampilkan di Beranda)") },
                placeholder = { Text("Misal: Kedai Kopi Nusantara") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_store_name_input")
            )

            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    pinInput = it.filter { ch -> ch.isDigit() }.take(6)
                    errorMessage = null
                },
                label = { Text("Buat PIN Pemilik (6 Digit)") },
                singleLine = true,
                visualTransformation = transformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_create_owner_pin_input")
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
                    .testTag("dialog_confirm_owner_pin_input")
            )

            OutlinedTextField(
                value = securityQuestionInput,
                onValueChange = {
                    securityQuestionInput = it
                    errorMessage = null
                },
                label = { Text("Pertanyaan Lupa PIN (Buat Sendiri)") },
                placeholder = { Text("Misal: Nama ibu kandung? / Hewan peliharaan?") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_security_question_input")
            )

            OutlinedTextField(
                value = securityAnswerInput,
                onValueChange = {
                    securityAnswerInput = it
                    errorMessage = null
                },
                label = { Text("Jawaban Pertanyaan Lupa PIN") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_security_answer_input")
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
                        securityAnswerInput.isBlank() -> errorMessage = "Jawaban keamanan wajib diisi."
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
                                    errorMessage = "Gagal menyimpan PIN Pemilik."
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
                    .testTag("dialog_save_owner_pin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simpan PIN Pemilik", fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onOpenKaryawanSettings != null) {
                TextButton(
                    onClick = onOpenKaryawanSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_karyawan_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = EmeraldPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka Pengaturan", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("switch_mode_close_button")
            ) {
                Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
            }
        }
    }
}

@Composable
private fun OwnerToKaryawanSelectorContent(
    ownerName: String,
    activeKaryawanList: List<Karyawan>,
    onSelectKaryawan: (Karyawan) -> Unit,
    onOpenKaryawanSettings: (() -> Unit)?,
    onSwitchToAccountPicker: (() -> Unit)?,
    onDismiss: () -> Unit
) {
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
                    .background(MintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pilih Mode Karyawan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = "Saat ini: $ownerName (Akses Penuh)",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Belum ada karyawan aktif yang terdaftar.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Tambahkan nama karyawan & PIN di menu Pengaturan agar dapat mengaktifkan Mode Karyawan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                    if (onOpenKaryawanSettings != null) {
                        Button(
                            onClick = onOpenKaryawanSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_karyawan_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kelola Karyawan & PIN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Ketuk nama kasir untuk langsung masuk ke Mode Karyawan (Menu & Pengaturan akan dikunci dengan PIN Pemilik):",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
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
                            .clickable { onSelectKaryawan(karyawan) }
                            .testTag("switch_karyawan_${karyawan.id}")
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
                                    text = "Masuk sebagai Kasir",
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
            horizontalArrangement = if (onSwitchToAccountPicker != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onSwitchToAccountPicker != null) {
                TextButton(
                    onClick = onSwitchToAccountPicker,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_account_picker_button")
                ) {
                    Text("Pilih Akun", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("switch_mode_close_button")
            ) {
                Text("Tutup", fontWeight = FontWeight.SemiBold, color = InkMuted)
            }
        }
    }
}

@Composable
private fun OwnerPinNumpadContent(
    activeKaryawanNama: String,
    lockedTargetLabel: String?,
    expectedPinLength: Int = 6,
    onVerifyOwnerPin: suspend (String) -> Boolean,
    onSwitchToAccountPicker: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    fun appendDigit(digit: Char) {
        if (isVerifying || pinInput.length >= expectedPinLength) return
        pinError = null
        val updated = pinInput + digit
        pinInput = updated
        if (updated.length == expectedPinLength) {
            isVerifying = true
            scope.launch {
                val ok = onVerifyOwnerPin(updated)
                isVerifying = false
                if (!ok) {
                    pinError = "PIN Pemilik salah. Silakan coba lagi."
                    pinInput = ""
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    .background(AmberWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (lockedTargetLabel != null) Icons.Filled.Lock else Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = AmberWarning,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Verifikasi PIN Pemilik",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = if (lockedTargetLabel != null) {
                        "Masukkan $expectedPinLength digit PIN Pemilik untuk membuka $lockedTargetLabel"
                    } else {
                        "Kasir aktif: $activeKaryawanNama • Kembali ke Mode Pemilik"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }

        // Indikator Digit PIN
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(expectedPinLength) { index ->
                val filled = index < pinInput.length
                val isCurrent = index == pinInput.length
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        pinError != null -> TerracottaContainer.copy(alpha = 0.55f)
                        filled -> MintContainer
                        else -> NeutralChipSurface
                    },
                    border = BorderStroke(
                        width = if (isCurrent || filled) 1.5.dp else 1.dp,
                        color = when {
                            pinError != null -> TerracottaRed
                            filled -> EmeraldPrimary
                            isCurrent -> EmeraldPrimary.copy(alpha = 0.65f)
                            else -> BorderLight
                        }
                    ),
                    modifier = Modifier.size(width = 42.dp, height = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (filled) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldDeep)
                            )
                        }
                    }
                }
            }
        }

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
                text = "Masukkan $expectedPinLength digit angka PIN Pemilik",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                textAlign = TextAlign.Center
            )
        }

        // Numpad 3x4
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { rowDigits ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowDigits.forEach { digit ->
                        PinKeypadButton(
                            label = digit,
                            enabled = !isVerifying,
                            onClick = { appendDigit(digit[0]) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("owner_pin_digit_$digit")
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isVerifying) {
                            pinInput = ""
                            pinError = null
                        }
                    },
                    enabled = !isVerifying,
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
                        .testTag("owner_pin_clear")
                ) {
                    Text(
                        text = "C",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }

                PinKeypadButton(
                    label = "0",
                    enabled = !isVerifying,
                    onClick = { appendDigit('0') },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("owner_pin_digit_0")
                )

                OutlinedButton(
                    onClick = {
                        if (!isVerifying && pinInput.isNotEmpty()) {
                            pinInput = pinInput.dropLast(1)
                            pinError = null
                        }
                    },
                    enabled = !isVerifying,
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
                        .testTag("owner_pin_backspace")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Hapus 1 digit",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (onSwitchToAccountPicker != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onSwitchToAccountPicker != null) {
                TextButton(
                    onClick = onSwitchToAccountPicker,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_account_picker_button")
                ) {
                    Text("Pilih Akun", fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("switch_mode_close_button")
            ) {
                Text("Batal", fontWeight = FontWeight.SemiBold, color = InkMuted)
            }
        }
    }
}

@Composable
private fun PinKeypadButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = NeutralChipSurface,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.height(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = InkDark
            )
        }
    }
}
