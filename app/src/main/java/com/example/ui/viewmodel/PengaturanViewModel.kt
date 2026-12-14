package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.remote.SupabaseManager
import com.example.data.repository.PosRepository
import com.example.util.AppUpdateCoordinator
import com.example.util.BackupFileInfo
import com.example.util.BluetoothPrinterHelper
import com.example.util.CashRoundingHelper
import com.example.util.CashRoundingMode
import com.example.util.DatabaseBackupHelper
import com.example.util.PairedPrinterDevice
import com.example.util.QrisDynamicGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream

enum class PengaturanPage(val title: String) {
    CLOUD_SYNC("Akun & Sinkronisasi Cloud"),
    PROFIL_TOKO("Profil Toko"),
    KARYAWAN_PIN("Manajemen Karyawan & PIN"),
    MODE_SHIFT("Mode Shift Kasir"),
    TAMPILAN("Tampilan"),
    KATEGORI("Kategori Menu"),
    STRUK("Pengaturan Struk"),
    PEMBAYARAN_PAJAK("Pembayaran"),
    NOTIFIKASI("Notifikasi"),
    RIWAYAT_BACKUP("Backup"),
    RESTORE_DATA("Restore Data"),
    PERANGKAT("Printer Bluetooth"),
    RESET_DATA("Pemeliharaan & Reset"),
    TENTANG_APLIKASI("Tentang Aplikasi")
}

enum class KaryawanPinSubPage(val title: String) {
    OWNER_PIN("Nama & PIN Pemilik"),
    KARYAWAN_PIN("Ubah PIN Karyawan")
}

data class PengaturanUiState(
    val activePage: PengaturanPage? = null,
    val karyawanPinSubPage: KaryawanPinSubPage? = null,
    val kategoriList: List<Kategori> = emptyList(),
    val karyawanList: List<Karyawan> = emptyList(),
    val newKategoriInput: String = "",
    val pengaturan: PengaturanToko = PengaturanToko(),
    val backupFiles: List<BackupFileInfo> = emptyList(),
    val isSavingStruk: Boolean = false,
    val isSavingLogo: Boolean = false,
    val isSavingQris: Boolean = false,
    val isTestingPrint: Boolean = false,
    val isTestingKitchenPrint: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isResetting: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isLoggingOutCloud: Boolean = false,
    val isChangingEmail: Boolean = false,
    val isChangingPassword: Boolean = false,
    val isChangingUsername: Boolean = false,
    val accountActionError: String? = null,
    val accountActionSuccess: String? = null,
    val shouldRecreateApp: Boolean = false,
    val feedbackMessage: String? = null
)

private data class PengaturanDraft(
    val activePage: PengaturanPage? = null,
    val karyawanPinSubPage: KaryawanPinSubPage? = null,
    val newKategoriInput: String = "",
    val editedPengaturan: PengaturanToko? = null,
    val backupFiles: List<BackupFileInfo> = emptyList(),
    val isSavingStruk: Boolean = false,
    val isSavingLogo: Boolean = false,
    val isSavingQris: Boolean = false,
    val isTestingPrint: Boolean = false,
    val isTestingKitchenPrint: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isResetting: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isLoggingOutCloud: Boolean = false,
    val isChangingEmail: Boolean = false,
    val isChangingPassword: Boolean = false,
    val isChangingUsername: Boolean = false,
    val accountActionError: String? = null,
    val accountActionSuccess: String? = null,
    val shouldRecreateApp: Boolean = false,
    val feedbackMessage: String? = null
)

class PengaturanViewModel(private val repository: PosRepository) : ViewModel() {

