package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.repository.PosRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToLong

internal object FlexibleEpochMillisSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleEpochMillis", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return 0L
        val prim = element.jsonPrimitive
        if (!prim.isString) {
            return prim.contentOrNull?.toLongOrNull()
                ?: prim.contentOrNull?.toDoubleOrNull()?.toLong()
                ?: 0L
        }
        val raw = prim.content.trim()
        if (raw.isBlank()) return 0L
        raw.toLongOrNull()?.let { return it }
        return SupabaseTimestampHelper.parseIsoToMillis(raw)
    }
}

internal object FlexibleNullableEpochMillisSerializer : KSerializer<Long?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableEpochMillis", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull() else encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element.jsonPrimitive
        if (!prim.isString) {
            return prim.contentOrNull?.toLongOrNull()
                ?: prim.contentOrNull?.toDoubleOrNull()?.toLong()
        }
        val raw = prim.content.trim()
        if (raw.isBlank()) return null
        raw.toLongOrNull()?.let { return it }
        return SupabaseTimestampHelper.parseIsoToMillis(raw).takeIf { it > 0L }
    }
}

internal object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return ""
        return element.jsonPrimitive.contentOrNull.orEmpty()
    }
}

internal object FlexibleRoundLongSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleRoundLong", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return 0L
        val prim = element.jsonPrimitive
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return 0L
        return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.roundToLong() ?: 0L
    }
}

internal object SupabaseTimestampHelper {
    private val isoMillisRegex = Regex(
        """^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.(\d+))?(Z|[+-]\d{2}:?\d{2})?$"""
    )

    fun formatIsoUtc(epochMillis: Long): String {
        val safeMillis = if (epochMillis > 0L) epochMillis else System.currentTimeMillis()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(safeMillis))
    }

    fun parseIsoToMillis(raw: String): Long {
        val match = isoMillisRegex.find(raw.trim()) ?: return 0L
        val datePart = match.groupValues[1]
        val timePart = match.groupValues[2]
        val fracPart = match.groupValues[3].take(3).padEnd(3, '0')
        val tzPart = match.groupValues[4]

        val baseTimeMillis = runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse("${datePart}T$timePart.$fracPart")?.time ?: 0L
        }.getOrDefault(0L)
        if (baseTimeMillis <= 0L) return 0L

        if (tzPart.isBlank() || tzPart.equals("Z", ignoreCase = true)) {
            return baseTimeMillis
        }
        val cleanTz = tzPart.replace(":", "")
        if (cleanTz.length == 5 && (cleanTz[0] == '+' || cleanTz[0] == '-')) {
            val sign = if (cleanTz[0] == '+') 1L else -1L
            val hours = cleanTz.substring(1, 3).toLongOrNull() ?: 0L
            val mins = cleanTz.substring(3, 5).toLongOrNull() ?: 0L
            val offsetMillis = sign * ((hours * 60L) + mins) * 60_000L
            return baseTimeMillis - offsetMillis
        }
        return baseTimeMillis
    }
}

data class AuthResultData(
    val userId: String,
    val email: String,
    val username: String
)

@Serializable
data class ProfileDto(
    val id: String,
    val email: String = "",
    @SerialName("nama_toko") val namaToko: String = "",
    @SerialName("alamat_dan_telepon") val alamatDanTelepon: String = "",
    @SerialName("nama_pemilik") val namaPemilik: String = "Pemilik",
    val username: String = "",
    @SerialName("header_tambahan") val headerTambahan: String = "",
    @SerialName("footer_struk") val footerStruk: String = "",
    @SerialName("tampilkan_logo") val tampilkanLogo: Boolean = false,
    @SerialName("default_printer_name") val defaultPrinterName: String = "",
    @SerialName("default_printer_address") val defaultPrinterAddress: String = "",
    @SerialName("default_kasir_grid") val defaultKasirGrid: Boolean = false,
    @SerialName("notif_stok_menipis") val notifStokMenipis: Boolean = true,
    @SerialName("persen_stok_menipis") val persenStokMenipis: Int = 20,
    @SerialName("theme_mode") val themeMode: String = "LIGHT",
    @SerialName("accent_theme") val accentTheme: String = "QILO_BLUE",
    @SerialName("owner_pin") val ownerPin: String = "",
    @SerialName("security_question") val securityQuestion: String = "",
    @SerialName("security_answer") val securityAnswer: String = "",
    @SerialName("pajak_persen") val pajakPersen: Double = 0.0,
    @SerialName("service_charge_persen") val serviceChargePersen: Double = 0.0,
    @SerialName("shift_use_modal_awal") val shiftUseModalAwal: Boolean = true,
    @SerialName("auto_sync_enabled") val autoSyncEnabled: Boolean = true,
    @SerialName("backup_folder_uri") val backupFolderUri: String = "",
    @SerialName("backup_folder_label") val backupFolderLabel: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("last_backup_at") val lastBackupAt: Long = 0L,
    @SerialName("active_role") val activeRole: String = "OWNER",
    @SerialName("active_karyawan_nama") val activeKaryawanNama: String = "Pemilik",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class ProfileReadDto(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    @SerialName("nama_toko") val namaToko: String = "",
    @SerialName("alamat_dan_telepon") val alamatDanTelepon: String = "",
    @SerialName("alamat_toko") val alamatToko: String? = null,
    @SerialName("no_telepon") val noTelepon: String? = null,
    @SerialName("nama_pemilik") val namaPemilik: String = "Pemilik",
    @SerialName("header_tambahan") val headerTambahan: String? = null,
    @SerialName("footer_struk") val footerStruk: String? = null,
    @SerialName("catatan_struk") val catatanStruk: String? = null,
    @SerialName("tampilkan_logo") val tampilkanLogo: Boolean? = null,
    @SerialName("default_printer_name") val defaultPrinterName: String? = null,
    @SerialName("default_printer_address") val defaultPrinterAddress: String? = null,
    @SerialName("default_kasir_grid") val defaultKasirGrid: Boolean? = null,
    @SerialName("notif_stok_menipis") val notifStokMenipis: Boolean? = null,
    @SerialName("persen_stok_menipis") val persenStokMenipis: Int? = null,
    @SerialName("theme_mode") val themeMode: String? = null,
    @SerialName("accent_theme") val accentTheme: String? = null,
    @SerialName("owner_pin") val ownerPin: String? = null,
    @SerialName("security_question") val securityQuestion: String? = null,
    @SerialName("security_answer") val securityAnswer: String? = null,
    @SerialName("pajak_persen") val pajakPersen: Double? = null,
    @SerialName("service_charge_persen") val serviceChargePersen: Double? = null,
    @SerialName("shift_use_modal_awal") val shiftUseModalAwal: Boolean? = null,
    @SerialName("auto_sync_enabled") val autoSyncEnabled: Boolean? = null,
    @SerialName("backup_folder_uri") val backupFolderUri: String? = null,
    @SerialName("backup_folder_label") val backupFolderLabel: String? = null,
    @Serializable(with = FlexibleNullableEpochMillisSerializer::class)
    @SerialName("last_backup_at") val lastBackupAt: Long? = null,
    @SerialName("active_role") val activeRole: String? = null,
    @SerialName("active_karyawan_nama") val activeKaryawanNama: String? = null,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class KaryawanSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    val pin: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
private data class UsernameLookupDto(
    val email: String = "",
    val username: String = ""
)

@Serializable
data class KategoriSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    val urutan: Int = 0,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class ResepMenuSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("menu_id") val menuId: String = "",
    @SerialName("bahan_baku_id") val bahanBakuId: String = "",
    @SerialName("jumlah_pakai") val jumlahPakai: Double = 0.0
)

@Serializable
data class MenuSyncDto(
    val id: String = "",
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
    val hpp: Long = 0L,
    @SerialName("hpp_langsung") val hppLangsung: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class BahanBakuSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    val satuan: String = "gram",
    val stok: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("harga_modal_satuan") val hargaModalSatuan: Long = 0L,
    @SerialName("harga_modal_per_satuan") val hargaModalPerSatuan: Double = 0.0,
    @SerialName("batas_minimum") val batasMinimum: Double = 150.0,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class TransaksiSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @SerialName("nomor_struk") val nomorStruk: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_transaksi") val waktuTransaksi: Long = 0L,
    val subtotal: Long = 0L,
    @SerialName("tipe_diskon") val tipeDiskon: String = "NOMINAL",
    @SerialName("nilai_diskon") val nilaiDiskon: Long = 0L,
    @SerialName("diskon_rupiah") val diskonRupiah: Long = 0L,
    @SerialName("total_bayar") val totalBayar: Long = 0L,
    @SerialName("total_hpp") val totalHpp: Long = 0L,
    @SerialName("metode_bayar") val metodeBayar: String = "Tunai",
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
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_void") val waktuVoid: Long = 0L,
    @SerialName("void_oleh") val voidOleh: String = "",
    @SerialName("items_json") val itemsJson: String = "[]",
    @SerialName("items_summary") val itemsSummary: String = ""
)

@Serializable
data class WasteLogSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @SerialName("item_id") val itemId: String = "",
    @SerialName("nama_item") val namaItem: String = "",
    @SerialName("tipe_item") val tipeItem: String = "Bahan Baku",
    val jumlah: Double = 0.0,
    val satuan: String = "gram",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("estimasi_kerugian") val estimasiKerugian: Long = 0L,
    val keterangan: String = "",
    @SerialName("nama_kasir") val namaKasir: String = "Pemilik",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L
)

@Serializable
data class PengeluaranKasSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val waktu: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L,
    val keterangan: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val nominal: Long = 0L,
    @SerialName("metode_pembayaran") val metodePembayaran: String = "Cash",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class AddOnSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    val nama: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("harga_tambahan") val hargaTambahan: Long = 0L,
    @SerialName("is_active") val isActive: Boolean = true,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class ResepAddOnSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("add_on_id") val addOnId: String = "",
    @SerialName("bahan_baku_id") val bahanBakuId: String = "",
    @SerialName("jumlah_pakai") val jumlahPakai: Double = 0.0
)

@Serializable
data class MenuAddOnCrossRefSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("menu_id") val menuId: String = "",
    @SerialName("add_on_id") val addOnId: String = ""
)

@Serializable
data class ShiftKasirSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @SerialName("nama_kasir") val namaKasir: String = "Pemilik",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_buka") val waktuBuka: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_tutup") val waktuTutup: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("modal_awal") val modalAwal: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_penjualan_tunai") val totalPenjualanTunai: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_penjualan_qris") val totalPenjualanQris: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_kas_kecil_cash") val totalKasKecilCash: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("uang_diharapkan") val uangDiharapkan: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("uang_fisik_akhir") val uangFisikAkhir: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val selisih: Long = 0L,
    @SerialName("jumlah_transaksi") val jumlahTransaksi: Int = 0,
    val status: String = "BUKA",
    @SerialName("catatan_buka") val catatanBuka: String = "",
    @SerialName("catatan_tutup") val catatanTutup: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class LogStokSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("item_id") val itemId: String = "",
    @SerialName("nama_item") val namaItem: String = "",
    val satuan: String = "gram",
    @SerialName("tipe_aksi") val tipeAksi: String = "RESTOCK",
    @SerialName("kategori_item") val kategoriItem: String = "Bahan Baku",
    @SerialName("jumlah_tambah") val jumlahTambah: Double = 0.0,
    @SerialName("stok_sebelum") val stokSebelum: Double = 0.0,
    @SerialName("stok_sesudah") val stokSesudah: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_harga_beli") val totalHargaBeli: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val waktu: Long = 0L
)

