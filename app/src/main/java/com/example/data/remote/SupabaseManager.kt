package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.repository.PosRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class ProfileDto(
    val id: String,
    val email: String = "",
    @SerialName("nama_toko") val namaToko: String = "",
    @SerialName("alamat_dan_telepon") val alamatDanTelepon: String = "",
    @SerialName("nama_pemilik") val namaPemilik: String = "Pemilik",
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class MenuSyncDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    val kategori: String = "Kopi",
    @SerialName("harga_jual") val hargaJual: Long = 0L,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("has_add_on") val hasAddOn: Boolean = false,
    @SerialName("is_produk_jadi") val isProdukJadi: Boolean = false,
    @SerialName("stok_langsung") val stokLangsung: Double = 0.0,
    @SerialName("stok_minimum_langsung") val stokMinimumLangsung: Double = 5.0,
    @SerialName("hpp_langsung") val hppLangsung: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class BahanBakuSyncDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    val satuan: String = "gram",
    val stok: Double = 0.0,
    @SerialName("harga_modal_per_satuan") val hargaModalPerSatuan: Double = 0.0,
    @SerialName("batas_minimum") val batasMinimum: Double = 150.0,
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class TransaksiSyncDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @SerialName("nomor_struk") val nomorStruk: String = "",
    @SerialName("waktu_transaksi") val waktuTransaksi: Long = 0L,
    val subtotal: Long = 0L,
    @SerialName("tipe_diskon") val tipeDiskon: String = "NOMINAL",
    @SerialName("nilai_diskon") val nilaiDiskon: Long = 0L,
    @SerialName("diskon_rupiah") val diskonRupiah: Long = 0L,
    @SerialName("total_bayar") val totalBayar: Long = 0L,
    @SerialName("total_hpp") val totalHpp: Long = 0L,
    @SerialName("metode_pembayaran") val metodePembayaran: String = "Tunai",
    @SerialName("uang_diterima") val uangDiterima: Long = 0L,
    val kembalian: Long = 0L,
    @SerialName("nama_pelanggan") val namaPelanggan: String = "",
    @SerialName("nama_kasir") val namaKasir: String = "Pemilik",
    @SerialName("tipe_pesanan") val tipePesanan: String = "Dine-In",
    @SerialName("nomor_meja") val nomorMeja: String = "",
    @SerialName("pajak_persen") val pajakPersen: Double = 0.0,
    @SerialName("pajak_rupiah") val pajakRupiah: Long = 0L,
    @SerialName("service_charge_persen") val serviceChargePersen: Double = 0.0,
    @SerialName("service_charge_rupiah") val serviceChargeRupiah: Long = 0L,
    @SerialName("nominal_tunai") val nominalTunai: Long = 0L,
    @SerialName("nominal_qris") val nominalQris: Long = 0L,
    @SerialName("is_void") val isVoid: Boolean = false,
    @SerialName("alasan_void") val alasanVoid: String = "",
    @SerialName("waktu_void") val waktuVoid: Long = 0L,
    @SerialName("void_oleh") val voidOleh: String = "",
    @SerialName("items_summary") val itemsSummary: String = ""
)

object SupabaseManager {

    private const val PLACEHOLDER_URL = "MASUKKAN_SUPABASE_URL_ANDA"
    private const val PLACEHOLDER_KEY = "MASUKKAN_SUPABASE_ANON_KEY_ANDA"

    private val syncMutex = Mutex()
    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private fun normalizedSupabaseUrl(): String {
        val raw = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        return when {
            raw.endsWith("/rest/v1", ignoreCase = true) -> raw.dropLast("/rest/v1".length)
            raw.endsWith("/auth/v1", ignoreCase = true) -> raw.dropLast("/auth/v1".length)
            else -> raw
        }
    }