    private val draftState = MutableStateFlow(PengaturanDraft())
    private var autoSaveJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching {
                repository.syncAuthEmailIfChanged(refreshFromServer = false)
            }
        }
        viewModelScope.launch {
            var lastSeenUserId: String? = null
            repository.pengaturanToko
                .map { it.userId.trim() }
                .distinctUntilChanged()
                .collect { newUserId ->
                    val prev = lastSeenUserId
                    lastSeenUserId = newUserId
                    if (prev != null && !prev.equals(newUserId, ignoreCase = true)) {
                        autoSaveJob?.cancel()
                        draftState.value = PengaturanDraft()
                    }
                }
        }
    }

    val uiState: StateFlow<PengaturanUiState> = combine(
        repository.allKategori,
        repository.allKaryawan,
        repository.pengaturanToko,
        draftState
    ) { kategoriList, karyawanList, storedPengaturan, draft ->
        PengaturanUiState(
            activePage = draft.activePage,
            karyawanPinSubPage = draft.karyawanPinSubPage,
            kategoriList = kategoriList,
            karyawanList = karyawanList,
            newKategoriInput = draft.newKategoriInput,
            pengaturan = draft.editedPengaturan ?: storedPengaturan,
            backupFiles = draft.backupFiles,
            isSavingStruk = draft.isSavingStruk,
            isSavingLogo = draft.isSavingLogo,
            isSavingQris = draft.isSavingQris,
            isTestingPrint = draft.isTestingPrint,
            isTestingKitchenPrint = draft.isTestingKitchenPrint,
            isBackingUp = draft.isBackingUp,
            isRestoring = draft.isRestoring,
            isResetting = draft.isResetting,
            isCheckingUpdate = draft.isCheckingUpdate,
            isSyncingCloud = draft.isSyncingCloud,
            isLoggingOutCloud = draft.isLoggingOutCloud,
            isChangingEmail = draft.isChangingEmail,
            isChangingPassword = draft.isChangingPassword,
            isChangingUsername = draft.isChangingUsername,
            accountActionError = draft.accountActionError,
            accountActionSuccess = draft.accountActionSuccess,
            shouldRecreateApp = draft.shouldRecreateApp,
            feedbackMessage = draft.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PengaturanUiState()
    )

    fun openPage(page: PengaturanPage?) {
        flushPendingAutoSave()
        draftState.update { it.copy(activePage = page, karyawanPinSubPage = null) }
    }

    fun openKaryawanPinSubPage(subPage: KaryawanPinSubPage?) {
        flushPendingAutoSave()
        draftState.update { it.copy(karyawanPinSubPage = subPage) }
    }

    fun openOwnerPinSettings() {
        flushPendingAutoSave()
        draftState.update {
            it.copy(
                activePage = PengaturanPage.KARYAWAN_PIN,
                karyawanPinSubPage = KaryawanPinSubPage.OWNER_PIN
            )
        }
    }

    private fun flushPendingAutoSave() {
        val pending = draftState.value.editedPengaturan ?: return
        if (autoSaveJob?.isActive != true) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            repository.saveUserPengaturan(pending)
            draftState.update { current ->
                if (current.editedPengaturan == pending) {
                    current.copy(editedPengaturan = null)
                } else current
            }
        }
    }

    fun clearFeedback() {
        draftState.update { it.copy(feedbackMessage = null) }
    }

    fun showFeedback(message: String) {
        draftState.update { it.copy(feedbackMessage = message) }
    }

    fun consumeRecreateFlag() {
        draftState.update { it.copy(shouldRecreateApp = false) }
    }

    // --- Cek Update Aplikasi via GitHub Releases ---
    fun checkForAppUpdate() {
        if (draftState.value.isCheckingUpdate) return
        viewModelScope.launch {
            draftState.update { it.copy(isCheckingUpdate = true) }
            val result = AppUpdateCoordinator.checkManually()
            result.onSuccess { updateInfo ->
                draftState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        feedbackMessage = if (updateInfo == null) {
                            "Aplikasi sudah menggunakan versi terbaru"
                        } else {
                            null
                        }
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        feedbackMessage = err.message ?: "Gagal memeriksa pembaruan aplikasi."
                    )
                }
            }
        }
    }

    // --- Akun & Sinkronisasi Cloud (Supabase Backoffice) ---
    fun setAutoSyncEnabled(enabled: Boolean) {
        updatePengaturanField({ it.copy(autoSyncEnabled = enabled) }, saveImmediately = true)
    }

    fun syncCloudNow() {
        if (draftState.value.isSyncingCloud) return
        viewModelScope.launch {
            draftState.update { it.copy(isSyncingCloud = true) }
            val result = repository.syncCloudNow()
            result.onSuccess {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        isSyncingCloud = false,
                        feedbackMessage = "Sinkronisasi cloud berhasil diselesaikan."
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = err.message ?: "Gagal menyinkronkan data ke cloud."
                    )
                }
            }
        }
    }

    fun logoutCloudAccount(onLoggedOut: () -> Unit) {
        if (draftState.value.isLoggingOutCloud) return
        viewModelScope.launch {
            autoSaveJob?.cancel()
            draftState.update { it.copy(isLoggingOutCloud = true) }
            repository.logoutCloudAccount()
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    activePage = null,
                    karyawanPinSubPage = null,
                    isLoggingOutCloud = false
                )
            }
            onLoggedOut()
        }
    }

    fun clearAccountActionFeedback() {
        draftState.update {
            it.copy(accountActionError = null, accountActionSuccess = null)
        }
    }

    fun syncAuthenticatedEmail(context: Context? = null, refreshFromServer: Boolean = true) {
        viewModelScope.launch {
            runCatching {
                repository.syncAuthEmailIfChanged(
                    context = context,
                    refreshFromServer = refreshFromServer
                )
            }
        }
    }

    fun changeUsername(
        newUsername: String,
        context: Context? = null,
        onSuccess: (String) -> Unit = {}
    ) {
        if (draftState.value.isChangingUsername || draftState.value.isChangingEmail || draftState.value.isChangingPassword) return
        val current = uiState.value.pengaturan
        if (current.activeRole != "OWNER") {
            draftState.update {
                it.copy(accountActionError = "Hanya Pemilik (OWNER) yang dapat mengganti username akun.")
            }
            return
        }
        if (current.userId.isBlank() || current.userId.startsWith("local-skip")) {
            draftState.update {
                it.copy(accountActionError = "Akun lokal (Skip Login) tidak terhubung ke cloud.")
            }
            return
        }

        val cleanUsername = newUsername.trim().lowercase()
        val usernamePattern = Regex("^[a-z0-9._-]{3,30}$")
        if (cleanUsername.isBlank()) {
            draftState.update { it.copy(accountActionError = "Username baru wajib diisi.") }
            return
        }
        if (!usernamePattern.matches(cleanUsername)) {
            draftState.update {
                it.copy(accountActionError = "Username minimal 3-30 karakter (huruf kecil, angka, titik, _ atau -, tanpa spasi).")
            }
            return
        }
        if (current.username.isNotBlank() && cleanUsername == current.username.trim().lowercase()) {
            draftState.update {
                it.copy(accountActionError = "Username baru harus berbeda dari username saat ini.")
            }
            return
        }

        viewModelScope.launch {
            draftState.update {
                it.copy(
                    isChangingUsername = true,
                    accountActionError = null,
                    accountActionSuccess = null
                )
            }
            val result = SupabaseManager.updateAccountUsername(
                expectedUserId = current.userId,
                newUsername = cleanUsername,
                currentUsername = current.username,
                fallbackEmail = current.userEmail,
                context = context
            )
            result.onSuccess { updatedUsername ->
                repository.updateLocalUsername(updatedUsername)
                val msg = "Username akun berhasil diperbarui menjadi @$updatedUsername."
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        isChangingUsername = false,
                        accountActionError = null,
                        accountActionSuccess = msg,
                        feedbackMessage = msg
                    )
                }
                onSuccess(updatedUsername)
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isChangingUsername = false,
                        accountActionError = err.message ?: "Gagal memperbarui username akun."
                    )
                }
            }
        }
    }

    fun changeEmail(
        newEmail: String,
        context: Context? = null,
        onSuccess: (String) -> Unit = {}
    ) {
        if (draftState.value.isChangingEmail || draftState.value.isChangingUsername || draftState.value.isChangingPassword) return
        val current = uiState.value.pengaturan
        if (current.activeRole != "OWNER") {
            draftState.update {
                it.copy(accountActionError = "Hanya Pemilik (OWNER) yang dapat mengganti email akun.")
            }
            return
        }
        if (current.userId.isBlank() || current.userId.startsWith("local-skip")) {
            draftState.update {
                it.copy(accountActionError = "Akun lokal (Skip Login) tidak terhubung ke cloud.")
            }
            return
        }

        val cleanEmail = newEmail.trim().lowercase()
        val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        if (cleanEmail.isBlank()) {
            draftState.update { it.copy(accountActionError = "Email baru wajib diisi.") }
            return
        }
        if (!emailPattern.matches(cleanEmail)) {
            draftState.update { it.copy(accountActionError = "Format email baru tidak valid.") }
            return
        }
        if (current.userEmail.isNotBlank() && cleanEmail.equals(current.userEmail.trim(), ignoreCase = true)) {
            draftState.update { it.copy(accountActionError = "Email baru harus berbeda dari email saat ini.") }
            return
        }

        viewModelScope.launch {
            draftState.update {
                it.copy(
                    isChangingEmail = true,
                    accountActionError = null,
                    accountActionSuccess = null
                )
            }
            val result = SupabaseManager.updateAccountEmail(
                newEmail = cleanEmail,
                fallbackCurrentEmail = current.userEmail,
                context = context
            )
            result.onSuccess { message ->
                runCatching {
                    repository.syncAuthEmailIfChanged(context = context, refreshFromServer = false)
                }
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        isChangingEmail = false,
                        accountActionError = null,
                        accountActionSuccess = message,
                        feedbackMessage = message
                    )
                }
                onSuccess(message)
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isChangingEmail = false,
                        accountActionError = err.message ?: "Gagal mengirim tautan perubahan email."
                    )
                }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        context: Context? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (draftState.value.isChangingPassword || draftState.value.isChangingEmail || draftState.value.isChangingUsername) return
        val current = uiState.value.pengaturan
        if (current.activeRole != "OWNER") {
            draftState.update {
                it.copy(accountActionError = "Hanya Pemilik (OWNER) yang dapat mengganti password akun.")
            }
            return
        }
        if (current.userId.isBlank() || current.userId.startsWith("local-skip")) {
            draftState.update {
                it.copy(accountActionError = "Akun lokal (Skip Login) tidak terhubung ke cloud.")
            }
            return
        }
        if (currentPassword.isEmpty()) {
            draftState.update { it.copy(accountActionError = "Password lama wajib diisi.") }
            return
        }
        if (newPassword.length < 6) {
            draftState.update { it.copy(accountActionError = "Password baru minimal 6 karakter.") }
            return
        }
        if (newPassword != confirmPassword) {
            draftState.update { it.copy(accountActionError = "Konfirmasi password baru tidak cocok.") }
            return
        }
        if (newPassword == currentPassword) {
            draftState.update { it.copy(accountActionError = "Password baru harus berbeda dari password lama.") }
            return
        }

        viewModelScope.launch {
            draftState.update {
                it.copy(
                    isChangingPassword = true,
                    accountActionError = null,
                    accountActionSuccess = null
                )
            }
            val result = SupabaseManager.updateAccountPassword(
                currentPassword = currentPassword,
                newPassword = newPassword,
                fallbackEmail = current.userEmail,
                context = context
            )
            result.onSuccess {
                val msg = "Password akun berhasil diperbarui."
                draftState.update {
                    it.copy(
                        isChangingPassword = false,
                        accountActionError = null,
                        accountActionSuccess = msg,
                        feedbackMessage = msg
                    )
                }
                onSuccess()
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isChangingPassword = false,
                        accountActionError = err.message ?: "Gagal memperbarui password akun."
                    )
                }
            }
        }
    }

    // --- Manajemen Karyawan & PIN Owner ---
    fun addKaryawan(nama: String, pin: String) {
        val cleanName = nama.trim()
        val cleanPin = pin.filter { it.isDigit() }
        if (cleanName.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Nama karyawan wajib diisi.") }
            return
        }
        if (cleanPin.length !in 4..6) {
            draftState.update { it.copy(feedbackMessage = "PIN kasir harus terdiri dari 4 sampai 6 digit angka.") }
            return
        }
        if (uiState.value.karyawanList.any { it.nama.equals(cleanName, ignoreCase = true) }) {
            draftState.update { it.copy(feedbackMessage = "Karyawan '$cleanName' sudah terdaftar.") }
            return
        }
        viewModelScope.launch {
            repository.insertKaryawan(
                Karyawan(
                    nama = cleanName,
                    pin = cleanPin,
                    isActive = true
                )
            )
            draftState.update { it.copy(feedbackMessage = "Karyawan '$cleanName' berhasil ditambahkan.") }
        }
    }

    fun toggleKaryawanActive(karyawan: Karyawan) {
        viewModelScope.launch {
            repository.updateKaryawan(karyawan.copy(isActive = !karyawan.isActive))
            draftState.update {
                it.copy(
                    feedbackMessage = if (!karyawan.isActive) {
                        "Karyawan '${karyawan.nama}' diaktifkan."
                    } else {
                        "Karyawan '${karyawan.nama}' dinonaktifkan."
                    }
                )
            }
        }
    }

    fun updateKaryawanPin(karyawan: Karyawan, newPin: String, onSuccess: () -> Unit = {}) {
        val cleanPin = newPin.filter { it.isDigit() }
        if (cleanPin.length !in 4..6) {
            draftState.update { it.copy(feedbackMessage = "PIN kasir harus terdiri dari 4 sampai 6 digit angka.") }
            return
        }
        viewModelScope.launch {
            repository.updateKaryawan(karyawan.copy(pin = cleanPin))
            draftState.update {
                it.copy(feedbackMessage = "PIN karyawan '${karyawan.nama}' berhasil diperbarui.")
            }
            onSuccess()
        }
    }

    fun deleteKaryawan(karyawan: Karyawan) {
        viewModelScope.launch {
            repository.deleteKaryawan(karyawan)
            draftState.update { it.copy(feedbackMessage = "Karyawan '${karyawan.nama}' dihapus.") }
        }
    }

    fun createOwnerPin(
        newPin: String,
        confirmPin: String,
        namaToko: String = "",
        securityQuestion: String = "",
        securityAnswer: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val cleanNew = newPin.filter { it.isDigit() }
        val cleanConfirm = confirmPin.filter { it.isDigit() }
        val cleanStore = namaToko.trim()
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()

        if (cleanNew.length != 6) {
            draftState.update { it.copy(feedbackMessage = "PIN Pemilik harus tepat 6 digit angka.") }
            return
        }
        if (cleanNew != cleanConfirm) {
            draftState.update { it.copy(feedbackMessage = "Konfirmasi PIN Pemilik tidak cocok.") }
            return
        }
        if (cleanQuestion.isNotBlank() && cleanAnswer.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Jawaban pertanyaan keamanan wajib diisi.") }
            return
        }
        if (cleanQuestion.isBlank() && cleanAnswer.isNotBlank()) {
            draftState.update { it.copy(feedbackMessage = "Pertanyaan keamanan wajib diisi jika jawaban diisi.") }
            return
        }

        viewModelScope.launch {
            val created = repository.createOwnerPin(
                newPin = cleanNew,
                namaToko = cleanStore,
                securityQuestion = cleanQuestion,
                securityAnswer = cleanAnswer
            )
            if (created) {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        feedbackMessage = "PIN Pemilik 6 digit berhasil dibuat."
                    )
                }
                onSuccess()
            } else {
                draftState.update { it.copy(feedbackMessage = "PIN Pemilik sudah ada. Gunakan ubah PIN.") }
            }
        }
    }

    fun updateOwnerSecurityQuestion(
        currentPin: String,
        question: String,
        answer: String,
        onSuccess: () -> Unit = {}
    ) {
        val cleanPin = currentPin.filter { it.isDigit() }
        val cleanQuestion = question.trim()
        val cleanAnswer = answer.trim()

        if (cleanPin.length !in 5..6) {
            draftState.update { it.copy(feedbackMessage = "Masukkan PIN Pemilik saat ini.") }
            return
        }
        if (cleanQuestion.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Pertanyaan keamanan wajib diisi.") }
            return
        }
        if (cleanAnswer.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Jawaban keamanan wajib diisi.") }
            return
        }

        viewModelScope.launch {
            val updated = repository.updateOwnerSecurityQuestion(cleanPin, cleanQuestion, cleanAnswer)
            if (updated) {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        feedbackMessage = "Pertanyaan keamanan Lupa PIN berhasil disimpan."
                    )
                }
                onSuccess()
            } else {
                draftState.update { it.copy(feedbackMessage = "PIN Pemilik saat ini tidak sesuai.") }
            }
        }
    }

    fun updateOwnerPin(oldPin: String, newPin: String, confirmPin: String, onSuccess: () -> Unit = {}) {
        val cleanOld = oldPin.filter { it.isDigit() }
        val cleanNew = newPin.filter { it.isDigit() }
        val cleanConfirm = confirmPin.filter { it.isDigit() }

        if (cleanOld.length !in 5..6) {
            draftState.update { it.copy(feedbackMessage = "Masukkan PIN Pemilik saat ini.") }
            return
        }
        if (cleanNew.length != 6) {
            draftState.update { it.copy(feedbackMessage = "PIN Pemilik baru harus tepat 6 digit angka.") }
            return
        }
        if (cleanNew != cleanConfirm) {
            draftState.update { it.copy(feedbackMessage = "Konfirmasi PIN baru tidak cocok.") }
            return
        }

        viewModelScope.launch {
            val updated = repository.updateOwnerPin(cleanOld, cleanNew)
            if (updated) {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        feedbackMessage = "PIN Pemilik 6 digit berhasil diperbarui."
                    )
                }
                onSuccess()
            } else {
                draftState.update { it.copy(feedbackMessage = "PIN Pemilik lama tidak sesuai.") }
            }
        }
    }

    fun updateNamaPemilik(namaBaru: String, onSuccess: () -> Unit = {}) {
        val current = uiState.value.pengaturan
        if (!current.activeRole.equals("OWNER", ignoreCase = true)) {
            draftState.update {
                it.copy(feedbackMessage = "Hanya mode Pemilik yang dapat mengubah Nama Pemilik.")
            }
            return
        }
        val cleanName = namaBaru.trim()
        if (cleanName.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Nama pemilik tidak boleh kosong.") }
            return
        }
        viewModelScope.launch {
            autoSaveJob?.cancel()
            val fresh = repository.getPengaturanOnce()
            if (!fresh.activeRole.equals("OWNER", ignoreCase = true)) {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        feedbackMessage = "Hanya mode Pemilik yang dapat mengubah Nama Pemilik."
                    )
                }
                return@launch
            }
            val updated = repository.updateNamaPemilik(cleanName)
            if (updated) {
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        feedbackMessage = "Nama pemilik berhasil diperbarui menjadi '$cleanName'."
                    )
                }
                onSuccess()
            } else {
                draftState.update { it.copy(feedbackMessage = "Nama pemilik gagal diperbarui.") }
            }
        }
    }

    fun verifyOwnerPin(inputPin: String): Boolean {
        val current = uiState.value.pengaturan
        val cleanPin = inputPin.filter { it.isDigit() }
        return current.hasOwnerPin() && current.ownerPin == cleanPin
    }

    // --- Manajemen Kategori ---
    fun onNewKategoriInputChange(value: String) {
        draftState.update { it.copy(newKategoriInput = value) }
    }

    fun addKategori() {
        val nama = draftState.value.newKategoriInput.trim()
        if (nama.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Nama kategori tidak boleh kosong.") }
            return
        }
        val exists = uiState.value.kategoriList.any { it.nama.equals(nama, ignoreCase = true) }
        if (exists) {
            draftState.update { it.copy(feedbackMessage = "Kategori '$nama' sudah ada.") }
            return
        }
        viewModelScope.launch {
            repository.addKategori(nama)
            draftState.update {
                it.copy(
                    newKategoriInput = "",
                    feedbackMessage = "Kategori '$nama' ditambahkan."
                )
            }
        }
    }

    fun renameKategori(kategori: Kategori, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Nama kategori tidak boleh kosong.") }
            return
        }
        val duplicate = uiState.value.kategoriList.any {
            it.id != kategori.id && it.nama.equals(clean, ignoreCase = true)
        }
        if (duplicate) {
            draftState.update { it.copy(feedbackMessage = "Kategori '$clean' sudah digunakan.") }
            return
        }
        viewModelScope.launch {
            repository.renameKategori(kategori, clean)
            draftState.update { it.copy(feedbackMessage = "Kategori diperbarui menjadi '$clean'.") }
        }
    }

    fun deleteKategori(kategori: Kategori) {
        viewModelScope.launch {
            if (uiState.value.kategoriList.size <= 1) {
                draftState.update { it.copy(feedbackMessage = "Minimal harus ada 1 kategori menu.") }
                return@launch
            }
            val usedCount = repository.countMenusByKategori(kategori.nama)
            repository.deleteKategori(kategori)
            val note = if (usedCount > 0) {
                " ($usedCount menu perlu diperbarui kategorinya jika perlu)"
            } else ""
            draftState.update { it.copy(feedbackMessage = "Kategori '${kategori.nama}' dihapus.$note") }
        }
    }

    fun moveKategoriUp(index: Int) {
        val list = uiState.value.kategoriList
        if (index <= 0 || index >= list.size) return
        val current = list[index]
        val previous = list[index - 1]
        viewModelScope.launch {
            if (current.urutan == previous.urutan) {
                repository.swapKategoriUrutan(
                    previous.copy(urutan = index - 1),
                    current.copy(urutan = index)
                )
            } else {
                repository.swapKategoriUrutan(current, previous)
            }
        }
    }

    fun moveKategoriDown(index: Int) {
        val list = uiState.value.kategoriList
        if (index < 0 || index >= list.lastIndex) return
        val current = list[index]
        val next = list[index + 1]
        viewModelScope.launch {
            if (current.urutan == next.urutan) {
                repository.swapKategoriUrutan(
                    current.copy(urutan = index),
                    next.copy(urutan = index + 1)
                )
            } else {
                repository.swapKategoriUrutan(current, next)
            }
        }
    }

    // --- Pengaturan Toko, Tampilan, Notifikasi & Struk ---
    private fun updatePengaturanField(
        transform: (PengaturanToko) -> PengaturanToko,
        saveImmediately: Boolean = false
    ) {
        val current = uiState.value.pengaturan
        val updated = transform(current)
        draftState.update { it.copy(editedPengaturan = updated) }
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            if (!saveImmediately) {
                delay(450L)
            }
            repository.saveUserPengaturan(updated)
            draftState.update { draft ->
                if (draft.editedPengaturan == updated) {
                    draft.copy(editedPengaturan = null)
                } else draft
            }
        }
    }

    fun onNamaTokoChange(value: String) = updatePengaturanField({ it.copy(namaToko = value) })
    fun onNamaPemilikChange(value: String) {
        if (!uiState.value.pengaturan.activeRole.equals("OWNER", ignoreCase = true)) return
        updatePengaturanField({ current ->
            val resolvedActiveName = value.trim().ifBlank { "Pemilik" }
            current.copy(
                namaPemilik = value,
                activeKaryawanNama = resolvedActiveName
            )
        })
    }
    fun onAlamatChange(value: String) = updatePengaturanField({ it.copy(alamatDanTelepon = value) })
    fun onNomorHpChange(value: String) = updatePengaturanField({ it.copy(nomorHp = value) })
    fun onHeaderTambahanChange(value: String) = updatePengaturanField({ it.copy(headerTambahan = value) })
    fun onFooterStrukChange(value: String) = updatePengaturanField({ it.copy(footerStruk = value) })
    fun onTampilkanLogoChange(show: Boolean) = updatePengaturanField({ it.copy(tampilkanLogo = show) }, saveImmediately = true)
    fun onAutoPrintStrukChange(enabled: Boolean) = updatePengaturanField({ it.copy(autoPrintStruk = enabled) }, saveImmediately = true)
    fun onJumlahSalinanStrukChange(copies: Int) = updatePengaturanField({ it.copy(jumlahSalinanStruk = copies.coerceIn(1, 5)) }, saveImmediately = true)
    fun onAutoPrintTiketDapurChange(enabled: Boolean) = updatePengaturanField({ it.copy(autoPrintTiketDapur = enabled) }, saveImmediately = true)
    fun onDefaultKasirGridChange(isGrid: Boolean) = updatePengaturanField({ it.copy(defaultKasirGrid = isGrid) }, saveImmediately = true)
    fun onNotifStokMenipisChange(enabled: Boolean) = updatePengaturanField({ it.copy(notifStokMenipis = enabled) }, saveImmediately = true)
    fun onShiftUseModalAwalChange(enabled: Boolean) = updatePengaturanField({ it.copy(shiftUseModalAwal = enabled) }, saveImmediately = true)
    fun onPersenStokMenipisChange(persen: Int) = updatePengaturanField({ it.copy(persenStokMenipis = persen.coerceIn(1, 99)) }, saveImmediately = true)
    fun onThemeModeChange(themeMode: String) = updatePengaturanField({ it.copy(themeMode = themeMode) }, saveImmediately = true)
    fun onAccentThemeChange(accentTheme: String) = updatePengaturanField({ it.copy(accentTheme = accentTheme) }, saveImmediately = true)
    fun onPajakPersenChange(persen: Double) = updatePengaturanField({ it.copy(pajakPersen = persen.coerceIn(0.0, 100.0)) })
    fun onServiceChargePersenChange(persen: Double) = updatePengaturanField({ it.copy(serviceChargePersen = persen.coerceIn(0.0, 100.0)) })
    fun onCashRoundingStepChange(step: Int) = updatePengaturanField(
        { it.copy(cashRoundingStep = CashRoundingHelper.normalizeStep(step)) },
        saveImmediately = true
    )
    fun onCashRoundingModeChange(mode: String) = updatePengaturanField(
        { it.copy(cashRoundingMode = CashRoundingMode.fromCode(mode).code) },
        saveImmediately = true
    )

    fun saveStrukSettingsNow() {
        autoSaveJob?.cancel()
        val current = uiState.value.pengaturan
        val isOwnerMode = current.activeRole.equals("OWNER", ignoreCase = true)
        val cleanOwnerName = current.resolvedNamaPemilik()
        val normalized = if (isOwnerMode) {
            current.copy(
                namaPemilik = cleanOwnerName,
                activeKaryawanNama = cleanOwnerName
            )
        } else {
            current
        }
        viewModelScope.launch {
            draftState.update { it.copy(isSavingStruk = true) }
            repository.saveUserPengaturan(normalized)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    isSavingStruk = false,
                    feedbackMessage = "Pengaturan toko & pembayaran berhasil disimpan."
                )
            }
        }
    }

    fun saveLogoFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            draftState.update { it.copy(isSavingLogo = true) }
            try {
                val savedPath = withTimeoutOrNull(15_000L) {
                    withContext(Dispatchers.IO) {
                        copyAndScaleImageToInternalStorage(
                            context = appContext,
                            uri = uri,
                            prefix = "store_logo_",
                            maxDimPx = MAX_LOGO_DIMENSION_PX
                        )
                    }
                }
                if (savedPath == null) {
                    draftState.update {
                        it.copy(
                            isSavingLogo = false,
                            feedbackMessage = "Gagal membaca gambar logo. Coba pilih file PNG atau JPG lain."
                        )
                    }
                    return@launch
                }
                val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
                val oldPath = basePengaturan.logoPath
                if (oldPath.isNotBlank() && oldPath != savedPath) {
                    withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
                }
                val updated = basePengaturan.copy(
                    logoPath = savedPath,
                    tampilkanLogo = true
                )
                autoSaveJob?.cancel()
                repository.saveUserPengaturan(updated)
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        isSavingLogo = false,
                        feedbackMessage = "Logo toko berhasil diperbarui."
                    )
                }
            } catch (_: Throwable) {
                draftState.update {
                    it.copy(
                        isSavingLogo = false,
                        feedbackMessage = "Gagal menyimpan logo toko. Silakan coba gambar lain."
                    )
                }
            } finally {
                draftState.update { it.copy(isSavingLogo = false) }
            }
        }
    }

    fun removeLogo(context: Context) {
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val oldPath = basePengaturan.logoPath
            if (oldPath.isNotBlank()) {
                withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
            }
            val updated = basePengaturan.copy(logoPath = "", tampilkanLogo = false)
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Logo toko dihapus."
                )
            }
        }
    }

    fun saveQrisFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            draftState.update { it.copy(isSavingQris = true) }
            try {
                val result = withTimeoutOrNull(15_000L) {
                    withContext(Dispatchers.IO) {
                        saveAndDecodeQrisFromUri(appContext, uri)
                    }
                }
                if (result == null) {
                    draftState.update {
                        it.copy(
                            isSavingQris = false,
                            feedbackMessage = "Gagal membaca gambar QRIS. Coba pilih file PNG atau JPG lain."
                        )
                    }
                    return@launch
                }
                val (savedPath, decodedPayload) = result
                val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
                val oldPath = basePengaturan.qrisImagePath
                if (oldPath.isNotBlank() && oldPath != savedPath) {
                    withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
                }

                val validation = decodedPayload?.let { QrisDynamicGenerator.validatePayload(it) }
                val updated = if (validation != null && validation.isValid) {
                    basePengaturan.copy(
                        qrisImagePath = savedPath,
                        qrisStaticPayload = validation.normalizedPayload
                    )
                } else {
                    basePengaturan.copy(qrisImagePath = savedPath)
                }
                autoSaveJob?.cancel()
                repository.saveUserPengaturan(updated)

                val feedback = when {
                    validation != null && validation.isValid -> {
                        val merchantLabel = validation.merchantName?.let { " ($it)" }.orEmpty()
                        "Gambar QRIS disimpan & payload QRIS dinamis$merchantLabel berhasil diekstrak."
                    }
                    decodedPayload != null -> {
                        "Gambar QRIS disimpan, namun isi QR bukan standar QRIS EMVCo (${validation?.errorMessage ?: "format tidak dikenal"})."
                    }
                    else -> {
                        "Gambar QRIS disimpan (mode statis)."
                    }
                }
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        isSavingQris = false,
                        feedbackMessage = feedback
                    )
                }
            } catch (_: Throwable) {
                draftState.update {
                    it.copy(
                        isSavingQris = false,
                        feedbackMessage = "Gagal menyimpan gambar QRIS toko."
                    )
                }
            } finally {
                draftState.update { it.copy(isSavingQris = false) }
            }
        }
    }

    fun saveQrisStaticPayload(rawPayload: String) {
        val normalized = QrisDynamicGenerator.normalizeRawPayload(rawPayload)
        if (normalized.isEmpty()) {
            clearQrisStaticPayload()
            return
        }
        val validation = QrisDynamicGenerator.validatePayload(normalized)
        if (!validation.isValid) {
            draftState.update {
                it.copy(
                    feedbackMessage = validation.errorMessage
                        ?: "Payload QRIS tidak valid. Periksa kembali format string EMVCo."
                )
            }
            return
        }
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val updated = basePengaturan.copy(qrisStaticPayload = validation.normalizedPayload)
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            val merchantSuffix = validation.merchantName?.let { " ($it)" }.orEmpty()
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Payload QRIS statis$merchantSuffix disimpan. Nominal QRIS dinamis aktif saat checkout."
                )
            }
        }
    }

    fun clearQrisStaticPayload() {
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val updated = basePengaturan.copy(qrisStaticPayload = "")
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Payload QRIS dinamis dihapus."
                )
            }
        }
    }

    fun removeQris(context: Context) {
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val oldPath = basePengaturan.qrisImagePath
            if (oldPath.isNotBlank()) {
                withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
            }
            val updated = basePengaturan.copy(qrisImagePath = "", qrisStaticPayload = "")
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "QRIS toko dihapus."
                )
            }
        }
    }

    // --- Backup & Pemulihan Lokal ---
    fun loadBackups(context: Context) {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { DatabaseBackupHelper.listBackups(context) }
            draftState.update { it.copy(backupFiles = list) }
        }
    }

    fun setBackupFolder(treeUri: Uri) {
        val label = DatabaseBackupHelper.formatTreeUriLabel(treeUri)
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val updated = basePengaturan.copy(
                backupFolderUri = treeUri.toString(),
                backupFolderLabel = label
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Lokasi backup diatur ke: $label"
                )
            }
        }
    }

    fun clearBackupFolder() {
        viewModelScope.launch {
            val basePengaturan = draftState.value.editedPengaturan ?: repository.getPengaturanOnce()
            val updated = basePengaturan.copy(
                backupFolderUri = "",
                backupFolderLabel = ""
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Lokasi backup dikembalikan ke default (${DatabaseBackupHelper.getDefaultInternalStorageLabel()})."
                )
            }
        }
    }

    fun backupNow(context: Context) {
        viewModelScope.launch {
            draftState.update { it.copy(isBackingUp = true) }
            val currentPengaturan = uiState.value.pengaturan
            val result = withContext(Dispatchers.IO) {
                DatabaseBackupHelper.createBackup(
                    context = context,
                    customFolderUri = currentPengaturan.backupFolderUri,
                    customFolderLabel = currentPengaturan.backupFolderLabel
                )
            }
            result.onSuccess { saveResult ->
                val info = saveResult.backupInfo
                val updated = currentPengaturan.copy(lastBackupAt = info.createdAt)
                autoSaveJob?.cancel()
                repository.saveUserPengaturan(updated)
                val list = withContext(Dispatchers.IO) { DatabaseBackupHelper.listBackups(context) }
                val message = if (saveResult.fallbackReason != null) {
                    "${saveResult.fallbackReason} File: ${info.fileName} (${saveResult.savedLocationLabel})"
                } else {
                    "Backup tersimpan di ${saveResult.savedLocationLabel}: ${info.fileName}"
                }
                draftState.update {
                    it.copy(
                        editedPengaturan = null,
                        backupFiles = list,
                        isBackingUp = false,
                        feedbackMessage = message
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isBackingUp = false,
                        feedbackMessage = "Gagal membuat backup: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun shareBackup(context: Context, filePath: String) {
        DatabaseBackupHelper.shareBackup(context, filePath).onFailure { err ->
            draftState.update {
                it.copy(feedbackMessage = "Gagal membagikan backup: ${err.localizedMessage}")
            }
        }
    }

    fun deleteBackup(context: Context, filePath: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { DatabaseBackupHelper.deleteBackup(filePath) }
            val list = withContext(Dispatchers.IO) { DatabaseBackupHelper.listBackups(context) }
            draftState.update {
                it.copy(
                    backupFiles = list,
                    feedbackMessage = "File backup dihapus."
                )
            }
        }
    }

    fun restoreFromBackupFile(context: Context, filePath: String) {
        viewModelScope.launch {
            draftState.update { it.copy(isRestoring = true) }
            val res = withContext(Dispatchers.IO) {
                DatabaseBackupHelper.restoreFromFile(context, filePath)
            }
            res.onSuccess {
                draftState.update {
                    it.copy(
                        isRestoring = false,
                        shouldRecreateApp = true,
                        feedbackMessage = "Data berhasil dipulihkan."
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isRestoring = false,
                        feedbackMessage = err.localizedMessage ?: "Gagal memulihkan backup."
                    )
                }
            }
        }
    }

    fun restoreFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            draftState.update { it.copy(isRestoring = true) }
            val res = withContext(Dispatchers.IO) {
                DatabaseBackupHelper.restoreFromUri(context, uri)
            }
            res.onSuccess {
                draftState.update {
                    it.copy(
                        isRestoring = false,
                        shouldRecreateApp = true,
                        feedbackMessage = "Database berhasil dipulihkan dari file."
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isRestoring = false,
                        feedbackMessage = err.localizedMessage ?: "File backup tidak valid."
                    )
                }
            }
        }
    }

    // --- Pengaturan Umum & Perangkat ---
    fun setDefaultPrinter(printer: PairedPrinterDevice) {
        viewModelScope.launch {
            val updated = uiState.value.pengaturan.copy(
                defaultPrinterName = printer.name,
                defaultPrinterAddress = printer.address
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Printer Kasir default diatur ke ${printer.name}."
                )
            }
        }
    }

    fun clearDefaultPrinter() {
        viewModelScope.launch {
            val updated = uiState.value.pengaturan.copy(
                defaultPrinterName = "",
                defaultPrinterAddress = ""
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Printer Kasir default dihapus."
                )
            }
        }
    }

    fun setKitchenPrinter(printer: PairedPrinterDevice) {
        viewModelScope.launch {
            val updated = uiState.value.pengaturan.copy(
                kitchenPrinterName = printer.name,
                kitchenPrinterAddress = printer.address
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Printer Bar/Dapur diatur ke ${printer.name}."
                )
            }
        }
    }

    fun clearKitchenPrinter() {
        viewModelScope.launch {
            val updated = uiState.value.pengaturan.copy(
                kitchenPrinterName = "",
                kitchenPrinterAddress = ""
            )
            autoSaveJob?.cancel()
            repository.saveUserPengaturan(updated)
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    feedbackMessage = "Printer Bar/Dapur dihapus. Tiket dapur akan mengikuti Printer Kasir."
                )
            }
        }
    }

    fun testPrintDefaultPrinter(context: Context) {
        val current = uiState.value.pengaturan
        if (current.defaultPrinterAddress.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Pilih Printer Kasir default terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isTestingPrint = true) }
            val pairedResult = BluetoothPrinterHelper.getPairedPrinters(context)
            pairedResult.onFailure { err ->
                draftState.update {
                    it.copy(
                        isTestingPrint = false,
                        feedbackMessage = err.message ?: "Gagal mengakses Bluetooth."
                    )
                }
            }.onSuccess { devices ->
                val target = devices.find { it.address == current.defaultPrinterAddress }
                if (target == null) {
                    draftState.update {
                        it.copy(
                            isTestingPrint = false,
                            feedbackMessage = "Printer '${current.defaultPrinterName}' tidak ditemukan di daftar perangkat ter-pairing."
                        )
                    }
                    return@onSuccess
                }
                val printRes = BluetoothPrinterHelper.printTestPage(context, target, current)
                draftState.update {
                    it.copy(
                        isTestingPrint = false,
                        feedbackMessage = printRes.fold(
                            onSuccess = { "Test print berhasil dikirim ke ${target.name}." },
                            onFailure = { e -> e.message ?: "Test print gagal." }
                        )
                    )
                }
            }
        }
    }

    fun testPrintKitchenPrinter(context: Context) {
        val current = uiState.value.pengaturan
        val targetAddress = BluetoothPrinterHelper.resolveKitchenPrinterAddress(current)
        if (targetAddress.isBlank()) {
            draftState.update { it.copy(feedbackMessage = "Pilih Printer Bar/Dapur atau Printer Kasir terlebih dahulu.") }
            return
        }
        val targetName = if (current.kitchenPrinterAddress.isNotBlank()) {
            current.kitchenPrinterName.ifBlank { "Printer Bar/Dapur" }
        } else {
            current.defaultPrinterName.ifBlank { "Printer Kasir" }
        }
        viewModelScope.launch {
            draftState.update { it.copy(isTestingKitchenPrint = true) }
            val pairedResult = BluetoothPrinterHelper.getPairedPrinters(context)
            pairedResult.onFailure { err ->
                draftState.update {
                    it.copy(
                        isTestingKitchenPrint = false,
                        feedbackMessage = err.message ?: "Gagal mengakses Bluetooth."
                    )
                }
            }.onSuccess { devices ->
                val target = devices.find { it.address.equals(targetAddress, ignoreCase = true) }
                if (target == null) {
                    draftState.update {
                        it.copy(
                            isTestingKitchenPrint = false,
                            feedbackMessage = "Printer '$targetName' tidak ditemukan di daftar perangkat ter-pairing."
                        )
                    }
                    return@onSuccess
                }
                val printRes = BluetoothPrinterHelper.printKitchenTestPage(context, target, current)
                draftState.update {
                    it.copy(
                        isTestingKitchenPrint = false,
                        feedbackMessage = printRes.fold(
                            onSuccess = { "Test print tiket dapur berhasil dikirim ke ${target.name}." },
                            onFailure = { e -> e.message ?: "Test print printer dapur gagal." }
                        )
                    )
                }
            }
        }
    }

    fun resetDataTransaksi() {
        viewModelScope.launch {
            draftState.update { it.copy(isResetting = true) }
            val result = repository.clearAllTransaksiData()
            val message = result.fold(
                onSuccess = {
                    "Seluruh riwayat transaksi, kas kecil, waste, dan hold order berhasil dihapus."
                },
                onFailure = { err ->
                    "Riwayat transaksi lokal dihapus, namun reset cloud tertunda (${err.message ?: "periksa koneksi"})."
                }
            )
            draftState.update {
                it.copy(
                    isResetting = false,
                    feedbackMessage = message
                )
            }
        }
    }

    fun resetSemuaDatabase(context: Context) {
        viewModelScope.launch {
            autoSaveJob?.cancel()
            draftState.update { it.copy(isResetting = true) }
            withContext(Dispatchers.IO) {
                context.filesDir.listFiles()?.filter {
                    it.name.startsWith("store_logo_") || it.name.startsWith("store_qris_")
                }?.forEach {
                    runCatching { it.delete() }
                }
            }
            val result = repository.resetAllDatabase()
            val message = result.fold(
                onSuccess = {
                    "Semua data & item berhasil dihapus tanpa mengeluarkan akun."
                },
                onFailure = { err ->
                    "Data lokal berhasil direset tanpa logout, namun penghapusan cloud tertunda (${err.message ?: "periksa koneksi"})."
                }
            )
            draftState.update {
                it.copy(
                    editedPengaturan = null,
                    newKategoriInput = "",
                    isResetting = false,
                    feedbackMessage = message
                )
            }
        }
    }

    private fun saveAndDecodeQrisFromUri(context: Context, uri: Uri): Pair<String, String?>? {
        var decodedBitmap: Bitmap? = null
        var finalBitmap: Bitmap? = null
        return try {
            decodedBitmap = decodeScaledBitmapFromUri(context, uri, MAX_QRIS_DECODE_DIMENSION_PX) ?: return null
            if (decodedBitmap.width <= 0 || decodedBitmap.height <= 0) return null

            val decodedPayload = runCatching {
                QrisDynamicGenerator.decodeQrFromBitmap(decodedBitmap)
            }.getOrNull()

            val maxSide = maxOf(decodedBitmap.width, decodedBitmap.height)
            finalBitmap = if (maxSide > MAX_QRIS_DIMENSION_PX) {
                val scale = MAX_QRIS_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val targetW = (decodedBitmap.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decodedBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decodedBitmap, targetW, targetH, true)
            } else {
                decodedBitmap
            }

            val dir = context.filesDir.apply { mkdirs() }
            val destFile = File(dir, "store_qris_${System.currentTimeMillis()}.png")
            FileOutputStream(destFile).use { out ->
                val compressed = finalBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                if (!compressed) {
                    runCatching { destFile.delete() }
                    return null
                }
                out.flush()
            }
            if (!destFile.exists() || destFile.length() <= 0L) {
                runCatching { destFile.delete() }
                return null
            }
            destFile.absolutePath to decodedPayload
        } catch (_: Throwable) {
            null
        } finally {
            if (finalBitmap != null && finalBitmap !== decodedBitmap && !finalBitmap.isRecycled) {
                runCatching { finalBitmap.recycle() }
            }
            if (decodedBitmap != null && !decodedBitmap.isRecycled) {
                runCatching { decodedBitmap.recycle() }
            }
        }
    }

    private fun copyAndScaleImageToInternalStorage(
        context: Context,
        uri: Uri,
        prefix: String,
        maxDimPx: Int
    ): String? {
        var decodedBitmap: Bitmap? = null
        var finalBitmap: Bitmap? = null
        return try {
            decodedBitmap = decodeScaledBitmapFromUri(context, uri, maxDimPx) ?: return null
            if (decodedBitmap.width <= 0 || decodedBitmap.height <= 0) return null

            val maxSide = maxOf(decodedBitmap.width, decodedBitmap.height)
            finalBitmap = if (maxSide > maxDimPx) {
                val scale = maxDimPx.toFloat() / maxSide.toFloat()
                val targetW = (decodedBitmap.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decodedBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decodedBitmap, targetW, targetH, true)
            } else {
                decodedBitmap
            }

            val dir = context.filesDir.apply { mkdirs() }
            val destFile = File(dir, "$prefix${System.currentTimeMillis()}.png")
            FileOutputStream(destFile).use { out ->
                val compressed = finalBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                if (!compressed) {
                    runCatching { destFile.delete() }
                    return null
                }
                out.flush()
            }
            if (!destFile.exists() || destFile.length() <= 0L) {
                runCatching { destFile.delete() }
                return null
            }
            destFile.absolutePath
        } catch (_: Throwable) {
            null
        } finally {
            if (finalBitmap != null && finalBitmap !== decodedBitmap && !finalBitmap.isRecycled) {
                runCatching { finalBitmap.recycle() }
            }
            if (decodedBitmap != null && !decodedBitmap.isRecycled) {
                runCatching { decodedBitmap.recycle() }
            }
        }
    }

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val imageDecoderResult = try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    if (w > 0 && h > 0) {
                        val maxSide = maxOf(w, h)
                        if (maxSide > maxDimPx) {
                            val scale = maxDimPx.toFloat() / maxSide.toFloat()
                            decoder.setTargetSize(
                                (w * scale).toInt().coerceAtLeast(1),
                                (h * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                }
            } catch (_: Throwable) {
                null
            }
            if (imageDecoderResult != null) return imageDecoderResult
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimPx * 2 || bounds.outHeight / sampleSize > maxDimPx * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }

    companion object {
        private const val MAX_LOGO_DIMENSION_PX = 512
        private const val MAX_QRIS_DIMENSION_PX = 1024
        private const val MAX_QRIS_DECODE_DIMENSION_PX = 1600
    }
}