@Serializable
data class HoldOrderSyncDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("local_id") val localId: Long = 0L,
    @SerialName("nama_pelanggan_atau_meja") val namaPelangganAtauMeja: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_hold") val waktuHold: Long = 0L,
    @SerialName("items_json") val itemsJson: String = "[]",
    @SerialName("tipe_diskon") val tipeDiskon: String = "NOMINAL",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("nilai_diskon") val nilaiDiskon: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_estimasi") val totalEstimasi: Long = 0L,
    @SerialName("tipe_pesanan") val tipePesanan: String = "Dine-In",
    @SerialName("nomor_meja") val nomorMeja: String = "",
    val catatan: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

object SupabaseManager {

    private const val PLACEHOLDER_URL = "MASUKKAN_SUPABASE_URL_ANDA"
    private const val PLACEHOLDER_KEY = "MASUKKAN_SUPABASE_ANON_KEY_ANDA"

    private val syncMutex = Mutex()
    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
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

    private const val AUTH_CACHE_PREFS = "qilo_auth_username_cache"
    private val usernameRegex = Regex("^[a-z0-9._-]{3,30}$")
    private val postgrestMissingColRegex = Regex("""Could not find the '([^']+)' column""", RegexOption.IGNORE_CASE)
    private val pgMissingColRegex = Regex("""column "([^"]+)"(?:\s+of relation|\s+does not exist)""", RegexOption.IGNORE_CASE)
    private val invalidIntSyntaxRegex = Regex("""invalid input syntax for type (?:bigint|integer|smallint):\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val invalidUuidSyntaxRegex = Regex("""invalid input syntax for type uuid:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val quotedValueRegex = Regex(""""([^"]+)"""")
    private val timestampColumns = setOf(
        "updated_at",
        "waktu_transaksi",
        "waktu_void",
        "tanggal",
        "waktu",
        "waktu_buka",
        "waktu_tutup",
        "waktu_hold",
        "last_backup_at"
    )

    private val unsupportedColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val isoTimestampColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val integerColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val remoteIdCache = ConcurrentHashMap<String, String>()

    private fun normalizeUsername(raw: String): String = raw.trim().lowercase()

    internal fun deterministicRemoteId(table: String, userId: String, localId: Long): String {
        val seed = "$table:${userId.trim()}:$localId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
    }

    internal fun deterministicResepId(userId: String, remoteMenuId: String, remoteBahanId: String): String {
        val seed = "resep_menu:${userId.trim()}:$remoteMenuId:$remoteBahanId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
    }

    internal fun deterministicResepAddOnId(userId: String, remoteAddOnId: String, remoteBahanId: String): String {
        val seed = "resep_add_on:${userId.trim()}:$remoteAddOnId:$remoteBahanId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
    }

    internal fun deterministicMenuAddOnId(userId: String, remoteMenuId: String, remoteAddOnId: String): String {
        val seed = "menu_add_on_cross_ref:${userId.trim()}:$remoteMenuId:$remoteAddOnId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
    }

    private fun cacheRemoteId(
        table: String,
        userId: String,
        localId: Long,
        nama: String,
        remoteId: String
    ) {
        val cleanUser = userId.trim()
        val cleanRemoteId = remoteId.trim()
        if (cleanUser.isBlank() || cleanRemoteId.isBlank()) return
        if (localId > 0L) {
            remoteIdCache["$table:$cleanUser:id:$localId"] = cleanRemoteId
        }
        val cleanNama = nama.trim().lowercase()
        if (cleanNama.isNotBlank()) {
            remoteIdCache["$table:$cleanUser:name:$cleanNama"] = cleanRemoteId
        }
    }

    private fun resolveRemoteId(
        table: String,
        userId: String,
        localId: Long,
        nama: String = ""
    ): String {
        val cleanUser = userId.trim()
        if (localId > 0L) {
            remoteIdCache["$table:$cleanUser:id:$localId"]?.let { return it }
        }
        val cleanNama = nama.trim().lowercase()
        if (cleanNama.isNotBlank()) {
            remoteIdCache["$table:$cleanUser:name:$cleanNama"]?.let { return it }
        }
        return deterministicRemoteId(table, cleanUser, localId)
    }

    internal fun extractMissingColumnName(message: String): String? {
        return postgrestMissingColRegex.find(message)?.groupValues?.getOrNull(1)?.trim()
            ?: pgMissingColRegex.find(message)?.groupValues?.getOrNull(1)?.trim()
    }

    internal fun transformRowForTable(
        table: String,
        rawRow: JsonObject,
        excludedCols: Set<String>,
        isoCols: Set<String>,
        intCols: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): JsonObject {
        val result = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
        val isVoid = rawRow["is_void"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: false

        for ((key, element) in rawRow) {
            if (key in excludedCols) continue
            val prim = element as? JsonPrimitive

            if (key in timestampColumns) {
                val epochVal = prim?.contentOrNull?.toLongOrNull() ?: 0L
                val shouldOmitZeroIso = (key == "waktu_void" && (!isVoid || epochVal <= 0L)) ||
                    ((key == "waktu_tutup" || key == "last_backup_at") && epochVal <= 0L)
                if (shouldOmitZeroIso && key in isoCols) {
                    continue
                }
                if (key in isoCols) {
                    val effectiveMillis = if (epochVal > 0L) epochVal else nowMillis
                    result[key] = JsonPrimitive(SupabaseTimestampHelper.formatIsoUtc(effectiveMillis))
                } else {
                    val effectiveMillis = if (key == "updated_at" && epochVal <= 0L) nowMillis else epochVal
                    result[key] = JsonPrimitive(effectiveMillis)
                }
                continue
            }

            if (key in intCols && prim != null && !prim.isString) {
                val asDouble = prim.contentOrNull?.toDoubleOrNull()
                if (asDouble != null) {
                    result[key] = JsonPrimitive(asDouble.toLong())
                    continue
                }
            }

            result[key] = element
        }
        return JsonObject(result)
    }

    internal fun adaptSchemaStateFromError(
        table: String,
        sentRowSample: JsonObject,
        errorMessage: String,
        excludedCols: MutableSet<String>,
        isoCols: MutableSet<String>,
        intCols: MutableSet<String>
    ): Boolean {
        val missingCol = extractMissingColumnName(errorMessage)
        if (missingCol != null && excludedCols.add(missingCol)) {
            return true
        }

        val isDateTimeError = errorMessage.contains("date/time field value out of range", ignoreCase = true) ||
            errorMessage.contains("timestamp out of range", ignoreCase = true) ||
            errorMessage.contains("invalid input syntax for type timestamp", ignoreCase = true) ||
            errorMessage.contains("invalid input syntax for type date", ignoreCase = true) ||
            errorMessage.contains("datestyle", ignoreCase = true)
        if (isDateTimeError) {
            val failingValue = quotedValueRegex.find(errorMessage)?.groupValues?.getOrNull(1)
            val matchedTsCols = timestampColumns.filter { col ->
                col in sentRowSample && col !in isoCols &&
                    (failingValue == null || sentRowSample[col]?.jsonPrimitive?.contentOrNull == failingValue)
            }
            val colsToConvert = matchedTsCols.ifEmpty {
                timestampColumns.filter { col -> col in sentRowSample && col !in isoCols }
            }
            if (colsToConvert.isNotEmpty() && isoCols.addAll(colsToConvert)) {
                return true
            }
        }

        val intMatch = invalidIntSyntaxRegex.find(errorMessage)
        if (intMatch != null) {
            val badVal = intMatch.groupValues[1]
            // Jika kolom timestamp ISO dikirim ke kolom bigint, kembalikan ke epoch millis
            val matchedIsoCol = isoCols.firstOrNull { col ->
                sentRowSample[col]?.jsonPrimitive?.contentOrNull == badVal
            }
            if (matchedIsoCol != null) {
                isoCols.remove(matchedIsoCol)
                return true
            }
            // Jika id atau item_id berbentuk UUID/string tetapi tabel memakai bigint auto-increment, kecualikan kolom tersebut
            val idVal = (sentRowSample["id"] as? JsonPrimitive)?.contentOrNull
            if (idVal != null && idVal == badVal && idVal.toLongOrNull() == null && excludedCols.add("id")) {
                return true
            }
            val itemIdVal = (sentRowSample["item_id"] as? JsonPrimitive)?.contentOrNull
            if (itemIdVal != null && itemIdVal == badVal && itemIdVal.toLongOrNull() == null && excludedCols.add("item_id")) {
                return true
            }
            // Jika angka desimal (.0) dikirim ke kolom integer/bigint, konversi ke Long
            val matchedDoubleCol = sentRowSample.entries.firstOrNull { (col, el) ->
                col !in intCols && (el as? JsonPrimitive)?.contentOrNull == badVal
            }?.key
            if (matchedDoubleCol != null && intCols.add(matchedDoubleCol)) {
                return true
            }
        }

        val uuidMatch = invalidUuidSyntaxRegex.find(errorMessage)
        if (uuidMatch != null) {
            val badVal = uuidMatch.groupValues[1]
            val matchedUuidCol = sentRowSample.entries.firstOrNull { (_, el) ->
                (el as? JsonPrimitive)?.contentOrNull == badVal
            }?.key
            if (matchedUuidCol != null && excludedCols.add(matchedUuidCol)) {
                return true
            }
        }

        return false
    }

    internal fun clearCachedSchemaAdaptationsForTest() {
        synchronized(unsupportedColumnsByTable) {
            unsupportedColumnsByTable.clear()
            isoTimestampColumnsByTable.clear()
            integerColumnsByTable.clear()
        }
        remoteIdCache.clear()
    }

    private fun getTableSchemaSets(table: String): Triple<MutableSet<String>, MutableSet<String>, MutableSet<String>> {
        return synchronized(unsupportedColumnsByTable) {
            Triple(
                unsupportedColumnsByTable.getOrPut(table) { mutableSetOf() }.toMutableSet(),
                isoTimestampColumnsByTable.getOrPut(table) { mutableSetOf() }.toMutableSet(),
                integerColumnsByTable.getOrPut(table) { mutableSetOf() }.toMutableSet()
            )
        }
    }

    private fun saveTableSchemaSets(
        table: String,
        excluded: Set<String>,
        isoCols: Set<String>,
        intCols: Set<String>
    ) {
        synchronized(unsupportedColumnsByTable) {
            unsupportedColumnsByTable.getOrPut(table) { mutableSetOf() }.addAll(excluded)
            val cachedIso = isoTimestampColumnsByTable.getOrPut(table) { mutableSetOf() }
            cachedIso.clear()
            cachedIso.addAll(isoCols)
            integerColumnsByTable.getOrPut(table) { mutableSetOf() }.addAll(intCols)
        }
    }

    private suspend fun upsertRowByRowFallback(
        supabase: SupabaseClient,
        table: String,
        rawObjects: List<JsonObject>,
        excluded: MutableSet<String>,
        isoCols: MutableSet<String>,
        intCols: MutableSet<String>
    ) {
        val userIdVal = rawObjects.firstOrNull()?.get("user_id")?.jsonPrimitive?.contentOrNull.orEmpty()
        val existingRemoteRows: List<JsonObject> = if (userIdVal.isNotBlank()) {
            runCatchingCancellable {
                supabase.postgrest.from(table)
                    .select { filter { eq("user_id", userIdVal) } }
                    .decodeList<JsonObject>()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val nowMillis = System.currentTimeMillis()
        for (rawRow in rawObjects) {
            val idVal = rawRow["id"]?.jsonPrimitive?.contentOrNull?.trim()
            val localIdVal = rawRow["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            val nomorStrukVal = rawRow["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()
            val namaVal = rawRow["nama"]?.jsonPrimitive?.contentOrNull?.trim()
            val menuIdVal = rawRow["menu_id"]?.jsonPrimitive?.contentOrNull?.trim()
            val addOnIdVal = rawRow["add_on_id"]?.jsonPrimitive?.contentOrNull?.trim()
            val bahanBakuIdVal = rawRow["bahan_baku_id"]?.jsonPrimitive?.contentOrNull?.trim()

            var matchedRemote = existingRemoteRows.firstOrNull { remote ->
                val remoteId = remote["id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteLocalId = remote["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                val remoteNomorStruk = remote["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteNama = remote["nama"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteMenuId = remote["menu_id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteAddOnId = remote["add_on_id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteBahanBakuId = remote["bahan_baku_id"]?.jsonPrimitive?.contentOrNull?.trim()

                when {
                    !idVal.isNullOrBlank() && !remoteId.isNullOrBlank() && remoteId == idVal -> true
                    localIdVal != null && localIdVal > 0L && remoteLocalId != null && remoteLocalId == localIdVal -> true
                    !menuIdVal.isNullOrBlank() && !addOnIdVal.isNullOrBlank() &&
                        remoteMenuId == menuIdVal && remoteAddOnId == addOnIdVal -> true
                    !menuIdVal.isNullOrBlank() && !bahanBakuIdVal.isNullOrBlank() &&
                        remoteMenuId == menuIdVal && remoteBahanBakuId == bahanBakuIdVal -> true
                    !addOnIdVal.isNullOrBlank() && !bahanBakuIdVal.isNullOrBlank() &&
                        remoteAddOnId == addOnIdVal && remoteBahanBakuId == bahanBakuIdVal -> true
                    !nomorStrukVal.isNullOrBlank() && !remoteNomorStruk.isNullOrBlank() &&
                        remoteNomorStruk.equals(nomorStrukVal, ignoreCase = true) -> true
                    !namaVal.isNullOrBlank() && !remoteNama.isNullOrBlank() &&
                        remoteNama.equals(namaVal, ignoreCase = true) -> true
                    else -> false
                }
            }

            var forceUpdateByKey = false
            var rowAttempts = 0
            while (rowAttempts < 60) {
                rowAttempts++
                val filteredRow = transformRowForTable(
                    table = table,
                    rawRow = rawRow,
                    excludedCols = excluded,
                    isoCols = isoCols,
                    intCols = intCols,
                    nowMillis = nowMillis
                )
                if (filteredRow.isEmpty()) break

                val opResult = runCatchingCancellable {
                    if (matchedRemote != null || forceUpdateByKey) {
                        val remoteIdPrim = matchedRemote?.get("id")?.jsonPrimitive
                        when {
                            remoteIdPrim != null && remoteIdPrim.isString && remoteIdPrim.content.isNotBlank() -> {
                                supabase.postgrest.from(table).update(filteredRow) {
                                    filter { eq("id", remoteIdPrim.content) }
                                }
                            }
                            remoteIdPrim != null && remoteIdPrim.contentOrNull?.toLongOrNull() != null -> {
                                supabase.postgrest.from(table).update(filteredRow) {
                                    filter { eq("id", remoteIdPrim.content.toLong()) }
                                }
                            }
                            userIdVal.isNotBlank() && !nomorStrukVal.isNullOrBlank() && "nomor_struk" !in excluded -> {
                                supabase.postgrest.from(table).update(filteredRow) {
                                    filter {
                                        eq("user_id", userIdVal)
                                        eq("nomor_struk", nomorStrukVal)
                                    }
                                }
                            }
                            userIdVal.isNotBlank() && !namaVal.isNullOrBlank() && "nama" !in excluded -> {
                                supabase.postgrest.from(table).update(filteredRow) {
                                    filter {
                                        eq("user_id", userIdVal)
                                        eq("nama", namaVal)
                                    }
                                }
                            }
                            else -> {
                                supabase.postgrest.from(table).insert(filteredRow)
                            }
                        }
                    } else {
                        supabase.postgrest.from(table).insert(filteredRow)
                    }
                }

                if (opResult.isSuccess) break

                val err = opResult.exceptionOrNull()!!
                val msg = err.message.orEmpty()
                if (adaptSchemaStateFromError(table, filteredRow, msg, excluded, isoCols, intCols)) {
                    saveTableSchemaSets(table, excluded, isoCols, intCols)
                    continue
                }
                if (!forceUpdateByKey &&
                    (msg.contains("duplicate key", ignoreCase = true) || msg.contains("23505", ignoreCase = true))
                ) {
                    forceUpdateByKey = true
                    continue
                }
                throw err
            }
        }
    }

    private suspend inline fun <reified T> upsertSchemaResilient(
        supabase: SupabaseClient,
        table: String,
        items: List<T>,
        onConflict: String? = null
    ) {
        if (items.isEmpty()) return
        val rawObjects = items.map { jsonFormat.encodeToJsonElement(it).jsonObject }
        upsertRawRowsSchemaResilient(
            supabase = supabase,
            table = table,
            rawObjects = rawObjects,
            onConflict = onConflict
        )
    }

    private suspend fun upsertRawRowsSchemaResilient(
        supabase: SupabaseClient,
        table: String,
        rawObjects: List<JsonObject>,
        onConflict: String? = null
    ) {
        if (rawObjects.isEmpty()) return
        val (excluded, isoCols, intCols) = getTableSchemaSets(table)
        var activeOnConflict = onConflict
        val nowMillis = System.currentTimeMillis()
        var attempts = 0

        while (attempts < 60) {
            attempts++
            if (activeOnConflict != null) {
                val conflictCols = activeOnConflict.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (conflictCols.any { it in excluded }) {
                    activeOnConflict = null
                }
            }

            if (activeOnConflict == null && onConflict != null && (onConflict != "id" || "id" in excluded)) {
                upsertRowByRowFallback(supabase, table, rawObjects, excluded, isoCols, intCols)
                saveTableSchemaSets(table, excluded, isoCols, intCols)
                return
            }

            val filteredRows = rawObjects.map { obj ->
                transformRowForTable(
                    table = table,
                    rawRow = obj,
                    excludedCols = excluded,
                    isoCols = isoCols,
                    intCols = intCols,
                    nowMillis = nowMillis
                )
            }
            val sampleRow = filteredRows.firstOrNull()
            if (sampleRow == null || sampleRow.isEmpty()) return

            val result = runCatchingCancellable {
                if (activeOnConflict != null) {
                    supabase.postgrest.from(table).upsert(filteredRows, onConflict = activeOnConflict)
                } else {
                    supabase.postgrest.from(table).upsert(filteredRows)
                }
            }
            if (result.isSuccess) {
                saveTableSchemaSets(table, excluded, isoCols, intCols)
                return
            }

            val err = result.exceptionOrNull()!!
            val msg = err.message.orEmpty()

            if (adaptSchemaStateFromError(table, sampleRow, msg, excluded, isoCols, intCols)) {
                saveTableSchemaSets(table, excluded, isoCols, intCols)
                continue
            }

            if (activeOnConflict != null &&
                (msg.contains("unique or exclusion constraint", ignoreCase = true) ||
                    msg.contains("ON CONFLICT", ignoreCase = true))
            ) {
                upsertRowByRowFallback(supabase, table, rawObjects, excluded, isoCols, intCols)
                saveTableSchemaSets(table, excluded, isoCols, intCols)
                return
            }

            throw err
        }
    }

    private suspend fun upsertProfileSafe(
        supabase: SupabaseClient,
        userId: String,
        email: String,
        namaToko: String,
        alamatDanTelepon: String = "",
        namaPemilik: String = "Pemilik",
        username: String = "",
        updatedAt: Long = System.currentTimeMillis()
    ) {
        runCatchingCancellable {
            upsertSchemaResilient(
                supabase = supabase,
                table = "profiles",
                items = listOf(
                    ProfileDto(
                        id = userId,
                        email = email,
                        namaToko = namaToko,
                        alamatDanTelepon = alamatDanTelepon,
                        namaPemilik = namaPemilik,
                        username = username,
                        updatedAt = updatedAt
                    )
                ),
                onConflict = "id"
            )
        }
    }

    private suspend fun upsertProfileFromPengaturan(
        supabase: SupabaseClient,
        userId: String,
        pengaturan: PengaturanToko,
        updatedAt: Long
    ) {
        runCatchingCancellable {
            upsertSchemaResilient(
                supabase = supabase,
                table = "profiles",
                items = listOf(
                    pengaturan.toProfileDto(userId = userId, updatedAt = updatedAt)
                ),
                onConflict = "id"
            )
        }
    }

    private fun cacheUsernameEmail(context: Context?, username: String, email: String) {
        val cleanUser = normalizeUsername(username)
        val cleanMail = email.trim()
        if (context == null || cleanUser.isBlank() || cleanMail.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(AUTH_CACHE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("u_$cleanUser", cleanMail)
                .apply()
        }
    }

    private fun lookupCachedEmail(context: Context?, username: String): String? {
        val cleanUser = normalizeUsername(username)
        if (context == null || cleanUser.isBlank()) return null
        return runCatching {
            context.applicationContext
                .getSharedPreferences(AUTH_CACHE_PREFS, Context.MODE_PRIVATE)
                .getString("u_$cleanUser", null)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private suspend fun resolveEmailByUsername(
        supabase: SupabaseClient,
        rawUsername: String,
        context: Context?
    ): String? {
        val cleanUser = normalizeUsername(rawUsername)
        if (cleanUser.isBlank()) return null

        val fromRpc = runCatchingCancellable {
            val rpcElem = supabase.postgrest.rpc(
                function = "get_email_by_username",
                parameters = buildJsonObject { put("p_username", cleanUser) }
            ).decodeAs<JsonElement>()
            (rpcElem as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
                ?.trim()
                ?.takeIf { it.contains("@") }
        }.getOrNull()
        if (!fromRpc.isNullOrBlank()) return fromRpc

        val fromProfiles = runCatchingCancellable {
            supabase.postgrest.from("profiles")
                .select {
                    filter { ilike("username", cleanUser) }
                }
                .decodeList<UsernameLookupDto>()
                .firstOrNull { it.email.isNotBlank() }
                ?.email
                ?.trim()
        }.getOrNull()
        if (!fromProfiles.isNullOrBlank()) return fromProfiles

        return lookupCachedEmail(context, cleanUser)
    }

    suspend fun register(
        email: String,
        password: String,
        namaToko: String,
        username: String = "",
        context: Context? = null
    ): Result<AuthResultData> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanStore = namaToko.trim()
            val cleanUsername = normalizeUsername(username)
            require(cleanStore.isNotBlank()) { "Nama toko / kedai wajib diisi." }
            require(cleanUsername.isNotBlank()) { "Username wajib diisi." }
            require(usernameRegex.matches(cleanUsername)) {
                "Username minimal 3 karakter (huruf, angka, titik, _ atau -, tanpa spasi)."
            }
            val cleanEmail = email.trim().ifBlank { "${cleanUsername}@qilopos.app" }
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Format email tidak valid."
            }
            require(password.length >= 6) { "Password minimal 6 karakter." }

            val supabase = requireClient()

            // Cek ketersediaan username di RPC/profiles
            val existingEmailViaRpc = resolveEmailByUsername(supabase, cleanUsername, null)
            if (!existingEmailViaRpc.isNullOrBlank()) {
                throw IllegalStateException("Username '$cleanUsername' sudah digunakan. Silakan pilih username lain.")
            }

            val signUpUser = supabase.auth.signUpWith(Email) {
                this.email = cleanEmail
                this.password = password
                data = buildJsonObject {
                    put("nama_toko", cleanStore)
                    put("username", cleanUsername)
                    put("email", cleanEmail)
                }
            }

            val uid = signUpUser?.id
                ?: supabase.auth.currentUserOrNull()?.id
                ?: supabase.auth.currentSessionOrNull()?.user?.id
                ?: throw IllegalStateException("Pendaftaran gagal: ID akun tidak ditemukan.")

            // Simpan profil toko (nama_toko, username, email) ke tabel profiles jika sesi sudah aktif
            if (supabase.auth.currentSessionOrNull() != null) {
                upsertProfileSafe(
                    supabase = supabase,
                    userId = uid,
                    email = cleanEmail,
                    namaToko = cleanStore,
                    username = cleanUsername,
                    updatedAt = System.currentTimeMillis()
                )
            }

            cacheUsernameEmail(context, cleanUsername, cleanEmail)
            AuthResultData(
                userId = uid,
                email = cleanEmail,
                username = cleanUsername
            )
        }.mapFailureFriendly("Gagal membuat akun")
    }

    suspend fun login(
        identifier: String,
        password: String,
        context: Context? = null
    ): Result<AuthResultData> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanIdentifier = identifier.trim()
            require(cleanIdentifier.isNotBlank()) { "Username atau email wajib diisi." }
            require(password.isNotEmpty()) { "Password wajib diisi." }

            val supabase = requireClient()
            val isEmailInput = cleanIdentifier.contains("@")
            val resolvedEmail = if (isEmailInput) {
                require(cleanIdentifier.contains(".")) { "Format email tidak valid." }
                cleanIdentifier
            } else {
                resolveEmailByUsername(supabase, cleanIdentifier, context)
                    ?: throw IllegalStateException(
                        "Username '$cleanIdentifier' tidak ditemukan. Pastikan username benar atau masuk menggunakan email."
                    )
            }

            supabase.auth.signInWith(Email) {
                this.email = resolvedEmail
                this.password = password
            }

            val currentUser = supabase.auth.currentUserOrNull()
                ?: supabase.auth.currentSessionOrNull()?.user
            val uid = currentUser?.id
                ?: throw IllegalStateException("Login gagal: sesi akun tidak ditemukan.")

            val metadataUsername = currentUser.userMetadata
                ?.get("username")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.trim()
                .orEmpty()
                .lowercase()

            val profileUsername = if (metadataUsername.isBlank()) {
                runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select { filter { eq("id", uid) } }
                        .decodeList<ProfileReadDto>()
                        .firstOrNull()
                        ?.username
                        ?.trim()
                        ?.lowercase()
                        .orEmpty()
                }.getOrDefault("")
            } else {
                ""
            }

            val resolvedUsername = when {
                metadataUsername.isNotBlank() -> metadataUsername
                profileUsername.isNotBlank() -> profileUsername
                !isEmailInput -> normalizeUsername(cleanIdentifier)
                else -> ""
            }

            if (resolvedUsername.isNotBlank()) {
                cacheUsernameEmail(context, resolvedUsername, resolvedEmail)
                runCatching {
                    supabase.postgrest.from("profiles").update(
                        {
                            set("username", resolvedUsername)
                            set("email", resolvedEmail)
                        }
                    ) {
                        filter { eq("id", uid) }
                    }
                }
            }

            AuthResultData(
                userId = uid,
                email = resolvedEmail,
                username = resolvedUsername
            )
        }.mapFailureFriendly("Gagal masuk ke akun")
    }

    suspend fun sendPasswordResetEmail(
        identifier: String,
        context: Context? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanIdentifier = identifier.trim()
            require(cleanIdentifier.isNotBlank()) { "Username atau email wajib diisi." }
            val supabase = requireClient()
            val resolvedEmail = if (cleanIdentifier.contains("@")) {
                require(cleanIdentifier.contains(".")) { "Format email tidak valid." }
                cleanIdentifier
            } else {
                resolveEmailByUsername(supabase, cleanIdentifier, context)
                    ?: throw IllegalStateException(
                        "Username '$cleanIdentifier' tidak ditemukan. Masukkan alamat email akun Anda."
                    )
            }
            supabase.auth.resetPasswordForEmail(email = resolvedEmail)
            resolvedEmail
        }.mapFailureFriendly("Gagal mengirim email reset password")
    }

    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            remoteIdCache.clear()
            if (isConfigured()) {
                clientLazy?.auth?.signOut()
            }
            Unit
        }
    }

    suspend fun pushProfileRealtime(userId: String, pengaturan: PengaturanToko) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val updatedAt = pengaturan.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    upsertProfileFromPengaturan(
                        supabase = requireClient(),
                        userId = cleanUserId,
                        pengaturan = pengaturan,
                        updatedAt = updatedAt
                    )
                }
            }
        }
    }

