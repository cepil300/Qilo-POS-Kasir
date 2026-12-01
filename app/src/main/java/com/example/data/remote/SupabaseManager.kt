package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Kategori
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
    @SerialName("nama_pemilik") val namaPemilik: String = "Pemilik",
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
    private val quotedValueRegex = Regex(""""([^"]+)"""")
    private val timestampColumns = setOf("updated_at", "waktu_transaksi", "waktu_void")

    private val unsupportedColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val isoTimestampColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val integerColumnsByTable = mutableMapOf<String, MutableSet<String>>()

    private fun normalizeUsername(raw: String): String = raw.trim().lowercase()

    internal fun deterministicRemoteId(table: String, userId: String, localId: Long): String {
        val seed = "$table:${userId.trim()}:$localId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
    }

    internal fun deterministicResepId(userId: String, remoteMenuId: String, remoteBahanId: String): String {
        val seed = "resep_menu:${userId.trim()}:$remoteMenuId:$remoteBahanId"
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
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
                if (key == "waktu_void" && (!isVoid || epochVal <= 0L) && key in isoCols) {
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
            // Jika id berbentuk UUID/string tetapi tabel memakai bigint auto-increment, kecualikan kolom id
            val idVal = (sentRowSample["id"] as? JsonPrimitive)?.contentOrNull
            if (idVal != null && idVal == badVal && idVal.toLongOrNull() == null && excludedCols.add("id")) {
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

        return false
    }

    internal fun clearCachedSchemaAdaptationsForTest() {
        synchronized(unsupportedColumnsByTable) {
            unsupportedColumnsByTable.clear()
            isoTimestampColumnsByTable.clear()
            integerColumnsByTable.clear()
        }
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
            val localIdVal = rawRow["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            val nomorStrukVal = rawRow["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()
            val namaVal = rawRow["nama"]?.jsonPrimitive?.contentOrNull?.trim()

            var matchedRemote = existingRemoteRows.firstOrNull { remote ->
                val remoteLocalId = remote["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                val remoteNomorStruk = remote["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteNama = remote["nama"]?.jsonPrimitive?.contentOrNull?.trim()

                when {
                    localIdVal != null && localIdVal > 0L && remoteLocalId != null && remoteLocalId == localIdVal -> true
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

                // 1. Pull pembaruan dari Cloud (Backoffice -> Lokal) secara berurutan (Kategori & Bahan -> Menu -> Resep)
                val remoteKategori = runCatchingCancellable {
                    supabase.postgrest.from("kategori")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<KategoriSyncDto>()
                }.getOrDefault(emptyList())

                val remoteBahan = runCatchingCancellable {
                    supabase.postgrest.from("bahan_baku")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<BahanBakuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteMenus = runCatchingCancellable {
                    supabase.postgrest.from("menus")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<MenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteResep = runCatchingCancellable {
                    supabase.postgrest.from("resep_menu")
                        .select {
                            filter { eq("user_id", userId) }
                        }
                        .decodeList<ResepMenuSyncDto>()
                }.getOrDefault(emptyList())

                val remoteProfiles = runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select {
                            filter { eq("id", userId) }
                        }
                        .decodeList<ProfileReadDto>()
                }.getOrDefault(emptyList())

                repository.mergePulledCloudUpdates(
                    remoteProfile = remoteProfiles.firstOrNull(),
                    remoteMenus = remoteMenus,
                    remoteBahan = remoteBahan,
                    remoteKategori = remoteKategori,
                    remoteResep = remoteResep
                )

                // 2. Push data lokal ke Cloud (Lokal -> Backoffice) secara berurutan
                val latestPengaturan = repository.getPengaturanOnce()
                val now = System.currentTimeMillis()

                upsertProfileSafe(
                    supabase = supabase,
                    userId = userId,
                    email = latestPengaturan.userEmail,
                    namaToko = latestPengaturan.namaToko,
                    alamatDanTelepon = latestPengaturan.alamatDanTelepon,
                    namaPemilik = latestPengaturan.namaPemilik,
                    username = latestPengaturan.username,
                    updatedAt = now
                )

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
                            r == null || kotlin.math.abs(r.jumlahPakai - qty) > 1e-6
                        } ||
                        existingRemoteForMenu.any { it.bahanBakuId !in desiredByBahanId }

                    if (!hasLocalDiff) continue

                    // Bersihkan komposisi lama yang dihapus user dari menu tersebut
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
                        val matchedRemote = remoteTrxByNomorStruk[twd.transaksi.nomorStruk.trim().lowercase()]
                            ?: remoteTrxByLocalId[twd.transaksi.id]
                        val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicRemoteId("transaksi", userId, twd.transaksi.id)

                        twd.transaksi.toSyncDto(
                            userId = userId,
                            remoteId = resolvedRemoteId,
                            itemsSummary = summary,
                            itemsJson = itemsArray.toString()
                        )
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "transaksi",
                        items = transaksiDtos,
                        onConflict = "id"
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

                val remoteResep = runCatchingCancellable {
                    supabase.postgrest.from("resep_menu")
                        .select { filter { eq("user_id", cleanUserId) } }
                        .decodeList<ResepMenuSyncDto>()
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
                    remoteTransaksi = remoteTransaksi,
                    remoteKategori = remoteKategori,
                    remoteResep = remoteResep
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