    private val clientLazy: SupabaseClient? by lazy {
        if (!isConfigured()) {
            null
        } else {
            runCatching {
                createSupabaseClient(
                    supabaseUrl = normalizedSupabaseUrl(),
                    supabaseKey = BuildConfig.SUPABASE_ANON_KEY.trim()
                ) {
                    defaultSerializer = KotlinXSerializer(jsonFormat)
                    install(Auth)
                    install(Postgrest)
                }
            }.getOrNull()
        }
    }

    fun isConfigured(): Boolean {
        val url = normalizedSupabaseUrl()
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        val hasValidScheme = url.startsWith("https://", ignoreCase = true) ||
            url.startsWith("http://", ignoreCase = true)
        return hasValidScheme &&
            !url.contains(PLACEHOLDER_URL, ignoreCase = true) &&
            key.isNotBlank() &&
            !key.contains(PLACEHOLDER_KEY, ignoreCase = true)
    }

    private fun requireClient(): SupabaseClient {
        if (!isConfigured()) {
            throw IllegalStateException(
                "Konfigurasi Supabase belum diisi. Perbarui SUPABASE_URL dan SUPABASE_ANON_KEY di app/build.gradle.kts."
            )
        }
        return clientLazy ?: throw IllegalStateException(
            "Gagal menginisialisasi klien Supabase. Periksa format URL dan Anon Key."
        )
    }

    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(t)
    }

    suspend fun register(
        email: String,
        password: String,
        namaToko: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanEmail = email.trim()
            val cleanStore = namaToko.trim()
            require(cleanStore.isNotBlank()) { "Nama toko / kedai wajib diisi." }
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Format email tidak valid."
            }
            require(password.length >= 6) { "Password minimal 6 karakter." }

            val supabase = requireClient()
            val signUpUser = supabase.auth.signUpWith(Email) {
                this.email = cleanEmail
                this.password = password
                data = buildJsonObject {
                    put("nama_toko", cleanStore)
                }
            }

            val uid = signUpUser?.id
                ?: supabase.auth.currentUserOrNull()?.id
                ?: supabase.auth.currentSessionOrNull()?.user?.id
                ?: throw IllegalStateException("Pendaftaran gagal: ID akun tidak ditemukan.")

            // Simpan profil toko ke tabel profiles jika sesi sudah aktif
            if (supabase.auth.currentSessionOrNull() != null) {
                runCatching {
                    supabase.postgrest.from("profiles").upsert(
                        ProfileDto(
                            id = uid,
                            email = cleanEmail,
                            namaToko = cleanStore,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            uid
        }.mapFailureFriendly("Gagal membuat akun")
    }

    suspend fun login(
        email: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Format email tidak valid."
            }
            require(password.isNotEmpty()) { "Password wajib diisi." }

            val supabase = requireClient()
            supabase.auth.signInWith(Email) {
                this.email = cleanEmail
                this.password = password
            }

            supabase.auth.currentUserOrNull()?.id
                ?: supabase.auth.currentSessionOrNull()?.user?.id
                ?: throw IllegalStateException("Login gagal: sesi akun tidak ditemukan.")
        }.mapFailureFriendly("Gagal masuk ke akun")
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Format email tidak valid."
            }
            val supabase = requireClient()
            supabase.auth.resetPasswordForEmail(email = cleanEmail)
            Unit
        }.mapFailureFriendly("Gagal mengirim email reset password")
    }

    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (isConfigured()) {
                clientLazy?.auth?.signOut()
            }
            Unit
        }
    }

    suspend fun syncAllData(
        repository: PosRepository,
        userIdOverride: String? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatchingCancellable {
                val supabase = requireClient()
                val pengaturan = repository.getPengaturanOnce()
                val userId = (userIdOverride ?: pengaturan.userId).trim()
                require(userId.isNotBlank()) { "Akun toko belum login ke Supabase." }

                // 1. Pull pembaruan dari Cloud (Backoffice -> Lokal)
                val remoteMenus = runCatchingCancellable {
                    supabase.postgrest.from("menus")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<MenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteBahan = runCatchingCancellable {
                    supabase.postgrest.from("bahan_baku")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<BahanBakuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteProfiles = runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select {
                            filter { eq("id", userId) }
                        }
                        .decodeList<ProfileDto>()
                }.getOrDefault(emptyList())

                repository.mergePulledCloudUpdates(
                    remoteProfile = remoteProfiles.firstOrNull(),
                    remoteMenus = remoteMenus,
                    remoteBahan = remoteBahan
                )

                // 2. Push data lokal ke Cloud (Lokal -> Backoffice)
                val latestPengaturan = repository.getPengaturanOnce()
                val now = System.currentTimeMillis()

                supabase.postgrest.from("profiles").upsert(
                    ProfileDto(
                        id = userId,
                        email = latestPengaturan.userEmail,
                        namaToko = latestPengaturan.namaToko,
                        alamatDanTelepon = latestPengaturan.alamatDanTelepon,
                        namaPemilik = latestPengaturan.namaPemilik,
                        updatedAt = now
                    )
                )

                val remoteMenuByLocalId = remoteMenus.associateBy { it.localId }
                val remoteMenuByName = remoteMenus.associateBy { it.nama.trim().lowercase() }
                val localMenus = repository.getAllMenusOnce()
                val menusToPush = localMenus.filter { local ->
                    val remote = remoteMenuByLocalId[local.id]
                        ?: remoteMenuByName[local.nama.trim().lowercase()]
                    remote == null || local.updatedAt >= remote.updatedAt
                }.map { it.toSyncDto(userId) }

                if (menusToPush.isNotEmpty()) {
                    supabase.postgrest.from("menus").upsert(
                        menusToPush,
                        onConflict = "user_id,local_id"
                    )
                }

                val remoteBahanByLocalId = remoteBahan.associateBy { it.localId }
                val remoteBahanByName = remoteBahan.associateBy { it.nama.trim().lowercase() }
                val localBahan = repository.getAllBahanOnce()
                val bahanToPush = localBahan.filter { local ->
                    val remote = remoteBahanByLocalId[local.id]
                        ?: remoteBahanByName[local.nama.trim().lowercase()]
                    remote == null || local.updatedAt >= remote.updatedAt
                }.map { it.toSyncDto(userId) }

                if (bahanToPush.isNotEmpty()) {
                    supabase.postgrest.from("bahan_baku").upsert(
                        bahanToPush,
                        onConflict = "user_id,local_id"
                    )
                }

                val unsyncedTransaksi = repository.getAllTransaksiWithDetailsOnce()
                    .filter { !it.transaksi.isSynced }
                if (unsyncedTransaksi.isNotEmpty()) {
                    val transaksiDtos = unsyncedTransaksi.map { twd ->
                        val summary = twd.details.joinToString(", ") { detail ->
                            val addOnSuffix = if (detail.addOnsSummary.isNotBlank()) " (${detail.addOnsSummary})" else ""
                            "${detail.qty}x ${detail.namaMenu}$addOnSuffix"
                        }
                        twd.transaksi.toSyncDto(userId = userId, itemsSummary = summary)
                    }
                    supabase.postgrest.from("transaksi").upsert(
                        transaksiDtos,
                        onConflict = "user_id,nomor_struk"
                    )
                    repository.markTransaksiSynced(unsyncedTransaksi.map { it.transaksi.id })
                }

                repository.updateLastSyncTime(now)
                now
            }.mapFailureFriendly("Sinkronisasi gagal")
        }
    }

    suspend fun pullAllDataOnFreshLogin(
        repository: PosRepository,
        userId: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatchingCancellable {
                val supabase = requireClient()
                val cleanUserId = userId.trim()
                require(cleanUserId.isNotBlank()) { "ID akun kosong." }

                val remoteProfiles = runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select { filter { eq("id", cleanUserId) } }
                        .decodeList<ProfileDto>()
                }.getOrDefault(emptyList())

                val remoteMenus = runCatchingCancellable {
                    supabase.postgrest.from("menus")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<MenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteBahan = runCatchingCancellable {
                    supabase.postgrest.from("bahan_baku")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<BahanBakuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteTransaksi = runCatchingCancellable {
                    supabase.postgrest.from("transaksi")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<TransaksiSyncDto>()
                }.getOrDefault(emptyList())

                repository.importPulledCloudDataIfEmpty(
                    remoteProfile = remoteProfiles.firstOrNull(),
                    remoteMenus = remoteMenus,
                    remoteBahan = remoteBahan,
                    remoteTransaksi = remoteTransaksi
                )

                val syncTime = System.currentTimeMillis()
                repository.updateLastSyncTime(syncTime)
                syncTime
            }.mapFailureFriendly("Gagal mengunduh data toko dari cloud")
        }
    }

    private fun Menu.toSyncDto(userId: String): MenuSyncDto = MenuSyncDto(
        userId = userId,
        localId = id,
        nama = nama,
        kategori = kategori,
        hargaJual = hargaJual,
        isActive = isActive,
        hasAddOn = hasAddOn,
        isProdukJadi = isProdukJadi,
        stokLangsung = stokLangsung,
        stokMinimumLangsung = stokMinimumLangsung,
        hppLangsung = hppLangsung,
        updatedAt = updatedAt
    )

    private fun BahanBaku.toSyncDto(userId: String): BahanBakuSyncDto = BahanBakuSyncDto(
        userId = userId,
        localId = id,
        nama = nama,
        satuan = satuan,
        stok = stok,
        hargaModalPerSatuan = hargaModalPerSatuan,
        batasMinimum = batasMinimum,
        updatedAt = updatedAt
    )

    private fun Transaksi.toSyncDto(userId: String, itemsSummary: String): TransaksiSyncDto = TransaksiSyncDto(
        userId = userId,
        localId = id,
        nomorStruk = nomorStruk,
        waktuTransaksi = waktuTransaksi,
        subtotal = subtotal,
        tipeDiskon = tipeDiskon,
        nilaiDiskon = nilaiDiskon,
        diskonRupiah = diskonRupiah,
        totalBayar = totalBayar,
        totalHpp = totalHpp,
        metodePembayaran = metodePembayaran,
        uangDiterima = uangDiterima,
        kembalian = kembalian,
        namaPelanggan = namaPelanggan,
        namaKasir = namaKasir,
        tipePesanan = tipePesanan,
        nomorMeja = nomorMeja,
        pajakPersen = pajakPersen,
        pajakRupiah = pajakRupiah,
        serviceChargePersen = serviceChargePersen,
        serviceChargeRupiah = serviceChargeRupiah,
        nominalTunai = nominalTunai,
        nominalQris = nominalQris,
        isVoid = isVoid,
        alasanVoid = alasanVoid,
        waktuVoid = waktuVoid,
        voidOleh = voidOleh,
        itemsSummary = itemsSummary
    )

    private fun <T> Result<T>.mapFailureFriendly(prefix: String): Result<T> {
        val err = exceptionOrNull() ?: return this
        val raw = err.message.orEmpty()
        val friendly = when {
            raw.contains("Invalid login credentials", ignoreCase = true) ->
                "Email atau password salah."
            raw.contains("User already registered", ignoreCase = true) ||
                raw.contains("already been registered", ignoreCase = true) ->
                "Email sudah terdaftar. Silakan gunakan tab Masuk (Login)."
            raw.contains("Email not confirmed", ignoreCase = true) ->
                "Email belum dikonfirmasi. Periksa kotak masuk email Anda."
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "Koneksi internet tidak tersedia atau server tidak terjangkau."
            raw.contains("Konfigurasi Supabase belum diisi", ignoreCase = true) ->
                raw
            raw.isNotBlank() -> "$prefix: $raw"
            else -> "$prefix. Periksa koneksi internet Anda."
        }
        return Result.failure(IllegalStateException(friendly, err))
    }
}