    suspend fun pushKaryawanRealtime(userId: String, karyawan: Karyawan) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteId = resolveRemoteId("karyawan", cleanUserId, karyawan.id, karyawan.nama)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "karyawan",
                        items = listOf(
                            karyawan.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                fallbackUpdatedAt = System.currentTimeMillis()
                            )
                        ),
                        onConflict = "id"
                    )
                    cacheRemoteId("karyawan", cleanUserId, karyawan.id, karyawan.nama, remoteId)
                }
            }
        }
    }

    suspend fun pushBahanStockRealtime(userId: String, bahanList: List<BahanBaku>) {
        val cleanUserId = userId.trim()
        if (bahanList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val dtos = bahanList.map { bahan ->
                        val remoteId = resolveRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama)
                        cacheRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama, remoteId)
                        bahan.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "bahan_baku",
                        items = dtos,
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun pushMenuStockRealtime(
        userId: String,
        menuList: List<Menu>,
        repository: PosRepository
    ) {
        val cleanUserId = userId.trim()
        if (menuList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val allWithResep = repository.getAllMenusWithResepOnce().associateBy { it.menu.id }
                    val dtos = menuList.map { menu ->
                        val remoteId = resolveRemoteId("menus", cleanUserId, menu.id, menu.nama)
                        cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                        val mwr = allWithResep[menu.id]
                        val computedHpp = if (menu.isProdukJadi) {
                            menu.hppLangsung
                        } else {
                            mwr?.resepList?.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }?.roundToLong() ?: 0L
                        }
                        menu.toSyncDto(
                            userId = cleanUserId,
                            remoteId = remoteId,
                            effectiveHpp = computedHpp
                        )
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "menus",
                        items = dtos,
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun pushWasteLogRealtime(
        userId: String,
        logWaste: LogWaste,
        tipeItem: String,
        namaKasir: String
    ) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteId = deterministicRemoteId("waste_log", cleanUserId, logWaste.id)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "waste_log",
                        items = listOf(
                            logWaste.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                tipeItem = tipeItem,
                                namaKasir = namaKasir
                            )
                        ),
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun pushPengeluaranKasRealtime(userId: String, pengeluaran: PengeluaranKas) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteId = resolveRemoteId("pengeluaran_kas", cleanUserId, pengeluaran.id)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "pengeluaran_kas",
                        items = listOf(
                            pengeluaran.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                updatedAt = System.currentTimeMillis()
                            )
                        ),
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun deleteRemotePengeluaranKas(userId: String, pengeluaran: PengeluaranKas) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteList = runCatchingCancellable {
                        supabase.postgrest.from("pengeluaran_kas")
                            .select { filter { eq("user_id", cleanUserId) } }
                            .decodeList<PengeluaranKasSyncDto>()
                    }.getOrDefault(emptyList())

                    val targetIds = buildSet {
                        remoteList.filter { remote ->
                            val rWaktu = if (remote.waktu > 0L) remote.waktu else remote.tanggal
                            (pengeluaran.id > 0L && remote.localId == pengeluaran.id) ||
                                (remote.nominal == pengeluaran.nominal &&
                                    remote.keterangan.trim().equals(pengeluaran.keterangan.trim(), ignoreCase = true) &&
                                    abs(rWaktu - pengeluaran.waktu) <= 2000L)
                        }.forEach { if (it.id.isNotBlank()) add(it.id) }
                        if (pengeluaran.id > 0L) {
                            add(deterministicRemoteId("pengeluaran_kas", cleanUserId, pengeluaran.id))
                        }
                    }

                    for (rid in targetIds) {
                        runCatchingCancellable {
                            supabase.postgrest.from("pengeluaran_kas").delete {
                                filter {
                                    eq("user_id", cleanUserId)
                                    eq("id", rid)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun pushAddOnWithResepRealtime(
        repository: PosRepository,
        userId: String,
        addOnId: Long
    ) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || addOnId <= 0L) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val addOnWithResep = repository.getAllAddOnsWithResepOnce()
                        .firstOrNull { it.addOn.id == addOnId } ?: return@runCatchingCancellable
                    val addOn = addOnWithResep.addOn
                    val now = System.currentTimeMillis()
                    val remoteAddOnId = resolveRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama)
                    cacheRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama, remoteAddOnId)

                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "add_ons",
                        items = listOf(addOn.toSyncDto(userId = cleanUserId, remoteId = remoteAddOnId, updatedAt = now)),
                        onConflict = "id"
                    )

                    val existingRemoteResep = runCatchingCancellable {
                        supabase.postgrest.from("resep_add_on")
                            .select {
                                filter {
                                    eq("user_id", cleanUserId)
                                    eq("add_on_id", remoteAddOnId)
                                }
                            }
                            .decodeList<ResepAddOnSyncDto>()
                    }.getOrDefault(emptyList())

                    val desiredItems = addOnWithResep.resepList.mapNotNull { detail ->
                        if (detail.resep.jumlahPakai <= 0.0) return@mapNotNull null
                        val remoteBahanId = resolveRemoteId("bahan_baku", cleanUserId, detail.bahan.id, detail.bahan.nama)
                        cacheRemoteId("bahan_baku", cleanUserId, detail.bahan.id, detail.bahan.nama, remoteBahanId)
                        remoteBahanId to detail.resep.jumlahPakai
                    }
                    val desiredByBahan = desiredItems.toMap()
                    val remoteByBahan = existingRemoteResep.associateBy { it.bahanBakuId }

                    for (stale in existingRemoteResep.filter { it.bahanBakuId !in desiredByBahan }) {
                        if (stale.id.isNotBlank()) {
                            runCatchingCancellable {
                                supabase.postgrest.from("resep_add_on").delete {
                                    filter {
                                        eq("user_id", cleanUserId)
                                        eq("id", stale.id)
                                    }
                                }
                            }
                        }
                    }

                    val dtosToUpsert = desiredItems.map { (remoteBahanId, qty) ->
                        val resolvedId = remoteByBahan[remoteBahanId]?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicResepAddOnId(cleanUserId, remoteAddOnId, remoteBahanId)
                        ResepAddOnSyncDto(
                            id = resolvedId,
                            userId = cleanUserId,
                            addOnId = remoteAddOnId,
                            bahanBakuId = remoteBahanId,
                            jumlahPakai = qty
                        )
                    }
                    if (dtosToUpsert.isNotEmpty()) {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "resep_add_on",
                            items = dtosToUpsert,
                            onConflict = "id"
                        )
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteAddOn(userId: String, localAddOnId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                val remoteAddOns = runCatchingCancellable {
                    supabase.postgrest.from("add_ons")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<AddOnSyncDto>()
                }.getOrDefault(emptyList())
                val targetIds = buildSet {
                    remoteAddOns.filter {
                        (localAddOnId > 0L && it.localId == localAddOnId) ||
                            (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
                    }.forEach { if (it.id.isNotBlank()) add(it.id) }
                    if (localAddOnId > 0L) add(deterministicRemoteId("add_ons", cleanUserId, localAddOnId))
                }
                for (rid in targetIds) {
                    runCatchingCancellable {
                        supabase.postgrest.from("resep_add_on").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("add_on_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("menu_add_on_cross_ref").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("add_on_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("add_ons").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("id", rid)
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun pushShiftKasirRealtime(userId: String, shift: ShiftKasir) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteId = resolveRemoteId("shift_kasir", cleanUserId, shift.id)
                    cacheRemoteId("shift_kasir", cleanUserId, shift.id, "", remoteId)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "shift_kasir",
                        items = listOf(
                            shift.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                updatedAt = System.currentTimeMillis()
                            )
                        ),
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun pushLogStokRealtime(userId: String, logs: List<LogStok>) {
        val cleanUserId = userId.trim()
        if (logs.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val dtos = logs.map { log ->
                        val remoteId = deterministicRemoteId("log_stok", cleanUserId, log.id)
                        log.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "log_stok",
                        items = dtos,
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun pushHoldOrderRealtime(userId: String, holdOrder: HoldOrder) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteId = resolveRemoteId("hold_orders", cleanUserId, holdOrder.id)
                    cacheRemoteId("hold_orders", cleanUserId, holdOrder.id, "", remoteId)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "hold_orders",
                        items = listOf(
                            holdOrder.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                updatedAt = System.currentTimeMillis()
                            )
                        ),
                        onConflict = "id"
                    )
                }
            }
        }
    }

    suspend fun deleteRemoteHoldOrder(userId: String, holdOrder: HoldOrder) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val remoteList = runCatchingCancellable {
                        supabase.postgrest.from("hold_orders")
                            .select { filter { eq("user_id", cleanUserId) } }
                            .decodeList<HoldOrderSyncDto>()
                    }.getOrDefault(emptyList())

                    val matchedRemoteIds = remoteList.filter { remote ->
                        (holdOrder.id > 0L && remote.localId == holdOrder.id &&
                            (remote.waktuHold <= 0L || abs(remote.waktuHold - holdOrder.waktuHold) <= 2000L)) ||
                            (abs(remote.waktuHold - holdOrder.waktuHold) <= 2000L &&
                                remote.namaPelangganAtauMeja.trim().equals(holdOrder.namaPelangganAtauMeja.trim(), ignoreCase = true))
                    }.mapNotNull { it.id.takeIf(String::isNotBlank) }.toMutableSet()

                    if (holdOrder.id > 0L) {
                        val detId = deterministicRemoteId("hold_orders", cleanUserId, holdOrder.id)
                        val collidesWithDifferentRemote = remoteList.any {
                            it.id == detId && it.waktuHold > 0L && abs(it.waktuHold - holdOrder.waktuHold) > 2000L
                        }
                        if (!collidesWithDifferentRemote) {
                            matchedRemoteIds.add(detId)
                        }
                    }

                    for (rid in matchedRemoteIds) {
                        runCatchingCancellable {
                            supabase.postgrest.from("hold_orders").delete {
                                filter {
                                    eq("user_id", cleanUserId)
                                    eq("id", rid)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun pushCheckoutOrVoidRealtime(
        repository: PosRepository,
        userId: String,
        transaksiWithDetails: TransaksiWithDetails,
        updatedBahan: List<BahanBaku>,
        updatedProdukJadiMenus: List<Menu>
    ) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    if (updatedBahan.isNotEmpty()) {
                        val bahanDtos = updatedBahan.map { bahan ->
                            val remoteId = resolveRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama)
                            cacheRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama, remoteId)
                            bahan.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                        }
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "bahan_baku",
                            items = bahanDtos,
                            onConflict = "id"
                        )
                    }
                    if (updatedProdukJadiMenus.isNotEmpty()) {
                        val menuDtos = updatedProdukJadiMenus.map { menu ->
                            val remoteId = resolveRemoteId("menus", cleanUserId, menu.id, menu.nama)
                            cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                            menu.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                effectiveHpp = menu.hppLangsung
                            )
                        }
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "menus",
                            items = menuDtos,
                            onConflict = "id"
                        )
                    }
                    val trxDto = buildTransaksiSyncDto(
                        twd = transaksiWithDetails,
                        userId = cleanUserId,
                        remoteId = resolveRemoteId("transaksi", cleanUserId, transaksiWithDetails.transaksi.id, transaksiWithDetails.transaksi.nomorStruk)
                    )
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "transaksi",
                        items = listOf(trxDto),
                        onConflict = "id"
                    )
                    repository.markTransaksiSynced(listOf(transaksiWithDetails.transaksi.id))
                }
            }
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

                // 1. Pull pembaruan dari Cloud (Backoffice -> Lokal) secara berurutan:
                // kategori & bahan_baku -> menus & add_ons -> resep_menu, resep_add_on, & menu_add_on_cross_ref
                val remoteKategori = runCatchingCancellable {
                    supabase.postgrest.from("kategori")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<KategoriSyncDto>()
                }.getOrDefault(emptyList())

                val remoteBahan = runCatchingCancellable {
                    supabase.postgrest.from("bahan_baku")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<BahanBakuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteMenus = runCatchingCancellable {
                    supabase.postgrest.from("menus")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<MenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteAddOns = runCatchingCancellable {
                    supabase.postgrest.from("add_ons")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<AddOnSyncDto>()
                }.getOrDefault(emptyList())

                val remoteResep = runCatchingCancellable {
                    supabase.postgrest.from("resep_menu")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<ResepMenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteResepAddOn = runCatchingCancellable {
                    supabase.postgrest.from("resep_add_on")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<ResepAddOnSyncDto>()
                }.getOrDefault(emptyList())

                val remoteMenuAddOnRefs = runCatchingCancellable {
                    supabase.postgrest.from("menu_add_on_cross_ref")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<MenuAddOnCrossRefSyncDto>()
                }.getOrDefault(emptyList())

                val remoteProfiles = runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select { filter { eq("id", userId) } }
                        .decodeList<ProfileReadDto>()
                }.getOrDefault(emptyList())

                val remoteKaryawan = runCatchingCancellable {
                    supabase.postgrest.from("karyawan")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<KaryawanSyncDto>()
                }.getOrDefault(emptyList())

                val remoteWasteLogs = runCatchingCancellable {
                    supabase.postgrest.from("waste_log")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<WasteLogSyncDto>()
                }.getOrDefault(emptyList())

                val remoteLogStok = runCatchingCancellable {
                    supabase.postgrest.from("log_stok")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<LogStokSyncDto>()
                }.getOrDefault(emptyList())

                val remoteShifts = runCatchingCancellable {
                    supabase.postgrest.from("shift_kasir")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<ShiftKasirSyncDto>()
                }.getOrDefault(emptyList())

                val holdOrdersResult = runCatchingCancellable {
                    supabase.postgrest.from("hold_orders")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<HoldOrderSyncDto>()
                }
                val holdOrdersFetchSucceeded = holdOrdersResult.isSuccess
                val remoteHoldOrders = holdOrdersResult.getOrDefault(emptyList())

                val remotePengeluaranKas = runCatchingCancellable {
                    supabase.postgrest.from("pengeluaran_kas")
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<PengeluaranKasSyncDto>()
                }.getOrDefault(emptyList())

                remoteKaryawan.forEach { cacheRemoteId("karyawan", userId, it.localId, it.nama, it.id) }
                remoteKategori.forEach { cacheRemoteId("kategori", userId, it.localId, it.nama, it.id) }
                remoteBahan.forEach { cacheRemoteId("bahan_baku", userId, it.localId, it.nama, it.id) }
                remoteMenus.forEach { cacheRemoteId("menus", userId, it.localId, it.nama, it.id) }
                remoteAddOns.forEach { cacheRemoteId("add_ons", userId, it.localId, it.nama, it.id) }
                remoteShifts.forEach { cacheRemoteId("shift_kasir", userId, it.localId, "", it.id) }
                remoteHoldOrders.forEach { cacheRemoteId("hold_orders", userId, it.localId, "", it.id) }
                remotePengeluaranKas.forEach { cacheRemoteId("pengeluaran_kas", userId, it.localId, "", it.id) }

                repository.mergePulledCloudUpdates(
                    remoteProfile = remoteProfiles.firstOrNull(),
                    remoteMenus = remoteMenus,
                    remoteBahan = remoteBahan,
                    remoteKategori = remoteKategori,
                    remoteResep = remoteResep,
                    remoteKaryawan = remoteKaryawan,
                    remoteWasteLogs = remoteWasteLogs,
                    remotePengeluaranKas = remotePengeluaranKas,
                    remoteAddOns = remoteAddOns,
                    remoteResepAddOn = remoteResepAddOn,
                    remoteMenuAddOnRefs = remoteMenuAddOnRefs,
                    remoteShifts = remoteShifts,
                    remoteLogStok = remoteLogStok,
                    remoteHoldOrders = remoteHoldOrders,
                    pruneMissingSyncedHoldOrders = holdOrdersFetchSucceeded
                )

                // 2. Push data lokal ke Cloud (Lokal -> Backoffice) secara berurutan
                val latestPengaturan = repository.getPengaturanOnce()
                val now = System.currentTimeMillis()
                val remoteProfile = remoteProfiles.firstOrNull()
                val shouldPushProfile = remoteProfile == null ||
                    remoteProfile.updatedAt == 0L ||
                    latestPengaturan.updatedAt == 0L ||
                    latestPengaturan.updatedAt > remoteProfile.updatedAt

                if (shouldPushProfile) {
                    val profileUpdatedAt = latestPengaturan.updatedAt.takeIf { it > 0L } ?: now
                    upsertProfileFromPengaturan(
                        supabase = supabase,
                        userId = userId,
                        pengaturan = latestPengaturan,
                        updatedAt = profileUpdatedAt
                    )
                }

                // 2.0. Push Karyawan
                val remoteKaryawanByLocalId = remoteKaryawan.filter { it.localId > 0L }.associateBy { it.localId }
                val remoteKaryawanByName = remoteKaryawan.associateBy { it.nama.trim().lowercase() }
                val localKaryawan = repository.getAllKaryawanOnce()
                val karyawanToPush = localKaryawan.mapNotNull { local ->
                    val remote = remoteKaryawanByLocalId[local.id]
                        ?: remoteKaryawanByName[local.nama.trim().lowercase()]
                    val resolvedRemoteId = remote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("karyawan", userId, local.id)
                    cacheRemoteId("karyawan", userId, local.id, local.nama, resolvedRemoteId)
                    if (remote == null || remote.updatedAt == 0L || local.updatedAt > remote.updatedAt) {
                        local.toSyncDto(userId = userId, remoteId = resolvedRemoteId, fallbackUpdatedAt = now)
                    } else {
                        null
                    }
                }
                if (karyawanToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "karyawan",
                            items = karyawanToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2a. Push Kategori
                val remoteKategoriByLocalId = remoteKategori.filter { it.localId > 0L }.associateBy { it.localId }
                val remoteKategoriByName = remoteKategori.associateBy { it.nama.trim().lowercase() }
                val localKategori = repository.getAllKategoriOnce()
                val kategoriToPush = localKategori.map { kat ->
                    val matchedRemote = remoteKategoriByLocalId[kat.id]
                        ?: remoteKategoriByName[kat.nama.trim().lowercase()]
                    val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("kategori", userId, kat.id)
                    kat.toSyncDto(userId = userId, remoteId = resolvedRemoteId, updatedAt = now)
                }
                if (kategoriToPush.isNotEmpty()) {
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "kategori",
                        items = kategoriToPush,
                        onConflict = "id"
                    )
                }

                // 2b. Push Bahan Baku & petakan seluruh ID lokal -> remote ID
                val remoteBahanByLocalId = remoteBahan.filter { it.localId > 0L }.associateBy { it.localId }
                val remoteBahanByName = remoteBahan.associateBy { it.nama.trim().lowercase() }
                val localBahan = repository.getAllBahanOnce()
                val localBahanIdToRemoteId = mutableMapOf<Long, String>()
                val bahanToPush = localBahan.mapNotNull { local ->
                    val remote = remoteBahanByLocalId[local.id]
                        ?: remoteBahanByName[local.nama.trim().lowercase()]
                    val resolvedRemoteId = remote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("bahan_baku", userId, local.id)
                    localBahanIdToRemoteId[local.id] = resolvedRemoteId
                    if (remote == null || remote.updatedAt == 0L || local.updatedAt > remote.updatedAt) {
                        local.toSyncDto(userId = userId, remoteId = resolvedRemoteId)
                    } else {
                        null
                    }
                }

                if (bahanToPush.isNotEmpty()) {
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "bahan_baku",
                        items = bahanToPush,
                        onConflict = "id"
                    )
                }

                // 2c. Push Menus & petakan seluruh ID lokal -> remote ID
                val remoteMenuByLocalId = remoteMenus.filter { it.localId > 0L }.associateBy { it.localId }
                val remoteMenuByName = remoteMenus.associateBy { it.nama.trim().lowercase() }
                val localMenusWithResep = repository.getAllMenusWithResepOnce()
                val localMenuIdToRemoteId = mutableMapOf<Long, String>()
                val pushedLocalMenuIds = mutableSetOf<Long>()
                val menusToPush = localMenusWithResep.mapNotNull { mwr ->
                    val local = mwr.menu
                    val matchedRemote = remoteMenuByLocalId[local.id]
                        ?: remoteMenuByName[local.nama.trim().lowercase()]
                    val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("menus", userId, local.id)
                    localMenuIdToRemoteId[local.id] = resolvedRemoteId

                    if (matchedRemote == null || matchedRemote.updatedAt == 0L || local.updatedAt > matchedRemote.updatedAt) {
                        pushedLocalMenuIds.add(local.id)
                        val computedHpp = if (local.isProdukJadi) {
                            local.hppLangsung
                        } else {
                            mwr.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                        }
                        local.toSyncDto(
                            userId = userId,
                            remoteId = resolvedRemoteId,
                            effectiveHpp = computedHpp
                        )
                    } else {
                        null
                    }
                }

                if (menusToPush.isNotEmpty()) {
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "menus",
                        items = menusToPush,
                        onConflict = "id"
                    )
                }

                // 2c-2. Push Add-On (add_ons) & petakan seluruh ID lokal -> remote ID
                val remoteAddOnByLocalId = remoteAddOns.filter { it.localId > 0L }.associateBy { it.localId }
                val remoteAddOnByName = remoteAddOns.associateBy { it.nama.trim().lowercase() }
                val localAddOnsWithResep = repository.getAllAddOnsWithResepOnce()
                val localAddOnIdToRemoteId = mutableMapOf<Long, String>()
                val pushedLocalAddOnIds = mutableSetOf<Long>()
                val addOnsToPush = localAddOnsWithResep.mapNotNull { awr ->
                    val local = awr.addOn
                    val matchedRemote = remoteAddOnByLocalId[local.id]
                        ?: remoteAddOnByName[local.nama.trim().lowercase()]
                    val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("add_ons", userId, local.id)
                    localAddOnIdToRemoteId[local.id] = resolvedRemoteId
                    cacheRemoteId("add_ons", userId, local.id, local.nama, resolvedRemoteId)

                    val hasValueDiff = matchedRemote == null ||
                        !matchedRemote.nama.trim().equals(local.nama.trim(), ignoreCase = false) ||
                        matchedRemote.hargaTambahan != local.hargaTambahan ||
                        matchedRemote.isActive != local.isActive
                    if (hasValueDiff) {
                        pushedLocalAddOnIds.add(local.id)
                        local.toSyncDto(userId = userId, remoteId = resolvedRemoteId, updatedAt = now)
                    } else {
                        null
                    }
                }
                if (addOnsToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "add_ons",
                            items = addOnsToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2d. Push Resep Menu (hapus baris resep lama yang sudah dihapus dari komposisi menu lokal, lalu upsert)
                val remoteResepByMenuId = remoteResep.groupBy { it.menuId }
                val resepDtosToPush = mutableListOf<ResepMenuSyncDto>()

                for (mwr in localMenusWithResep) {
                    val localMenu = mwr.menu
                    val remoteMenuId = localMenuIdToRemoteId[localMenu.id] ?: continue
                    val existingRemoteForMenu = remoteResepByMenuId[remoteMenuId].orEmpty()

                    val desiredItems = if (localMenu.isProdukJadi) {
                        emptyList()
                    } else {
                        mwr.resepList.mapNotNull { detail ->
                            val remoteBahanId = localBahanIdToRemoteId[detail.resep.bahanId] ?: return@mapNotNull null
                            if (detail.resep.jumlahPakai <= 0.0) return@mapNotNull null
                            remoteBahanId to detail.resep.jumlahPakai
                        }
                    }

                    val desiredByBahanId = desiredItems.toMap()
                    val remoteByBahanId = existingRemoteForMenu.associateBy { it.bahanBakuId }

                    val hasLocalDiff = localMenu.id in pushedLocalMenuIds ||
                        desiredItems.any { (bId, qty) ->
                            val r = remoteByBahanId[bId]
                            r == null || abs(r.jumlahPakai - qty) > 1e-6
                        } ||
                        existingRemoteForMenu.any { it.bahanBakuId !in desiredByBahanId }

                    if (!hasLocalDiff) continue

                    val staleRemoteRows = existingRemoteForMenu.filter { it.bahanBakuId !in desiredByBahanId }
                    for (stale in staleRemoteRows) {
                        if (stale.id.isNotBlank()) {
                            runCatchingCancellable {
                                supabase.postgrest.from("resep_menu").delete {
                                    filter {
                                        eq("user_id", userId)
                                        eq("id", stale.id)
                                    }
                                }
                            }
                        }
                    }

                    for ((remoteBahanId, qty) in desiredItems) {
                        val existingRow = remoteByBahanId[remoteBahanId]
                        val resolvedResepId = existingRow?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicResepId(userId, remoteMenuId, remoteBahanId)
                        resepDtosToPush.add(
                            ResepMenuSyncDto(
                                id = resolvedResepId,
                                userId = userId,
                                menuId = remoteMenuId,
                                bahanBakuId = remoteBahanId,
                                jumlahPakai = qty
                            )
                        )
                    }
                }

                if (resepDtosToPush.isNotEmpty()) {
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "resep_menu",
                        items = resepDtosToPush,
                        onConflict = "id"
                    )
                }

                // 2d-2. Push Resep Add-On (resep_add_on)
                val remoteResepAddOnByAddOnId = remoteResepAddOn.groupBy { it.addOnId }
                val resepAddOnDtosToPush = mutableListOf<ResepAddOnSyncDto>()
                for (awr in localAddOnsWithResep) {
                    val localAddOn = awr.addOn
                    val remoteAddOnId = localAddOnIdToRemoteId[localAddOn.id] ?: continue
                    val existingRemoteForAddOn = remoteResepAddOnByAddOnId[remoteAddOnId].orEmpty()

                    val desiredItems = awr.resepList.mapNotNull { detail ->
                        val remoteBahanId = localBahanIdToRemoteId[detail.resep.bahanId] ?: return@mapNotNull null
                        if (detail.resep.jumlahPakai <= 0.0) return@mapNotNull null
                        remoteBahanId to detail.resep.jumlahPakai
                    }
                    val desiredByBahanId = desiredItems.toMap()
                    val remoteByBahanId = existingRemoteForAddOn.associateBy { it.bahanBakuId }

                    val hasLocalDiff = localAddOn.id in pushedLocalAddOnIds ||
                        desiredItems.any { (bId, qty) ->
                            val r = remoteByBahanId[bId]
                            r == null || abs(r.jumlahPakai - qty) > 1e-6
                        } ||
                        existingRemoteForAddOn.any { it.bahanBakuId !in desiredByBahanId }

                    if (!hasLocalDiff) continue

                    for (stale in existingRemoteForAddOn.filter { it.bahanBakuId !in desiredByBahanId }) {
                        if (stale.id.isNotBlank()) {
                            runCatchingCancellable {
                                supabase.postgrest.from("resep_add_on").delete {
                                    filter {
                                        eq("user_id", userId)
                                        eq("id", stale.id)
                                    }
                                }
                            }
                        }
                    }

                    for ((remoteBahanId, qty) in desiredItems) {
                        val existingRow = remoteByBahanId[remoteBahanId]
                        val resolvedId = existingRow?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicResepAddOnId(userId, remoteAddOnId, remoteBahanId)
                        resepAddOnDtosToPush.add(
                            ResepAddOnSyncDto(
                                id = resolvedId,
                                userId = userId,
                                addOnId = remoteAddOnId,
                                bahanBakuId = remoteBahanId,
                                jumlahPakai = qty
                            )
                        )
                    }
                }
                if (resepAddOnDtosToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "resep_add_on",
                            items = resepAddOnDtosToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2d-3. Push Penghubung Menu-AddOn (menu_add_on_cross_ref)
                val remoteMenuAddOnByMenuId = remoteMenuAddOnRefs.groupBy { it.menuId }
                val menuAddOnDtosToPush = mutableListOf<MenuAddOnCrossRefSyncDto>()
                for (mwr in localMenusWithResep) {
                    val localMenu = mwr.menu
                    val remoteMenuId = localMenuIdToRemoteId[localMenu.id] ?: continue
                    val existingRemoteForMenu = remoteMenuAddOnByMenuId[remoteMenuId].orEmpty()

                    val desiredRemoteAddOnIds = if (localMenu.hasAddOn) {
                        mwr.allowedAddOns.mapNotNull { localAddOnIdToRemoteId[it.id] }.distinct().toSet()
                    } else {
                        emptySet()
                    }
                    val remoteByAddOnId = existingRemoteForMenu.associateBy { it.addOnId }

                    val hasLocalDiff = localMenu.id in pushedLocalMenuIds ||
                        desiredRemoteAddOnIds.any { it !in remoteByAddOnId } ||
                        existingRemoteForMenu.any { it.addOnId !in desiredRemoteAddOnIds }

                    if (!hasLocalDiff) continue

                    for (stale in existingRemoteForMenu.filter { it.addOnId !in desiredRemoteAddOnIds }) {
                        if (stale.id.isNotBlank()) {
                            runCatchingCancellable {
                                supabase.postgrest.from("menu_add_on_cross_ref").delete {
                                    filter {
                                        eq("user_id", userId)
                                        eq("id", stale.id)
                                    }
                                }
                            }
                        }
                    }

                    for (remoteAddOnId in desiredRemoteAddOnIds) {
                        val existingRow = remoteByAddOnId[remoteAddOnId]
                        val resolvedId = existingRow?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicMenuAddOnId(userId, remoteMenuId, remoteAddOnId)
                        menuAddOnDtosToPush.add(
                            MenuAddOnCrossRefSyncDto(
                                id = resolvedId,
                                userId = userId,
                                menuId = remoteMenuId,
                                addOnId = remoteAddOnId
                            )
                        )
                    }
                }
                if (menuAddOnDtosToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "menu_add_on_cross_ref",
                            items = menuAddOnDtosToPush,
                            onConflict = "id"
                        )
                    }
                }

                val unsyncedTransaksi = repository.getAllTransaksiWithDetailsOnce()
                    .filter { !it.transaksi.isSynced }
                if (unsyncedTransaksi.isNotEmpty()) {
                    val remoteTransaksi = runCatchingCancellable {
                        supabase.postgrest.from("transaksi")
                            .select { filter { eq("user_id", userId) } }
                            .decodeList<TransaksiSyncDto>()
                    }.getOrDefault(emptyList())
                    val remoteTrxByNomorStruk = remoteTransaksi
                        .filter { it.nomorStruk.isNotBlank() }
                        .associateBy { it.nomorStruk.trim().lowercase() }
                    val remoteTrxByLocalId = remoteTransaksi
                        .filter { it.localId > 0L }
                        .associateBy { it.localId }

                    val transaksiDtos = unsyncedTransaksi.map { twd ->
                        val matchedRemote = remoteTrxByNomorStruk[twd.transaksi.nomorStruk.trim().lowercase()]
                            ?: remoteTrxByLocalId[twd.transaksi.id]
                        val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicRemoteId("transaksi", userId, twd.transaksi.id)
                        buildTransaksiSyncDto(twd = twd, userId = userId, remoteId = resolvedRemoteId)
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "transaksi",
                        items = transaksiDtos,
                        onConflict = "id"
                    )
                    repository.markTransaksiSynced(unsyncedTransaksi.map { it.transaksi.id })
                }

                // 2e. Push Catatan Waste (waste_log) yang belum ada di cloud
                val localWasteLogs = repository.getAllLogWasteOnce()
                val resolvedKasirDefault = if (latestPengaturan.activeRole == "KARYAWAN" && latestPengaturan.hasOwnerPin()) {
                    latestPengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
                } else {
                    latestPengaturan.resolvedNamaPemilik()
                }
                val wasteToPush = localWasteLogs.mapNotNull { local ->
                    val localBaseName = local.namaBahan.removeSuffix("(Produk Jadi)").trim()
                    val alreadyRemote = remoteWasteLogs.any { remote ->
                        val remoteBaseName = remote.namaItem.removeSuffix("(Produk Jadi)").trim()
                        (remote.localId > 0L && remote.localId == local.id && abs(remote.tanggal - local.waktu) <= 2000L) ||
                            (remoteBaseName.equals(localBaseName, ignoreCase = true) &&
                                abs(remote.tanggal - local.waktu) <= 2000L &&
                                abs(remote.jumlah - local.jumlahRusak) <= 1e-6)
                    }
                    if (alreadyRemote) {
                        null
                    } else {
                        val tipeItem = if (local.namaBahan.contains("(Produk Jadi)", ignoreCase = true)) {
                            "Produk Jadi"
                        } else {
                            "Bahan Baku"
                        }
                        local.toSyncDto(
                            userId = userId,
                            remoteId = deterministicRemoteId("waste_log", userId, local.id),
                            tipeItem = tipeItem,
                            namaKasir = resolvedKasirDefault
                        )
                    }
                }
                if (wasteToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "waste_log",
                            items = wasteToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2e-2. Push Riwayat Log Stok / Kulakan / Opname (log_stok) yang belum ada di cloud
                val localLogStok = repository.getAllLogStokOnce()
                val logStokToPush = localLogStok.mapNotNull { local ->
                    val alreadyRemote = remoteLogStok.any { remote ->
                        (remote.localId > 0L && remote.localId == local.id && abs(remote.waktu - local.waktu) <= 2000L) ||
                            (remote.namaItem.trim().equals(local.namaItem.trim(), ignoreCase = true) &&
                                remote.tipeAksi.equals(local.tipeAksi, ignoreCase = true) &&
                                abs(remote.waktu - local.waktu) <= 2000L &&
                                abs(remote.jumlahTambah - local.jumlahTambah) <= 1e-6)
                    }
                    if (alreadyRemote) {
                        null
                    } else {
                        local.toSyncDto(
                            userId = userId,
                            remoteId = deterministicRemoteId("log_stok", userId, local.id)
                        )
                    }
                }
                if (logStokToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "log_stok",
                            items = logStokToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2e-3. Push Riwayat Shift Kasir (shift_kasir)
                val localShifts = repository.getAllShiftsOnce()
                val shiftsToPush = localShifts.mapNotNull { local ->
                    val matchedRemote = remoteShifts.firstOrNull { remote ->
                        (remote.localId > 0L && remote.localId == local.id && abs(remote.waktuBuka - local.waktuBuka) <= 2000L) ||
                            (abs(remote.waktuBuka - local.waktuBuka) <= 2000L &&
                                remote.namaKasir.trim().equals(local.namaKasir.trim(), ignoreCase = true))
                    }
                    val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                        ?: deterministicRemoteId("shift_kasir", userId, local.id)
                    cacheRemoteId("shift_kasir", userId, local.id, "", resolvedRemoteId)

                    val needsPush = matchedRemote == null ||
                        matchedRemote.status != local.status ||
                        matchedRemote.waktuTutup != local.waktuTutup ||
                        matchedRemote.totalPenjualanTunai != local.totalPenjualanTunai ||
                        matchedRemote.totalPenjualanQris != local.totalPenjualanQris ||
                        matchedRemote.totalKasKecilCash != local.totalKasKecilCash ||
                        matchedRemote.uangDiharapkan != local.uangDiharapkan ||
                        matchedRemote.uangFisikAkhir != local.uangFisikAkhir ||
                        matchedRemote.selisih != local.selisih ||
                        matchedRemote.jumlahTransaksi != local.jumlahTransaksi ||
                        matchedRemote.catatanTutup != local.catatanTutup
                    if (needsPush) {
                        local.toSyncDto(userId = userId, remoteId = resolvedRemoteId, updatedAt = now)
                    } else {
                        null
                    }
                }
                if (shiftsToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "shift_kasir",
                            items = shiftsToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2e-4. Push Hold Order (hold_orders)
                val localHoldOrders = repository.getAllHoldOrdersOnce()
                val holdOrdersToPush = localHoldOrders.mapNotNull { local ->
                    val matchedRemote = remoteHoldOrders.firstOrNull { remote ->
                        (remote.localId > 0L && remote.localId == local.id && abs(remote.waktuHold - local.waktuHold) <= 2000L) ||
                            (abs(remote.waktuHold - local.waktuHold) <= 2000L &&
                                remote.namaPelangganAtauMeja.trim().equals(local.namaPelangganAtauMeja.trim(), ignoreCase = true))
                    }
                    if (matchedRemote != null) {
                        null
                    } else {
                        val resolvedRemoteId = deterministicRemoteId("hold_orders", userId, local.id)
                        cacheRemoteId("hold_orders", userId, local.id, "", resolvedRemoteId)
                        local.toSyncDto(userId = userId, remoteId = resolvedRemoteId, updatedAt = now)
                    }
                }
                if (holdOrdersToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "hold_orders",
                            items = holdOrdersToPush,
                            onConflict = "id"
                        )
                    }
                }

                // 2f. Push Pengeluaran Kas Kecil (pengeluaran_kas) yang belum ada di cloud
                val localPengeluaran = repository.getAllPengeluaranKasOnce()
                val pengeluaranToPush = localPengeluaran.mapNotNull { local ->
                    val alreadyRemote = remotePengeluaranKas.any { remote ->
                        val remoteWaktu = if (remote.waktu > 0L) remote.waktu else remote.tanggal
                        (remote.localId > 0L && remote.localId == local.id && abs(remoteWaktu - local.waktu) <= 2000L) ||
                            (remote.nominal == local.nominal &&
                                remote.keterangan.trim().equals(local.keterangan.trim(), ignoreCase = true) &&
                                abs(remoteWaktu - local.waktu) <= 2000L)
                    }
                    if (alreadyRemote) {
                        null
                    } else {
                        local.toSyncDto(
                            userId = userId,
                            remoteId = deterministicRemoteId("pengeluaran_kas", userId, local.id),
                            updatedAt = now
                        )
                    }
                }
                if (pengeluaranToPush.isNotEmpty()) {
                    runCatchingCancellable {
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "pengeluaran_kas",
                            items = pengeluaranToPush,
                            onConflict = "id"
                        )
                    }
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
                        .decodeList<ProfileReadDto>()
                }.getOrDefault(emptyList())

                val remoteKategori = runCatchingCancellable {
                    supabase.postgrest.from("kategori")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<KategoriSyncDto>()
                }.getOrDefault(emptyList())

                val remoteBahan = runCatchingCancellable {
                    supabase.postgrest.from("bahan_baku")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<BahanBakuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteMenus = runCatchingCancellable {
                    supabase.postgrest.from("menus")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<MenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteAddOns = runCatchingCancellable {
                    supabase.postgrest.from("add_ons")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<AddOnSyncDto>()
                }.getOrDefault(emptyList())

                val remoteResep = runCatchingCancellable {
                    supabase.postgrest.from("resep_menu")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<ResepMenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteResepAddOn = runCatchingCancellable {
                    supabase.postgrest.from("resep_add_on")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<ResepAddOnSyncDto>()
                }.getOrDefault(emptyList())

                val remoteMenuAddOnRefs = runCatchingCancellable {
                    supabase.postgrest.from("menu_add_on_cross_ref")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<MenuAddOnCrossRefSyncDto>()
                }.getOrDefault(emptyList())

                val remoteTransaksi = runCatchingCancellable {
                    supabase.postgrest.from("transaksi")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<TransaksiSyncDto>()
                }.getOrDefault(emptyList())

                val remoteKaryawan = runCatchingCancellable {
                    supabase.postgrest.from("karyawan")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<KaryawanSyncDto>()
                }.getOrDefault(emptyList())

                val remoteWasteLogs = runCatchingCancellable {
                    supabase.postgrest.from("waste_log")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<WasteLogSyncDto>()
                }.getOrDefault(emptyList())

                val remoteLogStok = runCatchingCancellable {
                    supabase.postgrest.from("log_stok")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<LogStokSyncDto>()
                }.getOrDefault(emptyList())

                val remoteShifts = runCatchingCancellable {
                    supabase.postgrest.from("shift_kasir")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<ShiftKasirSyncDto>()
                }.getOrDefault(emptyList())

                val remoteHoldOrders = runCatchingCancellable {
                    supabase.postgrest.from("hold_orders")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<HoldOrderSyncDto>()
                }.getOrDefault(emptyList())

                val remotePengeluaranKas = runCatchingCancellable {
                    supabase.postgrest.from("pengeluaran_kas")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<PengeluaranKasSyncDto>()
                }.getOrDefault(emptyList())

                remoteKaryawan.forEach { cacheRemoteId("karyawan", cleanUserId, it.localId, it.nama, it.id) }
                remoteKategori.forEach { cacheRemoteId("kategori", cleanUserId, it.localId, it.nama, it.id) }
                remoteBahan.forEach { cacheRemoteId("bahan_baku", cleanUserId, it.localId, it.nama, it.id) }
                remoteMenus.forEach { cacheRemoteId("menus", cleanUserId, it.localId, it.nama, it.id) }
                remoteAddOns.forEach { cacheRemoteId("add_ons", cleanUserId, it.localId, it.nama, it.id) }
                remoteShifts.forEach { cacheRemoteId("shift_kasir", cleanUserId, it.localId, "", it.id) }
                remoteHoldOrders.forEach { cacheRemoteId("hold_orders", cleanUserId, it.localId, "", it.id) }
                remotePengeluaranKas.forEach { cacheRemoteId("pengeluaran_kas", cleanUserId, it.localId, "", it.id) }

                repository.importPulledCloudDataIfEmpty(
                    remoteProfile = remoteProfiles.firstOrNull(),
                    remoteMenus = remoteMenus,
                    remoteBahan = remoteBahan,
                    remoteTransaksi = remoteTransaksi,
                    remoteKategori = remoteKategori,
                    remoteResep = remoteResep,
                    remoteKaryawan = remoteKaryawan,
                    remoteWasteLogs = remoteWasteLogs,
                    remotePengeluaranKas = remotePengeluaranKas,
                    remoteAddOns = remoteAddOns,
                    remoteResepAddOn = remoteResepAddOn,
                    remoteMenuAddOnRefs = remoteMenuAddOnRefs,
                    remoteShifts = remoteShifts,
                    remoteLogStok = remoteLogStok,
                    remoteHoldOrders = remoteHoldOrders
                )

                val syncTime = System.currentTimeMillis()
                repository.updateLastSyncTime(syncTime)
                syncTime
            }.mapFailureFriendly("Gagal mengunduh data toko dari cloud")
        }
    }

    suspend fun renameRemoteKategori(userId: String, oldName: String, newName: String) {
        val cleanUserId = userId.trim()
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanOld.isBlank() || cleanNew.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                supabase.postgrest.from("kategori").update(
                    { set("nama", cleanNew) }
                ) {
                    filter {
                        eq("user_id", cleanUserId)
                        ilike("nama", cleanOld)
                    }
                }
                supabase.postgrest.from("menus").update(
                    { set("kategori", cleanNew) }
                ) {
                    filter {
                        eq("user_id", cleanUserId)
                        ilike("kategori", cleanOld)
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteKategori(userId: String, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanNama.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                supabase.postgrest.from("kategori").delete {
                    filter {
                        eq("user_id", cleanUserId)
                        ilike("nama", cleanNama)
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteMenu(userId: String, localMenuId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                val remoteMenus = supabase.postgrest.from("menus")
                    .select { filter { eq("user_id", cleanUserId) } }
                    .decodeList<MenuSyncDto>()
                val targetIds = buildSet {
                    remoteMenus.filter {
                        (localMenuId > 0L && it.localId == localMenuId) ||
                            (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
                    }.forEach { if (it.id.isNotBlank()) add(it.id) }
                    if (localMenuId > 0L) add(deterministicRemoteId("menus", cleanUserId, localMenuId))
                }
                for (rid in targetIds) {
                    runCatchingCancellable {
                        supabase.postgrest.from("resep_menu").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("menu_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("menu_add_on_cross_ref").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("menu_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("menus").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("id", rid)
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteBahan(userId: String, localBahanId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                val remoteBahan = supabase.postgrest.from("bahan_baku")
                    .select { filter { eq("user_id", cleanUserId) } }
                    .decodeList<BahanBakuSyncDto>()
                val targetIds = buildSet {
                    remoteBahan.filter {
                        (localBahanId > 0L && it.localId == localBahanId) ||
                            (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
                    }.forEach { if (it.id.isNotBlank()) add(it.id) }
                    if (localBahanId > 0L) add(deterministicRemoteId("bahan_baku", cleanUserId, localBahanId))
                }
                for (rid in targetIds) {
                    runCatchingCancellable {
                        supabase.postgrest.from("resep_menu").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("bahan_baku_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("resep_add_on").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("bahan_baku_id", rid)
                            }
                        }
                    }
                    runCatchingCancellable {
                        supabase.postgrest.from("bahan_baku").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("id", rid)
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteKaryawan(userId: String, localKaryawanId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val supabase = requireClient()
                val remoteKaryawan = runCatchingCancellable {
                    supabase.postgrest.from("karyawan")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<KaryawanSyncDto>()
                }.getOrDefault(emptyList())
                val targetIds = buildSet {
                    remoteKaryawan.filter {
                        (localKaryawanId > 0L && it.localId == localKaryawanId) ||
                            (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
                    }.forEach { if (it.id.isNotBlank()) add(it.id) }
                    if (localKaryawanId > 0L) add(deterministicRemoteId("karyawan", cleanUserId, localKaryawanId))
                }
                for (rid in targetIds) {
                    runCatchingCancellable {
                        supabase.postgrest.from("karyawan").delete {
                            filter {
                                eq("user_id", cleanUserId)
                                eq("id", rid)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun PengaturanToko.toProfileDto(
        userId: String,
        updatedAt: Long
    ): ProfileDto = ProfileDto(
        id = userId,
        email = userEmail,
        namaToko = namaToko,
        alamatDanTelepon = alamatDanTelepon,
        namaPemilik = resolvedNamaPemilik(),
        username = username,
        headerTambahan = headerTambahan,
        footerStruk = footerStruk,
        tampilkanLogo = tampilkanLogo,
        defaultPrinterName = defaultPrinterName,
        defaultPrinterAddress = defaultPrinterAddress,
        defaultKasirGrid = defaultKasirGrid,
        notifStokMenipis = notifStokMenipis,
        persenStokMenipis = persenStokMenipis,
        themeMode = themeMode,
        accentTheme = accentTheme,
        ownerPin = ownerPin,
        securityQuestion = securityQuestion,
        securityAnswer = securityAnswer,
        pajakPersen = pajakPersen,
        serviceChargePersen = serviceChargePersen,
        shiftUseModalAwal = shiftUseModalAwal,
        autoSyncEnabled = autoSyncEnabled,
        backupFolderUri = backupFolderUri,
        backupFolderLabel = backupFolderLabel,
        lastBackupAt = lastBackupAt,
        activeRole = activeRole,
        activeKaryawanNama = activeKaryawanNama,
        updatedAt = updatedAt
    )

    private fun AddOn.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): AddOnSyncDto = AddOnSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nama = nama.trim(),
        hargaTambahan = hargaTambahan,
        isActive = isActive,
        updatedAt = updatedAt
    )

    private fun ShiftKasir.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): ShiftKasirSyncDto = ShiftKasirSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        namaKasir = namaKasir.trim().ifBlank { "Pemilik" },
        waktuBuka = waktuBuka,
        waktuTutup = waktuTutup,
        modalAwal = modalAwal,
        totalPenjualanTunai = totalPenjualanTunai,
        totalPenjualanQris = totalPenjualanQris,
        totalKasKecilCash = totalKasKecilCash,
        uangDiharapkan = uangDiharapkan,
        uangFisikAkhir = uangFisikAkhir,
        selisih = selisih,
        jumlahTransaksi = jumlahTransaksi,
        status = status,
        catatanBuka = catatanBuka,
        catatanTutup = catatanTutup,
        updatedAt = updatedAt
    )

    private fun LogStok.toSyncDto(
        userId: String,
        remoteId: String
    ): LogStokSyncDto = LogStokSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        itemId = itemId.toString(),
        namaItem = namaItem,
        satuan = satuan,
        tipeAksi = tipeAksi,
        kategoriItem = kategoriItem,
        jumlahTambah = jumlahTambah,
        stokSebelum = stokSebelum,
        stokSesudah = stokSesudah,
        totalHargaBeli = totalHargaBeli,
        waktu = waktu
    )

    private fun HoldOrder.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): HoldOrderSyncDto {
        val notesSummary = HoldOrderItemDraft.fromJson(itemsJson)
            .mapNotNull { draft ->
                val cleanNote = draft.catatan.trim()
                if (cleanNote.isNotBlank()) "${draft.namaMenu}: $cleanNote" else null
            }
            .joinToString("; ")
        return HoldOrderSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            namaPelangganAtauMeja = namaPelangganAtauMeja,
            waktuHold = waktuHold,
            itemsJson = itemsJson,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            totalEstimasi = totalEstimasi,
            tipePesanan = tipePesanan,
            nomorMeja = nomorMeja,
            catatan = notesSummary,
            updatedAt = updatedAt
        )
    }

    private fun Karyawan.toSyncDto(
        userId: String,
        remoteId: String,
        fallbackUpdatedAt: Long
    ): KaryawanSyncDto = KaryawanSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nama = nama.trim(),
        pin = pin,
        isActive = isActive,
        updatedAt = updatedAt.takeIf { it > 0L } ?: fallbackUpdatedAt
    )

    private fun Kategori.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): KategoriSyncDto = KategoriSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nama = nama.trim(),
        urutan = urutan,
        updatedAt = updatedAt
    )

    private fun Menu.toSyncDto(
        userId: String,
        remoteId: String,
        effectiveHpp: Long
    ): MenuSyncDto = MenuSyncDto(
        id = remoteId,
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
        hpp = effectiveHpp,
        hppLangsung = hppLangsung,
        updatedAt = updatedAt
    )

    private fun BahanBaku.toSyncDto(
        userId: String,
        remoteId: String
    ): BahanBakuSyncDto = BahanBakuSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nama = nama,
        satuan = satuan,
        stok = stok,
        hargaModalSatuan = hargaModalPerSatuan.roundToLong(),
        hargaModalPerSatuan = hargaModalPerSatuan,
        batasMinimum = batasMinimum,
        updatedAt = updatedAt
    )

    private fun buildTransaksiSyncDto(
        twd: TransaksiWithDetails,
        userId: String,
        remoteId: String
    ): TransaksiSyncDto {
        val summary = twd.details.joinToString(", ") { detail ->
            val addOnSuffix = if (detail.addOnsSummary.isNotBlank()) " (${detail.addOnsSummary})" else ""
            "${detail.qty}x ${detail.namaMenu}$addOnSuffix"
        }
        val itemsArray = JSONArray()
        twd.details.forEach { detail ->
            itemsArray.put(
                JSONObject().apply {
                    put("nama", detail.namaMenu)
                    put("qty", detail.qty)
                    put("harga", detail.hargaSatuanMenu + detail.hargaTambahanAddOn)
                    put("subtotal", detail.subtotalItem)
                    if (detail.addOnsSummary.isNotBlank()) {
                        put("addOn", detail.addOnsSummary)
                    }
                    if (detail.catatan.isNotBlank()) {
                        put("catatan", detail.catatan)
                    }
                }
            )
        }
        return twd.transaksi.toSyncDto(
            userId = userId,
            remoteId = remoteId,
            itemsSummary = summary,
            itemsJson = itemsArray.toString()
        )
    }

    private fun LogWaste.toSyncDto(
        userId: String,
        remoteId: String,
        tipeItem: String,
        namaKasir: String
    ): WasteLogSyncDto {
        val cleanName = namaBahan.removeSuffix("(Produk Jadi)").trim().ifBlank { namaBahan.trim() }
        return WasteLogSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            itemId = bahanId.toString(),
            namaItem = cleanName,
            tipeItem = tipeItem,
            jumlah = jumlahRusak,
            satuan = satuan,
            estimasiKerugian = nilaiKerugianHpp,
            keterangan = alasan,
            namaKasir = namaKasir.trim().ifBlank { "Pemilik" },
            tanggal = waktu
        )
    }

    private fun PengeluaranKas.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): PengeluaranKasSyncDto = PengeluaranKasSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        waktu = waktu,
        tanggal = waktu,
        keterangan = keterangan,
        nominal = nominal,
        metodePembayaran = metodePembayaran,
        updatedAt = updatedAt
    )

    private fun Transaksi.toSyncDto(
        userId: String,
        remoteId: String,
        itemsSummary: String,
        itemsJson: String
    ): TransaksiSyncDto = TransaksiSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nomorStruk = nomorStruk,
        tanggal = waktuTransaksi,
        waktuTransaksi = waktuTransaksi,
        subtotal = subtotal,
        tipeDiskon = tipeDiskon,
        nilaiDiskon = nilaiDiskon,
        diskonRupiah = diskonRupiah,
        totalBayar = totalBayar,
        totalHpp = totalHpp,
        metodeBayar = metodePembayaran,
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
        itemsJson = itemsJson,
        itemsSummary = itemsSummary
    )

    private fun <T> Result<T>.mapFailureFriendly(prefix: String): Result<T> {
        val err = exceptionOrNull() ?: return this
        val raw = err.message.orEmpty()
        val concise = raw
            .substringBefore("\nURL:")
            .substringBefore("URL:")
            .substringBefore("\nHeaders:")
            .trim()
        val friendly = when {
            concise.contains("Invalid login credentials", ignoreCase = true) ->
                "Username/email atau password salah."
            concise.contains("User already registered", ignoreCase = true) ||
                concise.contains("already been registered", ignoreCase = true) ->
                "Email sudah terdaftar. Silakan masuk dengan akun tersebut."
            concise.contains("Email not confirmed", ignoreCase = true) ->
                "Email belum dikonfirmasi. Periksa kotak masuk email Anda."
            concise.contains("Unable to resolve host", ignoreCase = true) ||
                concise.contains("Failed to connect", ignoreCase = true) ||
                concise.contains("timeout", ignoreCase = true) ->
                "Koneksi internet tidak tersedia atau server tidak terjangkau."
            concise.contains("Konfigurasi Supabase belum diisi", ignoreCase = true) ->
                concise
            concise.isNotBlank() -> "$prefix: $concise"
            else -> "$prefix. Periksa koneksi internet Anda."
        }
        return Result.failure(IllegalStateException(friendly, err))
    }
}
