package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.OtpType
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.handleDeeplinks
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.user.UserSession
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.seconds

internal object FlexibleEpochMillisSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleEpochMillis", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        val prim = element as? JsonPrimitive ?: return 0L
        if (element is JsonNull) return 0L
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

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull() else encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element as? JsonPrimitive ?: return null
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
        return when (element) {
            is JsonNull -> ""
            is JsonPrimitive -> element.contentOrNull.orEmpty()
            else -> element.toString()
        }
    }
}

internal object FlexibleBahanSatuanSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleBahanSatuan", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(com.example.data.local.entity.BahanSatuan.normalize(value))
    }

    override fun deserialize(decoder: Decoder): String {
        val raw = FlexibleStringSerializer.deserialize(decoder)
        return com.example.data.local.entity.BahanSatuan.normalize(raw)
    }
}

internal object FlexibleNullableStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableString", PrimitiveKind.STRING)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonNull -> null
            is JsonPrimitive -> element.contentOrNull
            else -> element.toString()
        }
    }
}

internal object FlexibleJsonStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleJsonString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        return when (element) {
            is JsonNull -> "[]"
            is JsonPrimitive -> element.contentOrNull?.takeIf { it.isNotBlank() } ?: "[]"
            is JsonArray, is JsonObject -> element.toString()
        }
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
        val prim = element as? JsonPrimitive ?: return 0L
        if (element is JsonNull) return 0L
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return 0L
        return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.roundToLong() ?: 0L
    }
}

internal object FlexibleRoundNullableLongSerializer : KSerializer<Long?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleRoundNullableLong", PrimitiveKind.LONG)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull() else encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeLong()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element as? JsonPrimitive ?: return null
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return null
        return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.roundToLong()
    }
}

internal object FlexibleRoundIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleRoundInt", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: Int) {
        encoder.encodeInt(value)
    }

    override fun deserialize(decoder: Decoder): Int {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeInt()
        val element = jsonDecoder.decodeJsonElement()
        val prim = element as? JsonPrimitive ?: return 0
        if (element is JsonNull) return 0
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return 0
        return raw.toIntOrNull() ?: raw.toDoubleOrNull()?.roundToInt() ?: 0
    }
}

internal object FlexibleRoundNullableIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleRoundNullableInt", PrimitiveKind.INT)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }

    override fun deserialize(decoder: Decoder): Int? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeInt()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element as? JsonPrimitive ?: return null
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return null
        return raw.toIntOrNull() ?: raw.toDoubleOrNull()?.roundToInt()
    }
}

internal object FlexibleDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double) {
        encoder.encodeDouble(value)
    }

    override fun deserialize(decoder: Decoder): Double {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeDouble()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return 0.0
        val prim = element as? JsonPrimitive ?: return 0.0
        val raw = prim.contentOrNull?.trim()?.replace(',', '.').orEmpty()
        if (raw.isBlank()) return 0.0
        return raw.toDoubleOrNull() ?: 0.0
    }
}

internal object FlexibleNullableDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableDouble", PrimitiveKind.DOUBLE)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }

    override fun deserialize(decoder: Decoder): Double? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeDouble()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element as? JsonPrimitive ?: return null
        val raw = prim.contentOrNull?.trim()?.replace(',', '.').orEmpty()
        if (raw.isBlank()) return null
        return raw.toDoubleOrNull()
    }
}

internal object FlexibleBooleanSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleBoolean", PrimitiveKind.BOOLEAN)

    override fun serialize(encoder: Encoder, value: Boolean) {
        encoder.encodeBoolean(value)
    }

    override fun deserialize(decoder: Decoder): Boolean {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeBoolean()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return false
        val prim = element as? JsonPrimitive ?: return false
        val raw = prim.contentOrNull?.trim().orEmpty()
        return when {
            raw.equals("true", ignoreCase = true) || raw == "1" -> true
            raw.equals("false", ignoreCase = true) || raw == "0" -> false
            else -> prim.contentOrNull?.toBooleanStrictOrNull() ?: false
        }
    }
}

internal object FlexibleNullableBooleanSerializer : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNullableBoolean", PrimitiveKind.BOOLEAN)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (value == null) encoder.encodeNull() else encoder.encodeBoolean(value)
    }

    override fun deserialize(decoder: Decoder): Boolean? {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeBoolean()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        val prim = element as? JsonPrimitive ?: return null
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isBlank()) return null
        return when {
            raw.equals("true", ignoreCase = true) || raw == "1" -> true
            raw.equals("false", ignoreCase = true) || raw == "0" -> false
            else -> raw.toBooleanStrictOrNull()
        }
    }
}

internal object SupabaseTimestampHelper {
    private val isoMillisRegex = Regex(
        """^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.(\d+))?(Z|[+-]\d{2}(?::?\d{2})?)?$"""
    )
    private val dateOnlyRegex = Regex("""^(\d{4}-\d{2}-\d{2})$""")

    fun formatIsoUtc(epochMillis: Long): String {
        val safeMillis = if (epochMillis > 0L) epochMillis else System.currentTimeMillis()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(safeMillis))
    }

    fun parseIsoToMillis(raw: String): Long {
        val trimmed = raw.trim()
        val match = isoMillisRegex.find(trimmed)
        if (match == null) {
            val dateOnly = dateOnlyRegex.find(trimmed)?.groupValues?.getOrNull(1) ?: return 0L
            return runCatching {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(dateOnly)?.time ?: 0L
            }.getOrDefault(0L)
        }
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
        if ((cleanTz.length == 3 || cleanTz.length == 5) && (cleanTz[0] == '+' || cleanTz[0] == '-')) {
            val sign = if (cleanTz[0] == '+') 1L else -1L
            val hours = cleanTz.substring(1, 3).toLongOrNull() ?: 0L
            val mins = if (cleanTz.length == 5) cleanTz.substring(3, 5).toLongOrNull() ?: 0L else 0L
            val offsetMillis = sign * ((hours * 60L) + mins) * 60_000L
            return baseTimeMillis - offsetMillis
        }
        return baseTimeMillis
    }
}

data class AuthResultData(
    val userId: String,
    val email: String,
    val username: String,
    val hasActiveSession: Boolean = true
)

@Serializable
data class ProfileDto(
    val id: String,
    val email: String = "",
    @SerialName("nama_toko") val namaToko: String = "",
    @SerialName("alamat_dan_telepon") val alamatDanTelepon: String = "",
    @SerialName("nomor_hp") val nomorHp: String = "",
    @SerialName("nama_pemilik") val namaPemilik: String = "Pemilik",
    val username: String = "",
    @SerialName("header_tambahan") val headerTambahan: String = "",
    @SerialName("footer_struk") val footerStruk: String = "",
    @SerialName("tampilkan_logo") val tampilkanLogo: Boolean = false,
    @SerialName("default_printer_name") val defaultPrinterName: String = "",
    @SerialName("default_printer_address") val defaultPrinterAddress: String = "",
    @SerialName("kitchen_printer_name") val kitchenPrinterName: String = "",
    @SerialName("kitchen_printer_address") val kitchenPrinterAddress: String = "",
    @SerialName("auto_print_struk") val autoPrintStruk: Boolean = true,
    @SerialName("jumlah_salinan_struk") val jumlahSalinanStruk: Int = 1,
    @SerialName("auto_print_tiket_dapur") val autoPrintTiketDapur: Boolean = false,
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
    @SerialName("cash_rounding_step") val cashRoundingStep: Int = 0,
    @SerialName("cash_rounding_mode") val cashRoundingMode: String = "NEAREST",
    @SerialName("shift_use_modal_awal") val shiftUseModalAwal: Boolean = true,
    @SerialName("qris_static_payload") val qrisStaticPayload: String = "",
    @SerialName("auto_sync_enabled") val autoSyncEnabled: Boolean = true,
    @SerialName("backup_folder_uri") val backupFolderUri: String = "",
    @SerialName("backup_folder_label") val backupFolderLabel: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("last_backup_at") val lastBackupAt: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class ProfileReadDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val email: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val username: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_toko") val namaToko: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("alamat_dan_telepon") val alamatDanTelepon: String = "",
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("alamat_toko") val alamatToko: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("no_telepon") val noTelepon: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("nomor_hp") val nomorHp: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("nama_pemilik") val namaPemilik: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("header_tambahan") val headerTambahan: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("footer_struk") val footerStruk: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("catatan_struk") val catatanStruk: String? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("tampilkan_logo") val tampilkanLogo: Boolean? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("default_printer_name") val defaultPrinterName: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("default_printer_address") val defaultPrinterAddress: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("kitchen_printer_name") val kitchenPrinterName: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("kitchen_printer_address") val kitchenPrinterAddress: String? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("auto_print_struk") val autoPrintStruk: Boolean? = null,
    @Serializable(with = FlexibleRoundNullableIntSerializer::class)
    @SerialName("jumlah_salinan_struk") val jumlahSalinanStruk: Int? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("auto_print_tiket_dapur") val autoPrintTiketDapur: Boolean? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("default_kasir_grid") val defaultKasirGrid: Boolean? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("notif_stok_menipis") val notifStokMenipis: Boolean? = null,
    @Serializable(with = FlexibleRoundNullableIntSerializer::class)
    @SerialName("persen_stok_menipis") val persenStokMenipis: Int? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("theme_mode") val themeMode: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("accent_theme") val accentTheme: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("owner_pin") val ownerPin: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("security_question") val securityQuestion: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("security_answer") val securityAnswer: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("pajak_persen") val pajakPersen: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("service_charge_persen") val serviceChargePersen: Double? = null,
    @Serializable(with = FlexibleRoundNullableIntSerializer::class)
    @SerialName("cash_rounding_step") val cashRoundingStep: Int? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("cash_rounding_mode") val cashRoundingMode: String? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("shift_use_modal_awal") val shiftUseModalAwal: Boolean? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("qris_static_payload") val qrisStaticPayload: String? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("auto_sync_enabled") val autoSyncEnabled: Boolean? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("backup_folder_uri") val backupFolderUri: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("backup_folder_label") val backupFolderLabel: String? = null,
    @Serializable(with = FlexibleNullableEpochMillisSerializer::class)
    @SerialName("last_backup_at") val lastBackupAt: Long? = null,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class KaryawanSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val nama: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val pin: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_active") val isActive: Boolean = true,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
private data class UsernameLookupDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val email: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val username: String = ""
)

@Serializable
data class KategoriSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val nama: String = "",
    @Serializable(with = FlexibleRoundIntSerializer::class)
    val urutan: Int = 0,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class ResepMenuSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("menu_id") val menuId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("bahan_baku_id") val bahanBakuId: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("jumlah_pakai") val jumlahPakai: Double = 0.0
)

@Serializable
data class MenuSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val nama: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val kategori: String = "Kopi",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("harga_jual") val hargaJual: Long = 0L,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_active") val isActive: Boolean = true,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_available") val isAvailable: Boolean = true,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("has_add_on") val hasAddOn: Boolean = false,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_produk_jadi") val isProdukJadi: Boolean = false,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("stok_langsung") val stokLangsung: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("stok_minimum_langsung") val stokMinimumLangsung: Double = 5.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val hpp: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("hpp_langsung") val hppLangsung: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    val stok: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("stok_minimum") val stokMinimum: Double? = null,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("pakai_resep") val pakaiResep: Boolean? = null,
    @Serializable(with = FlexibleRoundNullableLongSerializer::class)
    @SerialName("harga_modal") val hargaModal: Long? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("gambar_url") val gambarUrl: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    val badge: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    val deskripsi: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("catatan_rasa") val catatanRasa: String? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    val penyajian: String? = null
) {
    fun resolvedCloudId(): String = cloudId.trim().ifBlank { id.trim() }

    fun resolvedIsProdukJadi(hasRemoteRecipe: Boolean = false): Boolean = when {
        hasRemoteRecipe -> false
        isProdukJadi -> true
        pakaiResep == false -> true
        else -> false
    }

    fun resolvedStokLangsung(): Double = when {
        abs(stokLangsung) > 1e-6 -> stokLangsung
        stok != null -> stok
        else -> stokLangsung
    }

    fun resolvedStokMinimumLangsung(): Double = when {
        abs(stokMinimumLangsung - 5.0) > 1e-6 -> stokMinimumLangsung
        stokMinimum != null -> stokMinimum
        else -> stokMinimumLangsung
    }

    fun resolvedHargaModal(effectiveIsProdukJadi: Boolean = resolvedIsProdukJadi()): Long =
        if (effectiveIsProdukJadi) {
            when {
                hppLangsung > 0L -> hppLangsung
                (hargaModal ?: 0L) > 0L -> hargaModal ?: 0L
                else -> hpp
            }
        } else {
            when {
                hpp > 0L -> hpp
                (hargaModal ?: 0L) > 0L -> hargaModal ?: 0L
                else -> hppLangsung
            }
        }
}

@Serializable
data class BahanBakuSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val nama: String = "",
    @Serializable(with = FlexibleBahanSatuanSerializer::class)
    val satuan: String = com.example.data.local.entity.BahanSatuan.DEFAULT,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val stok: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("harga_modal_satuan") val hargaModalSatuan: Long = 0L,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("harga_modal_per_satuan") val hargaModalPerSatuan: Double = 0.0,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("stok_minimum") val stokMinimum: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("batas_stok_menipis") val batasStokMenipis: Double? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("batas_minimum") val batasMinimum: Double = 150.0,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    @SerialName("pakai_kemasan") val pakaiKemasan: Boolean? = null,
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("nama_kemasan") val namaKemasan: String? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("isi_per_kemasan") val isiPerKemasan: Double? = null,
    @Serializable(with = FlexibleStringSerializer::class)
    val kategori: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun hasExplicitBatasMinimum(): Boolean =
        stokMinimum != null || batasStokMenipis != null

    fun resolvedBatasMinimum(): Double =
        (stokMinimum ?: batasStokMenipis ?: batasMinimum).coerceAtLeast(0.0)

    fun resolvedSatuan(
        fallback: String = com.example.data.local.entity.BahanSatuan.DEFAULT
    ): String = com.example.data.local.entity.BahanSatuan.normalize(satuan, fallback = fallback)
}

@Serializable
data class TransaksiSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nomor_struk") val nomorStruk: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("no_order") val noOrder: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nomor_order") val nomorOrder: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("order_number") val orderNumber: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("kode_antrean") val kodeAntrean: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_transaksi") val waktuTransaksi: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val subtotal: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_diskon") val tipeDiskon: String = "NOMINAL",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("nilai_diskon") val nilaiDiskon: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("diskon_rupiah") val diskonRupiah: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val diskon: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("keterangan_diskon") val keteranganDiskon: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_bayar") val totalBayar: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_hpp") val totalHpp: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("metode_bayar") val metodeBayar: String = "Tunai",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("metode_pembayaran") val metodePembayaran: String = "Tunai",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("uang_diterima") val uangDiterima: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val kembalian: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_pelanggan") val namaPelanggan: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_kasir") val namaKasir: String = "Pemilik",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_pesanan") val tipePesanan: String = "Dine-In",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nomor_meja") val nomorMeja: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("pajak_persen") val pajakPersen: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("pajak_rupiah") val pajakRupiah: Long = 0L,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("service_charge_persen") val serviceChargePersen: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("service_charge_rupiah") val serviceChargeRupiah: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("nominal_tunai") val nominalTunai: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("nominal_qris") val nominalQris: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("pembulatan_rupiah") val pembulatanRupiah: Long = 0L,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_void") val isVoid: Boolean = false,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("alasan_void") val alasanVoid: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_void") val waktuVoid: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("void_oleh") val voidOleh: String = "",
    @Serializable(with = FlexibleJsonStringSerializer::class)
    @SerialName("items_json") val itemsJson: String = "[]",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("items_summary") val itemsSummary: String = ""
) {
    fun resolvedNomorStruk(): String {
        val candidates = listOf(kodeAntrean, noOrder, nomorOrder, orderNumber, nomorStruk)
        val queueCode = candidates.firstNotNullOfOrNull { candidate ->
            HoldOrderItemDraft.extractWebOrderCode(candidate).takeIf { it.isNotBlank() }
        }
        if (!queueCode.isNullOrBlank()) return queueCode
        return nomorStruk.trim()
            .ifBlank { noOrder.trim() }
            .ifBlank { nomorOrder.trim() }
            .ifBlank { orderNumber.trim() }
            .ifBlank { kodeAntrean.trim() }
    }

    fun resolvedDiskonRupiah(): Long =
        if (diskonRupiah > 0L) diskonRupiah else diskon.coerceAtLeast(0L)
}

@Serializable
data class WasteLogSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("item_id") val itemId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_item") val namaItem: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_item") val tipeItem: String = "Bahan Baku",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val jumlah: Double = 0.0,
    @Serializable(with = FlexibleStringSerializer::class)
    val satuan: String = "gram",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("estimasi_kerugian") val estimasiKerugian: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val keterangan: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_kasir") val namaKasir: String = "Pemilik",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L
)

@Serializable
data class PengeluaranKasSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val waktu: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val tanggal: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val keterangan: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val nominal: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("metode_pembayaran") val metodePembayaran: String = "Cash",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class AddOnSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    val nama: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("harga_tambahan") val hargaTambahan: Long = 0L,
    @Serializable(with = FlexibleBooleanSerializer::class)
    @SerialName("is_active") val isActive: Boolean = true,
    @Serializable(with = FlexibleNullableBooleanSerializer::class)
    val aktif: Boolean? = null,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun resolvedIsActive(): Boolean = aktif ?: isActive
}

@Serializable
data class ResepAddOnSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("add_on_id") val addOnId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("add_on_local_id") val addOnLocalId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("bahan_baku_id") val bahanBakuId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("bahan_baku_local_id") val bahanBakuLocalId: Long = 0L,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("jumlah_pakai") val jumlahPakai: Double = 0.0
)

@Serializable
data class MenuAddOnCrossRefSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("menu_id") val menuId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("menu_local_id") val menuLocalId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("add_on_id") val addOnId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("add_on_local_id") val addOnLocalId: Long = 0L
)

@Serializable
data class ShiftKasirSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("device_id") val deviceId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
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
    @SerialName("total_penjualan_non_tunai") val totalPenjualanNonTunai: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_kas_kecil_cash") val totalKasKecilCash: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_pengeluaran_kas") val totalPengeluaranKas: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("uang_diharapkan") val uangDiharapkan: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("uang_fisik_akhir") val uangFisikAkhir: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    val selisih: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("selisih_kas") val selisihKas: Long = 0L,
    @Serializable(with = FlexibleRoundIntSerializer::class)
    @SerialName("jumlah_transaksi") val jumlahTransaksi: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    val status: String = "BUKA",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("catatan_buka") val catatanBuka: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("catatan_tutup") val catatanTutup: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val catatan: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L
)

@Serializable
data class LogStokSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @SerialName("item_id")
    @Serializable(with = FlexibleStringSerializer::class)
    val itemId: String = "",
    @Serializable(with = FlexibleRoundNullableLongSerializer::class)
    @SerialName("bahan_baku_local_id") val bahanBakuLocalId: Long? = null,
    @Serializable(with = FlexibleRoundNullableLongSerializer::class)
    @SerialName("menu_local_id") val menuLocalId: Long? = null,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_item") val namaItem: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val satuan: String = "gram",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_aksi") val tipeAksi: String = "RESTOCK",
    @Serializable(with = FlexibleNullableStringSerializer::class)
    @SerialName("jenis_aktivitas") val jenisAktivitas: String? = null,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("kategori_item") val kategoriItem: String = "Bahan Baku",
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("jumlah_tambah") val jumlahTambah: Double = 0.0,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("jumlah_perubahan") val jumlahPerubahan: Double? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("stok_sebelum") val stokSebelum: Double = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    @SerialName("stok_sesudah") val stokSesudah: Double = 0.0,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_harga_beli") val totalHargaBeli: Long = 0L,
    @Serializable(with = FlexibleRoundNullableLongSerializer::class)
    @SerialName("total_biaya") val totalBiaya: Long? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("qty_kemasan") val qtyKemasan: Double? = null,
    @Serializable(with = FlexibleNullableDoubleSerializer::class)
    @SerialName("isi_per_kemasan") val isiPerKemasan: Double? = null,
    @Serializable(with = FlexibleStringSerializer::class)
    val catatan: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    val waktu: Long = 0L
) {
    fun resolvedTipeAksi(): String = jenisAktivitas?.takeIf { it.isNotBlank() } ?: tipeAksi
    fun resolvedJumlahTambah(): Double = jumlahPerubahan ?: jumlahTambah
    fun resolvedTotalHargaBeli(): Long = totalBiaya ?: totalHargaBeli
}

@Serializable
data class HoldOrderSyncDto(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("user_id") val userId: String = "",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("local_id") val localId: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("cloud_id") val cloudId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_pelanggan_atau_meja") val namaPelangganAtauMeja: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nama_pelanggan") val namaPelanggan: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_hold") val waktuHold: Long = 0L,
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("waktu_simpan") val waktuSimpan: Long = 0L,
    @Serializable(with = FlexibleJsonStringSerializer::class)
    @SerialName("items_json") val itemsJson: String = "[]",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_diskon") val tipeDiskon: String = "NOMINAL",
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("nilai_diskon") val nilaiDiskon: Long = 0L,
    @Serializable(with = FlexibleRoundLongSerializer::class)
    @SerialName("total_estimasi") val totalEstimasi: Long = 0L,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("tipe_pesanan") val tipePesanan: String = "Dine-In",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nomor_meja") val nomorMeja: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("no_order") val noOrder: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("nomor_order") val nomorOrder: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("order_number") val orderNumber: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("kode_antrean") val kodeAntrean: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val catatan: String = "",
    @Serializable(with = FlexibleEpochMillisSerializer::class)
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @kotlinx.serialization.Transient
    val resolvedOrderCode: String = ""
) {
    fun resolvedLabel(): String = namaPelangganAtauMeja.trim().ifBlank { namaPelanggan.trim() }
    fun resolvedWaktuHold(): Long = if (waktuHold > 0L) waktuHold else waktuSimpan
}

data class PasswordRecoveryState(
    val isActive: Boolean = false,
    val isVerifyingLink: Boolean = false,
    val isSessionReady: Boolean = false,
    val email: String = "",
    val errorMessage: String? = null
)

object SupabaseManager {

    private const val PLACEHOLDER_URL = "MASUKKAN_SUPABASE_URL_ANDA"
    private const val PLACEHOLDER_KEY = "MASUKKAN_SUPABASE_ANON_KEY_ANDA"
    const val PASSWORD_RESET_REDIRECT_URL = "qilopos://reset-password"
    private const val DEEP_LINK_SCHEME = "qilopos"
    private const val DEEP_LINK_RESET_HOST = "reset-password"

    private val _passwordRecoveryState = MutableStateFlow(PasswordRecoveryState())
    val passwordRecoveryState: StateFlow<PasswordRecoveryState> = _passwordRecoveryState.asStateFlow()

    private val _isPasswordRecovery = MutableStateFlow(false)
    val isPasswordRecovery: StateFlow<Boolean> = _isPasswordRecovery.asStateFlow()

    private val _isVerifyingRecoveryLink = MutableStateFlow(false)
    val isVerifyingRecoveryLink: StateFlow<Boolean> = _isVerifyingRecoveryLink.asStateFlow()

    private val _passwordRecoveryError = MutableStateFlow<String?>(null)
    val passwordRecoveryError: StateFlow<String?> = _passwordRecoveryError.asStateFlow()

    private val _emailChangeFeedback = MutableStateFlow<String?>(null)
    val emailChangeFeedback: StateFlow<String?> = _emailChangeFeedback.asStateFlow()

    private val syncMutex = Mutex()
    @Volatile
    private var cachedWebOrdersUserColumn: String? = null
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
            try {
                createSupabaseClient(
                    supabaseUrl = normalizedSupabaseUrl(),
                    supabaseKey = BuildConfig.SUPABASE_ANON_KEY.trim()
                ) {
                    requestTimeout = 20.seconds
                    defaultSerializer = KotlinXSerializer(jsonFormat)
                    install(Auth) {
                        scheme = "qilopos"
                        host = "reset-password"
                    }
                    install(Postgrest)
                    install(Realtime)
                }
            } catch (_: Exception) {
                null
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun isConfigured(): Boolean {
        return try {
            val url = normalizedSupabaseUrl()
            val key = BuildConfig.SUPABASE_ANON_KEY.trim()
            val hasValidScheme = url.startsWith("https://", ignoreCase = true) ||
                url.startsWith("http://", ignoreCase = true)
            hasValidScheme &&
                !url.contains(PLACEHOLDER_URL, ignoreCase = true) &&
                key.isNotBlank() &&
                !key.contains(PLACEHOLDER_KEY, ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun initializeAndRestoreSessionSafely(context: Context? = null) = withContext(Dispatchers.IO) {
        try {
            if (!isConfigured()) return@withContext
            val supabase = clientLazy ?: return@withContext
            try {
                supabase.auth.awaitInitialization()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.util.StartupCrashLogger.logException(context, "SupabaseAwaitInit", e)
            }
            try {
                // Sentuh sessionStatus & currentSessionOrNull secara aman agar pemulihan sesi awal tidak crash
                val status = supabase.auth.sessionStatus.value
                val session = supabase.auth.currentSessionOrNull()
                if (!_passwordRecoveryState.value.isActive &&
                    status is SessionStatus.Authenticated &&
                    status.session.type.equals("recovery", ignoreCase = true)
                ) {
                    val recoveryEmail = supabase.auth.currentUserOrNull()?.email.orEmpty()
                        .ifBlank { session?.user?.email.orEmpty() }
                    _isPasswordRecovery.value = true
                    _passwordRecoveryState.value = PasswordRecoveryState(
                        isActive = true,
                        isVerifyingLink = false,
                        isSessionReady = true,
                        email = recoveryEmail,
                        errorMessage = null
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.util.StartupCrashLogger.logException(context, "SupabaseRestoreSession", e)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            com.example.util.StartupCrashLogger.logException(context, "SupabaseStartupInit", e)
        }
    }

    fun safeCurrentSessionOrNull() = try {
        clientLazy?.auth?.currentSessionOrNull()
    } catch (_: Exception) {
        null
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
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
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
        "waktu_simpan",
        "last_backup_at"
    )
    private val webManagedMenuColumns = setOf(
        "gambar_url",
        "badge",
        "deskripsi",
        "catatan_rasa",
        "penyajian"
    )

    private data class RemoteIdReverseRef(
        val localId: Long = 0L,
        val nameKey: String = ""
    )

    private val unsupportedColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val isoTimestampColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val integerColumnsByTable = mutableMapOf<String, MutableSet<String>>()
    private val unsupportedOnConflictByTable = mutableMapOf<String, MutableSet<String>>()
    private val remoteIdCache = ConcurrentHashMap<String, String>()
    private val remoteIdReverseCache = ConcurrentHashMap<String, RemoteIdReverseRef>()
    private val confirmedRemoteRowsCache = ConcurrentHashMap.newKeySet<String>()

    private val realtimeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val realtimeStateMutex = Mutex()
    @Volatile
    private var activeRealtimeUserId: String = ""
    @Volatile
    private var activeRealtimeChannel: RealtimeChannel? = null
    @Volatile
    private var activeRealtimeJob: Job? = null

    private fun markRemoteRowConfirmed(userId: String, table: String, remoteId: String) {
        val cleanUser = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanId = remoteId.trim().lowercase()
        if (cleanUser.isNotBlank() && cleanTable.isNotBlank() && cleanId.isNotBlank()) {
            confirmedRemoteRowsCache.add("$cleanUser:$cleanTable:$cleanId")
        }
    }

    private fun isRemoteRowConfirmedInSession(userId: String, table: String, remoteId: String): Boolean {
        val cleanUser = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanId = remoteId.trim().lowercase()
        return cleanUser.isNotBlank() && cleanTable.isNotBlank() && cleanId.isNotBlank() &&
            "$cleanUser:$cleanTable:$cleanId" in confirmedRemoteRowsCache
    }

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
        if (localId > 0L || nama.trim().isNotBlank()) {
            remoteIdReverseCache["$table:$cleanUser:${cleanRemoteId.lowercase()}"] = RemoteIdReverseRef(
                localId = localId,
                nameKey = nama.trim()
            )
        }
    }

    private fun findLocalReferenceByRemoteId(
        table: String,
        userId: String,
        remoteId: String
    ): RemoteIdReverseRef? {
        val cleanUser = userId.trim()
        val cleanRemoteId = remoteId.trim().lowercase()
        if (cleanUser.isBlank() || cleanRemoteId.isBlank()) return null
        return remoteIdReverseCache["$table:$cleanUser:$cleanRemoteId"]
    }

    private fun evictRemoteId(
        table: String,
        userId: String,
        localId: Long = 0L,
        nama: String = "",
        remoteId: String = ""
    ) {
        val cleanUser = userId.trim()
        if (cleanUser.isBlank()) return
        val resolvedIdKey = if (localId > 0L) "$table:$cleanUser:id:$localId" else null
        val resolvedNameKey = nama.trim().lowercase().takeIf { it.isNotBlank() }?.let { "$table:$cleanUser:name:$it" }
        val cleanRemote = remoteId.trim().takeIf { it.isNotBlank() }
            ?: resolvedIdKey?.let { remoteIdCache[it] }
            ?: resolvedNameKey?.let { remoteIdCache[it] }

        if (resolvedIdKey != null) {
            remoteIdCache.remove(resolvedIdKey)
        }
        if (resolvedNameKey != null) {
            remoteIdCache.remove(resolvedNameKey)
        }
        if (!cleanRemote.isNullOrBlank()) {
            val reverseKey = "$table:$cleanUser:${cleanRemote.lowercase()}"
            val reverseRef = remoteIdReverseCache.remove(reverseKey)
            if (reverseRef != null) {
                if (reverseRef.localId > 0L) {
                    remoteIdCache.remove("$table:$cleanUser:id:${reverseRef.localId}")
                }
                val revNama = reverseRef.nameKey.trim().lowercase()
                if (revNama.isNotBlank()) {
                    remoteIdCache.remove("$table:$cleanUser:name:$revNama")
                }
            }
            remoteIdCache.entries.removeIf { (k, v) ->
                k.startsWith("$table:$cleanUser:") && v.equals(cleanRemote, ignoreCase = true)
            }
        }
    }

    private fun evictNameOnlyCache(
        table: String,
        userId: String,
        nama: String
    ) {
        val cleanUser = userId.trim()
        val cleanNama = nama.trim().lowercase()
        if (cleanUser.isBlank() || cleanNama.isBlank()) return
        remoteIdCache.remove("$table:$cleanUser:name:$cleanNama")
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
            if (table == "menus" && key in webManagedMenuColumns) continue
            if (element is JsonNull) continue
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
            unsupportedOnConflictByTable.clear()
        }
        remoteIdCache.clear()
        remoteIdReverseCache.clear()
        confirmedRemoteRowsCache.clear()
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

    internal data class IsolatedUpsertResult(
        val succeededIndices: Set<Int>,
        val errors: List<String>
    )

    private suspend fun upsertRowByRowFallback(
        supabase: SupabaseClient,
        table: String,
        rawObjects: List<JsonObject>,
        excluded: MutableSet<String>,
        isoCols: MutableSet<String>,
        intCols: MutableSet<String>,
        isolatedErrors: MutableList<String>? = null,
        succeededIndices: MutableSet<Int>? = null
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
        for ((rowIndex, rawRow) in rawObjects.withIndex()) {
            val idVal = rawRow["id"]?.jsonPrimitive?.contentOrNull?.trim()
            val cloudIdVal = rawRow["cloud_id"]?.jsonPrimitive?.contentOrNull?.trim()
            val localIdVal = rawRow["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            val nomorStrukVal = rawRow["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                ?: rawRow["no_order"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                ?: rawRow["order_number"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
            val namaVal = rawRow["nama"]?.jsonPrimitive?.contentOrNull?.trim()
            val menuIdVal = rawRow["menu_id"]?.jsonPrimitive?.contentOrNull?.trim()
            val addOnIdVal = rawRow["add_on_id"]?.jsonPrimitive?.contentOrNull?.trim()
            val bahanBakuIdVal = rawRow["bahan_baku_id"]?.jsonPrimitive?.contentOrNull?.trim()

            val matchedRemote = existingRemoteRows.firstOrNull { remote ->
                val remoteId = remote["id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteCloudId = remote["cloud_id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteLocalId = remote["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                val remoteNomorStruk = remote["nomor_struk"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                    ?: remote["no_order"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                    ?: remote["order_number"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                val remoteNama = remote["nama"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteMenuId = remote["menu_id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteAddOnId = remote["add_on_id"]?.jsonPrimitive?.contentOrNull?.trim()
                val remoteBahanBakuId = remote["bahan_baku_id"]?.jsonPrimitive?.contentOrNull?.trim()

                when {
                    !cloudIdVal.isNullOrBlank() && !remoteCloudId.isNullOrBlank() &&
                        remoteCloudId.equals(cloudIdVal, ignoreCase = true) -> true
                    !cloudIdVal.isNullOrBlank() && !remoteId.isNullOrBlank() &&
                        remoteId.equals(cloudIdVal, ignoreCase = true) -> true
                    !idVal.isNullOrBlank() && !remoteCloudId.isNullOrBlank() &&
                        remoteCloudId.equals(idVal, ignoreCase = true) -> true
                    !idVal.isNullOrBlank() && !remoteId.isNullOrBlank() && remoteId == idVal -> true
                    (cloudIdVal.isNullOrBlank() || remoteCloudId.isNullOrBlank() || remoteCloudId.equals(cloudIdVal, ignoreCase = true)) &&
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

            val rowOutcome = runCatchingCancellable {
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
                    val updateRow = JsonObject(filteredRow.filterKeys { it != "id" }).takeIf { it.isNotEmpty() } ?: filteredRow

                    val opResult = runCatchingCancellable {
                        if (matchedRemote != null || forceUpdateByKey) {
                            val remoteIdPrim = matchedRemote?.get("id")?.jsonPrimitive
                            when {
                                remoteIdPrim != null && remoteIdPrim.isString && remoteIdPrim.content.isNotBlank() -> {
                                    supabase.postgrest.from(table).update(updateRow) {
                                        filter { eq("id", remoteIdPrim.content) }
                                    }
                                }
                                remoteIdPrim != null && remoteIdPrim.contentOrNull?.toLongOrNull() != null -> {
                                    supabase.postgrest.from(table).update(updateRow) {
                                        filter { eq("id", remoteIdPrim.content.toLong()) }
                                    }
                                }
                                userIdVal.isNotBlank() && !cloudIdVal.isNullOrBlank() && "cloud_id" !in excluded -> {
                                    supabase.postgrest.from(table).update(updateRow) {
                                        filter {
                                            eq("user_id", userIdVal)
                                            eq("cloud_id", cloudIdVal)
                                        }
                                    }
                                }
                                userIdVal.isNotBlank() && !nomorStrukVal.isNullOrBlank() && "nomor_struk" !in excluded -> {
                                    supabase.postgrest.from(table).update(updateRow) {
                                        filter {
                                            eq("user_id", userIdVal)
                                            eq("nomor_struk", nomorStrukVal)
                                        }
                                    }
                                }
                                userIdVal.isNotBlank() && !namaVal.isNullOrBlank() && "nama" !in excluded -> {
                                    supabase.postgrest.from(table).update(updateRow) {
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

            if (rowOutcome.isSuccess) {
                succeededIndices?.add(rowIndex)
            } else {
                val err = rowOutcome.exceptionOrNull()!!
                if (isolatedErrors != null) {
                    val label = namaVal ?: nomorStrukVal ?: cloudIdVal ?: "#${rowIndex + 1}"
                    isolatedErrors.add("$table[$label]: ${conciseSyncError(err)}")
                } else {
                    throw err
                }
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

    private suspend inline fun <reified T> upsertSchemaResilientIsolated(
        supabase: SupabaseClient,
        table: String,
        items: List<T>,
        onConflict: String? = null
    ): IsolatedUpsertResult {
        if (items.isEmpty()) return IsolatedUpsertResult(emptySet(), emptyList())
        val rawObjects = items.map { jsonFormat.encodeToJsonElement(it).jsonObject }
        val batchRes = runCatchingCancellable {
            upsertRawRowsSchemaResilient(
                supabase = supabase,
                table = table,
                rawObjects = rawObjects,
                onConflict = onConflict
            )
        }
        if (batchRes.isSuccess) {
            return IsolatedUpsertResult(rawObjects.indices.toSet(), emptyList())
        }
        val batchErr = batchRes.exceptionOrNull()
        if (batchErr != null && isAuthErrorText(batchErr.message.orEmpty())) {
            throw batchErr
        }
        val (excluded, isoCols, intCols) = getTableSchemaSets(table)
        val itemErrors = mutableListOf<String>()
        val succeededIndices = linkedSetOf<Int>()
        val fallbackRes = runCatchingCancellable {
            upsertRowByRowFallback(
                supabase = supabase,
                table = table,
                rawObjects = rawObjects,
                excluded = excluded,
                isoCols = isoCols,
                intCols = intCols,
                isolatedErrors = itemErrors,
                succeededIndices = succeededIndices
            )
            saveTableSchemaSets(table, excluded, isoCols, intCols)
        }
        fallbackRes.onFailure { err ->
            itemErrors.add("$table: ${conciseSyncError(err)}")
        }
        return IsolatedUpsertResult(succeededIndices, itemErrors)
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
                val isKnownUnsupported = synchronized(unsupportedColumnsByTable) {
                    activeOnConflict in unsupportedOnConflictByTable[table].orEmpty()
                }
                if (conflictCols.any { it in excluded } || isKnownUnsupported) {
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
                    msg.contains("ON CONFLICT", ignoreCase = true) ||
                    msg.contains("42P10", ignoreCase = true) ||
                    msg.contains("duplicate key", ignoreCase = true) ||
                    msg.contains("23505", ignoreCase = true) ||
                    msg.contains("already exists", ignoreCase = true))
            ) {
                if (msg.contains("unique or exclusion constraint", ignoreCase = true) ||
                    msg.contains("ON CONFLICT", ignoreCase = true) ||
                    msg.contains("42P10", ignoreCase = true)
                ) {
                    synchronized(unsupportedColumnsByTable) {
                        unsupportedOnConflictByTable.getOrPut(table) { mutableSetOf() }.add(activeOnConflict)
                    }
                }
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
        val authEmail = resolveCurrentAuthEmail(supabase, refreshFromServer = false)
        val effectiveEmail = authEmail ?: pengaturan.userEmail.trim()
        upsertSchemaResilient(
            supabase = supabase,
            table = "profiles",
            items = listOf(
                pengaturan.toProfileDto(
                    userId = userId,
                    updatedAt = updatedAt,
                    emailOverride = effectiveEmail
                )
            ),
            onConflict = "id"
        )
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

            val activeSession = supabase.auth.currentSessionOrNull()?.takeIf { it.accessToken.isNotBlank() }

            // Simpan profil toko (nama_toko, username, email) ke tabel profiles jika sesi sudah aktif
            if (activeSession != null) {
                upsertProfileSafe(
                    supabase = supabase,
                    userId = uid,
                    email = cleanEmail,
                    namaToko = cleanStore,
                    namaPemilik = "Pemilik",
                    username = cleanUsername,
                    updatedAt = System.currentTimeMillis()
                )
            }

            cacheUsernameEmail(context, cleanUsername, cleanEmail)
            AuthResultData(
                userId = uid,
                email = cleanEmail,
                username = cleanUsername,
                hasActiveSession = activeSession != null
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
            runCatchingCancellable { supabase.auth.awaitInitialization() }
            var activeSession = supabase.auth.currentSessionOrNull()?.takeIf { it.accessToken.isNotBlank() }
            if (activeSession == null) {
                runCatchingCancellable { supabase.auth.refreshCurrentSession() }
                activeSession = supabase.auth.currentSessionOrNull()?.takeIf { it.accessToken.isNotBlank() }
            }
            if (activeSession == null) {
                throw IllegalStateException("Sesi login Supabase belum aktif. Silakan masuk ulang.")
            }

            val currentUser = supabase.auth.currentUserOrNull()
                ?: activeSession.user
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
            val finalAuthEmail = currentUser.email?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: resolvedEmail

            if (resolvedUsername.isNotBlank()) {
                cacheUsernameEmail(context, resolvedUsername, finalAuthEmail)
                runCatching {
                    supabase.postgrest.from("profiles").update(
                        {
                            set("username", resolvedUsername)
                            set("email", finalAuthEmail)
                        }
                    ) {
                        filter { eq("id", uid) }
                    }
                }
            } else {
                runCatching {
                    syncEmailToProfile(
                        userId = uid,
                        confirmedEmail = finalAuthEmail,
                        context = context
                    )
                }
            }

            AuthResultData(
                userId = uid,
                email = finalAuthEmail,
                username = resolvedUsername,
                hasActiveSession = true
            )
        }.mapFailureFriendly("Gagal masuk ke akun")
    }

    internal fun decodeBase64UrlToUtf8(input: String): String? {
        val clean = input.trim().replace('-', '+').replace('_', '/')
        if (clean.isEmpty()) return null
        val padded = when (clean.length % 4) {
            0 -> clean
            2 -> "$clean=="
            3 -> "$clean="
            else -> return null
        }
        val out = ArrayList<Byte>((padded.length * 3) / 4)
        fun charVal(c: Char): Int = when (c) {
            in 'A'..'Z' -> c.code - 'A'.code
            in 'a'..'z' -> c.code - 'a'.code + 26
            in '0'..'9' -> c.code - '0'.code + 52
            '+' -> 62
            '/' -> 63
            '=' -> -1
            else -> -2
        }
        var i = 0
        while (i < padded.length) {
            val c0 = charVal(padded[i])
            val c1 = charVal(padded[i + 1])
            val c2 = charVal(padded[i + 2])
            val c3 = charVal(padded[i + 3])
            if (c0 < 0 || c1 < 0 || c2 == -2 || c3 == -2) return null
            val b0 = (c0 shl 2) or (c1 ushr 4)
            out.add(b0.toByte())
            if (c2 >= 0) {
                val b1 = ((c1 and 0x0F) shl 4) or (c2 ushr 2)
                out.add(b1.toByte())
            }
            if (c3 >= 0) {
                val b2 = ((c2 and 0x03) shl 6) or c3
                out.add(b2.toByte())
            }
            i += 4
        }
        return out.toByteArray().toString(Charsets.UTF_8)
    }

    internal fun extractJwtExpiryMillis(jwt: String): Long? {
        val parts = jwt.trim().split('.')
        if (parts.size < 2) return null
        val payloadJson = decodeBase64UrlToUtf8(parts[1]) ?: return null
        return runCatching {
            val expSeconds = jsonFormat.parseToJsonElement(payloadJson)
                .jsonObject["exp"]
                ?.jsonPrimitive
                ?.contentOrNull
                ?.toLongOrNull()
                ?: return@runCatching null
            if (expSeconds > 0L) expSeconds * 1000L else null
        }.getOrNull()
    }

    internal fun isJwtExpiredOrNearExpiry(
        jwt: String,
        nowMillis: Long = System.currentTimeMillis(),
        leewayMillis: Long = 60_000L
    ): Boolean {
        val expiryMillis = extractJwtExpiryMillis(jwt) ?: return false
        return nowMillis + leewayMillis >= expiryMillis
    }

    private suspend fun ensureActiveSessionForSync(
        supabase: SupabaseClient,
        expectedUserId: String
    ): UserSession {
        runCatchingCancellable { supabase.auth.awaitInitialization() }
        withTimeoutOrNull(1500L) {
            while (supabase.auth.sessionStatus.value is SessionStatus.LoadingFromStorage) {
                delay(50L)
            }
        }
        var session = supabase.auth.currentSessionOrNull()?.takeIf { it.accessToken.isNotBlank() }
        val needsRefresh = session == null || isJwtExpiredOrNearExpiry(session.accessToken)
        if (needsRefresh) {
            runCatchingCancellable { supabase.auth.refreshCurrentSession() }
            val refreshed = supabase.auth.currentSessionOrNull()?.takeIf { it.accessToken.isNotBlank() }
            if (refreshed != null || session == null) {
                session = refreshed
            }
        }
        if (session == null) {
            throw IllegalStateException(
                "Sesi login Supabase belum aktif atau token kedaluwarsa. Silakan masuk ulang."
            )
        }
        val sessionUserId = session.user?.id?.trim().orEmpty()
        val cleanExpected = expectedUserId.trim()
        if (sessionUserId.isNotBlank() && cleanExpected.isNotBlank() &&
            !sessionUserId.equals(cleanExpected, ignoreCase = true)
        ) {
            throw IllegalStateException(
                "Sesi login tidak sesuai dengan akun toko aktif. Silakan masuk ulang."
            )
        }
        return session
    }

    private suspend fun <T> withAuthSessionRetry(
        supabase: SupabaseClient,
        expectedUserId: String,
        block: suspend () -> T
    ): T {
        ensureActiveSessionForSync(supabase, expectedUserId)
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (!isAuthErrorText(t.message.orEmpty())) {
                throw t
            }
            runCatchingCancellable { supabase.auth.refreshCurrentSession() }
            ensureActiveSessionForSync(supabase, expectedUserId)
            block()
        }
    }

    suspend fun ensureActiveSessionReady(expectedUserId: String): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        val supabase = clientLazy ?: return@withContext false
        runCatchingCancellable {
            ensureActiveSessionForSync(supabase, expectedUserId)
            true
        }.getOrDefault(false)
    }

    internal fun isMissingTableError(throwable: Throwable): Boolean {
        val combined = buildString {
            append(throwable.message.orEmpty())
            throwable.cause?.message?.let {
                append(' ')
                append(it)
            }
        }
        return combined.contains("PGRST205", ignoreCase = true) ||
            combined.contains("42P01", ignoreCase = true) ||
            combined.contains("Could not find the table", ignoreCase = true) ||
            (combined.contains("does not exist", ignoreCase = true) &&
                (combined.contains("relation ", ignoreCase = true) ||
                    combined.contains("table ", ignoreCase = true)))
    }

    internal fun stripJsonNulls(obj: JsonObject): JsonObject =
        JsonObject(obj.filterValues { it !is JsonNull })

    internal fun <T> decodeRowsResilient(
        table: String,
        rawRows: List<JsonObject>,
        deserializer: KSerializer<T>
    ): List<T> {
        if (rawRows.isEmpty()) return emptyList()
        val decoded = ArrayList<T>(rawRows.size)
        rawRows.forEachIndexed { index, rawObj ->
            val sanitized = stripJsonNulls(rawObj)
            try {
                decoded.add(jsonFormat.decodeFromJsonElement(deserializer, sanitized))
            } catch (t: Throwable) {
                com.example.util.StartupCrashLogger.logException(
                    null,
                    "DecodeRowFailed:$table#$index",
                    t
                )
            }
        }
        return decoded
    }

    internal fun isAuthErrorText(raw: String): Boolean {
        return raw.contains("JWT", ignoreCase = true) ||
            raw.contains("unauthorized", ignoreCase = true) ||
            raw.contains("invalid token", ignoreCase = true) ||
            raw.contains("401", ignoreCase = true) ||
            raw.contains("not authenticated", ignoreCase = true) ||
            raw.contains("sesi login", ignoreCase = true) ||
            raw.contains("sesi/token login", ignoreCase = true)
    }

    internal fun conciseSyncError(throwable: Throwable): String {
        val raw = throwable.message.orEmpty()
            .substringBefore("\nURL:")
            .substringBefore("URL:")
            .substringBefore("\nHeaders:")
            .trim()
        return when {
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("SocketTimeoutException", ignoreCase = true) ||
                raw.contains("ConnectException", ignoreCase = true) ||
                raw.contains("UnknownHostException", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "koneksi internet tidak terjangkau"
            raw.contains("SSL", ignoreCase = true) ||
                raw.contains("CertPathValidatorException", ignoreCase = true) ->
                "koneksi aman (SSL) ke server gagal"
            isAuthErrorText(raw) ->
                "sesi/token login belum aktif"
            raw.contains("row-level security", ignoreCase = true) ||
                raw.contains("42501", ignoreCase = true) ||
                raw.contains("403", ignoreCase = true) ->
                "izin akses ditolak server (RLS)"
            raw.contains("500", ignoreCase = true) ||
                raw.contains("502", ignoreCase = true) ||
                raw.contains("503", ignoreCase = true) ||
                raw.contains("504", ignoreCase = true) ->
                "server sedang sibuk atau gangguan sementara"
            raw.isNotBlank() -> raw.take(120)
            else -> throwable::class.simpleName ?: "kesalahan tidak diketahui"
        }
    }

    internal fun formatAggregatedSyncError(errors: List<String>): String {
        val distinct = errors.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (distinct.isEmpty()) return "Sinkronisasi gagal."
        val preview = distinct.take(3).joinToString("; ")
        val remaining = distinct.size - 3
        return if (remaining > 0) {
            "Sebagian data gagal sinkron ($preview, +$remaining lainnya)"
        } else {
            "Sebagian data gagal sinkron ($preview)"
        }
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
            supabase.auth.resetPasswordForEmail(
                email = resolvedEmail,
                redirectUrl = PASSWORD_RESET_REDIRECT_URL
            )
            resolvedEmail
        }.mapFailureFriendly("Gagal mengirim email reset password")
    }

    suspend fun resetPasswordForEmail(
        email: String,
        context: Context? = null
    ): Result<String> = sendPasswordResetEmail(email, context)

    fun isPasswordRecoveryDeepLink(intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        return uri.scheme.equals(DEEP_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals(DEEP_LINK_RESET_HOST, ignoreCase = true)
    }

    fun clearPasswordRecoveryState() {
        _isPasswordRecovery.value = false
        _isVerifyingRecoveryLink.value = false
        _passwordRecoveryState.value = PasswordRecoveryState()
        _passwordRecoveryError.value = null
    }

    fun dismissPasswordRecovery() {
        clearPasswordRecoveryState()
    }

    fun consumePasswordRecoveryError() {
        _passwordRecoveryError.value = null
    }

    fun consumeEmailChangeFeedback() {
        _emailChangeFeedback.value = null
    }

    fun processDeepLinkIntent(intent: Intent?, context: Context? = null) {
        val data = intent?.data ?: return
        if (!data.scheme.equals("qilopos", ignoreCase = true) ||
            !data.host.equals("reset-password", ignoreCase = true)
        ) {
            return
        }

        val fragment = data.fragment.orEmpty()
        val fragmentParams = parseUrlParams(data.fragment)
        val typeParam = data.getQueryParameter("type") ?: fragmentParams["type"]
        val messageParam = data.getQueryParameter("message") ?: fragmentParams["message"]
        val isEmailChangeLink = typeParam.equals("email_change", ignoreCase = true) ||
            !messageParam.isNullOrBlank()

        if (isEmailChangeLink) {
            val safeIntent = Intent(intent).apply {
                if (action.isNullOrBlank()) action = Intent.ACTION_VIEW
            }
            CoroutineScope(Dispatchers.IO).launch {
                runCatchingCancellable {
                    handleDeepLink(safeIntent, context)
                }
            }
            return
        }

        val queryError = data.getQueryParameter("error") ?: fragmentParams["error"]
        val queryErrorCode = data.getQueryParameter("error_code") ?: fragmentParams["error_code"]
        val queryErrorDesc = data.getQueryParameter("error_description") ?: fragmentParams["error_description"]
        if (!queryError.isNullOrBlank() || !queryErrorCode.isNullOrBlank() || !queryErrorDesc.isNullOrBlank()) {
            val friendlyMsg = friendlyDeepLinkError(queryErrorCode ?: queryError, queryErrorDesc)
            _isPasswordRecovery.value = false
            _isVerifyingRecoveryLink.value = false
            _passwordRecoveryState.value = PasswordRecoveryState()
            _passwordRecoveryError.value = friendlyMsg
            return
        }

        val hasTokenOrCode = fragment.contains("access_token=", ignoreCase = true) ||
            data.getQueryParameter("access_token") != null ||
            data.getQueryParameter("code") != null ||
            data.getQueryParameter("token_hash") != null
        val hasRecoveryParam = fragment.contains("type=recovery", ignoreCase = true) ||
            typeParam.equals("recovery", ignoreCase = true) ||
            hasTokenOrCode

        if (!hasRecoveryParam || !hasTokenOrCode) {
            _isPasswordRecovery.value = false
            _isVerifyingRecoveryLink.value = false
            _passwordRecoveryState.value = PasswordRecoveryState()
            _passwordRecoveryError.value =
                "Tautan reset password tidak valid atau tidak memiliki token pemulihan yang sah."
            return
        }

        val safeIntent = Intent(intent).apply {
            if (action.isNullOrBlank()) action = Intent.ACTION_VIEW
        }
        _isPasswordRecovery.value = false
        _passwordRecoveryError.value = null
        _isVerifyingRecoveryLink.value = true
        _passwordRecoveryState.value = PasswordRecoveryState(
            isActive = false,
            isVerifyingLink = true,
            isSessionReady = false,
            email = _passwordRecoveryState.value.email,
            errorMessage = null
        )

        CoroutineScope(Dispatchers.IO).launch {
            handleDeepLink(safeIntent, context)
        }
    }

    private fun parseUrlParams(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (pair in raw.split("&")) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = runCatching { URLDecoder.decode(key, "UTF-8") }.getOrDefault(key)
            val decodedVal = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            if (decodedKey.isNotBlank()) {
                result[decodedKey] = decodedVal
            }
        }
        return result
    }

    private fun friendlyDeepLinkError(errorCode: String?, errorDescription: String?): String {
        val combined = "${errorCode.orEmpty()} ${errorDescription.orEmpty()}".trim()
        return when {
            combined.contains("expired", ignoreCase = true) ||
                combined.contains("otp_expired", ignoreCase = true) ->
                "Tautan reset password sudah kedaluwarsa. Silakan minta tautan reset password baru."
            combined.contains("access_denied", ignoreCase = true) ->
                "Akses reset password ditolak atau tautan sudah digunakan. Silakan minta tautan baru."
            !errorDescription.isNullOrBlank() ->
                "Tautan reset password tidak valid: ${errorDescription.trim().take(240)}"
            else ->
                "Tautan reset password tidak valid atau sudah kedaluwarsa."
        }
    }

    suspend fun handleDeepLink(
        intent: Intent?,
        context: Context? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isPasswordRecoveryDeepLink(intent)) {
            return@withContext Result.success(Unit)
        }
        val uri: Uri = intent?.data ?: return@withContext Result.success(Unit)
        val fragmentParams = parseUrlParams(uri.fragment)
        val typeParam = uri.getQueryParameter("type") ?: fragmentParams["type"]
        val messageParam = uri.getQueryParameter("message") ?: fragmentParams["message"]
        val isEmailChangeLink = typeParam.equals("email_change", ignoreCase = true) ||
            !messageParam.isNullOrBlank()
        val queryError = uri.getQueryParameter("error") ?: fragmentParams["error"]
        val queryErrorCode = uri.getQueryParameter("error_code") ?: fragmentParams["error_code"]
        val queryErrorDesc = uri.getQueryParameter("error_description") ?: fragmentParams["error_description"]

        if (!queryError.isNullOrBlank() || !queryErrorCode.isNullOrBlank() || !queryErrorDesc.isNullOrBlank()) {
            val friendlyMsg = friendlyDeepLinkError(queryErrorCode ?: queryError, queryErrorDesc)
            if (isEmailChangeLink) {
                _emailChangeFeedback.value = friendlyMsg
            } else {
                _isPasswordRecovery.value = false
                _isVerifyingRecoveryLink.value = false
                _passwordRecoveryState.value = PasswordRecoveryState()
                _passwordRecoveryError.value = friendlyMsg
            }
            return@withContext Result.failure(IllegalStateException(friendlyMsg))
        }

        if (isEmailChangeLink) {
            val emailChangeRes = runCatchingCancellable {
                val supabase = requireClient()
                runCatchingCancellable { supabase.auth.awaitInitialization() }
                runCatchingCancellable { supabase.handleDeeplinks(intent) }

                val tokenHash = uri.getQueryParameter("token_hash") ?: fragmentParams["token_hash"]
                val codeParam = uri.getQueryParameter("code") ?: fragmentParams["code"]
                val accessToken = fragmentParams["access_token"] ?: uri.getQueryParameter("access_token")
                val refreshToken = fragmentParams["refresh_token"] ?: uri.getQueryParameter("refresh_token")

                when {
                    !tokenHash.isNullOrBlank() -> {
                        runCatchingCancellable {
                            supabase.auth.verifyEmailOtp(
                                type = OtpType.Email.EMAIL_CHANGE,
                                tokenHash = tokenHash
                            )
                        }
                    }
                    !codeParam.isNullOrBlank() -> {
                        runCatchingCancellable {
                            supabase.auth.exchangeCodeForSession(codeParam)
                        }
                    }
                    !accessToken.isNullOrBlank() -> {
                        runCatchingCancellable {
                            supabase.auth.importAuthToken(
                                accessToken = accessToken,
                                refreshToken = refreshToken.orEmpty(),
                                retrieveUser = true
                            )
                        }
                    }
                }

                runCatchingCancellable {
                    supabase.auth.retrieveUserForCurrentSession(updateSession = true)
                }
                val currentUser = supabase.auth.currentUserOrNull()
                    ?: supabase.auth.currentSessionOrNull()?.user
                val confirmedEmail = currentUser?.email?.trim().orEmpty()
                val uid = currentUser?.id.orEmpty()
                if (uid.isNotBlank() && confirmedEmail.isNotBlank()) {
                    syncEmailToProfile(userId = uid, confirmedEmail = confirmedEmail, context = context)
                }
                _emailChangeFeedback.value = if (confirmedEmail.isNotBlank() &&
                    messageParam?.contains("other email", ignoreCase = true) != true
                ) {
                    "Email akun berhasil dikonfirmasi: $confirmedEmail"
                } else {
                    "Konfirmasi perubahan email diterima. Periksa kotak masuk email kedua jika verifikasi ganda aktif."
                }
                Unit
            }.mapFailureFriendly("Gagal memproses konfirmasi email")
            emailChangeRes.onFailure { err ->
                _emailChangeFeedback.value = err.message ?: "Gagal memproses konfirmasi email."
            }
            return@withContext emailChangeRes
        }

        val tokenHash = uri.getQueryParameter("token_hash") ?: fragmentParams["token_hash"]
        val codeParam = uri.getQueryParameter("code") ?: fragmentParams["code"]
        val accessToken = fragmentParams["access_token"] ?: uri.getQueryParameter("access_token")
        val refreshToken = fragmentParams["refresh_token"] ?: uri.getQueryParameter("refresh_token")

        if (tokenHash.isNullOrBlank() && codeParam.isNullOrBlank() && accessToken.isNullOrBlank()) {
            val missingMsg = "Tautan reset password tidak valid atau tidak memiliki token pemulihan."
            _isPasswordRecovery.value = false
            _isVerifyingRecoveryLink.value = false
            _passwordRecoveryState.value = PasswordRecoveryState()
            _passwordRecoveryError.value = missingMsg
            return@withContext Result.failure(IllegalStateException(missingMsg))
        }

        _isVerifyingRecoveryLink.value = true
        _passwordRecoveryError.value = null

        val result = runCatchingCancellable {
            val supabase = requireClient()
            runCatchingCancellable { supabase.auth.awaitInitialization() }

            val deferredSession = CompletableDeferred<UserSession?>()
            runCatchingCancellable {
                supabase.handleDeeplinks(intent) { session ->
                    deferredSession.complete(session)
                }
            }

            val callbackSession = withTimeoutOrNull(2000L) {
                deferredSession.await()
            }

            if (callbackSession == null) {
                when {
                    !tokenHash.isNullOrBlank() &&
                        (typeParam.isNullOrBlank() || typeParam.equals("recovery", ignoreCase = true)) -> {
                        supabase.auth.verifyEmailOtp(
                            type = OtpType.Email.RECOVERY,
                            tokenHash = tokenHash
                        )
                    }
                    !codeParam.isNullOrBlank() -> {
                        supabase.auth.exchangeCodeForSession(codeParam)
                    }
                    !accessToken.isNullOrBlank() -> {
                        supabase.auth.importAuthToken(
                            accessToken = accessToken,
                            refreshToken = refreshToken.orEmpty(),
                            retrieveUser = true
                        )
                    }
                }
            }

            val activeSession = callbackSession ?: supabase.auth.currentSessionOrNull()
                ?: throw IllegalStateException(
                    "Tautan reset password tidak valid atau sudah kedaluwarsa. Silakan minta tautan baru."
                )

            val recoveryEmail = supabase.auth.currentUserOrNull()?.email?.trim().orEmpty()
                .ifBlank { activeSession.user?.email?.trim().orEmpty() }

            _isVerifyingRecoveryLink.value = false
            _passwordRecoveryError.value = null
            _passwordRecoveryState.value = PasswordRecoveryState(
                isActive = true,
                isVerifyingLink = false,
                isSessionReady = true,
                email = recoveryEmail,
                errorMessage = null
            )
            _isPasswordRecovery.value = true
            Unit
        }.mapFailureFriendly("Gagal memverifikasi tautan reset password")

        result.onFailure { err ->
            com.example.util.StartupCrashLogger.logException(context, "HandleDeepLink", err)
            _isVerifyingRecoveryLink.value = false
            _isPasswordRecovery.value = false
            _passwordRecoveryState.value = PasswordRecoveryState()
            _passwordRecoveryError.value =
                err.message ?: "Tautan reset password tidak valid atau sudah kedaluwarsa."
        }
        result
    }

    fun getCurrentSessionAuthData(): AuthResultData? = try {
        val supabase = clientLazy ?: return null
        val user = supabase.auth.currentUserOrNull()
            ?: supabase.auth.currentSessionOrNull()?.user
            ?: return null
        val email = user.email?.trim().orEmpty()
            .ifBlank { _passwordRecoveryState.value.email.trim() }
        val username = user.userMetadata
            ?.get("username")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.trim()
            .orEmpty()
            .lowercase()
        AuthResultData(
            userId = user.id,
            email = email,
            username = username
        )
    } catch (_: Exception) {
        null
    }

    suspend fun updateRecoveredPassword(
        newPassword: String,
        context: Context? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val res = updateUserPassword(newPassword = newPassword, context = context)
        res.map {
            clearPasswordRecoveryState()
            Unit
        }
    }

    suspend fun updateUserPassword(
        newPassword: String,
        context: Context? = null
    ): Result<AuthResultData> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            require(newPassword.length >= 6) { "Password baru minimal 6 karakter." }
            val supabase = requireClient()
            if (supabase.auth.currentSessionOrNull() == null) {
                throw IllegalStateException(
                    "Sesi reset password tidak ditemukan atau sudah kedaluwarsa. Silakan minta tautan baru."
                )
            }

            val updatedUser = supabase.auth.updateUser {
                password = newPassword
            }

            val currentUser = supabase.auth.currentUserOrNull()
                ?: supabase.auth.currentSessionOrNull()?.user
            val uid = updatedUser.id.ifBlank { currentUser?.id.orEmpty() }
            val resolvedEmail = updatedUser.email?.trim().orEmpty()
                .ifBlank { currentUser?.email?.trim().orEmpty() }
                .ifBlank { _passwordRecoveryState.value.email.trim() }
            val metadataUsername = (updatedUser.userMetadata ?: currentUser?.userMetadata)
                ?.get("username")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.trim()
                .orEmpty()
                .lowercase()

            val profileUsername = if (metadataUsername.isBlank() && uid.isNotBlank()) {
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

            val resolvedUsername = metadataUsername.ifBlank { profileUsername }
            if (resolvedUsername.isNotBlank() && resolvedEmail.isNotBlank()) {
                cacheUsernameEmail(context, resolvedUsername, resolvedEmail)
            }

            AuthResultData(
                userId = uid,
                email = resolvedEmail,
                username = resolvedUsername
            )
        }.mapFailureFriendly("Gagal memperbarui password")
    }

    suspend fun updateAccountEmail(
        newEmail: String,
        fallbackCurrentEmail: String = "",
        context: Context? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanNewEmail = newEmail.trim().lowercase()
            require(cleanNewEmail.isNotBlank()) { "Email baru wajib diisi." }
            require(emailRegex.matches(cleanNewEmail)) { "Format email baru tidak valid." }

            val supabase = requireClient()
            val session = supabase.auth.currentSessionOrNull()
                ?: throw IllegalStateException(
                    "Sesi login cloud tidak aktif. Silakan masuk ulang terlebih dahulu."
                )
            val currentUser = supabase.auth.currentUserOrNull() ?: session.user
            val currentEmail = currentUser?.email?.trim().orEmpty()
                .ifBlank { fallbackCurrentEmail.trim() }

            if (currentEmail.isNotBlank() && cleanNewEmail.equals(currentEmail, ignoreCase = true)) {
                throw IllegalArgumentException("Email baru harus berbeda dari email saat ini.")
            }

            val updatedUser = supabase.auth.updateUser(redirectUrl = PASSWORD_RESET_REDIRECT_URL) {
                email = cleanNewEmail
            }

            val refreshedUser = runCatchingCancellable {
                supabase.auth.retrieveUserForCurrentSession(updateSession = true)
            }.getOrNull() ?: supabase.auth.currentUserOrNull()
            val effectiveEmailNow = refreshedUser?.email?.trim().orEmpty()
                .ifBlank { updatedUser.email?.trim().orEmpty() }
            val uid = updatedUser.id
                .ifBlank { refreshedUser?.id.orEmpty() }
                .ifBlank { currentUser?.id.orEmpty() }

            if (uid.isNotBlank() && effectiveEmailNow.equals(cleanNewEmail, ignoreCase = true)) {
                syncEmailToProfile(
                    userId = uid,
                    confirmedEmail = effectiveEmailNow,
                    context = context
                )
                "Email akun berhasil diperbarui menjadi $effectiveEmailNow."
            } else {
                "Tautan konfirmasi telah dikirim ke $cleanNewEmail. Klik tautan tersebut untuk mengaktifkan email baru."
            }
        }.mapFailureFriendly("Gagal mengirim tautan perubahan email")
    }

    suspend fun updateAccountPassword(
        currentPassword: String,
        newPassword: String,
        fallbackEmail: String = "",
        context: Context? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            require(currentPassword.isNotEmpty()) { "Password lama wajib diisi." }
            require(newPassword.length >= 6) { "Password baru minimal 6 karakter." }
            require(newPassword != currentPassword) {
                "Password baru harus berbeda dari password lama."
            }

            val supabase = requireClient()
            val session = supabase.auth.currentSessionOrNull()
                ?: throw IllegalStateException(
                    "Sesi login cloud tidak aktif. Silakan masuk ulang terlebih dahulu."
                )
            val currentUser = supabase.auth.currentUserOrNull() ?: session.user
            val currentEmail = currentUser?.email?.trim().orEmpty()
                .ifBlank { fallbackEmail.trim() }
            require(currentEmail.isNotBlank()) {
                "Email akun saat ini tidak ditemukan. Silakan masuk ulang terlebih dahulu."
            }

            try {
                supabase.auth.signInWith(Email) {
                    this.email = currentEmail
                    this.password = currentPassword
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("Invalid login credentials", ignoreCase = true) ||
                    msg.contains("invalid_credentials", ignoreCase = true)
                ) {
                    throw IllegalStateException("Password lama salah. Periksa kembali password Anda.", e)
                }
                throw e
            }

            supabase.auth.updateUser {
                password = newPassword
            }
            Unit
        }.mapFailureFriendly("Gagal memperbarui password akun")
    }

    suspend fun updateAccountUsername(
        expectedUserId: String,
        newUsername: String,
        currentUsername: String = "",
        fallbackEmail: String = "",
        context: Context? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanNewUsername = normalizeUsername(newUsername)
            val cleanOldUsername = normalizeUsername(currentUsername)
            require(cleanNewUsername.isNotBlank()) { "Username baru wajib diisi." }
            require(usernameRegex.matches(cleanNewUsername)) {
                "Username minimal 3-30 karakter (huruf kecil, angka, titik, _ atau -, tanpa spasi)."
            }
            if (cleanOldUsername.isNotBlank() && cleanNewUsername == cleanOldUsername) {
                throw IllegalArgumentException("Username baru harus berbeda dari username saat ini.")
            }

            val supabase = requireClient()
            val session = ensureActiveSessionForSync(supabase, expectedUserId)
            val currentUser = supabase.auth.currentUserOrNull() ?: session.user
            val uid = currentUser?.id?.trim().orEmpty().ifBlank { expectedUserId.trim() }
            require(uid.isNotBlank()) { "ID akun tidak ditemukan. Silakan masuk ulang." }

            val currentEmail = currentUser?.email?.trim().orEmpty()
                .ifBlank { fallbackEmail.trim() }

            val existingOwnerProfile = runCatchingCancellable {
                supabase.postgrest.from("profiles")
                    .select { filter { ilike("username", cleanNewUsername) } }
                    .decodeList<ProfileReadDto>()
                    .firstOrNull()
            }.getOrNull()
            if (existingOwnerProfile != null &&
                existingOwnerProfile.id.isNotBlank() &&
                !existingOwnerProfile.id.equals(uid, ignoreCase = true)
            ) {
                throw IllegalStateException("Username '$cleanNewUsername' sudah digunakan akun lain. Silakan pilih username lain.")
            }

            val existingEmailViaRpc = if (existingOwnerProfile == null) {
                resolveEmailByUsername(supabase, cleanNewUsername, null)
            } else null
            if (!existingEmailViaRpc.isNullOrBlank() &&
                (currentEmail.isBlank() || !existingEmailViaRpc.equals(currentEmail, ignoreCase = true))
            ) {
                throw IllegalStateException("Username '$cleanNewUsername' sudah digunakan. Silakan pilih username lain.")
            }

            supabase.auth.updateUser {
                data = buildJsonObject {
                    put("username", cleanNewUsername)
                }
            }

            val nowMillis = System.currentTimeMillis()
            val (excluded, isoCols, intCols) = getTableSchemaSets("profiles")
            val rawUpdate = buildJsonObject {
                put("username", cleanNewUsername)
                put("updated_at", nowMillis)
            }
            var attempts = 0
            while (attempts < 12) {
                attempts++
                val filteredRow = transformRowForTable(
                    table = "profiles",
                    rawRow = rawUpdate,
                    excludedCols = excluded,
                    isoCols = isoCols,
                    intCols = intCols,
                    nowMillis = nowMillis
                )
                if (filteredRow.isEmpty()) break

                val opResult = runCatchingCancellable {
                    supabase.postgrest.from("profiles").update(filteredRow) {
                        filter { eq("id", uid) }
                    }
                }
                if (opResult.isSuccess) {
                    saveTableSchemaSets("profiles", excluded, isoCols, intCols)
                    break
                }

                val err = opResult.exceptionOrNull()!!
                val msg = err.message.orEmpty()
                if (msg.contains("unique", ignoreCase = true) ||
                    msg.contains("duplicate", ignoreCase = true) ||
                    msg.contains("23505")
                ) {
                    throw IllegalStateException("Username '$cleanNewUsername' sudah digunakan. Silakan pilih username lain.", err)
                }
                if (adaptSchemaStateFromError("profiles", filteredRow, msg, excluded, isoCols, intCols)) {
                    saveTableSchemaSets("profiles", excluded, isoCols, intCols)
                    continue
                }
                throw err
            }

            if (context != null) {
                if (cleanOldUsername.isNotBlank() && cleanOldUsername != cleanNewUsername) {
                    runCatching {
                        context.applicationContext
                            .getSharedPreferences(AUTH_CACHE_PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .remove("u_$cleanOldUsername")
                            .apply()
                    }
                }
                if (currentEmail.isNotBlank()) {
                    cacheUsernameEmail(context, cleanNewUsername, currentEmail)
                }
            }

            cleanNewUsername
        }.mapFailureFriendly("Gagal memperbarui username akun")
    }

    suspend fun syncEmailToProfile(
        userId: String,
        confirmedEmail: String,
        username: String = "",
        context: Context? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val cleanUserId = userId.trim()
            val cleanEmail = confirmedEmail.trim()
            require(cleanUserId.isNotBlank()) { "ID pengguna kosong." }
            require(emailRegex.matches(cleanEmail)) { "Format email tidak valid." }

            val supabase = requireClient()
            val (excluded, isoCols, intCols) = getTableSchemaSets("profiles")
            val nowMillis = System.currentTimeMillis()
            val rawUpdate = buildJsonObject {
                put("email", cleanEmail)
                put("updated_at", nowMillis)
            }

            var attempts = 0
            while (attempts < 12) {
                attempts++
                val filteredRow = transformRowForTable(
                    table = "profiles",
                    rawRow = rawUpdate,
                    excludedCols = excluded,
                    isoCols = isoCols,
                    intCols = intCols,
                    nowMillis = nowMillis
                )
                if (filteredRow.isEmpty()) break

                val opResult = runCatchingCancellable {
                    supabase.postgrest.from("profiles").update(filteredRow) {
                        filter { eq("id", cleanUserId) }
                    }
                }
                if (opResult.isSuccess) {
                    saveTableSchemaSets("profiles", excluded, isoCols, intCols)
                    break
                }

                val err = opResult.exceptionOrNull()!!
                val msg = err.message.orEmpty()
                if (adaptSchemaStateFromError("profiles", filteredRow, msg, excluded, isoCols, intCols)) {
                    saveTableSchemaSets("profiles", excluded, isoCols, intCols)
                    continue
                }
                throw err
            }

            val resolvedUsername = normalizeUsername(username).ifBlank {
                runCatchingCancellable {
                    supabase.postgrest.from("profiles")
                        .select { filter { eq("id", cleanUserId) } }
                        .decodeList<ProfileReadDto>()
                        .firstOrNull()
                        ?.username
                        ?.trim()
                        ?.lowercase()
                        .orEmpty()
                }.getOrDefault("")
            }
            if (resolvedUsername.isNotBlank()) {
                cacheUsernameEmail(context, resolvedUsername, cleanEmail)
            }
            Unit
        }.mapFailureFriendly("Gagal menyinkronkan email ke profil")
    }

    private suspend fun resolveCurrentAuthEmail(
        supabase: SupabaseClient,
        refreshFromServer: Boolean = false
    ): String? {
        runCatchingCancellable { supabase.auth.awaitInitialization() }
        if (supabase.auth.currentSessionOrNull() == null) return null

        val refreshedUser = if (refreshFromServer) {
            runCatchingCancellable {
                supabase.auth.retrieveUserForCurrentSession(updateSession = true)
            }.getOrElse {
                runCatchingCancellable {
                    supabase.auth.refreshCurrentSession()
                    supabase.auth.retrieveUserForCurrentSession(updateSession = true)
                }.getOrNull()
            }
        } else {
            null
        }

        val currentUser = refreshedUser
            ?: supabase.auth.currentUserOrNull()
            ?: supabase.auth.currentSessionOrNull()?.user
        val authEmail = currentUser?.email?.trim().orEmpty()
        return authEmail.takeIf { it.isNotBlank() && emailRegex.matches(it) }
    }

    suspend fun syncAuthenticatedEmailIfChanged(
        userId: String,
        currentProfileEmail: String,
        username: String = "",
        context: Context? = null,
        refreshFromServer: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || !isConfigured()) {
            return@withContext null
        }
        val supabase = clientLazy ?: return@withContext null
        val authEmail = resolveCurrentAuthEmail(supabase, refreshFromServer = refreshFromServer)
            ?: return@withContext null

        val remoteProfile = runCatchingCancellable {
            supabase.postgrest.from("profiles")
                .select { filter { eq("id", cleanUserId) } }
                .decodeList<ProfileReadDto>()
                .firstOrNull()
        }.getOrNull()

        val remoteEmail = remoteProfile?.email?.trim().orEmpty()
        val needsRemoteSync = remoteProfile == null || !authEmail.equals(remoteEmail, ignoreCase = true)
        val needsLocalSync = !authEmail.equals(currentProfileEmail.trim(), ignoreCase = true)

        if (needsRemoteSync) {
            syncEmailToProfile(
                userId = cleanUserId,
                confirmedEmail = authEmail,
                username = username.ifBlank { remoteProfile?.username.orEmpty() },
                context = context
            )
        }
        if (needsLocalSync) authEmail else null
    }

    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        stopStockRealtimeSubscription()
        runCatching {
            remoteIdCache.clear()
            remoteIdReverseCache.clear()
            confirmedRemoteRowsCache.clear()
            if (isConfigured()) {
                clientLazy?.auth?.signOut()
            }
            Unit
        }
    }

    fun startStockRealtimeSubscription(
        repository: PosRepository,
        userId: String
    ) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        if (activeRealtimeUserId == cleanUserId && activeRealtimeJob?.isActive == true) return
        realtimeScope.launch {
            realtimeStateMutex.withLock {
                if (activeRealtimeUserId == cleanUserId && activeRealtimeJob?.isActive == true) return@withLock
                stopStockRealtimeInternalLocked()
                val supabase = clientLazy ?: return@withLock
                val sessionOk = runCatchingCancellable {
                    ensureActiveSessionForSync(supabase, cleanUserId)
                }.isSuccess
                if (!sessionOk) return@withLock
                activeRealtimeUserId = cleanUserId
                val job = realtimeScope.launch {
                    runCatchingCancellable {
                        val channel = supabase.channel("qilo_stock_sync_$cleanUserId")
                        activeRealtimeChannel = channel

                        channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                            table = "menus"
                        }.onEach { action ->
                            val record = when (action) {
                                is PostgresAction.Insert -> action.record
                                is PostgresAction.Update -> action.record
                                else -> null
                            } ?: return@onEach
                            val recordUserId = record["user_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                            if (recordUserId.isNotBlank() && recordUserId != cleanUserId) return@onEach
                            val sanitized = stripJsonNulls(record)
                            val dto = runCatchingCancellable {
                                jsonFormat.decodeFromJsonElement<MenuSyncDto>(sanitized)
                            }.getOrNull() ?: return@onEach
                            repository.handleRealtimeMenuUpdate(dto)
                        }.launchIn(this)

                        channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                            table = "bahan_baku"
                        }.onEach { action ->
                            val record = when (action) {
                                is PostgresAction.Insert -> action.record
                                is PostgresAction.Update -> action.record
                                else -> null
                            } ?: return@onEach
                            val recordUserId = record["user_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                            if (recordUserId.isNotBlank() && recordUserId != cleanUserId) return@onEach
                            val sanitized = stripJsonNulls(record)
                            val dto = runCatchingCancellable {
                                jsonFormat.decodeFromJsonElement<BahanBakuSyncDto>(sanitized)
                            }.getOrNull() ?: return@onEach
                            repository.handleRealtimeBahanUpdate(dto)
                        }.launchIn(this)

                        channel.subscribe()
                    }.onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(null, "RealtimeSubscription", err)
                    }
                }
                activeRealtimeJob = job
            }
        }
    }

    fun stopStockRealtimeSubscription() {
        realtimeScope.launch {
            realtimeStateMutex.withLock {
                stopStockRealtimeInternalLocked()
            }
        }
    }

    private suspend fun stopStockRealtimeInternalLocked() {
        activeRealtimeUserId = ""
        activeRealtimeJob?.cancel()
        activeRealtimeJob = null
        val channel = activeRealtimeChannel
        activeRealtimeChannel = null
        if (channel != null) {
            runCatching {
                clientLazy?.realtime?.removeChannel(channel)
            }
        }
    }

    internal fun extractNumericStockFromRpcResponse(element: JsonElement): Double? {
        if (element is JsonNull) return null
        if (element is JsonPrimitive) {
            return element.contentOrNull?.trim()?.toDoubleOrNull()
        }
        if (element is JsonObject) {
            val preferredKeys = listOf(
                "stok_sesudah",
                "stok_terbaru",
                "new_stock",
                "new_stok",
                "stok_langsung",
                "stok",
                "stock",
                "result",
                "value",
                "sesuaikan_stok_bahan",
                "sesuaikan_stok_menu"
            )
            for (key in preferredKeys) {
                val child = element[key] ?: continue
                extractNumericStockFromRpcResponse(child)?.let { return it }
            }
            return null
        }
        if (element is JsonArray) {
            return element.firstOrNull()?.let { extractNumericStockFromRpcResponse(it) }
        }
        return null
    }

    private suspend fun invokeAdjustStockRpc(
        supabase: SupabaseClient,
        functionName: String,
        userId: String,
        localId: Long,
        remoteId: String,
        delta: Double
    ): Double? {
        val primaryParams = buildJsonObject {
            put("p_user_id", userId)
            put("p_local_id", localId)
            put("p_delta", delta)
        }
        val primaryRes = runCatchingCancellable {
            supabase.postgrest.rpc(functionName, primaryParams).decodeAs<JsonElement>()
        }
        if (primaryRes.isSuccess) {
            return extractNumericStockFromRpcResponse(primaryRes.getOrThrow())
        }
        val primaryMsg = primaryRes.exceptionOrNull()?.message.orEmpty()
        if (primaryMsg.contains("Could not find the function", ignoreCase = true) && remoteId.isNotBlank()) {
            val uuidParams = buildJsonObject {
                put("p_user_id", userId)
                put("p_id", remoteId)
                put("p_delta", delta)
            }
            val secondaryRes = runCatchingCancellable {
                supabase.postgrest.rpc(functionName, uuidParams).decodeAs<JsonElement>()
            }
            if (secondaryRes.isSuccess) {
                return extractNumericStockFromRpcResponse(secondaryRes.getOrThrow())
            }
        }
        throw primaryRes.exceptionOrNull()!!
    }

    internal fun collectPendingOfflineStockDeltas(
        unsyncedTransaksi: List<TransaksiWithDetails>,
        remoteTransaksi: List<TransaksiSyncDto>
    ): Pair<Map<Long, Double>, Map<Long, Double>> {
        val remoteCloudKeys = remoteTransaksi
            .mapNotNull { dto -> dto.cloudId.trim().ifBlank { dto.id.trim() }.takeIf { it.isNotBlank() }?.lowercase() }
            .toSet()
        val remoteNomorStrukKeys = remoteTransaksi
            .mapNotNull { dto -> dto.resolvedNomorStruk().takeIf { it.isNotBlank() }?.lowercase() }
            .toSet()

        val bahanDeltas = linkedMapOf<Long, Double>()
        val menuDeltas = linkedMapOf<Long, Double>()
        unsyncedTransaksi.forEach { twd ->
            val trx = twd.transaksi
            if (trx.isSynced || trx.isVoid) return@forEach
            val localCloudKey = trx.cloudId.trim().lowercase()
            val localStrukKey = trx.nomorStruk.trim().lowercase()
            val alreadyInRemote = (localCloudKey.isNotBlank() && localCloudKey in remoteCloudKeys) ||
                (localStrukKey.isNotBlank() && localStrukKey in remoteNomorStrukKeys)
            if (alreadyInRemote) return@forEach

            twd.details.forEach { detail ->
                PotonganBahanItem.fromJson(detail.rincianPotongBahan).forEach { pot ->
                    if (pot.jumlahTerpotong <= 0.0) return@forEach
                    if (pot.bahanId > 0L) {
                        bahanDeltas[pot.bahanId] = (bahanDeltas[pot.bahanId] ?: 0.0) - pot.jumlahTerpotong
                    } else if (pot.bahanId < 0L) {
                        val menuId = -pot.bahanId
                        menuDeltas[menuId] = (menuDeltas[menuId] ?: 0.0) - pot.jumlahTerpotong
                    }
                }
            }
        }
        return bahanDeltas to menuDeltas
    }

    internal enum class StockSyncMode {
        DIRECT_UPSERT_UNCONFIRMED_OR_PENDING,
        DELTA_RPC
    }

    internal fun resolveStockSyncMode(
        delta: Double,
        isPendingMasterOrUnconfirmed: Boolean
    ): StockSyncMode {
        return if (isPendingMasterOrUnconfirmed || abs(delta) <= 1e-6) {
            StockSyncMode.DIRECT_UPSERT_UNCONFIRMED_OR_PENDING
        } else {
            StockSyncMode.DELTA_RPC
        }
    }

    internal fun shouldFallbackToLocalStockUpsert(
        rpcSucceeded: Boolean,
        serverStock: Double?,
        localStock: Double
    ): Boolean {
        if (!rpcSucceeded || serverStock == null) return true
        // Prevent -1 / negative overwrite when local stock is still >= 0 because server row lacked initial stock.
        if (serverStock < 0.0 && localStock >= 0.0) return true
        return false
    }

    private suspend fun adjustBahanStockDeltasInternal(
        supabase: SupabaseClient,
        repository: PosRepository,
        userId: String,
        bahanList: List<BahanBaku>,
        deltasByBahanId: Map<Long, Double>,
        excludeTransaksiId: Long = 0L,
        outFullUpsertedIds: MutableSet<Long>? = null
    ): Set<Long> {
        val syncedIds = mutableSetOf<Long>()
        val fallbackList = mutableListOf<BahanBaku>()
        var remoteBahanLookup: List<BahanBakuSyncDto>? = null

        suspend fun ensureRemoteLookup(): List<BahanBakuSyncDto> {
            remoteBahanLookup?.let { return it }
            val fetched = runCatchingCancellable {
                supabase.postgrest.from("bahan_baku")
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<BahanBakuSyncDto>()
            }.getOrDefault(emptyList())
            fetched.forEach { remote ->
                if (remote.id.isNotBlank()) {
                    markRemoteRowConfirmed(userId, "bahan_baku", remote.id)
                }
            }
            remoteBahanLookup = fetched
            return fetched
        }

        for (bahan in bahanList) {
            repository.beginBahanUpload(bahan.id)
            try {
                val delta = deltasByBahanId[bahan.id] ?: 0.0
                var remoteId = resolveRemoteId("bahan_baku", userId, bahan.id, bahan.nama)
                cacheRemoteId("bahan_baku", userId, bahan.id, bahan.nama, remoteId)

                val requiresDirectUpsert = PendingSyncStore.requiresFullRowUpsert(
                    userId = userId,
                    table = PendingSyncStore.TABLE_BAHAN,
                    localId = bahan.id
                )
                if (resolveStockSyncMode(delta, requiresDirectUpsert) == StockSyncMode.DIRECT_UPSERT_UNCONFIRMED_OR_PENDING) {
                    fallbackList.add(bahan)
                    continue
                }

                // Verify server row exists BEFORE calling RPC sesuaikan_stok_bahan
                if (!isRemoteRowConfirmedInSession(userId, "bahan_baku", remoteId)) {
                    val remoteRows = ensureRemoteLookup()
                    val matchedRemote = remoteRows.firstOrNull { r ->
                        r.id.equals(remoteId, ignoreCase = true) ||
                            (r.localId > 0L && r.localId == bahan.id) ||
                            r.nama.trim().equals(bahan.nama.trim(), ignoreCase = true)
                    }
                    if (matchedRemote == null) {
                        // Row not yet on server: upsert current local stock instead of calling RPC on missing row
                        fallbackList.add(bahan)
                        continue
                    }
                    if (matchedRemote.id.isNotBlank()) {
                        remoteId = matchedRemote.id
                        cacheRemoteId("bahan_baku", userId, bahan.id, bahan.nama, remoteId)
                        markRemoteRowConfirmed(userId, "bahan_baku", remoteId)
                    }
                }

                val rpcResult = runCatchingCancellable {
                    invokeAdjustStockRpc(
                        supabase = supabase,
                        functionName = "sesuaikan_stok_bahan",
                        userId = userId,
                        localId = bahan.id,
                        remoteId = remoteId,
                        delta = delta
                    )
                }
                val serverStock = rpcResult.getOrNull()
                if (!shouldFallbackToLocalStockUpsert(rpcResult.isSuccess, serverStock, bahan.stok)) {
                    syncedIds.add(bahan.id)
                    markRemoteRowConfirmed(userId, "bahan_baku", remoteId)
                    val resolvedServerStock = serverStock!!
                    repository.updateLocalBahanStokFromServer(
                        bahanId = bahan.id,
                        newStock = resolvedServerStock,
                        updatedAt = System.currentTimeMillis(),
                        expectedLocalUpdatedAt = bahan.updatedAt,
                        excludeTransaksiId = excludeTransaksiId
                    )
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = userId,
                        table = PendingSyncStore.TABLE_BAHAN,
                        localId = bahan.id,
                        pushedUpdatedAt = bahan.updatedAt
                    )
                } else {
                    fallbackList.add(bahan)
                }
            } finally {
                repository.endBahanUpload(bahan.id)
            }
        }
        if (fallbackList.isNotEmpty()) {
            fallbackList.forEach { repository.beginBahanUpload(it.id) }
            try {
                val remoteById = mutableListOf<String>()
                val dtos = fallbackList.map { bahan ->
                    val remoteId = resolveRemoteId("bahan_baku", userId, bahan.id, bahan.nama)
                    cacheRemoteId("bahan_baku", userId, bahan.id, bahan.nama, remoteId)
                    remoteById.add(remoteId)
                    bahan.toSyncDto(userId = userId, remoteId = remoteId)
                }
                val res = upsertSchemaResilientIsolated(
                    supabase = supabase,
                    table = "bahan_baku",
                    items = dtos,
                    onConflict = "id"
                )
                res.succeededIndices.forEach { idx ->
                    val upserted = fallbackList.getOrNull(idx) ?: return@forEach
                    val rid = remoteById.getOrNull(idx).orEmpty()
                    markRemoteRowConfirmed(userId, "bahan_baku", rid)
                    syncedIds.add(upserted.id)
                    outFullUpsertedIds?.add(upserted.id)
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = userId,
                        table = PendingSyncStore.TABLE_BAHAN,
                        localId = upserted.id,
                        pushedUpdatedAt = upserted.updatedAt
                    )
                }
                if (res.errors.isNotEmpty()) {
                    throw IllegalStateException(res.errors.joinToString("; "))
                }
            } finally {
                fallbackList.forEach { repository.endBahanUpload(it.id) }
            }
        }
        return syncedIds
    }

    private suspend fun adjustMenuStockDeltasInternal(
        supabase: SupabaseClient,
        repository: PosRepository,
        userId: String,
        menuList: List<Menu>,
        deltasByMenuId: Map<Long, Double>,
        excludeTransaksiId: Long = 0L,
        outFullUpsertedIds: MutableSet<Long>? = null
    ): Set<Long> {
        val syncedIds = mutableSetOf<Long>()
        val fallbackList = mutableListOf<Menu>()
        var remoteMenusLookup: List<MenuSyncDto>? = null

        suspend fun ensureRemoteLookup(): List<MenuSyncDto> {
            remoteMenusLookup?.let { return it }
            val fetched = runCatchingCancellable {
                supabase.postgrest.from("menus")
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<MenuSyncDto>()
            }.getOrDefault(emptyList())
            fetched.forEach { remote ->
                val rid = remote.id.ifBlank { remote.cloudId }
                if (rid.isNotBlank()) {
                    markRemoteRowConfirmed(userId, "menus", rid)
                }
            }
            remoteMenusLookup = fetched
            return fetched
        }

        for (menu in menuList) {
            repository.beginMenuUpload(menu.id)
            try {
                val delta = deltasByMenuId[menu.id] ?: 0.0
                var remoteId = menu.cloudId.trim().ifBlank {
                    resolveRemoteId("menus", userId, menu.id, menu.nama)
                }
                cacheRemoteId("menus", userId, menu.id, menu.nama, remoteId)
                val requiresDirectUpsert = PendingSyncStore.requiresFullRowUpsert(
                    userId = userId,
                    table = PendingSyncStore.TABLE_MENUS,
                    localId = menu.id,
                    cloudId = menu.cloudId
                )
                if (resolveStockSyncMode(delta, requiresDirectUpsert) == StockSyncMode.DIRECT_UPSERT_UNCONFIRMED_OR_PENDING) {
                    fallbackList.add(menu)
                    continue
                }

                // Verify server row exists BEFORE calling RPC sesuaikan_stok_menu
                if (!isRemoteRowConfirmedInSession(userId, "menus", remoteId)) {
                    val remoteRows = ensureRemoteLookup()
                    val cleanCloud = menu.cloudId.trim()
                    val matchedRemote = remoteRows.firstOrNull { r ->
                        (cleanCloud.isNotBlank() && (r.cloudId.equals(cleanCloud, ignoreCase = true) || r.id.equals(cleanCloud, ignoreCase = true))) ||
                            r.id.equals(remoteId, ignoreCase = true) ||
                            (r.localId > 0L && r.localId == menu.id) ||
                            r.nama.trim().equals(menu.nama.trim(), ignoreCase = true)
                    }
                    if (matchedRemote == null) {
                        // Row not yet on server: upsert current local stock instead of calling RPC on missing row
                        fallbackList.add(menu)
                        continue
                    }
                    val adoptedRemoteId = matchedRemote.id.trim().ifBlank { matchedRemote.cloudId.trim() }
                    if (adoptedRemoteId.isNotBlank()) {
                        remoteId = adoptedRemoteId
                        if (menu.cloudId.isBlank()) {
                            repository.updateMenuCloudId(menu.id, adoptedRemoteId)
                        }
                        cacheRemoteId("menus", userId, menu.id, menu.nama, adoptedRemoteId)
                        markRemoteRowConfirmed(userId, "menus", adoptedRemoteId)
                    }
                }

                val rpcResult = runCatchingCancellable {
                    invokeAdjustStockRpc(
                        supabase = supabase,
                        functionName = "sesuaikan_stok_menu",
                        userId = userId,
                        localId = menu.id,
                        remoteId = remoteId,
                        delta = delta
                    )
                }
                val serverStock = rpcResult.getOrNull()
                if (!shouldFallbackToLocalStockUpsert(rpcResult.isSuccess, serverStock, menu.stokLangsung)) {
                    syncedIds.add(menu.id)
                    markRemoteRowConfirmed(userId, "menus", remoteId)
                    val resolvedServerStock = serverStock!!
                    repository.updateLocalMenuStokFromServer(
                        menuId = menu.id,
                        newStock = resolvedServerStock,
                        updatedAt = System.currentTimeMillis(),
                        expectedLocalUpdatedAt = menu.updatedAt,
                        excludeTransaksiId = excludeTransaksiId
                    )
                    repository.clearMenuPendingPush(menu.id, menu.updatedAt)
                } else {
                    fallbackList.add(menu)
                }
            } finally {
                repository.endMenuUpload(menu.id)
            }
        }
        if (fallbackList.isNotEmpty()) {
            fallbackList.forEach { repository.beginMenuUpload(it.id) }
            try {
                val allWithResep = repository.getAllMenusWithResepOnce().associateBy { it.menu.id }
                val remoteIds = mutableListOf<String>()
                val dtos = fallbackList.map { menu ->
                    val remoteId = menu.cloudId.trim().ifBlank {
                        resolveRemoteId("menus", userId, menu.id, menu.nama)
                    }
                    if (menu.cloudId.isBlank() && remoteId.isNotBlank()) {
                        repository.updateMenuCloudId(menu.id, remoteId)
                    }
                    cacheRemoteId("menus", userId, menu.id, menu.nama, remoteId)
                    remoteIds.add(remoteId)
                    val mwr = allWithResep[menu.id]
                    val computedHpp = if (menu.isProdukJadi) {
                        menu.hppLangsung
                    } else {
                        mwr?.resepList?.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }?.roundToLong() ?: 0L
                    }
                    val normalizedMenu = if (menu.cloudId.isBlank() && remoteId.isNotBlank()) {
                        menu.copy(cloudId = remoteId)
                    } else menu
                    normalizedMenu.toSyncDto(userId = userId, remoteId = remoteId, effectiveHpp = computedHpp)
                }
                val res = upsertSchemaResilientIsolated(
                    supabase = supabase,
                    table = "menus",
                    items = dtos,
                    onConflict = "id"
                )
                res.succeededIndices.forEach { idx ->
                    val upserted = fallbackList.getOrNull(idx) ?: return@forEach
                    val rid = remoteIds.getOrNull(idx).orEmpty()
                    markRemoteRowConfirmed(userId, "menus", rid)
                    syncedIds.add(upserted.id)
                    outFullUpsertedIds?.add(upserted.id)
                    repository.clearMenuPendingPush(upserted.id, upserted.updatedAt)
                }
                if (res.errors.isNotEmpty()) {
                    throw IllegalStateException(res.errors.joinToString("; "))
                }
            } finally {
                fallbackList.forEach { repository.endMenuUpload(it.id) }
            }
        }
        return syncedIds
    }

    suspend fun adjustBahanStockDeltas(
        repository: PosRepository,
        userId: String,
        bahanList: List<BahanBaku>,
        deltasByBahanId: Map<Long, Double>
    ) {
        val cleanUserId = userId.trim()
        if (bahanList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    adjustBahanStockDeltasInternal(
                        supabase = supabase,
                        repository = repository,
                        userId = cleanUserId,
                        bahanList = bahanList,
                        deltasByBahanId = deltasByBahanId
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "AdjustBahanStockDeltas", err)
                }
            }
        }
    }

    suspend fun adjustMenuStockDeltas(
        repository: PosRepository,
        userId: String,
        menuList: List<Menu>,
        deltasByMenuId: Map<Long, Double>
    ) {
        val cleanUserId = userId.trim()
        if (menuList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    adjustMenuStockDeltasInternal(
                        supabase = supabase,
                        repository = repository,
                        userId = cleanUserId,
                        menuList = menuList,
                        deltasByMenuId = deltasByMenuId
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "AdjustMenuStockDeltas", err)
                }
            }
        }
    }

    suspend fun pushProfile(userId: String, pengaturan: PengaturanToko) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val updatedAt = pengaturan.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    upsertProfileFromPengaturan(
                        supabase = supabase,
                        userId = cleanUserId,
                        pengaturan = pengaturan,
                        updatedAt = updatedAt
                    )
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_PROFILES,
                        localId = 1L,
                        pushedUpdatedAt = updatedAt
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushProfile", err)
                }
            }
        }
    }

    suspend fun pushKategori(userId: String, kategoriList: List<Kategori>) {
        val cleanUserId = userId.trim()
        if (kategoriList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val remoteKategori = runCatchingCancellable {
                        supabase.postgrest.from("kategori")
                            .select { filter { eq("user_id", cleanUserId) } }
                            .decodeList<KategoriSyncDto>()
                    }.getOrDefault(emptyList())
                    val remoteByLocalId = remoteKategori.filter { it.localId > 0L }.associateBy { it.localId }
                    val remoteByName = remoteKategori.associateBy { it.nama.trim().lowercase() }
                    val now = System.currentTimeMillis()
                    val dtos = kategoriList.map { kat ->
                        val matched = remoteByLocalId[kat.id] ?: remoteByName[kat.nama.trim().lowercase()]
                        val remoteId = matched?.id?.takeIf { it.isNotBlank() }
                            ?: resolveRemoteId("kategori", cleanUserId, kat.id, kat.nama)
                        cacheRemoteId("kategori", cleanUserId, kat.id, kat.nama, remoteId)
                        kat.toSyncDto(
                            userId = cleanUserId,
                            remoteId = remoteId,
                            updatedAt = kat.updatedAt.takeIf { it > 0L } ?: now
                        )
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "kategori",
                        items = dtos,
                        onConflict = "id"
                    )
                    kategoriList.forEach { kat ->
                        PendingSyncStore.clearPendingIfNotNewer(
                            userId = cleanUserId,
                            table = PendingSyncStore.TABLE_KATEGORI,
                            localId = kat.id,
                            pushedUpdatedAt = kat.updatedAt.takeIf { it > 0L } ?: now
                        )
                    }
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushKategori", err)
                }
            }
        }
    }

    suspend fun pushKaryawan(userId: String, karyawan: Karyawan) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val remoteId = resolveRemoteId("karyawan", cleanUserId, karyawan.id, karyawan.nama)
                    val effectiveUpdatedAt = karyawan.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "karyawan",
                        items = listOf(
                            karyawan.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                fallbackUpdatedAt = effectiveUpdatedAt
                            )
                        ),
                        onConflict = "id"
                    )
                    cacheRemoteId("karyawan", cleanUserId, karyawan.id, karyawan.nama, remoteId)
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_KARYAWAN,
                        localId = karyawan.id,
                        pushedUpdatedAt = effectiveUpdatedAt
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushKaryawan", err)
                }
            }
        }
    }

    suspend fun pushBahanStock(
        userId: String,
        bahanList: List<BahanBaku>,
        repository: PosRepository? = null
    ) {
        val cleanUserId = userId.trim()
        if (bahanList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            bahanList.forEach { repository?.beginBahanUpload(it.id) }
            try {
                syncMutex.withLock {
                    runCatchingCancellable {
                        val supabase = requireClient()
                        ensureActiveSessionForSync(supabase, cleanUserId)
                        val remoteIds = mutableListOf<String>()
                        val dtos = bahanList.map { bahan ->
                            val remoteId = resolveRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama)
                            cacheRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama, remoteId)
                            remoteIds.add(remoteId)
                            bahan.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                        }
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "bahan_baku",
                            items = dtos,
                            onConflict = "id"
                        )
                        bahanList.forEachIndexed { idx, bahan ->
                            remoteIds.getOrNull(idx)?.let { rid ->
                                markRemoteRowConfirmed(cleanUserId, "bahan_baku", rid)
                            }
                            PendingSyncStore.clearPendingIfNotNewer(
                                userId = cleanUserId,
                                table = PendingSyncStore.TABLE_BAHAN,
                                localId = bahan.id,
                                pushedUpdatedAt = bahan.updatedAt
                            )
                        }
                    }.onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(null, "PushBahanStock", err)
                    }
                }
            } finally {
                bahanList.forEach { repository?.endBahanUpload(it.id) }
            }
        }
    }

    suspend fun pushMenuWithResep(
        repository: PosRepository,
        userId: String,
        menuId: Long,
        previousNama: String = "",
        previousCloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || menuId <= 0L) return
        withContext(Dispatchers.IO) {
            repository.beginMenuUpload(menuId)
            try {
                syncMutex.withLock {
                    runCatchingCancellable {
                        val supabase = requireClient()
                        ensureActiveSessionForSync(supabase, cleanUserId)
                        val mwr = repository.getAllMenusWithResepOnce()
                            .firstOrNull { it.menu.id == menuId } ?: return@runCatchingCancellable
                        val menu = mwr.menu
                        val cleanPrevName = previousNama.trim()
                        if (cleanPrevName.isNotBlank() && !cleanPrevName.equals(menu.nama.trim(), ignoreCase = true)) {
                            evictNameOnlyCache("menus", cleanUserId, cleanPrevName)
                        }

                        // Ensure dependent Kategori is pushed first if pending/unconfirmed
                        val cleanKategori = menu.kategori.trim()
                        if (cleanKategori.isNotBlank()) {
                            val localKat = repository.getAllKategoriOnce()
                                .firstOrNull { it.nama.trim().equals(cleanKategori, ignoreCase = true) }
                            if (localKat != null && PendingSyncStore.isPending(cleanUserId, PendingSyncStore.TABLE_KATEGORI, localKat.id)) {
                                val katRemoteId = resolveRemoteId("kategori", cleanUserId, localKat.id, localKat.nama)
                                val katUpdated = localKat.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                runCatchingCancellable {
                                    upsertSchemaResilient(
                                        supabase = supabase,
                                        table = "kategori",
                                        items = listOf(localKat.toSyncDto(cleanUserId, katRemoteId, katUpdated)),
                                        onConflict = "id"
                                    )
                                }.onSuccess {
                                    markRemoteRowConfirmed(cleanUserId, "kategori", katRemoteId)
                                    PendingSyncStore.clearPendingIfNotNewer(
                                        userId = cleanUserId,
                                        table = PendingSyncStore.TABLE_KATEGORI,
                                        localId = localKat.id,
                                        pushedUpdatedAt = katUpdated
                                    )
                                }
                            }
                        }

                        // Ensure any pending/unconfirmed ingredient BahanBaku rows exist on server BEFORE resep_menu
                        if (!menu.isProdukJadi && mwr.resepList.isNotEmpty()) {
                            val pendingIngredientBahan = mwr.resepList.map { it.bahan }.distinctBy { it.id }.filter { b ->
                                PendingSyncStore.isPending(cleanUserId, PendingSyncStore.TABLE_BAHAN, b.id) ||
                                    !isRemoteRowConfirmedInSession(cleanUserId, "bahan_baku", resolveRemoteId("bahan_baku", cleanUserId, b.id, b.nama))
                            }
                            if (pendingIngredientBahan.isNotEmpty()) {
                                val bahanRemoteIds = pendingIngredientBahan.map { b ->
                                    val rid = resolveRemoteId("bahan_baku", cleanUserId, b.id, b.nama)
                                    cacheRemoteId("bahan_baku", cleanUserId, b.id, b.nama, rid)
                                    rid
                                }
                                runCatchingCancellable {
                                    upsertSchemaResilient(
                                        supabase = supabase,
                                        table = "bahan_baku",
                                        items = pendingIngredientBahan.mapIndexed { i, b ->
                                            b.toSyncDto(userId = cleanUserId, remoteId = bahanRemoteIds[i])
                                        },
                                        onConflict = "id"
                                    )
                                }.onSuccess {
                                    pendingIngredientBahan.forEachIndexed { i, b ->
                                        markRemoteRowConfirmed(cleanUserId, "bahan_baku", bahanRemoteIds[i])
                                        PendingSyncStore.clearPendingIfNotNewer(
                                            userId = cleanUserId,
                                            table = PendingSyncStore.TABLE_BAHAN,
                                            localId = b.id,
                                            pushedUpdatedAt = b.updatedAt
                                        )
                                    }
                                }
                            }
                        }

                        val existingRemoteMenus = runCatchingCancellable {
                            supabase.postgrest.from("menus")
                                .select { filter { eq("user_id", cleanUserId) } }
                                .decodeList<MenuSyncDto>()
                        }.getOrDefault(emptyList())

                        val cleanCloudId = menu.cloudId.trim()
                        val cleanPrevCloudId = previousCloudId.trim()
                        val matchedRemote = existingRemoteMenus.firstOrNull { r ->
                            cleanCloudId.isNotBlank() &&
                                (r.cloudId.equals(cleanCloudId, ignoreCase = true) || r.id.equals(cleanCloudId, ignoreCase = true))
                        } ?: existingRemoteMenus.firstOrNull { r ->
                            cleanPrevCloudId.isNotBlank() &&
                                (r.cloudId.equals(cleanPrevCloudId, ignoreCase = true) || r.id.equals(cleanPrevCloudId, ignoreCase = true))
                        } ?: existingRemoteMenus.firstOrNull { r ->
                            r.localId > 0L && r.localId == menu.id &&
                                (cleanCloudId.isBlank() ||
                                    r.resolvedCloudId().equals(cleanCloudId, ignoreCase = true) ||
                                    existingRemoteMenus.none { other ->
                                        other.cloudId.equals(cleanCloudId, ignoreCase = true) ||
                                            other.id.equals(cleanCloudId, ignoreCase = true)
                                    })
                        } ?: existingRemoteMenus.firstOrNull { r ->
                            cleanPrevName.isNotBlank() && r.nama.trim().equals(cleanPrevName, ignoreCase = true)
                        } ?: existingRemoteMenus.firstOrNull { r ->
                            r.nama.trim().equals(menu.nama.trim(), ignoreCase = true)
                        }

                        val remoteMenuId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                            ?: matchedRemote?.cloudId?.takeIf { it.isNotBlank() }
                            ?: cleanCloudId.ifBlank { cleanPrevCloudId }.ifBlank {
                                resolveRemoteId("menus", cleanUserId, menu.id, cleanPrevName.ifBlank { menu.nama })
                            }

                        val adoptedCloudId = matchedRemote?.id?.takeIf { it.isNotBlank() } ?: remoteMenuId
                        if (adoptedCloudId.isNotBlank() && !menu.cloudId.equals(adoptedCloudId, ignoreCase = false)) {
                            repository.updateMenuCloudId(menu.id, adoptedCloudId)
                        }
                        cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteMenuId)

                        val computedHpp = if (menu.isProdukJadi) {
                            menu.hppLangsung
                        } else {
                            mwr.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                        }
                        val menuToPush = if (menu.cloudId.equals(adoptedCloudId, ignoreCase = false)) {
                            menu
                        } else {
                            menu.copy(cloudId = adoptedCloudId)
                        }
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "menus",
                            items = listOf(menuToPush.toSyncDto(userId = cleanUserId, remoteId = remoteMenuId, effectiveHpp = computedHpp)),
                            onConflict = "id"
                        )
                        markRemoteRowConfirmed(cleanUserId, "menus", remoteMenuId)

                        // Sinkronkan resep_menu untuk menu ini
                        val existingRemoteResep = runCatchingCancellable {
                            supabase.postgrest.from("resep_menu")
                                .select {
                                    filter {
                                        eq("user_id", cleanUserId)
                                        eq("menu_id", remoteMenuId)
                                    }
                                }
                                .decodeList<ResepMenuSyncDto>()
                        }.getOrDefault(emptyList())

                        val desiredResep = if (menu.isProdukJadi) {
                            emptyList()
                        } else {
                            mwr.resepList.mapNotNull { detail ->
                                if (detail.resep.jumlahPakai <= 0.0) return@mapNotNull null
                                val remoteBahanId = resolveRemoteId("bahan_baku", cleanUserId, detail.bahan.id, detail.bahan.nama)
                                cacheRemoteId("bahan_baku", cleanUserId, detail.bahan.id, detail.bahan.nama, remoteBahanId)
                                remoteBahanId to detail.resep.jumlahPakai
                            }
                        }
                        val desiredResepByBahan = desiredResep.toMap()
                        val remoteResepByBahan = existingRemoteResep.associateBy { it.bahanBakuId }

                        for (stale in existingRemoteResep.filter { it.bahanBakuId !in desiredResepByBahan }) {
                            if (stale.id.isNotBlank()) {
                                runCatchingCancellable {
                                    supabase.postgrest.from("resep_menu").delete {
                                        filter {
                                            eq("user_id", cleanUserId)
                                            eq("id", stale.id)
                                        }
                                    }
                                }
                            }
                        }
                        val resepDtos = desiredResep.map { (remoteBahanId, qty) ->
                            val resolvedResepId = remoteResepByBahan[remoteBahanId]?.id?.takeIf { it.isNotBlank() }
                                ?: deterministicResepId(cleanUserId, remoteMenuId, remoteBahanId)
                            ResepMenuSyncDto(
                                id = resolvedResepId,
                                userId = cleanUserId,
                                menuId = remoteMenuId,
                                bahanBakuId = remoteBahanId,
                                jumlahPakai = qty
                            )
                        }
                        if (resepDtos.isNotEmpty()) {
                            upsertSchemaResilient(supabase, "resep_menu", resepDtos, onConflict = "id")
                        }

                        // Ensure any pending dependent add_ons are pushed BEFORE menu_add_on_cross_ref
                        if (menu.hasAddOn && !menu.isProdukJadi && mwr.allowedAddOns.isNotEmpty()) {
                            val pendingAddOns = mwr.allowedAddOns.filter { addOn ->
                                PendingSyncStore.isPending(cleanUserId, PendingSyncStore.TABLE_ADD_ONS, addOn.id)
                            }
                            if (pendingAddOns.isNotEmpty()) {
                                val addOnDtos = pendingAddOns.map { addOn ->
                                    val rid = resolveRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama)
                                    cacheRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama, rid)
                                    addOn.toSyncDto(userId = cleanUserId, remoteId = rid, updatedAt = addOn.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis())
                                }
                                runCatchingCancellable {
                                    upsertSchemaResilient(supabase, "add_ons", addOnDtos, onConflict = "id")
                                }.onSuccess {
                                    pendingAddOns.forEach { addOn ->
                                        PendingSyncStore.clearPendingIfNotNewer(
                                            userId = cleanUserId,
                                            table = PendingSyncStore.TABLE_ADD_ONS,
                                            localId = addOn.id,
                                            pushedUpdatedAt = addOn.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                        )
                                    }
                                }
                            }
                        }

                        // Sinkronkan menu_add_on_cross_ref untuk menu ini
                        val existingRemoteRefs = runCatchingCancellable {
                            supabase.postgrest.from("menu_add_on_cross_ref")
                                .select {
                                    filter {
                                        eq("user_id", cleanUserId)
                                        eq("menu_id", remoteMenuId)
                                    }
                                }
                                .decodeList<MenuAddOnCrossRefSyncDto>()
                        }.getOrDefault(emptyList())

                        val desiredAddOnPairs = if (menu.hasAddOn && !menu.isProdukJadi) {
                            mwr.allowedAddOns.map { addOn ->
                                val remoteAddOnId = resolveRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama)
                                cacheRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama, remoteAddOnId)
                                remoteAddOnId to addOn.id
                            }.distinctBy { it.first }
                        } else emptyList()
                        val desiredAddOnIds = desiredAddOnPairs.map { it.first }.toSet()
                        val remoteRefsByAddOnId = existingRemoteRefs.associateBy { it.addOnId }

                        for (stale in existingRemoteRefs.filter { it.addOnId !in desiredAddOnIds }) {
                            if (stale.id.isNotBlank()) {
                                runCatchingCancellable {
                                    supabase.postgrest.from("menu_add_on_cross_ref").delete {
                                        filter {
                                            eq("user_id", cleanUserId)
                                            eq("id", stale.id)
                                        }
                                    }
                                }
                            }
                        }
                        val refDtos = desiredAddOnPairs.map { (remoteAddOnId, localAddOnId) ->
                            val resolvedId = remoteRefsByAddOnId[remoteAddOnId]?.id?.takeIf { it.isNotBlank() }
                                ?: deterministicMenuAddOnId(cleanUserId, remoteMenuId, remoteAddOnId)
                            MenuAddOnCrossRefSyncDto(
                                id = resolvedId,
                                userId = cleanUserId,
                                menuId = remoteMenuId,
                                menuLocalId = menu.id,
                                addOnId = remoteAddOnId,
                                addOnLocalId = localAddOnId
                            )
                        }
                        if (refDtos.isNotEmpty()) {
                            upsertSchemaResilient(supabase, "menu_add_on_cross_ref", refDtos, onConflict = "id")
                        }

                        repository.clearMenuPendingPush(menu.id, menu.updatedAt)
                    }.onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(null, "PushMenuWithResep", err)
                    }
                }
            } finally {
                repository.endMenuUpload(menuId)
            }
        }
    }

    suspend fun pushMenuStock(
        userId: String,
        menuList: List<Menu>,
        repository: PosRepository,
        previousNamesByMenuId: Map<Long, String> = emptyMap()
    ) {
        val cleanUserId = userId.trim()
        if (menuList.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            menuList.forEach { repository.beginMenuUpload(it.id) }
            try {
                syncMutex.withLock {
                    runCatchingCancellable {
                        val supabase = requireClient()
                        ensureActiveSessionForSync(supabase, cleanUserId)
                        val allWithResep = repository.getAllMenusWithResepOnce().associateBy { it.menu.id }
                        val remoteIds = mutableListOf<String>()
                        val dtos = menuList.map { menu ->
                            val oldName = previousNamesByMenuId[menu.id]?.trim().orEmpty()
                            if (oldName.isNotBlank() && !oldName.equals(menu.nama.trim(), ignoreCase = true)) {
                                evictNameOnlyCache("menus", cleanUserId, oldName)
                            }
                            val remoteId = menu.cloudId.trim().ifBlank {
                                resolveRemoteId("menus", cleanUserId, menu.id, oldName.ifBlank { menu.nama })
                            }
                            if (menu.cloudId.isBlank() && remoteId.isNotBlank()) {
                                repository.updateMenuCloudId(menu.id, remoteId)
                            }
                            cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                            remoteIds.add(remoteId)
                            val mwr = allWithResep[menu.id]
                            val computedHpp = if (menu.isProdukJadi) {
                                menu.hppLangsung
                            } else {
                                mwr?.resepList?.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }?.roundToLong() ?: 0L
                            }
                            val normalizedMenu = if (menu.cloudId.isBlank()) menu.copy(cloudId = remoteId) else menu
                            normalizedMenu.toSyncDto(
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
                        menuList.forEachIndexed { idx, menu ->
                            remoteIds.getOrNull(idx)?.let { rid ->
                                markRemoteRowConfirmed(cleanUserId, "menus", rid)
                            }
                            repository.clearMenuPendingPush(menu.id, menu.updatedAt)
                        }
                    }.onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(null, "PushMenuStock", err)
                    }
                }
            } finally {
                menuList.forEach { repository.endMenuUpload(it.id) }
            }
        }
    }

    internal fun buildMenuAvailabilityPatch(
        isAvailable: Boolean,
        updatedAtMillis: Long,
        isoCols: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis()
    ): JsonObject {
        val rawPatch = buildJsonObject {
            put("is_available", isAvailable)
            put("updated_at", updatedAtMillis.takeIf { it > 0L } ?: nowMillis)
        }
        return transformRowForTable(
            table = "menus",
            rawRow = rawPatch,
            excludedCols = emptySet(),
            isoCols = isoCols,
            intCols = emptySet(),
            nowMillis = nowMillis
        )
    }

    suspend fun pushMenuAvailability(
        userId: String,
        menu: Menu,
        repository: PosRepository
    ): Boolean {
        val cleanUserId = userId.trim()
        if (menu.id <= 0L || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return false
        }
        return withContext(Dispatchers.IO) {
            repository.beginMenuUpload(menu.id)
            try {
                syncMutex.withLock {
                    runCatchingCancellable {
                        val supabase = requireClient()
                        ensureActiveSessionForSync(supabase, cleanUserId)

                        val localCloud = menu.cloudId.trim()
                        val cachedRemoteId = resolveRemoteId("menus", cleanUserId, menu.id, menu.nama)
                        val candidateRemoteId = localCloud.ifBlank { cachedRemoteId }

                        var matchedRemoteRow: JsonObject? = null
                        if (!isRemoteRowConfirmedInSession(cleanUserId, "menus", candidateRemoteId)) {
                            val existingRows = runCatchingCancellable {
                                supabase.postgrest.from("menus")
                                    .select { filter { eq("user_id", cleanUserId) } }
                                    .decodeList<JsonObject>()
                            }.getOrDefault(emptyList())
                            matchedRemoteRow = existingRows.firstOrNull { remote ->
                                val rId = remote["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                                val rCloudId = remote["cloud_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                                val rLocalId = remote["local_id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                                val rNama = remote["nama"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                                (localCloud.isNotBlank() &&
                                    (rId.equals(localCloud, ignoreCase = true) ||
                                        rCloudId.equals(localCloud, ignoreCase = true))) ||
                                    (cachedRemoteId.isNotBlank() &&
                                        (rId.equals(cachedRemoteId, ignoreCase = true) ||
                                            rCloudId.equals(cachedRemoteId, ignoreCase = true))) ||
                                    (menu.id > 0L && rLocalId == menu.id) ||
                                    (menu.nama.isNotBlank() && rNama.equals(menu.nama.trim(), ignoreCase = true))
                            }
                        }

                        val confirmedRemoteId = matchedRemoteRow?.get("id")?.jsonPrimitive?.contentOrNull?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?: if (isRemoteRowConfirmedInSession(cleanUserId, "menus", candidateRemoteId)) candidateRemoteId else ""

                        val updatedMillis = menu.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        if (confirmedRemoteId.isNotBlank()) {
                            val (excluded, isoCols, intCols) = getTableSchemaSets("menus")
                            val remoteIdPrim = matchedRemoteRow?.get("id")?.jsonPrimitive
                            val numericRemoteId = if (remoteIdPrim != null && !remoteIdPrim.isString) {
                                remoteIdPrim.contentOrNull?.toLongOrNull()
                            } else {
                                null
                            }

                            var attempts = 0
                            while (attempts < 12) {
                                attempts++
                                val patch = buildMenuAvailabilityPatch(
                                    isAvailable = menu.isAvailable,
                                    updatedAtMillis = updatedMillis,
                                    isoCols = isoCols,
                                    nowMillis = updatedMillis
                                )
                                val updateRes = runCatchingCancellable {
                                    if (numericRemoteId != null) {
                                        supabase.postgrest.from("menus").update(patch) {
                                            filter {
                                                eq("id", numericRemoteId)
                                                eq("user_id", cleanUserId)
                                            }
                                        }
                                    } else {
                                        supabase.postgrest.from("menus").update(patch) {
                                            filter {
                                                eq("id", confirmedRemoteId)
                                                eq("user_id", cleanUserId)
                                            }
                                        }
                                    }
                                }
                                if (updateRes.isSuccess) {
                                    saveTableSchemaSets("menus", excluded, isoCols, intCols)
                                    break
                                }
                                val err = updateRes.exceptionOrNull()!!
                                if (adaptSchemaStateFromError("menus", patch, err.message.orEmpty(), excluded, isoCols, intCols)) {
                                    saveTableSchemaSets("menus", excluded, isoCols, intCols)
                                    continue
                                }
                                throw err
                            }

                            if (localCloud.isBlank()) {
                                repository.updateMenuCloudId(menu.id, confirmedRemoteId)
                            }
                            cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, confirmedRemoteId)
                            markRemoteRowConfirmed(cleanUserId, "menus", confirmedRemoteId)
                            repository.clearMenuPendingPush(menu.id, menu.updatedAt)
                            true
                        } else {
                            // Menu belum ada di Supabase: lakukan upsert penuh agar kolom is_available & updated_at ikut tersimpan.
                            val remoteId = localCloud.ifBlank { cachedRemoteId }
                            if (localCloud.isBlank() && remoteId.isNotBlank()) {
                                repository.updateMenuCloudId(menu.id, remoteId)
                            }
                            cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                            val mwr = repository.getAllMenusWithResepOnce().firstOrNull { it.menu.id == menu.id }
                            val computedHpp = if (menu.isProdukJadi) {
                                menu.hppLangsung
                            } else {
                                mwr?.resepList?.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }?.roundToLong() ?: 0L
                            }
                            val normalizedMenu = if (localCloud.isBlank()) menu.copy(cloudId = remoteId) else menu
                            val dto = normalizedMenu.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                effectiveHpp = computedHpp
                            )
                            val upsertRes = upsertSchemaResilientIsolated(
                                supabase = supabase,
                                table = "menus",
                                items = listOf(dto),
                                onConflict = "id"
                            )
                            if (upsertRes.errors.isNotEmpty() && upsertRes.succeededIndices.isEmpty()) {
                                throw IllegalStateException(formatAggregatedSyncError(upsertRes.errors))
                            }
                            markRemoteRowConfirmed(cleanUserId, "menus", remoteId)
                            repository.clearMenuPendingPush(menu.id, menu.updatedAt)
                            true
                        }
                    }.onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(null, "PushMenuAvailability", err)
                    }.getOrDefault(false)
                }
            } finally {
                repository.endMenuUpload(menu.id)
            }
        }
    }

    suspend fun pushWasteLog(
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
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val remoteId = logWaste.cloudId.trim().ifBlank {
                        deterministicRemoteId("waste_log", cleanUserId, logWaste.id)
                    }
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
                        onConflict = "user_id,cloud_id"
                    )
                }
            }
        }
    }

    suspend fun pushPengeluaranKas(userId: String, pengeluaran: PengeluaranKas) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val remoteId = pengeluaran.cloudId.trim().ifBlank {
                        resolveRemoteId("pengeluaran_kas", cleanUserId, pengeluaran.id)
                    }
                    val now = System.currentTimeMillis()
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "pengeluaran_kas",
                        items = listOf(
                            pengeluaran.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                updatedAt = now
                            )
                        ),
                        onConflict = "user_id,cloud_id"
                    )
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_PENGELUARAN,
                        localId = pengeluaran.id,
                        cloudId = pengeluaran.cloudId,
                        pushedUpdatedAt = now
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushPengeluaranKas", err)
                }
            }
        }
    }

    private suspend fun deleteRemotePengeluaranKasInternal(
        supabase: SupabaseClient,
        userId: String,
        localId: Long,
        cloudId: String,
        remoteId: String = "",
        waktu: Long,
        nominal: Long,
        keterangan: String
    ) {
        val cleanUserId = userId.trim()
        val cleanCloudId = cloudId.trim()
        val cleanRemoteId = remoteId.trim()
        val cleanKet = keterangan.trim()
        val remoteList = supabase.postgrest.from("pengeluaran_kas")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<PengeluaranKasSyncDto>()

        val targetIds = buildSet {
            remoteList.filter { remote ->
                val rWaktu = if (remote.waktu > 0L) remote.waktu else remote.tanggal
                (cleanRemoteId.isNotBlank() && remote.id.equals(cleanRemoteId, ignoreCase = true)) ||
                    (cleanCloudId.isNotBlank() &&
                        (remote.cloudId.equals(cleanCloudId, ignoreCase = true) ||
                            remote.id.equals(cleanCloudId, ignoreCase = true))) ||
                    (localId > 0L && remote.localId == localId) ||
                    (nominal > 0L && cleanKet.isNotBlank() &&
                        remote.nominal == nominal &&
                        remote.keterangan.trim().equals(cleanKet, ignoreCase = true) &&
                        abs(rWaktu - waktu) <= 2000L)
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
            if (cleanCloudId.isNotBlank()) add(cleanCloudId)
            if (localId > 0L) add(deterministicRemoteId("pengeluaran_kas", cleanUserId, localId))
        }

        for (rid in targetIds) {
            supabase.postgrest.from("pengeluaran_kas").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("pengeluaran_kas", cleanUserId, localId = localId, remoteId = rid)
        }
        if (cleanCloudId.isNotBlank()) {
            supabase.postgrest.from("pengeluaran_kas").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("cloud_id", cleanCloudId)
                }
            }
        }
        evictRemoteId("pengeluaran_kas", cleanUserId, localId = localId, remoteId = cleanRemoteId)
    }

    suspend fun deleteRemotePengeluaranKas(userId: String, pengeluaran: PengeluaranKas) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemotePengeluaranKasInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localId = pengeluaran.id,
                        cloudId = pengeluaran.cloudId,
                        waktu = pengeluaran.waktu,
                        nominal = pengeluaran.nominal,
                        keterangan = pengeluaran.keterangan
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "pengeluaran_kas",
                        remoteIds = setOfNotNull(pengeluaran.cloudId.trim().takeIf { it.isNotBlank() }),
                        cloudId = pengeluaran.cloudId.trim(),
                        localId = pengeluaran.id,
                        nameKey = pengeluaran.keterangan.trim(),
                        timestampKey = pengeluaran.waktu
                    )
                }
            }
        }
    }

    suspend fun pushAddOnWithResep(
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
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val addOnWithResep = repository.getAllAddOnsWithResepOnce()
                        .firstOrNull { it.addOn.id == addOnId } ?: return@runCatchingCancellable
                    val addOn = addOnWithResep.addOn
                    val now = addOn.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    val remoteAddOnId = resolveRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama)
                    cacheRemoteId("add_ons", cleanUserId, addOn.id, addOn.nama, remoteAddOnId)

                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "add_ons",
                        items = listOf(addOn.toSyncDto(userId = cleanUserId, remoteId = remoteAddOnId, updatedAt = now)),
                        onConflict = "id"
                    )

                    val pendingIngredientBahan = addOnWithResep.resepList.map { it.bahan }.distinctBy { it.id }.filter { b ->
                        PendingSyncStore.isPending(cleanUserId, PendingSyncStore.TABLE_BAHAN, b.id) ||
                            !isRemoteRowConfirmedInSession(cleanUserId, "bahan_baku", resolveRemoteId("bahan_baku", cleanUserId, b.id, b.nama))
                    }
                    if (pendingIngredientBahan.isNotEmpty()) {
                        val bahanRemoteIds = pendingIngredientBahan.map { b ->
                            val rid = resolveRemoteId("bahan_baku", cleanUserId, b.id, b.nama)
                            cacheRemoteId("bahan_baku", cleanUserId, b.id, b.nama, rid)
                            rid
                        }
                        runCatchingCancellable {
                            upsertSchemaResilient(
                                supabase = supabase,
                                table = "bahan_baku",
                                items = pendingIngredientBahan.mapIndexed { i, b ->
                                    b.toSyncDto(userId = cleanUserId, remoteId = bahanRemoteIds[i])
                                },
                                onConflict = "id"
                            )
                        }.onSuccess {
                            pendingIngredientBahan.forEachIndexed { i, b ->
                                markRemoteRowConfirmed(cleanUserId, "bahan_baku", bahanRemoteIds[i])
                                PendingSyncStore.clearPendingIfNotNewer(
                                    userId = cleanUserId,
                                    table = PendingSyncStore.TABLE_BAHAN,
                                    localId = b.id,
                                    pushedUpdatedAt = b.updatedAt
                                )
                            }
                        }
                    }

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
                        Triple(remoteBahanId, detail.bahan.id, detail.resep)
                    }
                    val desiredByBahan = desiredItems.associate { it.first to it.third.jumlahPakai }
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

                    val dtosToUpsert = desiredItems.map { (remoteBahanId, localBahanId, resep) ->
                        val resolvedId = remoteByBahan[remoteBahanId]?.id?.takeIf { it.isNotBlank() }
                            ?: deterministicResepAddOnId(cleanUserId, remoteAddOnId, remoteBahanId)
                        ResepAddOnSyncDto(
                            id = resolvedId,
                            userId = cleanUserId,
                            localId = resep.id,
                            addOnId = remoteAddOnId,
                            addOnLocalId = addOn.id,
                            bahanBakuId = remoteBahanId,
                            bahanBakuLocalId = localBahanId,
                            jumlahPakai = resep.jumlahPakai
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
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_ADD_ONS,
                        localId = addOn.id,
                        pushedUpdatedAt = now
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushAddOnWithResep", err)
                }
            }
        }
    }

    private suspend fun deleteRemoteAddOnInternal(
        supabase: SupabaseClient,
        userId: String,
        localAddOnId: Long,
        nama: String,
        remoteId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanRemoteId = remoteId.trim()
        val remoteAddOns = supabase.postgrest.from("add_ons")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<AddOnSyncDto>()
        val targetIds = buildSet {
            remoteAddOns.filter {
                (cleanRemoteId.isNotBlank() && it.id.equals(cleanRemoteId, ignoreCase = true)) ||
                    (localAddOnId > 0L && it.localId == localAddOnId) ||
                    (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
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
            supabase.postgrest.from("add_ons").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("add_ons", cleanUserId, localId = localAddOnId, nama = cleanNama, remoteId = rid)
        }
        evictRemoteId("add_ons", cleanUserId, localId = localAddOnId, nama = cleanNama, remoteId = cleanRemoteId)
    }

    suspend fun deleteRemoteAddOn(userId: String, localAddOnId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemoteAddOnInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localAddOnId = localAddOnId,
                        nama = cleanNama
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "add_ons",
                        localId = localAddOnId,
                        nameKey = cleanNama
                    )
                }
            }
        }
    }

    suspend fun pushShiftKasir(userId: String, shift: ShiftKasir): Result<Unit> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(Unit)
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val effectiveShiftUpdatedAt = shift.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    withAuthSessionRetry(supabase, cleanUserId) {
                        val remoteId = shift.cloudId.trim().ifBlank {
                            resolveRemoteId("shift_kasir", cleanUserId, shift.id)
                        }
                        cacheRemoteId("shift_kasir", cleanUserId, shift.id, "", remoteId)
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "shift_kasir",
                            items = listOf(
                                shift.toSyncDto(
                                    userId = cleanUserId,
                                    remoteId = remoteId,
                                    updatedAt = effectiveShiftUpdatedAt
                                )
                            ),
                            onConflict = "id"
                        )
                    }
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_SHIFT,
                        localId = shift.id,
                        cloudId = shift.cloudId,
                        pushedUpdatedAt = effectiveShiftUpdatedAt
                    )
                    Unit
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushShiftKasir", err)
                }.mapFailureFriendly("Gagal sinkron shift kasir")
            }
        }
    }

    suspend fun pushLogStok(userId: String, logs: List<LogStok>) {
        val cleanUserId = userId.trim()
        if (logs.isEmpty() || !isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val dtos = logs.map { log ->
                        val remoteId = log.cloudId.trim().ifBlank {
                            deterministicRemoteId("log_stok", cleanUserId, log.id)
                        }
                        log.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                    }
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "log_stok",
                        items = dtos,
                        onConflict = "user_id,cloud_id"
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushLogStok", err)
                }
            }
        }
    }

    suspend fun pushHoldOrder(userId: String, holdOrder: HoldOrder) {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val remoteId = holdOrder.cloudId.trim().ifBlank {
                        resolveRemoteId("hold_orders", cleanUserId, holdOrder.id)
                    }
                    val effectiveUpdatedAt = holdOrder.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    cacheRemoteId("hold_orders", cleanUserId, holdOrder.id, "", remoteId)
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "hold_orders",
                        items = listOf(
                            holdOrder.toSyncDto(
                                userId = cleanUserId,
                                remoteId = remoteId,
                                updatedAt = effectiveUpdatedAt
                            )
                        ),
                        onConflict = "user_id,cloud_id"
                    )
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = cleanUserId,
                        table = PendingSyncStore.TABLE_HOLD_ORDERS,
                        localId = holdOrder.id,
                        cloudId = holdOrder.cloudId,
                        pushedUpdatedAt = effectiveUpdatedAt
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushHoldOrder", err)
                }
            }
        }
    }

    private suspend fun deleteRemoteHoldOrderInternal(
        supabase: SupabaseClient,
        userId: String,
        localId: Long,
        cloudId: String,
        remoteId: String = "",
        waktuHold: Long,
        label: String
    ) {
        val cleanUserId = userId.trim()
        val cleanCloudId = cloudId.trim()
        val cleanRemoteId = remoteId.trim()
        val cleanLabel = label.trim()
        val remoteList = supabase.postgrest.from("hold_orders")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<HoldOrderSyncDto>()

        val matchedRemoteIds = remoteList.filter { remote ->
            val rWaktu = remote.resolvedWaktuHold()
            val rLabel = remote.resolvedLabel()
            (cleanRemoteId.isNotBlank() && remote.id.equals(cleanRemoteId, ignoreCase = true)) ||
                (cleanCloudId.isNotBlank() &&
                    (remote.cloudId.equals(cleanCloudId, ignoreCase = true) ||
                        remote.id.equals(cleanCloudId, ignoreCase = true))) ||
                (localId > 0L && remote.localId == localId &&
                    (rWaktu <= 0L || abs(rWaktu - waktuHold) <= 2000L)) ||
                (cleanLabel.isNotBlank() && abs(rWaktu - waktuHold) <= 2000L &&
                    rLabel.equals(cleanLabel, ignoreCase = true))
        }.mapNotNull { it.id.takeIf(String::isNotBlank) }.toMutableSet()

        if (cleanRemoteId.isNotBlank()) matchedRemoteIds.add(cleanRemoteId)
        if (cleanCloudId.isNotBlank()) matchedRemoteIds.add(cleanCloudId)
        if (localId > 0L) {
            val detId = deterministicRemoteId("hold_orders", cleanUserId, localId)
            val collidesWithDifferentRemote = remoteList.any {
                val rWaktu = it.resolvedWaktuHold()
                it.id == detId && rWaktu > 0L && abs(rWaktu - waktuHold) > 2000L
            }
            if (!collidesWithDifferentRemote) {
                matchedRemoteIds.add(detId)
            }
        }

        for (rid in matchedRemoteIds) {
            supabase.postgrest.from("hold_orders").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("hold_orders", cleanUserId, localId = localId, remoteId = rid)
        }
        if (cleanCloudId.isNotBlank()) {
            supabase.postgrest.from("hold_orders").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("cloud_id", cleanCloudId)
                }
            }
        }
        deleteOptionalWebOrderBestEffort(
            supabase = supabase,
            userId = cleanUserId,
            cloudId = cleanCloudId,
            remoteId = cleanRemoteId,
            matchedRemoteIds = matchedRemoteIds
        )
        evictRemoteId("hold_orders", cleanUserId, localId = localId, remoteId = cleanRemoteId)
    }

    private suspend fun deleteOptionalWebOrderBestEffort(
        supabase: SupabaseClient,
        userId: String,
        cloudId: String,
        remoteId: String,
        matchedRemoteIds: Set<String>
    ) {
        val candidateIds = buildSet {
            if (cloudId.isNotBlank()) {
                add(cloudId)
                if (cloudId.startsWith("web_", ignoreCase = true)) {
                    add(cloudId.removePrefix("web_"))
                }
            }
            if (remoteId.isNotBlank()) {
                add(remoteId)
                if (remoteId.startsWith("web_", ignoreCase = true)) {
                    add(remoteId.removePrefix("web_"))
                }
            }
            matchedRemoteIds.forEach { id ->
                add(id)
                if (id.startsWith("web_", ignoreCase = true)) {
                    add(id.removePrefix("web_"))
                }
            }
        }.filter { it.isNotBlank() }
        if (candidateIds.isEmpty()) return

        val userFilterCol = cachedWebOrdersUserColumn ?: "user_id"
        for (candidateId in candidateIds) {
            runCatchingCancellable {
                supabase.postgrest.from("web_orders").delete {
                    filter {
                        eq(userFilterCol, userId)
                        eq("id", candidateId)
                    }
                }
            }
        }
    }

    suspend fun deleteRemoteHoldOrder(userId: String, holdOrder: HoldOrder): Result<Unit> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(Unit)
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    withAuthSessionRetry(supabase, cleanUserId) {
                        deleteRemoteHoldOrderInternal(
                            supabase = supabase,
                            userId = cleanUserId,
                            localId = holdOrder.id,
                            cloudId = holdOrder.cloudId,
                            waktuHold = holdOrder.waktuHold,
                            label = holdOrder.namaPelangganAtauMeja
                        )
                    }
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "hold_orders",
                        remoteIds = setOfNotNull(holdOrder.cloudId.trim().takeIf { it.isNotBlank() }),
                        cloudId = holdOrder.cloudId.trim(),
                        localId = holdOrder.id,
                        nameKey = holdOrder.namaPelangganAtauMeja.trim(),
                        timestampKey = holdOrder.waktuHold
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "DeleteRemoteHoldOrder", err)
                }.mapFailureFriendly("Gagal menghapus hold order cloud")
            }
        }
    }

    internal suspend fun executeCheckoutOrVoidSync(
        updatedBahanCount: Int,
        updatedMenuCount: Int,
        syncBahanBlock: suspend () -> Unit,
        syncMenuBlock: suspend () -> Unit,
        syncTransaksiBlock: suspend () -> IsolatedUpsertResult,
        markTransaksiSyncedBlock: suspend () -> Unit
    ): Result<Unit> {
        val stepErrors = mutableListOf<String>()
        if (updatedBahanCount > 0) {
            runCatchingCancellable {
                syncBahanBlock()
            }.onFailure { err ->
                stepErrors.add("stok_bahan: ${conciseSyncError(err)}")
            }
        }
        if (updatedMenuCount > 0) {
            runCatchingCancellable {
                syncMenuBlock()
            }.onFailure { err ->
                stepErrors.add("stok_menu: ${conciseSyncError(err)}")
            }
        }
        val trxRes = runCatchingCancellable {
            syncTransaksiBlock()
        }.getOrElse { err ->
            return Result.failure(IllegalStateException(formatAggregatedSyncError(stepErrors + "transaksi: ${conciseSyncError(err)}"), err))
        }
        if (0 in trxRes.succeededIndices) {
            markTransaksiSyncedBlock()
        } else {
            stepErrors.addAll(trxRes.errors.ifEmpty { listOf("transaksi gagal diunggah ke server") })
        }
        return if (stepErrors.isEmpty()) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException(formatAggregatedSyncError(stepErrors)))
        }
    }

    internal data class CheckoutPushReport(
        val fullUpsertedBahanIds: Set<Long> = emptySet(),
        val fullUpsertedMenuIds: Set<Long> = emptySet()
    )

    suspend fun pushCheckoutOrVoid(
        repository: PosRepository,
        userId: String,
        transaksiWithDetails: TransaksiWithDetails,
        updatedBahan: List<BahanBaku>,
        updatedProdukJadiMenus: List<Menu>,
        bahanDeltas: Map<Long, Double> = emptyMap(),
        menuDeltas: Map<Long, Double> = emptyMap()
    ): Result<Unit> = pushCheckoutOrVoidWithReport(
        repository = repository,
        userId = userId,
        transaksiWithDetails = transaksiWithDetails,
        updatedBahan = updatedBahan,
        updatedProdukJadiMenus = updatedProdukJadiMenus,
        bahanDeltas = bahanDeltas,
        menuDeltas = menuDeltas
    ).map { Unit }

    internal suspend fun pushCheckoutOrVoidWithReport(
        repository: PosRepository,
        userId: String,
        transaksiWithDetails: TransaksiWithDetails,
        updatedBahan: List<BahanBaku>,
        updatedProdukJadiMenus: List<Menu>,
        bahanDeltas: Map<Long, Double> = emptyMap(),
        menuDeltas: Map<Long, Double> = emptyMap()
    ): Result<CheckoutPushReport> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(CheckoutPushReport())
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)

                    val trxRemoteId = transaksiWithDetails.transaksi.cloudId.trim().ifBlank {
                        resolveRemoteId("transaksi", cleanUserId, transaksiWithDetails.transaksi.id, transaksiWithDetails.transaksi.nomorStruk)
                    }
                    val trxDto = buildTransaksiSyncDto(
                        twd = transaksiWithDetails,
                        userId = cleanUserId,
                        remoteId = trxRemoteId
                    )
                    val fullUpsertedBahanIds = mutableSetOf<Long>()
                    val fullUpsertedMenuIds = mutableSetOf<Long>()

                    val outcome = executeCheckoutOrVoidSync(
                        updatedBahanCount = updatedBahan.size,
                        updatedMenuCount = updatedProdukJadiMenus.size,
                        syncBahanBlock = {
                            withAuthSessionRetry(supabase, cleanUserId) {
                                if (bahanDeltas.isNotEmpty()) {
                                    adjustBahanStockDeltasInternal(
                                        supabase = supabase,
                                        repository = repository,
                                        userId = cleanUserId,
                                        bahanList = updatedBahan,
                                        deltasByBahanId = bahanDeltas,
                                        excludeTransaksiId = transaksiWithDetails.transaksi.id,
                                        outFullUpsertedIds = fullUpsertedBahanIds
                                    )
                                } else {
                                    val remoteIds = mutableListOf<String>()
                                    val bahanDtos = updatedBahan.map { bahan ->
                                        val remoteId = resolveRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama)
                                        cacheRemoteId("bahan_baku", cleanUserId, bahan.id, bahan.nama, remoteId)
                                        remoteIds.add(remoteId)
                                        bahan.toSyncDto(userId = cleanUserId, remoteId = remoteId)
                                    }
                                    val res = upsertSchemaResilientIsolated(
                                        supabase = supabase,
                                        table = "bahan_baku",
                                        items = bahanDtos,
                                        onConflict = "id"
                                    )
                                    res.succeededIndices.forEach { idx ->
                                        val upserted = updatedBahan.getOrNull(idx) ?: return@forEach
                                        fullUpsertedBahanIds.add(upserted.id)
                                        remoteIds.getOrNull(idx)?.let { rid ->
                                            markRemoteRowConfirmed(cleanUserId, "bahan_baku", rid)
                                        }
                                        PendingSyncStore.clearPendingIfNotNewer(
                                            userId = cleanUserId,
                                            table = PendingSyncStore.TABLE_BAHAN,
                                            localId = upserted.id,
                                            pushedUpdatedAt = upserted.updatedAt
                                        )
                                    }
                                    if (res.errors.isNotEmpty()) {
                                        throw IllegalStateException(res.errors.joinToString("; "))
                                    }
                                }
                            }
                        },
                        syncMenuBlock = {
                            withAuthSessionRetry(supabase, cleanUserId) {
                                if (menuDeltas.isNotEmpty()) {
                                    adjustMenuStockDeltasInternal(
                                        supabase = supabase,
                                        repository = repository,
                                        userId = cleanUserId,
                                        menuList = updatedProdukJadiMenus,
                                        deltasByMenuId = menuDeltas,
                                        excludeTransaksiId = transaksiWithDetails.transaksi.id,
                                        outFullUpsertedIds = fullUpsertedMenuIds
                                    )
                                } else {
                                    val remoteIds = mutableListOf<String>()
                                    val menuDtos = updatedProdukJadiMenus.map { menu ->
                                        val remoteId = menu.cloudId.trim().ifBlank {
                                            resolveRemoteId("menus", cleanUserId, menu.id, menu.nama)
                                        }
                                        cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                                        remoteIds.add(remoteId)
                                        menu.toSyncDto(
                                            userId = cleanUserId,
                                            remoteId = remoteId,
                                            effectiveHpp = menu.hppLangsung
                                        )
                                    }
                                    val res = upsertSchemaResilientIsolated(
                                        supabase = supabase,
                                        table = "menus",
                                        items = menuDtos,
                                        onConflict = "id"
                                    )
                                    res.succeededIndices.forEach { idx ->
                                        val upserted = updatedProdukJadiMenus.getOrNull(idx) ?: return@forEach
                                        fullUpsertedMenuIds.add(upserted.id)
                                        remoteIds.getOrNull(idx)?.let { rid ->
                                            markRemoteRowConfirmed(cleanUserId, "menus", rid)
                                        }
                                        repository.clearMenuPendingPush(upserted.id, upserted.updatedAt, cleanUserId)
                                    }
                                    if (res.errors.isNotEmpty()) {
                                        throw IllegalStateException(res.errors.joinToString("; "))
                                    }
                                }
                            }
                        },
                        syncTransaksiBlock = {
                            withAuthSessionRetry(supabase, cleanUserId) {
                                upsertSchemaResilientIsolated(
                                    supabase = supabase,
                                    table = "transaksi",
                                    items = listOf(trxDto),
                                    onConflict = "user_id,cloud_id"
                                )
                            }
                        },
                        markTransaksiSyncedBlock = {
                            repository.markTransaksiSynced(listOf(transaksiWithDetails.transaksi.id))
                        }
                    )
                    outcome.getOrThrow()
                    CheckoutPushReport(
                        fullUpsertedBahanIds = fullUpsertedBahanIds,
                        fullUpsertedMenuIds = fullUpsertedMenuIds
                    )
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushCheckoutOrVoid", err)
                }
            }
        }
    }

    suspend fun pushPendingUnsyncedTransaksi(
        repository: PosRepository,
        userId: String,
        skipDeltaForBahanIds: Set<Long> = emptySet(),
        skipDeltaForMenuIds: Set<Long> = emptySet()
    ): Result<Int> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(0)
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    val unsyncedCount = repository.getUnsyncedTransaksiWithDetailsOnce().size
                    if (unsyncedCount == 0) return@runCatchingCancellable 0

                    val remoteTransaksiRaw = withAuthSessionRetry(supabase, cleanUserId) {
                        supabase.postgrest.from("transaksi")
                            .select { filter { eq("user_id", cleanUserId) } }
                            .decodeList<JsonObject>()
                    }
                    val remoteTransaksi = decodeRowsResilient(
                        table = "transaksi",
                        rawRows = remoteTransaksiRaw,
                        deserializer = TransaksiSyncDto.serializer()
                    )
                    val syncErrors = mutableListOf<String>()
                    syncPendingOfflineTransactionsAndDeltas(
                        supabase = supabase,
                        repository = repository,
                        userId = cleanUserId,
                        remoteTransaksi = remoteTransaksi,
                        syncErrors = syncErrors,
                        skipDeltaForBahanIds = skipDeltaForBahanIds,
                        skipDeltaForMenuIds = skipDeltaForMenuIds
                    )
                    if (syncErrors.isNotEmpty()) {
                        throw IllegalStateException(formatAggregatedSyncError(syncErrors))
                    }
                    unsyncedCount
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "PushPendingUnsyncedTransaksi", err)
                }
            }
        }
    }

    private data class CloudSyncSnapshot(
        val remoteKategori: List<KategoriSyncDto>,
        val remoteBahan: List<BahanBakuSyncDto>,
        val remoteMenus: List<MenuSyncDto>,
        val remoteAddOns: List<AddOnSyncDto>,
        val remoteResep: List<ResepMenuSyncDto>,
        val remoteResepAddOn: List<ResepAddOnSyncDto>,
        val remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto>,
        val remoteProfiles: List<ProfileReadDto>,
        val remoteKaryawan: List<KaryawanSyncDto>,
        val remoteWasteLogs: List<WasteLogSyncDto>,
        val remoteLogStok: List<LogStokSyncDto>,
        val remoteShifts: List<ShiftKasirSyncDto>,
        val remoteHoldOrders: List<HoldOrderSyncDto>,
        val remotePengeluaranKas: List<PengeluaranKasSyncDto>,
        val remoteTransaksi: List<TransaksiSyncDto>,
        val profileFetchSucceeded: Boolean,
        val karyawanFetchSucceeded: Boolean,
        val kategoriFetchSucceeded: Boolean,
        val bahanFetchSucceeded: Boolean,
        val menusFetchSucceeded: Boolean,
        val addOnsFetchSucceeded: Boolean,
        val resepMenuFetchSucceeded: Boolean,
        val resepAddOnFetchSucceeded: Boolean,
        val menuAddOnRefsFetchSucceeded: Boolean,
        val wasteLogsFetchSucceeded: Boolean,
        val logStokFetchSucceeded: Boolean,
        val shiftsFetchSucceeded: Boolean,
        val holdOrdersFetchSucceeded: Boolean,
        val pengeluaranKasFetchSucceeded: Boolean,
        val transaksiFetchSucceeded: Boolean,
        val failedTableErrors: Map<String, String> = emptyMap()
    ) {
        fun allFetchesFailed(): Boolean = !profileFetchSucceeded &&
            !karyawanFetchSucceeded &&
            !kategoriFetchSucceeded &&
            !bahanFetchSucceeded &&
            !menusFetchSucceeded &&
            !addOnsFetchSucceeded &&
            !resepMenuFetchSucceeded &&
            !resepAddOnFetchSucceeded &&
            !menuAddOnRefsFetchSucceeded &&
            !wasteLogsFetchSucceeded &&
            !logStokFetchSucceeded &&
            !shiftsFetchSucceeded &&
            !holdOrdersFetchSucceeded &&
            !pengeluaranKasFetchSucceeded &&
            !transaksiFetchSucceeded

        fun toCloudFetchStatus(): CloudFetchStatus = CloudFetchStatus(
            profileSucceeded = profileFetchSucceeded,
            karyawanSucceeded = karyawanFetchSucceeded,
            kategoriSucceeded = kategoriFetchSucceeded,
            bahanSucceeded = bahanFetchSucceeded,
            menusSucceeded = menusFetchSucceeded,
            addOnsSucceeded = addOnsFetchSucceeded,
            resepMenuSucceeded = resepMenuFetchSucceeded,
            resepAddOnSucceeded = resepAddOnFetchSucceeded,
            menuAddOnRefsSucceeded = menuAddOnRefsFetchSucceeded,
            wasteLogsSucceeded = wasteLogsFetchSucceeded,
            logStokSucceeded = logStokFetchSucceeded,
            shiftsSucceeded = shiftsFetchSucceeded,
            holdOrdersSucceeded = holdOrdersFetchSucceeded,
            pengeluaranKasSucceeded = pengeluaranKasFetchSucceeded,
            transaksiSucceeded = transaksiFetchSucceeded
        )
    }

    private data class TableFetchOutcome<T>(
        val rows: List<T>,
        val succeeded: Boolean,
        val errorReason: String? = null
    )

    private suspend fun <T> fetchTableRowsResilient(
        supabase: SupabaseClient,
        userId: String,
        table: String,
        filterColumn: String = "user_id",
        filterValue: String = userId,
        deserializer: KSerializer<T>
    ): TableFetchOutcome<T> {
        val rawResult = runCatchingCancellable {
            withAuthSessionRetry(supabase, userId) {
                supabase.postgrest.from(table)
                    .select { filter { eq(filterColumn, filterValue) } }
                    .decodeList<JsonObject>()
            }
        }
        return rawResult.fold(
            onSuccess = { rawRows ->
                TableFetchOutcome(
                    rows = decodeRowsResilient(table, rawRows, deserializer),
                    succeeded = true,
                    errorReason = null
                )
            },
            onFailure = { err ->
                if (isMissingTableError(err)) {
                    com.example.util.StartupCrashLogger.logException(
                        null,
                        "OptionalTableMissing:$table",
                        err
                    )
                    TableFetchOutcome(
                        rows = emptyList(),
                        succeeded = false,
                        errorReason = null
                    )
                } else {
                    com.example.util.StartupCrashLogger.logException(
                        null,
                        "FetchTableFailed:$table",
                        err
                    )
                    TableFetchOutcome(
                        rows = emptyList(),
                        succeeded = false,
                        errorReason = conciseSyncError(err)
                    )
                }
            }
        )
    }

    private suspend fun fetchCloudSyncSnapshot(
        supabase: SupabaseClient,
        userId: String,
        pendingTombstones: List<SyncDeleteTombstone> = emptyList()
    ): CloudSyncSnapshot {
        val kategoriOut = fetchTableRowsResilient(supabase, userId, "kategori", deserializer = KategoriSyncDto.serializer())
        val bahanOut = fetchTableRowsResilient(supabase, userId, "bahan_baku", deserializer = BahanBakuSyncDto.serializer())
        val menusOut = fetchTableRowsResilient(supabase, userId, "menus", deserializer = MenuSyncDto.serializer())
        val addOnsOut = fetchTableRowsResilient(supabase, userId, "add_ons", deserializer = AddOnSyncDto.serializer())
        val resepOut = fetchTableRowsResilient(supabase, userId, "resep_menu", deserializer = ResepMenuSyncDto.serializer())
        val resepAddOnOut = fetchTableRowsResilient(supabase, userId, "resep_add_on", deserializer = ResepAddOnSyncDto.serializer())
        val menuAddOnRefsOut = fetchTableRowsResilient(supabase, userId, "menu_add_on_cross_ref", deserializer = MenuAddOnCrossRefSyncDto.serializer())
        val profilesOut = fetchTableRowsResilient(supabase, userId, "profiles", filterColumn = "id", deserializer = ProfileReadDto.serializer())
        val karyawanOut = fetchTableRowsResilient(supabase, userId, "karyawan", deserializer = KaryawanSyncDto.serializer())
        val wasteLogsOut = fetchTableRowsResilient(supabase, userId, "waste_log", deserializer = WasteLogSyncDto.serializer())
        val logStokOut = fetchTableRowsResilient(supabase, userId, "log_stok", deserializer = LogStokSyncDto.serializer())
        val shiftsOut = fetchTableRowsResilient(supabase, userId, "shift_kasir", deserializer = ShiftKasirSyncDto.serializer())
        val holdOrdersOut = fetchHoldOrdersAndWebOrdersResilient(supabase, userId)
        val pengeluaranKasOut = fetchTableRowsResilient(supabase, userId, "pengeluaran_kas", deserializer = PengeluaranKasSyncDto.serializer())
        val transaksiOut = fetchTableRowsResilient(supabase, userId, "transaksi", deserializer = TransaksiSyncDto.serializer())

        val failedErrors = linkedMapOf<String, String>()
        fun <T> collectOut(table: String, outcome: TableFetchOutcome<T>): List<T> {
            outcome.errorReason?.let { failedErrors[table] = it }
            return outcome.rows
        }

        val remoteKategori = collectOut("kategori", kategoriOut)
        val remoteBahan = collectOut("bahan_baku", bahanOut)
        val remoteMenus = collectOut("menus", menusOut)
        val remoteAddOns = collectOut("add_ons", addOnsOut)
        val remoteResep = collectOut("resep_menu", resepOut)
        val remoteResepAddOn = collectOut("resep_add_on", resepAddOnOut)
        val remoteMenuAddOnRefs = collectOut("menu_add_on_cross_ref", menuAddOnRefsOut)
        val remoteProfiles = collectOut("profiles", profilesOut)
        val remoteKaryawan = collectOut("karyawan", karyawanOut)
        val remoteWasteLogs = collectOut("waste_log", wasteLogsOut)
        val remoteLogStok = collectOut("log_stok", logStokOut)
        val remoteShifts = collectOut("shift_kasir", shiftsOut)
        val remoteHoldOrders = collectOut("hold_orders", holdOrdersOut)
        val remotePengeluaranKas = collectOut("pengeluaran_kas", pengeluaranKasOut)
        val remoteTransaksi = collectOut("transaksi", transaksiOut)

        remoteKaryawan
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesKaryawan(pendingTombstones, dto) }
            .forEach { cacheRemoteId("karyawan", userId, it.localId, it.nama, it.id) }
        remoteKategori
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesKategori(pendingTombstones, dto) }
            .forEach { cacheRemoteId("kategori", userId, it.localId, it.nama, it.id) }
        remoteBahan
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesBahan(pendingTombstones, dto) }
            .forEach { cacheRemoteId("bahan_baku", userId, it.localId, it.nama, it.id) }
        remoteMenus
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesMenu(pendingTombstones, dto) }
            .forEach { cacheRemoteId("menus", userId, it.localId, it.nama, it.id.ifBlank { it.resolvedCloudId() }) }
        remoteAddOns
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesAddOn(pendingTombstones, dto) }
            .forEach { cacheRemoteId("add_ons", userId, it.localId, it.nama, it.id) }
        remoteShifts.forEach { cacheRemoteId("shift_kasir", userId, it.localId, "", it.id) }
        remoteHoldOrders
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesHoldOrder(pendingTombstones, dto) }
            .forEach { cacheRemoteId("hold_orders", userId, it.localId, it.resolvedLabel(), it.id) }
        remotePengeluaranKas
            .filterNot { dto -> SyncDeleteTombstoneStore.matchesPengeluaranKas(pendingTombstones, dto) }
            .forEach { cacheRemoteId("pengeluaran_kas", userId, it.localId, it.keterangan, it.id) }
        remoteTransaksi.forEach { cacheRemoteId("transaksi", userId, it.localId, it.resolvedNomorStruk(), it.id) }

        return CloudSyncSnapshot(
            remoteKategori = remoteKategori,
            remoteBahan = remoteBahan,
            remoteMenus = remoteMenus,
            remoteAddOns = remoteAddOns,
            remoteResep = remoteResep,
            remoteResepAddOn = remoteResepAddOn,
            remoteMenuAddOnRefs = remoteMenuAddOnRefs,
            remoteProfiles = remoteProfiles,
            remoteKaryawan = remoteKaryawan,
            remoteWasteLogs = remoteWasteLogs,
            remoteLogStok = remoteLogStok,
            remoteShifts = remoteShifts,
            remoteHoldOrders = remoteHoldOrders,
            remotePengeluaranKas = remotePengeluaranKas,
            remoteTransaksi = remoteTransaksi,
            profileFetchSucceeded = profilesOut.succeeded,
            karyawanFetchSucceeded = karyawanOut.succeeded,
            kategoriFetchSucceeded = kategoriOut.succeeded,
            bahanFetchSucceeded = bahanOut.succeeded,
            menusFetchSucceeded = menusOut.succeeded,
            addOnsFetchSucceeded = addOnsOut.succeeded,
            resepMenuFetchSucceeded = resepOut.succeeded,
            resepAddOnFetchSucceeded = resepAddOnOut.succeeded,
            menuAddOnRefsFetchSucceeded = menuAddOnRefsOut.succeeded,
            wasteLogsFetchSucceeded = wasteLogsOut.succeeded,
            logStokFetchSucceeded = logStokOut.succeeded,
            shiftsFetchSucceeded = shiftsOut.succeeded,
            holdOrdersFetchSucceeded = holdOrdersOut.succeeded,
            pengeluaranKasFetchSucceeded = pengeluaranKasOut.succeeded,
            transaksiFetchSucceeded = transaksiOut.succeeded,
            failedTableErrors = failedErrors
        )
    }

    private suspend fun flushPendingDeleteTombstones(
        supabase: SupabaseClient,
        userId: String
    ) {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        val tombstones = SyncDeleteTombstoneStore.getTombstones(cleanUserId)
        for (tombstone in tombstones) {
            when (tombstone.table) {
                "kategori" -> runCatchingCancellable {
                    deleteRemoteKategoriInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        nama = tombstone.nameKey,
                        localKategoriId = tombstone.localId,
                        remoteId = tombstone.remoteId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "menus" -> runCatchingCancellable {
                    deleteRemoteMenuInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localMenuId = tombstone.localId,
                        nama = tombstone.nameKey,
                        remoteId = tombstone.remoteId,
                        cloudId = tombstone.cloudId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "bahan_baku" -> runCatchingCancellable {
                    deleteRemoteBahanInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localBahanId = tombstone.localId,
                        nama = tombstone.nameKey,
                        remoteId = tombstone.remoteId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "karyawan" -> runCatchingCancellable {
                    deleteRemoteKaryawanInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localKaryawanId = tombstone.localId,
                        nama = tombstone.nameKey,
                        remoteId = tombstone.remoteId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "add_ons" -> runCatchingCancellable {
                    deleteRemoteAddOnInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localAddOnId = tombstone.localId,
                        nama = tombstone.nameKey,
                        remoteId = tombstone.remoteId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "pengeluaran_kas" -> runCatchingCancellable {
                    deleteRemotePengeluaranKasInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localId = tombstone.localId,
                        cloudId = tombstone.cloudId,
                        remoteId = tombstone.remoteId,
                        waktu = tombstone.timestampKey,
                        nominal = tombstone.secondaryId.toLongOrNull() ?: 0L,
                        keterangan = tombstone.nameKey
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
                "hold_orders" -> runCatchingCancellable {
                    deleteRemoteHoldOrderInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localId = tombstone.localId,
                        cloudId = tombstone.cloudId,
                        remoteId = tombstone.remoteId,
                        waktuHold = tombstone.timestampKey,
                        label = tombstone.nameKey
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.removeTombstone(cleanUserId, tombstone.id)
                }
            }
        }
    }

    private data class MasterPushOutcome(
        val pushedFullBahanIds: Set<Long>,
        val pushedFullMenuIds: Set<Long>,
        val didPushAny: Boolean
    )

    private suspend fun syncPendingOfflineTransactionsAndDeltas(
        supabase: SupabaseClient,
        repository: PosRepository,
        userId: String,
        remoteTransaksi: List<TransaksiSyncDto>,
        syncErrors: MutableList<String>,
        skipDeltaForBahanIds: Set<Long> = emptySet(),
        skipDeltaForMenuIds: Set<Long> = emptySet()
    ): Pair<Set<Long>, Set<Long>> {
        val unsyncedTransaksi = repository.getUnsyncedTransaksiWithDetailsOnce()
        if (unsyncedTransaksi.isEmpty()) return emptySet<Long>() to emptySet()

        val (rawPendingBahanDeltas, rawPendingMenuDeltas) = collectPendingOfflineStockDeltas(
            unsyncedTransaksi = unsyncedTransaksi,
            remoteTransaksi = remoteTransaksi
        )
        // Skip RPC delta for items whose latest post-checkout local stock was already full-row upserted
        // in the upload-first master push phase (prevents double stock deduction & -1 bug).
        val pendingBahanDeltas = rawPendingBahanDeltas.filterKeys { it !in skipDeltaForBahanIds }
        val pendingMenuDeltas = rawPendingMenuDeltas.filterKeys { it !in skipDeltaForMenuIds }

        val rpcAdjustedBahanIds = if (pendingBahanDeltas.isNotEmpty()) {
            val freshBahanById = repository.getAllBahanOnce().associateBy { it.id }
            val affectedBahan = pendingBahanDeltas.keys.mapNotNull { freshBahanById[it] }
            if (affectedBahan.isNotEmpty()) {
                runCatchingCancellable {
                    adjustBahanStockDeltasInternal(
                        supabase = supabase,
                        repository = repository,
                        userId = userId,
                        bahanList = affectedBahan,
                        deltasByBahanId = pendingBahanDeltas
                    )
                }.onFailure { err ->
                    syncErrors.add("stok_bahan_offline: ${conciseSyncError(err)}")
                }.getOrDefault(emptySet())
            } else emptySet()
        } else emptySet()

        val rpcAdjustedMenuIds = if (pendingMenuDeltas.isNotEmpty()) {
            val freshMenuById = repository.getAllMenusOnce().associateBy { it.id }
            val affectedMenus = pendingMenuDeltas.keys.mapNotNull { freshMenuById[it] }
            if (affectedMenus.isNotEmpty()) {
                runCatchingCancellable {
                    adjustMenuStockDeltasInternal(
                        supabase = supabase,
                        repository = repository,
                        userId = userId,
                        menuList = affectedMenus,
                        deltasByMenuId = pendingMenuDeltas
                    )
                }.onFailure { err ->
                    syncErrors.add("stok_menu_offline: ${conciseSyncError(err)}")
                }.getOrDefault(emptySet())
            } else emptySet()
        } else emptySet()

        val remoteTrxByCloudId = remoteTransaksi
            .mapNotNull { dto ->
                val key = dto.cloudId.trim().ifBlank { dto.id.trim() }
                if (key.isNotBlank()) key.lowercase() to dto else null
            }
            .toMap()
        val remoteTrxByNomorStruk = remoteTransaksi
            .mapNotNull { dto ->
                dto.resolvedNomorStruk().takeIf { it.isNotBlank() }?.lowercase()?.let { it to dto }
            }
            .toMap()

        val transaksiDtos = unsyncedTransaksi.map { twd ->
            val localCloudKey = twd.transaksi.cloudId.trim().lowercase()
            val matchedRemote = remoteTrxByCloudId[localCloudKey]
                ?: remoteTrxByNomorStruk[twd.transaksi.nomorStruk.trim().lowercase()]
            val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                ?: twd.transaksi.cloudId.trim().ifBlank {
                    deterministicRemoteId("transaksi", userId, twd.transaksi.id)
                }
            buildTransaksiSyncDto(twd = twd, userId = userId, remoteId = resolvedRemoteId)
        }
        val pushRes = upsertSchemaResilientIsolated(
            supabase = supabase,
            table = "transaksi",
            items = transaksiDtos,
            onConflict = "user_id,cloud_id"
        )
        syncErrors.addAll(pushRes.errors)
        val syncedIds = pushRes.succeededIndices.mapNotNull { idx ->
            unsyncedTransaksi.getOrNull(idx)?.transaksi?.id
        }
        if (syncedIds.isNotEmpty()) {
            repository.markTransaksiSynced(syncedIds)
        }

        return rpcAdjustedBahanIds to rpcAdjustedMenuIds
    }

    private suspend fun pushMasterAndRecipesToCloud(
        supabase: SupabaseClient,
        repository: PosRepository,
        userId: String,
        snapshot: CloudSyncSnapshot,
        latestPengaturan: PengaturanToko,
        now: Long,
        rpcAdjustedBahanIds: Set<Long> = emptySet(),
        rpcAdjustedMenuIds: Set<Long> = emptySet(),
        checkoutDeltaOnlyBahanIds: Set<Long> = emptySet(),
        checkoutDeltaOnlyMenuIds: Set<Long> = emptySet(),
        syncErrors: MutableList<String>
    ): MasterPushOutcome {
        var didPushAny = false
        val pushedFullBahanIds = mutableSetOf<Long>()
        val pushedFullMenuIds = mutableSetOf<Long>()

        val remoteProfile = snapshot.remoteProfiles.firstOrNull()
        val isProfilePending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_PROFILES, 1L)
        val shouldPushProfile = isProfilePending ||
            remoteProfile == null ||
            remoteProfile.updatedAt == 0L ||
            latestPengaturan.updatedAt == 0L ||
            latestPengaturan.updatedAt > remoteProfile.updatedAt

        if (shouldPushProfile) {
            didPushAny = true
            val profileUpdatedAt = latestPengaturan.updatedAt.takeIf { it > 0L } ?: now
            runCatchingCancellable {
                val authEmail = resolveCurrentAuthEmail(supabase, refreshFromServer = false)
                val effectiveEmail = authEmail ?: latestPengaturan.userEmail.trim()
                upsertSchemaResilient(
                    supabase = supabase,
                    table = "profiles",
                    items = listOf(
                        latestPengaturan.toProfileDto(
                            userId = userId,
                            updatedAt = profileUpdatedAt,
                            emailOverride = effectiveEmail
                        )
                    ),
                    onConflict = "id"
                )
            }.onSuccess {
                PendingSyncStore.clearPendingIfNotNewer(
                    userId = userId,
                    table = PendingSyncStore.TABLE_PROFILES,
                    localId = 1L,
                    pushedUpdatedAt = profileUpdatedAt
                )
            }.onFailure { err ->
                syncErrors.add("profiles: ${conciseSyncError(err)}")
            }
        }

        // 2.0. Push Karyawan
        val remoteKaryawanByLocalId = snapshot.remoteKaryawan.filter { it.localId > 0L }.associateBy { it.localId }
        val remoteKaryawanByName = snapshot.remoteKaryawan.associateBy { it.nama.trim().lowercase() }
        val karyawanPushItems = repository.getAllKaryawanOnce().mapNotNull { local ->
            val remote = remoteKaryawanByLocalId[local.id]
                ?: remoteKaryawanByName[local.nama.trim().lowercase()]
            val resolvedRemoteId = remote?.id?.takeIf { it.isNotBlank() }
                ?: deterministicRemoteId("karyawan", userId, local.id)
            cacheRemoteId("karyawan", userId, local.id, local.nama, resolvedRemoteId)
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_KARYAWAN, local.id)
            if (isPending || remote == null || remote.updatedAt == 0L || local.updatedAt > remote.updatedAt) {
                local to local.toSyncDto(userId = userId, remoteId = resolvedRemoteId, fallbackUpdatedAt = now)
            } else null
        }
        if (karyawanPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "karyawan", karyawanPushItems.map { it.second }, onConflict = "id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushed = karyawanPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(userId, PendingSyncStore.TABLE_KARYAWAN, pushed.id, pushed.updatedAt.takeIf { it > 0L } ?: now)
            }
        }

        // 2a. Push Kategori
        val remoteKategoriByLocalId = snapshot.remoteKategori.filter { it.localId > 0L }.associateBy { it.localId }
        val remoteKategoriByName = snapshot.remoteKategori.associateBy { it.nama.trim().lowercase() }
        val kategoriPushItems = repository.getAllKategoriOnce().mapNotNull { kat ->
            val matchedRemote = remoteKategoriByLocalId[kat.id]
                ?: remoteKategoriByName[kat.nama.trim().lowercase()]
            val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                ?: deterministicRemoteId("kategori", userId, kat.id)
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_KATEGORI, kat.id)
            if (isPending || matchedRemote == null || matchedRemote.updatedAt == 0L || kat.updatedAt > matchedRemote.updatedAt) {
                kat to kat.toSyncDto(userId, resolvedRemoteId, kat.updatedAt.takeIf { it > 0L } ?: now)
            } else null
        }
        if (kategoriPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "kategori", kategoriPushItems.map { it.second }, onConflict = "id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushed = kategoriPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(userId, PendingSyncStore.TABLE_KATEGORI, pushed.id, pushed.updatedAt.takeIf { it > 0L } ?: now)
            }
        }

        // 2b. Push Bahan Baku
        val remoteBahanByLocalId = snapshot.remoteBahan.filter { it.localId > 0L }.associateBy { it.localId }
        val remoteBahanByName = snapshot.remoteBahan.associateBy { it.nama.trim().lowercase() }
        val localBahanIdToRemoteId = mutableMapOf<Long, String>()
        val bahanPushCandidates = repository.getAllBahanOnce().mapNotNull { local ->
            val remote = remoteBahanByLocalId[local.id]
                ?: remoteBahanByName[local.nama.trim().lowercase()]
            val resolvedRemoteId = remote?.id?.takeIf { it.isNotBlank() }
                ?: deterministicRemoteId("bahan_baku", userId, local.id)
            localBahanIdToRemoteId[local.id] = resolvedRemoteId
            if (remote?.id?.isNotBlank() == true) {
                markRemoteRowConfirmed(userId, "bahan_baku", remote.id)
            }
            val requiresFullPush = PendingSyncStore.requiresFullRowUpsert(
                userId = userId,
                table = PendingSyncStore.TABLE_BAHAN,
                localId = local.id
            )
            val isPendingAny = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_BAHAN, local.id)
            val isCheckoutDeltaOnly = local.id in checkoutDeltaOnlyBahanIds && !requiresFullPush && remote != null
            val hasUnsyncedLocalEdit = isPendingAny ||
                requiresFullPush ||
                (latestPengaturan.lastSyncTime > 0L && local.updatedAt > latestPengaturan.lastSyncTime)
            val localSatuanNormalized = com.example.data.local.entity.BahanSatuan.normalize(local.satuan)
            val remoteSatuanNormalized = remote?.resolvedSatuan(fallback = localSatuanNormalized)
            val hasContentDiff = remote == null ||
                !remote.nama.trim().equals(local.nama.trim(), ignoreCase = false) ||
                !remoteSatuanNormalized.equals(localSatuanNormalized, ignoreCase = false) ||
                abs(remote.stok - local.stok) > 1e-6 ||
                abs(remote.resolvedBatasMinimum() - local.batasMinimum) > 1e-6
            val cloudHasExplicitThresholdWithoutTimestamp = remote != null &&
                !hasUnsyncedLocalEdit &&
                remote.updatedAt == 0L &&
                ((remote.hasExplicitBatasMinimum() && abs(remote.resolvedBatasMinimum() - local.batasMinimum) > 1e-6) ||
                    (remote.satuan.isNotBlank() && !remoteSatuanNormalized.equals(localSatuanNormalized, ignoreCase = false)))
            val shouldPush = (local.id !in rpcAdjustedBahanIds) && !cloudHasExplicitThresholdWithoutTimestamp && (
                requiresFullPush ||
                    remote == null ||
                    remote.updatedAt == 0L ||
                    (isPendingAny && !isCheckoutDeltaOnly) ||
                    (!isCheckoutDeltaOnly && (
                        local.updatedAt > remote.updatedAt ||
                            (hasUnsyncedLocalEdit && hasContentDiff && remote.updatedAt <= local.updatedAt + 30_000L)
                        ))
                )
            if (shouldPush) {
                local to local.toSyncDto(userId = userId, remoteId = resolvedRemoteId)
            } else null
        }
        if (bahanPushCandidates.isNotEmpty()) {
            didPushAny = true
            bahanPushCandidates.forEach { repository.beginBahanUpload(it.first.id) }
            try {
                val res = upsertSchemaResilientIsolated(supabase, "bahan_baku", bahanPushCandidates.map { it.second }, onConflict = "id")
                syncErrors.addAll(res.errors)
                res.succeededIndices.forEach { idx ->
                    val pushedPair = bahanPushCandidates.getOrNull(idx) ?: return@forEach
                    val pushedBahan = pushedPair.first
                    markRemoteRowConfirmed(userId, "bahan_baku", pushedPair.second.id)
                    pushedFullBahanIds.add(pushedBahan.id)
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = userId,
                        table = PendingSyncStore.TABLE_BAHAN,
                        localId = pushedBahan.id,
                        pushedUpdatedAt = pushedBahan.updatedAt
                    )
                }
            } finally {
                bahanPushCandidates.forEach { repository.endBahanUpload(it.first.id) }
            }
        }

        // 2c. Push Menus (prioritaskan pencocokan cloud_id/id agar rename menu tidak membuat duplikat)
        val remoteMenuByCloudId = buildMap<String, MenuSyncDto> {
            snapshot.remoteMenus.forEach { remote ->
                remote.id.trim().takeIf { it.isNotBlank() }?.let { put(it.lowercase(), remote) }
                remote.cloudId.trim().takeIf { it.isNotBlank() }?.let { put(it.lowercase(), remote) }
            }
        }
        val remoteMenuByLocalId = snapshot.remoteMenus.filter { it.localId > 0L }.associateBy { it.localId }
        val remoteMenuByName = snapshot.remoteMenus.associateBy { it.nama.trim().lowercase() }
        val localMenusWithResep = repository.getAllMenusWithResepOnce()
        val localMenuIdToRemoteId = mutableMapOf<Long, String>()
        val pushedLocalMenuIds = mutableSetOf<Long>()
        val menuPushCandidates = mutableListOf<Pair<Menu, MenuSyncDto>>()

        for (mwr in localMenusWithResep) {
            val local = mwr.menu
            val localCloudKey = local.cloudId.trim().lowercase()
            val matchedRemote = localCloudKey.takeIf { it.isNotBlank() }?.let { remoteMenuByCloudId[it] }
                ?: remoteMenuByLocalId[local.id]?.takeIf { remote ->
                    localCloudKey.isBlank() ||
                        remote.resolvedCloudId().equals(local.cloudId.trim(), ignoreCase = true) ||
                        localCloudKey !in remoteMenuByCloudId
                }
                ?: remoteMenuByName[local.nama.trim().lowercase()]?.takeIf { remote ->
                    localCloudKey.isBlank() ||
                        remote.resolvedCloudId().equals(local.cloudId.trim(), ignoreCase = true) ||
                        localCloudKey !in remoteMenuByCloudId
                }
            val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                ?: matchedRemote?.cloudId?.takeIf { it.isNotBlank() }
                ?: local.cloudId.trim().ifBlank { deterministicRemoteId("menus", userId, local.id) }
            localMenuIdToRemoteId[local.id] = resolvedRemoteId

            if (matchedRemote != null) {
                val rid = matchedRemote.id.trim().ifBlank { matchedRemote.cloudId.trim() }
                if (rid.isNotBlank()) markRemoteRowConfirmed(userId, "menus", rid)
                if (!matchedRemote.nama.trim().equals(local.nama.trim(), ignoreCase = true)) {
                    evictNameOnlyCache("menus", userId, matchedRemote.nama)
                }
            }
            cacheRemoteId("menus", userId, local.id, local.nama, resolvedRemoteId)
            if (resolvedRemoteId.isNotBlank() && !local.cloudId.equals(resolvedRemoteId, ignoreCase = false)) {
                repository.updateMenuCloudId(local.id, resolvedRemoteId)
            }

            val requiresFullPush = PendingSyncStore.requiresFullRowUpsert(
                userId = userId,
                table = PendingSyncStore.TABLE_MENUS,
                localId = local.id,
                cloudId = local.cloudId
            )
            val isPendingPush = repository.isMenuPendingPush(local.id, userId)
            val isCheckoutDeltaOnly = local.id in checkoutDeltaOnlyMenuIds && !requiresFullPush && matchedRemote != null
            val hasContentDiff = matchedRemote == null ||
                !matchedRemote.nama.trim().equals(local.nama.trim(), ignoreCase = false) ||
                !matchedRemote.kategori.trim().equals(local.kategori.trim(), ignoreCase = false) ||
                matchedRemote.hargaJual != local.hargaJual ||
                matchedRemote.isActive != local.isActive ||
                matchedRemote.isAvailable != local.isAvailable ||
                matchedRemote.hasAddOn != local.hasAddOn ||
                matchedRemote.resolvedIsProdukJadi() != local.isProdukJadi ||
                abs(matchedRemote.resolvedStokLangsung() - local.stokLangsung) > 1e-6 ||
                abs(matchedRemote.resolvedStokMinimumLangsung() - local.stokMinimumLangsung) > 1e-6 ||
                (local.isProdukJadi && matchedRemote.resolvedHargaModal(true) != local.hppLangsung)
            val hasUnsyncedLocalEdit = latestPengaturan.lastSyncTime > 0L &&
                local.updatedAt > latestPengaturan.lastSyncTime
            val shouldPush = (local.id !in rpcAdjustedMenuIds) && (
                requiresFullPush ||
                    matchedRemote == null ||
                    matchedRemote.updatedAt == 0L ||
                    (isPendingPush && !isCheckoutDeltaOnly) ||
                    (!isCheckoutDeltaOnly && (
                        local.updatedAt > matchedRemote.updatedAt ||
                            (hasUnsyncedLocalEdit && hasContentDiff && matchedRemote.updatedAt <= local.updatedAt + 30_000L)
                        ))
                )
            if (shouldPush) {
                pushedLocalMenuIds.add(local.id)
                val computedHpp = if (local.isProdukJadi) {
                    local.hppLangsung
                } else {
                    mwr.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                }
                val normalizedMenu = if (local.cloudId.equals(resolvedRemoteId, ignoreCase = false)) {
                    local
                } else {
                    local.copy(cloudId = resolvedRemoteId)
                }
                menuPushCandidates.add(
                    normalizedMenu to normalizedMenu.toSyncDto(userId, resolvedRemoteId, effectiveHpp = computedHpp)
                )
            }
        }
        if (menuPushCandidates.isNotEmpty()) {
            didPushAny = true
            menuPushCandidates.forEach { repository.beginMenuUpload(it.first.id) }
            try {
                val menuRes = upsertSchemaResilientIsolated(
                    supabase = supabase,
                    table = "menus",
                    items = menuPushCandidates.map { it.second },
                    onConflict = "id"
                )
                syncErrors.addAll(menuRes.errors)
                menuRes.succeededIndices.forEach { idx ->
                    val pushedPair = menuPushCandidates.getOrNull(idx) ?: return@forEach
                    val pushedMenu = pushedPair.first
                    markRemoteRowConfirmed(userId, "menus", pushedPair.second.id)
                    pushedFullMenuIds.add(pushedMenu.id)
                    repository.clearMenuPendingPush(pushedMenu.id, pushedMenu.updatedAt)
                }
            } finally {
                menuPushCandidates.forEach { repository.endMenuUpload(it.first.id) }
            }
        }

        // 2c-2. Push Add-On
        val remoteAddOnByLocalId = snapshot.remoteAddOns.filter { it.localId > 0L }.associateBy { it.localId }
        val remoteAddOnByName = snapshot.remoteAddOns.associateBy { it.nama.trim().lowercase() }
        val localAddOnsWithResep = repository.getAllAddOnsWithResepOnce()
        val localAddOnIdToRemoteId = mutableMapOf<Long, String>()
        val pushedLocalAddOnIds = mutableSetOf<Long>()
        val addOnPushItems = localAddOnsWithResep.mapNotNull { awr ->
            val local = awr.addOn
            val matchedRemote = remoteAddOnByLocalId[local.id]
                ?: remoteAddOnByName[local.nama.trim().lowercase()]
            val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                ?: deterministicRemoteId("add_ons", userId, local.id)
            localAddOnIdToRemoteId[local.id] = resolvedRemoteId
            cacheRemoteId("add_ons", userId, local.id, local.nama, resolvedRemoteId)
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_ADD_ONS, local.id)
            val isLocalNewer = matchedRemote == null || matchedRemote.updatedAt == 0L || local.updatedAt > matchedRemote.updatedAt
            val hasValueDiff = matchedRemote == null ||
                !matchedRemote.nama.trim().equals(local.nama.trim(), ignoreCase = false) ||
                matchedRemote.hargaTambahan != local.hargaTambahan ||
                matchedRemote.resolvedIsActive() != local.isActive
            if (isPending || (isLocalNewer && hasValueDiff)) {
                pushedLocalAddOnIds.add(local.id)
                local to local.toSyncDto(userId, resolvedRemoteId, local.updatedAt.takeIf { it > 0L } ?: now)
            } else null
        }
        if (addOnPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "add_ons", addOnPushItems.map { it.second }, onConflict = "id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushedAddOn = addOnPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(userId, PendingSyncStore.TABLE_ADD_ONS, pushedAddOn.id, pushedAddOn.updatedAt.takeIf { it > 0L } ?: now)
            }
        }

        val recipeDidPush = pushRecipeRelationsToCloud(
            supabase = supabase,
            userId = userId,
            snapshot = snapshot,
            localMenusWithResep = localMenusWithResep,
            localAddOnsWithResep = localAddOnsWithResep,
            localMenuIdToRemoteId = localMenuIdToRemoteId,
            localBahanIdToRemoteId = localBahanIdToRemoteId,
            localAddOnIdToRemoteId = localAddOnIdToRemoteId,
            pushedLocalMenuIds = pushedLocalMenuIds,
            pushedLocalAddOnIds = pushedLocalAddOnIds,
            syncErrors = syncErrors
        )
        return MasterPushOutcome(
            pushedFullBahanIds = pushedFullBahanIds,
            pushedFullMenuIds = pushedFullMenuIds,
            didPushAny = didPushAny || recipeDidPush
        )
    }

    private suspend fun pushRecipeRelationsToCloud(
        supabase: SupabaseClient,
        userId: String,
        snapshot: CloudSyncSnapshot,
        localMenusWithResep: List<MenuWithResep>,
        localAddOnsWithResep: List<AddOnWithResep>,
        localMenuIdToRemoteId: Map<Long, String>,
        localBahanIdToRemoteId: Map<Long, String>,
        localAddOnIdToRemoteId: Map<Long, String>,
        pushedLocalMenuIds: Set<Long>,
        pushedLocalAddOnIds: Set<Long>,
        syncErrors: MutableList<String>
    ): Boolean {
        var didMutate = false
        // 2d. Push Resep Menu
        val remoteResepByMenuId = snapshot.remoteResep.groupBy { it.menuId }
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

            for (stale in existingRemoteForMenu.filter { it.bahanBakuId !in desiredByBahanId }) {
                if (stale.id.isNotBlank()) {
                    didMutate = true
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
                val resolvedResepId = remoteByBahanId[remoteBahanId]?.id?.takeIf { it.isNotBlank() }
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
            didMutate = true
            val res = upsertSchemaResilientIsolated(supabase, "resep_menu", resepDtosToPush, onConflict = "id")
            syncErrors.addAll(res.errors)
        }

        // 2d-2. Push Resep Add-On
        val remoteResepAddOnByAddOnId = snapshot.remoteResepAddOn.groupBy { it.addOnId }
        val resepAddOnDtosToPush = mutableListOf<ResepAddOnSyncDto>()
        for (awr in localAddOnsWithResep) {
            val localAddOn = awr.addOn
            val remoteAddOnId = localAddOnIdToRemoteId[localAddOn.id] ?: continue
            val existingRemoteForAddOn = remoteResepAddOnByAddOnId[remoteAddOnId].orEmpty()
            val desiredItems = awr.resepList.mapNotNull { detail ->
                val remoteBahanId = localBahanIdToRemoteId[detail.resep.bahanId] ?: return@mapNotNull null
                if (detail.resep.jumlahPakai <= 0.0) return@mapNotNull null
                Triple(remoteBahanId, detail.resep.bahanId, detail.resep)
            }
            val desiredByBahanId = desiredItems.associate { it.first to it.third.jumlahPakai }
            val remoteByBahanId = existingRemoteForAddOn.associateBy { it.bahanBakuId }
            val hasLocalDiff = localAddOn.id in pushedLocalAddOnIds ||
                desiredItems.any { (bId, _, resep) ->
                    val r = remoteByBahanId[bId]
                    r == null || abs(r.jumlahPakai - resep.jumlahPakai) > 1e-6
                } ||
                existingRemoteForAddOn.any { it.bahanBakuId !in desiredByBahanId }
            if (!hasLocalDiff) continue

            for (stale in existingRemoteForAddOn.filter { it.bahanBakuId !in desiredByBahanId }) {
                if (stale.id.isNotBlank()) {
                    didMutate = true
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
            for ((remoteBahanId, localBahanId, resep) in desiredItems) {
                val resolvedId = remoteByBahanId[remoteBahanId]?.id?.takeIf { it.isNotBlank() }
                    ?: deterministicResepAddOnId(userId, remoteAddOnId, remoteBahanId)
                resepAddOnDtosToPush.add(
                    ResepAddOnSyncDto(
                        id = resolvedId,
                        userId = userId,
                        localId = resep.id,
                        addOnId = remoteAddOnId,
                        addOnLocalId = localAddOn.id,
                        bahanBakuId = remoteBahanId,
                        bahanBakuLocalId = localBahanId,
                        jumlahPakai = resep.jumlahPakai
                    )
                )
            }
        }
        if (resepAddOnDtosToPush.isNotEmpty()) {
            didMutate = true
            val res = upsertSchemaResilientIsolated(supabase, "resep_add_on", resepAddOnDtosToPush, onConflict = "id")
            syncErrors.addAll(res.errors)
        }

        // 2d-3. Push Menu-AddOn Cross Ref
        val remoteMenuAddOnByMenuId = snapshot.remoteMenuAddOnRefs.groupBy { it.menuId }
        val menuAddOnDtosToPush = mutableListOf<MenuAddOnCrossRefSyncDto>()
        for (mwr in localMenusWithResep) {
            val localMenu = mwr.menu
            val remoteMenuId = localMenuIdToRemoteId[localMenu.id] ?: continue
            val existingRemoteForMenu = remoteMenuAddOnByMenuId[remoteMenuId].orEmpty()
            val desiredPairs = if (localMenu.hasAddOn) {
                mwr.allowedAddOns.mapNotNull { addOn ->
                    val remoteAddOnId = localAddOnIdToRemoteId[addOn.id] ?: return@mapNotNull null
                    remoteAddOnId to addOn.id
                }.distinctBy { it.first }
            } else emptyList()
            val desiredRemoteAddOnIds = desiredPairs.map { it.first }.toSet()
            val remoteByAddOnId = existingRemoteForMenu.associateBy { it.addOnId }
            val hasLocalDiff = localMenu.id in pushedLocalMenuIds ||
                desiredRemoteAddOnIds.any { it !in remoteByAddOnId } ||
                existingRemoteForMenu.any { it.addOnId !in desiredRemoteAddOnIds }
            if (!hasLocalDiff) continue

            for (stale in existingRemoteForMenu.filter { it.addOnId !in desiredRemoteAddOnIds }) {
                if (stale.id.isNotBlank()) {
                    didMutate = true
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
            for ((remoteAddOnId, localAddOnId) in desiredPairs) {
                val resolvedId = remoteByAddOnId[remoteAddOnId]?.id?.takeIf { it.isNotBlank() }
                    ?: deterministicMenuAddOnId(userId, remoteMenuId, remoteAddOnId)
                menuAddOnDtosToPush.add(
                    MenuAddOnCrossRefSyncDto(
                        id = resolvedId,
                        userId = userId,
                        menuId = remoteMenuId,
                        menuLocalId = localMenu.id,
                        addOnId = remoteAddOnId,
                        addOnLocalId = localAddOnId
                    )
                )
            }
        }
        if (menuAddOnDtosToPush.isNotEmpty()) {
            didMutate = true
            val res = upsertSchemaResilientIsolated(supabase, "menu_add_on_cross_ref", menuAddOnDtosToPush, onConflict = "id")
            syncErrors.addAll(res.errors)
        }
        return didMutate
    }

    private suspend fun pushOperationalLogsToCloud(
        supabase: SupabaseClient,
        repository: PosRepository,
        userId: String,
        snapshot: CloudSyncSnapshot,
        latestPengaturan: PengaturanToko,
        now: Long,
        syncErrors: MutableList<String>
    ): Boolean {
        var didPushAny = false
        val resolvedKasirDefault = if (latestPengaturan.activeRole == "KARYAWAN" && latestPengaturan.hasOwnerPin()) {
            latestPengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
        } else {
            latestPengaturan.resolvedNamaPemilik()
        }
        val wasteToPush = repository.getAllLogWasteOnce().mapNotNull { local ->
            val localBaseName = local.namaBahan.removeSuffix("(Produk Jadi)").trim()
            val alreadyRemote = snapshot.remoteWasteLogs.any { remote ->
                val remoteBaseName = remote.namaItem.removeSuffix("(Produk Jadi)").trim()
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                (local.cloudId.isNotBlank() && remoteCloudId.equals(local.cloudId, ignoreCase = true)) ||
                    (remote.cloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(remote.tanggal - local.waktu) <= 2000L) ||
                    (remoteBaseName.equals(localBaseName, ignoreCase = true) &&
                        abs(remote.tanggal - local.waktu) <= 2000L &&
                        abs(remote.jumlah - local.jumlahRusak) <= 1e-6)
            }
            if (alreadyRemote) null else {
                val tipeItem = if (local.namaBahan.contains("(Produk Jadi)", ignoreCase = true)) "Produk Jadi" else "Bahan Baku"
                local.toSyncDto(
                    userId = userId,
                    remoteId = local.cloudId.trim().ifBlank { deterministicRemoteId("waste_log", userId, local.id) },
                    tipeItem = tipeItem,
                    namaKasir = resolvedKasirDefault
                )
            }
        }
        if (wasteToPush.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "waste_log", wasteToPush, onConflict = "user_id,cloud_id")
            syncErrors.addAll(res.errors)
        }

        val logStokToPush = repository.getAllLogStokOnce().mapNotNull { local ->
            val alreadyRemote = snapshot.remoteLogStok.any { remote ->
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                (local.cloudId.isNotBlank() && remoteCloudId.equals(local.cloudId, ignoreCase = true)) ||
                    (remote.cloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(remote.waktu - local.waktu) <= 2000L) ||
                    (remote.namaItem.trim().equals(local.namaItem.trim(), ignoreCase = true) &&
                        remote.resolvedTipeAksi().equals(local.tipeAksi, ignoreCase = true) &&
                        abs(remote.waktu - local.waktu) <= 2000L &&
                        abs(remote.resolvedJumlahTambah() - local.jumlahTambah) <= 1e-6)
            }
            if (alreadyRemote) null else {
                local.toSyncDto(
                    userId = userId,
                    remoteId = local.cloudId.trim().ifBlank { deterministicRemoteId("log_stok", userId, local.id) }
                )
            }
        }
        if (logStokToPush.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "log_stok", logStokToPush, onConflict = "user_id,cloud_id")
            syncErrors.addAll(res.errors)
        }

        val shiftPushItems = repository.getAllShiftsOnce().mapNotNull { local ->
            val effectiveShiftDeviceId = local.deviceId.ifBlank { repository.deviceId }
            val matchedRemote = snapshot.remoteShifts.firstOrNull { remote ->
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                (local.cloudId.isNotBlank() && remoteCloudId.equals(local.cloudId, ignoreCase = true)) ||
                    (remote.deviceId.isNotBlank() && remote.deviceId == effectiveShiftDeviceId &&
                        remote.localId > 0L && remote.localId == local.id &&
                        abs(remote.waktuBuka - local.waktuBuka) <= 2000L) ||
                    (remote.deviceId.isBlank() && abs(remote.waktuBuka - local.waktuBuka) <= 2000L &&
                        remote.namaKasir.trim().equals(local.namaKasir.trim(), ignoreCase = true))
            }
            val resolvedRemoteId = matchedRemote?.id?.takeIf { it.isNotBlank() }
                ?: local.cloudId.trim().ifBlank { deterministicRemoteId("shift_kasir", userId, local.id) }
            cacheRemoteId("shift_kasir", userId, local.id, "", resolvedRemoteId)
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_SHIFT, local.id, local.cloudId)
            val needsPush = isPending ||
                matchedRemote == null ||
                matchedRemote.status != local.status ||
                matchedRemote.waktuTutup != local.waktuTutup ||
                matchedRemote.totalPenjualanTunai != local.totalPenjualanTunai ||
                (matchedRemote.totalPenjualanQris.takeIf { it > 0L } ?: matchedRemote.totalPenjualanNonTunai) != local.totalPenjualanQris ||
                (matchedRemote.totalKasKecilCash.takeIf { it > 0L } ?: matchedRemote.totalPengeluaranKas) != local.totalKasKecilCash ||
                matchedRemote.uangDiharapkan != local.uangDiharapkan ||
                matchedRemote.uangFisikAkhir != local.uangFisikAkhir ||
                (if (matchedRemote.selisih != 0L) matchedRemote.selisih else matchedRemote.selisihKas) != local.selisih ||
                matchedRemote.jumlahTransaksi != local.jumlahTransaksi ||
                matchedRemote.catatanTutup.ifBlank { matchedRemote.catatan } != local.catatanTutup ||
                (matchedRemote.deviceId.isBlank() && effectiveShiftDeviceId.isNotBlank())
            if (needsPush) {
                local to local.copy(deviceId = effectiveShiftDeviceId).toSyncDto(
                    userId = userId,
                    remoteId = resolvedRemoteId,
                    updatedAt = local.updatedAt.takeIf { it > 0L } ?: now
                )
            } else null
        }
        if (shiftPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "shift_kasir", shiftPushItems.map { it.second }, onConflict = "id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushed = shiftPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(
                    userId = userId,
                    table = PendingSyncStore.TABLE_SHIFT,
                    localId = pushed.id,
                    cloudId = pushed.cloudId,
                    pushedUpdatedAt = pushed.updatedAt.takeIf { it > 0L } ?: now
                )
            }
        }

        val holdPushItems = repository.getAllHoldOrdersOnce().mapNotNull { local ->
            val matchedRemote = snapshot.remoteHoldOrders.firstOrNull { remote ->
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                val rWaktu = remote.resolvedWaktuHold()
                val rLabel = remote.resolvedLabel()
                (local.cloudId.isNotBlank() && remoteCloudId.equals(local.cloudId, ignoreCase = true)) ||
                    (remote.cloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(rWaktu - local.waktuHold) <= 2000L) ||
                    (remote.cloudId.isBlank() && abs(rWaktu - local.waktuHold) <= 2000L &&
                        rLabel.equals(local.namaPelangganAtauMeja.trim(), ignoreCase = true))
            }
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_HOLD_ORDERS, local.id, local.cloudId)
            if (!isPending && matchedRemote != null) null else {
                val resolvedRemoteId = local.cloudId.trim().ifBlank { deterministicRemoteId("hold_orders", userId, local.id) }
                cacheRemoteId("hold_orders", userId, local.id, "", resolvedRemoteId)
                local to local.toSyncDto(userId, resolvedRemoteId, local.updatedAt.takeIf { it > 0L } ?: now)
            }
        }
        if (holdPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "hold_orders", holdPushItems.map { it.second }, onConflict = "user_id,cloud_id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushed = holdPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(
                    userId = userId,
                    table = PendingSyncStore.TABLE_HOLD_ORDERS,
                    localId = pushed.id,
                    cloudId = pushed.cloudId,
                    pushedUpdatedAt = pushed.updatedAt.takeIf { it > 0L } ?: now
                )
            }
        }

        val pengeluaranPushItems = repository.getAllPengeluaranKasOnce().mapNotNull { local ->
            val alreadyRemote = snapshot.remotePengeluaranKas.any { remote ->
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                val remoteWaktu = if (remote.waktu > 0L) remote.waktu else remote.tanggal
                (local.cloudId.isNotBlank() && remoteCloudId.equals(local.cloudId, ignoreCase = true)) ||
                    (remote.cloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(remoteWaktu - local.waktu) <= 2000L) ||
                    (remote.nominal == local.nominal &&
                        remote.keterangan.trim().equals(local.keterangan.trim(), ignoreCase = true) &&
                        abs(remoteWaktu - local.waktu) <= 2000L)
            }
            val isPending = PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_PENGELUARAN, local.id, local.cloudId)
            if (!isPending && alreadyRemote) null else {
                local to local.toSyncDto(
                    userId = userId,
                    remoteId = local.cloudId.trim().ifBlank { deterministicRemoteId("pengeluaran_kas", userId, local.id) },
                    updatedAt = now
                )
            }
        }
        if (pengeluaranPushItems.isNotEmpty()) {
            didPushAny = true
            val res = upsertSchemaResilientIsolated(supabase, "pengeluaran_kas", pengeluaranPushItems.map { it.second }, onConflict = "user_id,cloud_id")
            syncErrors.addAll(res.errors)
            res.succeededIndices.forEach { idx ->
                val pushed = pengeluaranPushItems.getOrNull(idx)?.first ?: return@forEach
                PendingSyncStore.clearPendingIfNotNewer(
                    userId = userId,
                    table = PendingSyncStore.TABLE_PENGELUARAN,
                    localId = pushed.id,
                    cloudId = pushed.cloudId,
                    pushedUpdatedAt = now
                )
            }
        }
        return didPushAny
    }

    suspend fun syncHoldOrdersOnly(
        repository: PosRepository,
        userIdOverride: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val pengaturan = repository.getPengaturanOnce()
        val userId = (userIdOverride ?: pengaturan.userId).trim()
        if (!isConfigured() || userId.isBlank() || userId.startsWith("local-skip")) {
            return@withContext Result.success(Unit)
        }
        syncMutex.withLock {
            runCatchingCancellable {
                val supabase = requireClient()
                ensureActiveSessionForSync(supabase, userId)

                // 1. UPLOAD FIRST: flush pending hold_orders tombstones and pending local hold orders
                val holdTombstones = SyncDeleteTombstoneStore.getTombstones(userId)
                    .filter { it.table == "hold_orders" }
                for (tombstone in holdTombstones) {
                    deleteRemoteHoldOrderInternal(
                        supabase = supabase,
                        userId = userId,
                        localId = tombstone.localId,
                        cloudId = tombstone.cloudId,
                        remoteId = tombstone.remoteId,
                        waktuHold = tombstone.timestampKey,
                        label = tombstone.nameKey
                    )
                    SyncDeleteTombstoneStore.removeTombstone(userId, tombstone.id)
                }

                val now = System.currentTimeMillis()
                val pendingHoldItems = repository.getAllHoldOrdersOnce().mapNotNull { local ->
                    val isPending = PendingSyncStore.isPending(
                        userId = userId,
                        table = PendingSyncStore.TABLE_HOLD_ORDERS,
                        localId = local.id,
                        cloudId = local.cloudId
                    )
                    if (!isPending) {
                        null
                    } else {
                        val resolvedRemoteId = local.cloudId.trim()
                            .ifBlank { deterministicRemoteId("hold_orders", userId, local.id) }
                        cacheRemoteId("hold_orders", userId, local.id, "", resolvedRemoteId)
                        local to local.toSyncDto(
                            userId = userId,
                            remoteId = resolvedRemoteId,
                            updatedAt = local.updatedAt.takeIf { it > 0L } ?: now
                        )
                    }
                }
                if (pendingHoldItems.isNotEmpty()) {
                    val res = upsertSchemaResilientIsolated(
                        supabase = supabase,
                        table = "hold_orders",
                        items = pendingHoldItems.map { it.second },
                        onConflict = "user_id,cloud_id"
                    )
                    res.succeededIndices.forEach { idx ->
                        val pushed = pendingHoldItems.getOrNull(idx)?.first ?: return@forEach
                        PendingSyncStore.clearPendingIfNotNewer(
                            userId = userId,
                            table = PendingSyncStore.TABLE_HOLD_ORDERS,
                            localId = pushed.id,
                            cloudId = pushed.cloudId,
                            pushedUpdatedAt = pushed.updatedAt.takeIf { it > 0L } ?: now
                        )
                    }
                    if (res.errors.isNotEmpty()) {
                        throw IllegalStateException(formatAggregatedSyncError(res.errors))
                    }
                }

                // 2. PULL LATER: fetch ONLY hold_orders & web_orders, ignore tombstones, merge into Room
                val holdOrdersOut = fetchHoldOrdersAndWebOrdersResilient(supabase, userId)
                if (holdOrdersOut.errorReason != null) {
                    throw IllegalStateException(holdOrdersOut.errorReason)
                }
                val remainingTombstones = SyncDeleteTombstoneStore.getTombstones(userId)
                repository.mergeHoldOrdersOnly(
                    remoteHoldOrders = holdOrdersOut.rows,
                    pruneMissingSyncedHoldOrders = holdOrdersOut.succeeded,
                    tombstones = remainingTombstones
                )
                Unit
            }.mapFailureFriendly("Gagal menyegarkan Hold Order")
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

                ensureActiveSessionForSync(supabase, userId)

                val authEmail = runCatchingCancellable {
                    resolveCurrentAuthEmail(supabase, refreshFromServer = true)
                }.getOrNull()
                if (!authEmail.isNullOrBlank() && !authEmail.equals(pengaturan.userEmail.trim(), ignoreCase = true)) {
                    runCatchingCancellable { repository.updateLocalUserEmail(authEmail) }
                }

                val syncErrors = mutableListOf<String>()

                // 1. Flush delete tombstones FIRST
                val preTombstoneCount = SyncDeleteTombstoneStore.getTombstones(userId).size
                runCatchingCancellable { flushPendingDeleteTombstones(supabase, userId) }
                    .onFailure { err -> syncErrors.add("hapus_cloud: ${conciseSyncError(err)}") }
                val pendingTombstones = SyncDeleteTombstoneStore.getTombstones(userId)
                val didDeleteRemote = pendingTombstones.size < preTombstoneCount

                // 2. Read-only snapshot lookup into memory ONLY (NO Room merge yet — Upload First!)
                val prePushSnapshot = fetchCloudSyncSnapshot(
                    supabase = supabase,
                    userId = userId,
                    pendingTombstones = pendingTombstones
                )
                if (prePushSnapshot.allFetchesFailed()) {
                    val sampleErr = prePushSnapshot.failedTableErrors.values.firstOrNull() ?: "periksa koneksi internet"
                    throw IllegalStateException("Gagal mengunduh data dari server: $sampleErr")
                }

                if (!authEmail.isNullOrBlank()) {
                    val remoteProfileEmail = prePushSnapshot.remoteProfiles.firstOrNull()?.email?.trim().orEmpty()
                    if (!authEmail.equals(remoteProfileEmail, ignoreCase = true)) {
                        runCatchingCancellable {
                            syncEmailToProfile(
                                userId = userId,
                                confirmedEmail = authEmail,
                                username = pengaturan.username.ifBlank { prePushSnapshot.remoteProfiles.firstOrNull()?.username.orEmpty() },
                                context = null
                            )
                        }
                    }
                }

                // 3. UPLOAD FIRST: Push all pending master data & recipes BEFORE transactions & BEFORE Pull!
                val unsyncedTransaksi = repository.getAllTransaksiWithDetailsOnce()
                    .filter { !it.transaksi.isSynced }
                val (pendingBahanDeltas, pendingMenuDeltas) = collectPendingOfflineStockDeltas(
                    unsyncedTransaksi = unsyncedTransaksi,
                    remoteTransaksi = prePushSnapshot.remoteTransaksi
                )

                val pushStartedAt = System.currentTimeMillis()
                val latestPengaturan = repository.getPengaturanOnce()
                val masterOutcome = pushMasterAndRecipesToCloud(
                    supabase = supabase,
                    repository = repository,
                    userId = userId,
                    snapshot = prePushSnapshot,
                    latestPengaturan = latestPengaturan,
                    now = pushStartedAt,
                    checkoutDeltaOnlyBahanIds = pendingBahanDeltas.keys,
                    checkoutDeltaOnlyMenuIds = pendingMenuDeltas.keys,
                    syncErrors = syncErrors
                )

                // 4. Push offline transactions & RPC stock deltas (skipping items already upserted with
                // full post-checkout stock in step 3 so there is zero double deduction or -1 overwrite).
                val (rpcAdjustedBahanIds, rpcAdjustedMenuIds) = syncPendingOfflineTransactionsAndDeltas(
                    supabase = supabase,
                    repository = repository,
                    userId = userId,
                    remoteTransaksi = prePushSnapshot.remoteTransaksi,
                    syncErrors = syncErrors,
                    skipDeltaForBahanIds = masterOutcome.pushedFullBahanIds,
                    skipDeltaForMenuIds = masterOutcome.pushedFullMenuIds
                )

                // 5. Push pending operational logs, shifts, hold orders, & kas kecil
                val logsDidPush = pushOperationalLogsToCloud(
                    supabase = supabase,
                    repository = repository,
                    userId = userId,
                    snapshot = prePushSnapshot,
                    latestPengaturan = latestPengaturan,
                    now = pushStartedAt,
                    syncErrors = syncErrors
                )

                // Strict Upload-First Gate: NEVER pull & merge remote data if any local upload failed!
                if (syncErrors.isNotEmpty()) {
                    throw IllegalStateException(formatAggregatedSyncError(syncErrors))
                }

                // 6. PULL LATER: Refresh snapshot after push phase completes (if anything mutated cloud)
                // then merge remote updates safely into Room.
                val didMutateCloud = didDeleteRemote ||
                    masterOutcome.didPushAny ||
                    unsyncedTransaksi.isNotEmpty() ||
                    rpcAdjustedBahanIds.isNotEmpty() ||
                    rpcAdjustedMenuIds.isNotEmpty() ||
                    logsDidPush

                val pullSnapshot = if (didMutateCloud) {
                    val refreshed = fetchCloudSyncSnapshot(
                        supabase = supabase,
                        userId = userId,
                        pendingTombstones = pendingTombstones
                    )
                    if (refreshed.allFetchesFailed()) prePushSnapshot else refreshed
                } else {
                    prePushSnapshot
                }

                pullSnapshot.failedTableErrors.forEach { (table, reason) ->
                    syncErrors.add("tarik $table: $reason")
                }

                val mergeErrors = repository.mergePulledCloudUpdatesWithReport(
                    remoteProfile = pullSnapshot.remoteProfiles.firstOrNull(),
                    remoteMenus = pullSnapshot.remoteMenus,
                    remoteBahan = pullSnapshot.remoteBahan,
                    remoteKategori = pullSnapshot.remoteKategori,
                    remoteResep = pullSnapshot.remoteResep,
                    remoteKaryawan = pullSnapshot.remoteKaryawan,
                    remoteWasteLogs = pullSnapshot.remoteWasteLogs,
                    remotePengeluaranKas = pullSnapshot.remotePengeluaranKas,
                    remoteAddOns = pullSnapshot.remoteAddOns,
                    remoteResepAddOn = pullSnapshot.remoteResepAddOn,
                    remoteMenuAddOnRefs = pullSnapshot.remoteMenuAddOnRefs,
                    remoteShifts = pullSnapshot.remoteShifts,
                    remoteLogStok = pullSnapshot.remoteLogStok,
                    remoteHoldOrders = pullSnapshot.remoteHoldOrders,
                    remoteTransaksi = pullSnapshot.remoteTransaksi,
                    fetchStatus = pullSnapshot.toCloudFetchStatus(),
                    pendingTombstones = pendingTombstones,
                    pruneMissingSyncedHoldOrders = pullSnapshot.holdOrdersFetchSucceeded
                )
                syncErrors.addAll(mergeErrors)

                if (syncErrors.isNotEmpty()) {
                    throw IllegalStateException(formatAggregatedSyncError(syncErrors))
                }

                val completedAt = System.currentTimeMillis()
                repository.updateLastSyncTime(completedAt)
                completedAt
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

                ensureActiveSessionForSync(supabase, cleanUserId)

                val snapshot = fetchCloudSyncSnapshot(
                    supabase = supabase,
                    userId = cleanUserId
                )
                if (snapshot.allFetchesFailed()) {
                    val sampleErr = snapshot.failedTableErrors.values.firstOrNull()
                        ?: "tabel toko di cloud belum tersedia atau tidak terjangkau"
                    throw IllegalStateException("Gagal mengunduh data awal dari server: $sampleErr")
                }

                val pullErrors = mutableListOf<String>()
                snapshot.failedTableErrors.forEach { (table, reason) ->
                    pullErrors.add("tarik $table: $reason")
                }

                val importErrors = repository.importPulledCloudDataWithReport(
                    remoteProfile = snapshot.remoteProfiles.firstOrNull(),
                    remoteMenus = snapshot.remoteMenus,
                    remoteBahan = snapshot.remoteBahan,
                    remoteTransaksi = snapshot.remoteTransaksi,
                    remoteKategori = snapshot.remoteKategori,
                    remoteResep = snapshot.remoteResep,
                    remoteKaryawan = snapshot.remoteKaryawan,
                    remoteWasteLogs = snapshot.remoteWasteLogs,
                    remotePengeluaranKas = snapshot.remotePengeluaranKas,
                    remoteAddOns = snapshot.remoteAddOns,
                    remoteResepAddOn = snapshot.remoteResepAddOn,
                    remoteMenuAddOnRefs = snapshot.remoteMenuAddOnRefs,
                    remoteShifts = snapshot.remoteShifts,
                    remoteLogStok = snapshot.remoteLogStok,
                    remoteHoldOrders = snapshot.remoteHoldOrders,
                    fetchStatus = snapshot.toCloudFetchStatus()
                )
                pullErrors.addAll(importErrors)

                if (pullErrors.isNotEmpty()) {
                    throw IllegalStateException(formatAggregatedSyncError(pullErrors))
                }

                val syncTime = System.currentTimeMillis()
                repository.updateLastSyncTime(syncTime)
                syncTime
            }.mapFailureFriendly("Gagal mengunduh data toko dari cloud")
        }
    }

    suspend fun renameRemoteKategori(
        userId: String,
        oldName: String,
        newName: String,
        kategori: Kategori? = null,
        affectedMenus: List<Menu> = emptyList(),
        repository: PosRepository? = null
    ): Boolean {
        val cleanUserId = userId.trim()
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanOld.isBlank() || cleanNew.isBlank()) return false
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val now = System.currentTimeMillis()
                    supabase.postgrest.from("kategori").update(
                        {
                            set("nama", cleanNew)
                            set("updated_at", now)
                        }
                    ) {
                        filter {
                            eq("user_id", cleanUserId)
                            ilike("nama", cleanOld)
                        }
                    }
                    if (kategori != null) {
                        val remoteId = resolveRemoteId("kategori", cleanUserId, kategori.id, cleanNew)
                        cacheRemoteId("kategori", cleanUserId, kategori.id, cleanNew, remoteId)
                        upsertSchemaResilient(
                            supabase = supabase,
                            table = "kategori",
                            items = listOf(kategori.copy(nama = cleanNew).toSyncDto(cleanUserId, remoteId, kategori.updatedAt.takeIf { it > 0L } ?: now)),
                            onConflict = "id"
                        )
                    }
                    supabase.postgrest.from("menus").update(
                        {
                            set("kategori", cleanNew)
                            set("updated_at", now)
                        }
                    ) {
                        filter {
                            eq("user_id", cleanUserId)
                            ilike("kategori", cleanOld)
                        }
                    }
                    if (affectedMenus.isNotEmpty() && repository != null) {
                        val allWithResep = repository.getAllMenusWithResepOnce().associateBy { it.menu.id }
                        val menuDtos = affectedMenus.map { menu ->
                            val remoteId = menu.cloudId.trim().ifBlank {
                                resolveRemoteId("menus", cleanUserId, menu.id, menu.nama)
                            }
                            cacheRemoteId("menus", cleanUserId, menu.id, menu.nama, remoteId)
                            val mwr = allWithResep[menu.id]
                            val computedHpp = if (menu.isProdukJadi) {
                                menu.hppLangsung
                            } else {
                                mwr?.resepList?.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }?.roundToLong() ?: 0L
                            }
                            menu.copy(kategori = cleanNew).toSyncDto(cleanUserId, remoteId, effectiveHpp = computedHpp)
                        }
                        upsertSchemaResilient(supabase, "menus", menuDtos, onConflict = "id")
                    }
                    evictNameOnlyCache("kategori", cleanUserId, cleanOld)
                    true
                }.onFailure { err ->
                    com.example.util.StartupCrashLogger.logException(null, "RenameRemoteKategori", err)
                }.getOrDefault(false)
            }
        }
    }

    private suspend fun deleteRemoteKategoriInternal(
        supabase: SupabaseClient,
        userId: String,
        nama: String,
        localKategoriId: Long = 0L,
        remoteId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanRemoteId = remoteId.trim()
        val remoteKategori = supabase.postgrest.from("kategori")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<KategoriSyncDto>()
        val targetIds = buildSet {
            remoteKategori.filter {
                (cleanRemoteId.isNotBlank() && it.id.equals(cleanRemoteId, ignoreCase = true)) ||
                    (localKategoriId > 0L && it.localId == localKategoriId) ||
                    (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
            if (localKategoriId > 0L) add(deterministicRemoteId("kategori", cleanUserId, localKategoriId))
        }
        for (rid in targetIds) {
            supabase.postgrest.from("kategori").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("kategori", cleanUserId, localId = localKategoriId, nama = cleanNama, remoteId = rid)
        }
        if (cleanNama.isNotBlank()) {
            supabase.postgrest.from("kategori").delete {
                filter {
                    eq("user_id", cleanUserId)
                    ilike("nama", cleanNama)
                }
            }
        }
        evictRemoteId("kategori", cleanUserId, localId = localKategoriId, nama = cleanNama, remoteId = cleanRemoteId)
    }

    suspend fun deleteRemoteKategori(userId: String, nama: String, localKategoriId: Long = 0L) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank() || (cleanNama.isBlank() && localKategoriId <= 0L)) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemoteKategoriInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        nama = cleanNama,
                        localKategoriId = localKategoriId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "kategori",
                        localId = localKategoriId,
                        nameKey = cleanNama
                    )
                }
            }
        }
    }

    private suspend fun deleteRemoteMenuInternal(
        supabase: SupabaseClient,
        userId: String,
        localMenuId: Long,
        nama: String,
        remoteId: String = "",
        cloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanRemoteId = remoteId.trim()
        val cleanCloudId = cloudId.trim()
        val remoteMenus = supabase.postgrest.from("menus")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<MenuSyncDto>()
        val targetIds = buildSet {
            remoteMenus.filter {
                (cleanCloudId.isNotBlank() &&
                    (it.cloudId.equals(cleanCloudId, ignoreCase = true) ||
                        it.id.equals(cleanCloudId, ignoreCase = true))) ||
                    (cleanRemoteId.isNotBlank() &&
                        (it.id.equals(cleanRemoteId, ignoreCase = true) ||
                            it.cloudId.equals(cleanRemoteId, ignoreCase = true))) ||
                    (localMenuId > 0L && it.localId == localMenuId) ||
                    (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
            if (cleanCloudId.isNotBlank()) add(cleanCloudId)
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
            supabase.postgrest.from("menus").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("menus", cleanUserId, localId = localMenuId, nama = cleanNama, remoteId = rid)
        }
        evictRemoteId("menus", cleanUserId, localId = localMenuId, nama = cleanNama, remoteId = cleanRemoteId.ifBlank { cleanCloudId })
    }

    suspend fun deleteRemoteMenu(
        userId: String,
        localMenuId: Long,
        nama: String,
        cloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanCloudId = cloudId.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemoteMenuInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localMenuId = localMenuId,
                        nama = cleanNama,
                        cloudId = cleanCloudId
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "menus",
                        remoteIds = setOfNotNull(cleanCloudId.takeIf { it.isNotBlank() }),
                        cloudId = cleanCloudId,
                        localId = localMenuId,
                        nameKey = cleanNama
                    )
                }
            }
        }
    }

    private suspend fun deleteRemoteBahanInternal(
        supabase: SupabaseClient,
        userId: String,
        localBahanId: Long,
        nama: String,
        remoteId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanRemoteId = remoteId.trim()
        val remoteBahan = supabase.postgrest.from("bahan_baku")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<BahanBakuSyncDto>()
        val targetIds = buildSet {
            remoteBahan.filter {
                (cleanRemoteId.isNotBlank() && it.id.equals(cleanRemoteId, ignoreCase = true)) ||
                    (localBahanId > 0L && it.localId == localBahanId) ||
                    (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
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
            supabase.postgrest.from("bahan_baku").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("bahan_baku", cleanUserId, localId = localBahanId, nama = cleanNama, remoteId = rid)
        }
        evictRemoteId("bahan_baku", cleanUserId, localId = localBahanId, nama = cleanNama, remoteId = cleanRemoteId)
    }

    suspend fun deleteRemoteBahan(userId: String, localBahanId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemoteBahanInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localBahanId = localBahanId,
                        nama = cleanNama
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "bahan_baku",
                        localId = localBahanId,
                        nameKey = cleanNama
                    )
                }
            }
        }
    }

    private suspend fun deleteRemoteKaryawanInternal(
        supabase: SupabaseClient,
        userId: String,
        localKaryawanId: Long,
        nama: String,
        remoteId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        val cleanRemoteId = remoteId.trim()
        val remoteKaryawan = supabase.postgrest.from("karyawan")
            .select { filter { eq("user_id", cleanUserId) } }
            .decodeList<KaryawanSyncDto>()
        val targetIds = buildSet {
            remoteKaryawan.filter {
                (cleanRemoteId.isNotBlank() && it.id.equals(cleanRemoteId, ignoreCase = true)) ||
                    (localKaryawanId > 0L && it.localId == localKaryawanId) ||
                    (cleanNama.isNotBlank() && it.nama.trim().equals(cleanNama, ignoreCase = true))
            }.forEach { if (it.id.isNotBlank()) add(it.id) }
            if (cleanRemoteId.isNotBlank()) add(cleanRemoteId)
            if (localKaryawanId > 0L) add(deterministicRemoteId("karyawan", cleanUserId, localKaryawanId))
        }
        for (rid in targetIds) {
            supabase.postgrest.from("karyawan").delete {
                filter {
                    eq("user_id", cleanUserId)
                    eq("id", rid)
                }
            }
            evictRemoteId("karyawan", cleanUserId, localId = localKaryawanId, nama = cleanNama, remoteId = rid)
        }
        evictRemoteId("karyawan", cleanUserId, localId = localKaryawanId, nama = cleanNama, remoteId = cleanRemoteId)
    }

    suspend fun deleteRemoteKaryawan(userId: String, localKaryawanId: Long, nama: String) {
        val cleanUserId = userId.trim()
        val cleanNama = nama.trim()
        if (!isConfigured() || cleanUserId.isBlank()) return
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    deleteRemoteKaryawanInternal(
                        supabase = supabase,
                        userId = cleanUserId,
                        localKaryawanId = localKaryawanId,
                        nama = cleanNama
                    )
                }.onSuccess {
                    SyncDeleteTombstoneStore.clearMatchingOnSuccess(
                        userId = cleanUserId,
                        table = "karyawan",
                        localId = localKaryawanId,
                        nameKey = cleanNama
                    )
                }
            }
        }
    }

    private fun clearUserRemoteIdCache(userId: String) {
        val cleanUser = userId.trim()
        if (cleanUser.isBlank()) return
        remoteIdCache.entries.removeIf { (k, _) -> k.contains(":$cleanUser:") }
        remoteIdReverseCache.entries.removeIf { (k, _) -> k.contains(":$cleanUser:") }
    }

    private suspend fun deleteAllRowsForUserInTable(
        supabase: SupabaseClient,
        userId: String,
        table: String
    ) {
        val cleanUserId = userId.trim()
        runCatchingCancellable {
            withAuthSessionRetry(supabase, cleanUserId) {
                supabase.postgrest.from(table).delete {
                    filter {
                        eq("user_id", cleanUserId)
                    }
                }
            }
        }.onFailure { err ->
            if (!isMissingTableError(err)) {
                throw err
            }
        }
    }

    suspend fun deleteAllUserTransaksiCloudData(userId: String): Result<Unit> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(Unit)
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)
                    val operationalTables = listOf(
                        "transaksi",
                        "hold_orders",
                        "pengeluaran_kas",
                        "waste_log",
                        "log_stok",
                        "shift_kasir"
                    )
                    operationalTables.forEach { table ->
                        deleteAllRowsForUserInTable(supabase, cleanUserId, table)
                    }
                    Unit
                }.mapFailureFriendly("Gagal menghapus riwayat transaksi di cloud")
            }
        }
    }

    suspend fun resetAllUserCloudData(
        userId: String,
        resetProfile: PengaturanToko,
        baseCategories: List<Kategori>
    ): Result<Unit> {
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) {
            return Result.success(Unit)
        }
        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                runCatchingCancellable {
                    val supabase = requireClient()
                    ensureActiveSessionForSync(supabase, cleanUserId)

                    val tablesInDeleteOrder = listOf(
                        "resep_menu",
                        "resep_add_on",
                        "menu_add_on_cross_ref",
                        "transaksi",
                        "hold_orders",
                        "pengeluaran_kas",
                        "waste_log",
                        "log_stok",
                        "shift_kasir",
                        "menus",
                        "add_ons",
                        "bahan_baku",
                        "kategori",
                        "karyawan"
                    )
                    tablesInDeleteOrder.forEach { table ->
                        deleteAllRowsForUserInTable(supabase, cleanUserId, table)
                    }

                    clearUserRemoteIdCache(cleanUserId)
                    SyncDeleteTombstoneStore.clearAllForUser(cleanUserId)

                    val now = resetProfile.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    val authEmail = resolveCurrentAuthEmail(supabase, refreshFromServer = false)
                    val effectiveEmail = authEmail ?: resetProfile.userEmail.trim()
                    upsertSchemaResilient(
                        supabase = supabase,
                        table = "profiles",
                        items = listOf(
                            resetProfile.toProfileDto(
                                userId = cleanUserId,
                                updatedAt = now,
                                emailOverride = effectiveEmail
                            )
                        ),
                        onConflict = "id"
                    )

                    if (baseCategories.isNotEmpty()) {
                        val kategoriDtos = baseCategories.map { kat ->
                            val remoteId = deterministicRemoteId("kategori", cleanUserId, kat.id)
                            cacheRemoteId("kategori", cleanUserId, kat.id, kat.nama, remoteId)
                            kat.toSyncDto(cleanUserId, remoteId, kat.updatedAt.takeIf { it > 0L } ?: now)
                        }
                        upsertSchemaResilientIsolated(supabase, "kategori", kategoriDtos, onConflict = "id")
                    }
                    Unit
                }.mapFailureFriendly("Gagal mereset data di cloud")
            }
        }
    }

    private fun PengaturanToko.toProfileDto(
        userId: String,
        updatedAt: Long,
        emailOverride: String = userEmail
    ): ProfileDto = ProfileDto(
        id = userId,
        email = emailOverride.trim().ifBlank { userEmail },
        namaToko = namaToko,
        alamatDanTelepon = alamatDanTelepon,
        nomorHp = nomorHp,
        namaPemilik = resolvedNamaPemilik(),
        username = username,
        headerTambahan = headerTambahan,
        footerStruk = footerStruk,
        tampilkanLogo = tampilkanLogo,
        defaultPrinterName = defaultPrinterName,
        defaultPrinterAddress = defaultPrinterAddress,
        kitchenPrinterName = kitchenPrinterName,
        kitchenPrinterAddress = kitchenPrinterAddress,
        autoPrintStruk = autoPrintStruk,
        jumlahSalinanStruk = jumlahSalinanStruk.coerceIn(1, 5),
        autoPrintTiketDapur = autoPrintTiketDapur,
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
        cashRoundingStep = com.example.util.CashRoundingHelper.normalizeStep(cashRoundingStep),
        cashRoundingMode = com.example.util.CashRoundingMode.fromCode(cashRoundingMode).code,
        shiftUseModalAwal = shiftUseModalAwal,
        qrisStaticPayload = qrisStaticPayload,
        autoSyncEnabled = autoSyncEnabled,
        backupFolderUri = backupFolderUri,
        backupFolderLabel = backupFolderLabel,
        lastBackupAt = lastBackupAt,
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
        aktif = isActive,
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
        cloudId = cloudId.trim().ifBlank { remoteId },
        deviceId = deviceId,
        namaKasir = namaKasir.trim().ifBlank { "Pemilik" },
        waktuBuka = waktuBuka,
        waktuTutup = waktuTutup,
        modalAwal = modalAwal,
        totalPenjualanTunai = totalPenjualanTunai,
        totalPenjualanQris = totalPenjualanQris,
        totalPenjualanNonTunai = totalPenjualanQris,
        totalKasKecilCash = totalKasKecilCash,
        totalPengeluaranKas = totalKasKecilCash,
        uangDiharapkan = uangDiharapkan,
        uangFisikAkhir = uangFisikAkhir,
        selisih = selisih,
        selisihKas = selisih,
        jumlahTransaksi = jumlahTransaksi,
        status = status,
        catatanBuka = catatanBuka,
        catatanTutup = catatanTutup,
        catatan = catatanTutup,
        updatedAt = updatedAt
    )

    internal fun LogStok.toSyncDto(
        userId: String,
        remoteId: String
    ): LogStokSyncDto {
        val isProduk = kategoriItem.contains("Produk", ignoreCase = true)
        return LogStokSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            cloudId = cloudId.trim().ifBlank { remoteId },
            itemId = itemId.toString(),
            bahanBakuLocalId = if (!isProduk && itemId > 0L) itemId else null,
            menuLocalId = if (isProduk && itemId > 0L) itemId else null,
            namaItem = namaItem,
            satuan = satuan,
            tipeAksi = tipeAksi,
            jenisAktivitas = tipeAksi,
            kategoriItem = kategoriItem,
            jumlahTambah = jumlahTambah,
            jumlahPerubahan = jumlahTambah,
            stokSebelum = stokSebelum,
            stokSesudah = stokSesudah,
            totalHargaBeli = totalHargaBeli,
            totalBiaya = totalHargaBeli,
            qtyKemasan = qtyKemasan,
            isiPerKemasan = isiPerKemasan,
            catatan = catatan,
            waktu = waktu
        )
    }

    internal fun HoldOrder.toSyncDto(
        userId: String,
        remoteId: String,
        updatedAt: Long
    ): HoldOrderSyncDto {
        val parsedDrafts = HoldOrderItemDraft.fromJson(itemsJson)
        val notesSummary = parsedDrafts
            .mapNotNull { draft ->
                val cleanNote = draft.catatan.trim()
                if (cleanNote.isNotBlank()) "${draft.namaMenu}: $cleanNote" else null
            }
            .joinToString("; ")
        val extractedCode = HoldOrderItemDraft.extractOrderCodeFromItemsJson(itemsJson)
        val displayCode = extractedCode.ifBlank { HoldOrderItemDraft.resolveDisplayOrderNumber(this) }
        val normalizedItemsJson = if (extractedCode.isBlank() && displayCode.isNotBlank()) {
            HoldOrderItemDraft.attachOrderCodeToItemsJson(itemsJson, displayCode)
        } else {
            itemsJson
        }
        val finalCatatan = when {
            displayCode.isBlank() -> notesSummary
            notesSummary.contains(displayCode, ignoreCase = true) -> notesSummary
            notesSummary.isBlank() -> displayCode
            else -> "$displayCode • $notesSummary"
        }
        return HoldOrderSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            cloudId = cloudId.trim().ifBlank { remoteId },
            namaPelangganAtauMeja = namaPelangganAtauMeja,
            namaPelanggan = namaPelangganAtauMeja,
            waktuHold = waktuHold,
            waktuSimpan = waktuHold,
            itemsJson = normalizedItemsJson,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            totalEstimasi = totalEstimasi,
            tipePesanan = tipePesanan,
            nomorMeja = nomorMeja,
            noOrder = displayCode,
            nomorOrder = displayCode,
            orderNumber = displayCode,
            kodeAntrean = displayCode,
            catatan = finalCatatan,
            updatedAt = updatedAt,
            resolvedOrderCode = displayCode
        )
    }

    private suspend fun fetchHoldOrdersAndWebOrdersResilient(
        supabase: SupabaseClient,
        userId: String
    ): TableFetchOutcome<HoldOrderSyncDto> {
        val rawHoldResult = runCatchingCancellable {
            withAuthSessionRetry(supabase, userId) {
                supabase.postgrest.from("hold_orders")
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<JsonObject>()
            }
        }
        val holdOutcome = rawHoldResult.fold(
            onSuccess = { rawRows ->
                val decoded = rawRows.mapIndexedNotNull { index, rawObj ->
                    val sanitized = stripJsonNulls(rawObj)
                    val base = try {
                        jsonFormat.decodeFromJsonElement(HoldOrderSyncDto.serializer(), sanitized)
                    } catch (t: Throwable) {
                        com.example.util.StartupCrashLogger.logException(
                            null,
                            "DecodeRowFailed:hold_orders#$index",
                            t
                        )
                        null
                    } ?: return@mapIndexedNotNull null
                    enrichHoldOrderDtoFromRaw(base, sanitized, fromWebOrdersTable = false)
                }
                TableFetchOutcome(rows = decoded, succeeded = true, errorReason = null)
            },
            onFailure = { err ->
                if (isMissingTableError(err)) {
                    com.example.util.StartupCrashLogger.logException(
                        null,
                        "OptionalTableMissing:hold_orders",
                        err
                    )
                    TableFetchOutcome(rows = emptyList(), succeeded = false, errorReason = null)
                } else {
                    com.example.util.StartupCrashLogger.logException(
                        null,
                        "FetchTableFailed:hold_orders",
                        err
                    )
                    TableFetchOutcome(rows = emptyList(), succeeded = false, errorReason = conciseSyncError(err))
                }
            }
        )

        val webRows = fetchOptionalWebOrdersAsHoldDtos(supabase, userId)
        if (webRows.isEmpty()) return holdOutcome

        val merged = holdOutcome.rows.toMutableList()
        for (webDto in webRows) {
            val webCloud = webDto.cloudId.trim().ifBlank { webDto.id.trim() }
            val webRawId = webDto.id.trim()
            val webCode = webDto.resolvedOrderCode.trim()
            val matchIdx = merged.indexOfFirst { existing ->
                val existingCloud = existing.cloudId.trim().ifBlank { existing.id.trim() }
                (webCloud.isNotBlank() && existingCloud.equals(webCloud, ignoreCase = true)) ||
                    (webRawId.isNotBlank() && (existing.id.equals(webRawId, ignoreCase = true) || existingCloud.equals(webRawId, ignoreCase = true))) ||
                    (webCode.isNotBlank() && existing.resolvedOrderCode.equals(webCode, ignoreCase = true))
            }
            if (matchIdx >= 0) {
                val existing = merged[matchIdx]
                if (existing.resolvedOrderCode.isBlank() && webCode.isNotBlank()) {
                    merged[matchIdx] = existing.copy(
                        itemsJson = HoldOrderItemDraft.attachOrderCodeToItemsJson(existing.itemsJson, webCode),
                        resolvedOrderCode = webCode
                    )
                }
            } else {
                merged.add(webDto)
            }
        }
        return holdOutcome.copy(
            rows = merged,
            succeeded = holdOutcome.succeeded || webRows.isNotEmpty()
        )
    }

    private suspend fun fetchOptionalWebOrdersAsHoldDtos(
        supabase: SupabaseClient,
        userId: String
    ): List<HoldOrderSyncDto> {
        val candidateUserColumns = listOfNotNull(
            cachedWebOrdersUserColumn,
            "user_id",
            "toko_id",
            "merchant_id",
            "owner_id"
        ).distinct()
        var rawRows: List<JsonObject>? = null
        for (col in candidateUserColumns) {
            val attempt = runCatchingCancellable {
                withAuthSessionRetry(supabase, userId) {
                    supabase.postgrest.from("web_orders")
                        .select { filter { eq(col, userId) } }
                        .decodeList<JsonObject>()
                }
            }
            if (attempt.isSuccess) {
                cachedWebOrdersUserColumn = col
                rawRows = attempt.getOrDefault(emptyList())
                break
            }
            val err = attempt.exceptionOrNull() ?: break
            if (isMissingTableError(err)) return emptyList()
            val msg = err.message.orEmpty()
            val isMissingCol = msg.contains("42703", ignoreCase = true) ||
                msg.contains("does not exist", ignoreCase = true) ||
                msg.contains("Could not find the", ignoreCase = true)
            if (!isMissingCol) {
                return emptyList()
            }
        }
        val rows = rawRows ?: return emptyList()
        if (rows.isEmpty()) return emptyList()

        val inactiveStatuses = setOf(
            "SELESAI", "COMPLETED", "DONE", "PAID", "LUNAS",
            "BATAL", "CANCELLED", "CANCELED", "VOID", "REJECTED",
            "DITOLAK", "ARCHIVED", "PROCESSED", "CHECKED_OUT", "MASUK_HOLD"
        )

        return rows.mapNotNull { raw ->
            val sanitized = stripJsonNulls(raw)
            val status = rawOptString(sanitized, "status", "order_status", "state")
                .trim()
                .uppercase()
            if (status in inactiveStatuses) return@mapNotNull null

            val rawId = rawOptString(sanitized, "id", "order_id", "uuid")
            val rawCloudId = rawOptString(sanitized, "cloud_id", "cloudId").ifBlank { rawId }
            val customerName = rawOptString(
                sanitized,
                "nama_pelanggan_atau_meja",
                "nama_pelanggan",
                "customer_name",
                "nama_pemesan",
                "nama"
            ).ifBlank { "Pelanggan QR" }
            val tipePesanan = rawOptString(sanitized, "tipe_pesanan", "order_type", "tipe")
                .ifBlank { "Dine-In" }
            val nomorMeja = rawOptString(sanitized, "nomor_meja", "table_number", "meja")
            val waktu = rawOptEpochMillis(sanitized, "waktu_hold", "waktu_simpan", "created_at", "updated_at")
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val updatedAt = rawOptEpochMillis(sanitized, "updated_at", "created_at", "waktu_hold")
                .takeIf { it > 0L } ?: waktu
            val normalizedItemsJson = extractNormalizedWebOrderItemsJson(sanitized)
            if (normalizedItemsJson.isBlank() || normalizedItemsJson == "[]") return@mapNotNull null

            val drafts = HoldOrderItemDraft.fromJson(normalizedItemsJson)
            val fallbackTotal = drafts.sumOf { (it.hargaMenu + it.hargaTambahanAddOn) * it.qty }
            val totalEstimasi = rawOptLong(
                sanitized,
                "total_estimasi",
                "total_bayar",
                "total_amount",
                "total",
                "grand_total",
                "subtotal"
            ).takeIf { it > 0L } ?: fallbackTotal
            val tipeDiskon = rawOptString(sanitized, "tipe_diskon", "discount_type").ifBlank { "NOMINAL" }
            val nilaiDiskon = rawOptLong(sanitized, "nilai_diskon", "discount_value", "diskon")
            val catatan = rawOptString(sanitized, "catatan", "notes", "note", "keterangan")

            val baseDto = HoldOrderSyncDto(
                id = rawId,
                userId = userId,
                localId = 0L,
                cloudId = rawCloudId.ifBlank { rawId },
                namaPelangganAtauMeja = customerName,
                namaPelanggan = customerName,
                waktuHold = waktu,
                waktuSimpan = waktu,
                itemsJson = normalizedItemsJson,
                tipeDiskon = tipeDiskon,
                nilaiDiskon = nilaiDiskon,
                totalEstimasi = totalEstimasi,
                tipePesanan = tipePesanan,
                nomorMeja = nomorMeja,
                catatan = catatan,
                updatedAt = updatedAt
            )
            enrichHoldOrderDtoFromRaw(baseDto, sanitized, fromWebOrdersTable = true)
        }
    }

    internal fun enrichHoldOrderDtoFromRaw(
        base: HoldOrderSyncDto,
        raw: JsonObject,
        fromWebOrdersTable: Boolean
    ): HoldOrderSyncDto {
        val codeKeys = arrayOf(
            "kode_antrean",
            "kodeAntrean",
            "no_order",
            "noOrder",
            "order_number",
            "orderNumber",
            "kode_order",
            "kodeOrder",
            "nomor_order",
            "nomorOrder",
            "queue_code",
            "queueCode",
            "queue_number",
            "queueNumber",
            "nomor_antrean",
            "nomorAntrean",
            "order_code",
            "orderCode"
        )
        val explicitCodeRaw = rawOptString(raw, *codeKeys)
        val metadataCodeRaw = extractMetadataOrderCode(raw, codeKeys)
        val sourceRaw = rawOptString(
            raw,
            "sumber",
            "source",
            "origin",
            "channel",
            "order_source",
            "tipe_sumber"
        )
        val isWebFlag = raw["is_web_order"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true ||
            raw["from_web"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
        val extraCatatan = rawOptString(raw, "catatan", "notes", "note", "keterangan")
        val rawCreatedAt = rawOptEpochMillis(raw, "created_at", "waktu_hold", "waktu_simpan")

        val regexFound = listOf(
            explicitCodeRaw,
            metadataCodeRaw,
            extraCatatan,
            base.catatan,
            base.cloudId,
            base.id,
            base.namaPelangganAtauMeja,
            base.namaPelanggan,
            HoldOrderItemDraft.extractOrderCodeFromItemsJson(base.itemsJson)
        ).firstNotNullOfOrNull { candidate ->
            HoldOrderItemDraft.extractWebOrderCode(candidate).takeIf { it.isNotBlank() }
        }.orEmpty()

        val isWebOrigin = fromWebOrdersTable ||
            isWebFlag ||
            sourceRaw.contains("web", ignoreCase = true) ||
            sourceRaw.contains("qr", ignoreCase = true) ||
            sourceRaw.contains("online", ignoreCase = true) ||
            base.tipePesanan.contains("qr", ignoreCase = true) ||
            base.tipePesanan.contains("web", ignoreCase = true) ||
            (base.localId <= 0L && (
                extraCatatan.contains("qr", ignoreCase = true) ||
                    extraCatatan.contains("web", ignoreCase = true)
                ))

        val effectiveExplicitCode = explicitCodeRaw.ifBlank { metadataCodeRaw }
        val resolvedCode = when {
            regexFound.isNotBlank() -> regexFound
            effectiveExplicitCode.isNotBlank() &&
                (!isWebOrigin || (
                    !effectiveExplicitCode.startsWith("#ORD-", ignoreCase = true) &&
                        !effectiveExplicitCode.startsWith("ORD-", ignoreCase = true)
                    )) -> {
                val cleanExplicit = effectiveExplicitCode.trim()
                val upperExplicit = cleanExplicit.uppercase()
                when {
                    HoldOrderItemDraft.isOnlineQueueOrderCode(upperExplicit) -> upperExplicit
                    isWebOrigin -> "WEB-$upperExplicit"
                    else -> cleanExplicit
                }
            }
            isWebOrigin -> {
                val effectiveTs = base.resolvedWaktuHold().takeIf { it > 0L } ?: rawCreatedAt
                HoldOrderItemDraft.deriveWebOrderCodeFromIdOrTime(
                    id = base.id,
                    cloudId = base.cloudId,
                    timestampMillis = effectiveTs
                )
            }
            else -> ""
        }

        return if (resolvedCode.isNotBlank()) {
            base.copy(
                itemsJson = HoldOrderItemDraft.attachOrderCodeToItemsJson(base.itemsJson, resolvedCode),
                resolvedOrderCode = resolvedCode
            )
        } else {
            base
        }
    }

    private fun extractMetadataOrderCode(raw: JsonObject, codeKeys: Array<String>): String {
        val metadataKeys = listOf("metadata", "meta", "order_metadata", "extra", "info")
        for (metaKey in metadataKeys) {
            val el = raw[metaKey] ?: continue
            if (el is JsonNull) continue
            when (el) {
                is JsonObject -> {
                    val direct = rawOptString(el, *codeKeys, "catatan", "notes", "note", "keterangan")
                    val extractedDirect = HoldOrderItemDraft.extractWebOrderCode(direct)
                    if (extractedDirect.isNotBlank()) return extractedDirect
                    if (direct.isNotBlank()) return direct
                    val fromWholeObj = HoldOrderItemDraft.extractWebOrderCode(el.toString())
                    if (fromWholeObj.isNotBlank()) return fromWholeObj
                }
                is JsonPrimitive -> {
                    val text = el.contentOrNull?.trim().orEmpty()
                    if (text.isBlank()) continue
                    val fromText = HoldOrderItemDraft.extractWebOrderCode(text)
                    if (fromText.isNotBlank()) return fromText
                    if (text.startsWith("{")) {
                        val parsedObj = runCatching {
                            jsonFormat.parseToJsonElement(text) as? JsonObject
                        }.getOrNull()
                        if (parsedObj != null) {
                            val nested = rawOptString(parsedObj, *codeKeys, "catatan", "notes", "note")
                            if (nested.isNotBlank()) return nested
                        }
                    }
                }
                else -> Unit
            }
        }
        return ""
    }

    private fun extractNormalizedWebOrderItemsJson(raw: JsonObject): String {
        val candidateKeys = listOf("items_json", "itemsJson", "items", "cart_items", "order_items")
        for (key in candidateKeys) {
            val element = raw[key] ?: continue
            val rawArrayString = when (element) {
                is JsonArray -> element.toString()
                is JsonPrimitive -> element.contentOrNull?.trim().orEmpty()
                else -> ""
            }
            if (rawArrayString.isBlank() || rawArrayString == "[]") continue
            val parsed = HoldOrderItemDraft.fromJson(rawArrayString)
            if (parsed.isNotEmpty()) {
                return HoldOrderItemDraft.toJson(parsed)
            }
        }
        return "[]"
    }

    private fun rawOptString(obj: JsonObject, vararg keys: String): String {
        for (key in keys) {
            val el = obj[key] ?: continue
            if (el is JsonNull) continue
            val value = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (value.isNotBlank()) return value
        }
        return ""
    }

    private fun rawOptLong(obj: JsonObject, vararg keys: String): Long {
        for (key in keys) {
            val el = obj[key] ?: continue
            if (el is JsonNull) continue
            val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (raw.isBlank()) continue
            val parsed = raw.toLongOrNull() ?: raw.toDoubleOrNull()?.roundToLong()
            if (parsed != null) return parsed
        }
        return 0L
    }

    private fun rawOptEpochMillis(obj: JsonObject, vararg keys: String): Long {
        for (key in keys) {
            val el = obj[key] ?: continue
            if (el is JsonNull) continue
            val prim = el as? JsonPrimitive ?: continue
            val raw = prim.contentOrNull?.trim().orEmpty()
            if (raw.isBlank()) continue
            raw.toLongOrNull()?.let { if (it > 0L) return it }
            raw.toDoubleOrNull()?.toLong()?.let { if (it > 0L) return it }
            val iso = SupabaseTimestampHelper.parseIsoToMillis(raw)
            if (iso > 0L) return iso
        }
        return 0L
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

    internal fun Menu.toSyncDto(
        userId: String,
        remoteId: String,
        effectiveHpp: Long
    ): MenuSyncDto {
        val resolvedModal = if (isProdukJadi) hppLangsung else effectiveHpp
        return MenuSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            cloudId = cloudId.trim().ifBlank { remoteId },
            nama = nama,
            kategori = kategori,
            hargaJual = hargaJual,
            isActive = isActive,
            isAvailable = isAvailable,
            hasAddOn = hasAddOn,
            isProdukJadi = isProdukJadi,
            stokLangsung = stokLangsung,
            stokMinimumLangsung = stokMinimumLangsung,
            hpp = effectiveHpp,
            hppLangsung = hppLangsung,
            updatedAt = updatedAt,
            stok = stokLangsung,
            stokMinimum = stokMinimumLangsung,
            pakaiResep = !isProdukJadi,
            hargaModal = resolvedModal
        )
    }

    internal fun BahanBaku.toSyncDto(
        userId: String,
        remoteId: String
    ): BahanBakuSyncDto = BahanBakuSyncDto(
        id = remoteId,
        userId = userId,
        localId = id,
        nama = nama,
        satuan = com.example.data.local.entity.BahanSatuan.normalize(satuan),
        stok = stok,
        hargaModalSatuan = hargaModalPerSatuan.roundToLong(),
        hargaModalPerSatuan = hargaModalPerSatuan,
        stokMinimum = batasMinimum,
        batasMinimum = batasMinimum,
        pakaiKemasan = pakaiKemasan,
        namaKemasan = namaKemasan.trim().ifBlank { "Kemasan" },
        isiPerKemasan = if (pakaiKemasan && isiPerKemasan > 0.0) isiPerKemasan else 1.0,
        kategori = com.example.data.local.entity.BahanKategori.normalize(kategori),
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
            cloudId = cloudId.trim().ifBlank { remoteId },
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
        cloudId = cloudId.trim().ifBlank { remoteId },
        waktu = waktu,
        tanggal = waktu,
        keterangan = keterangan,
        nominal = nominal,
        metodePembayaran = metodePembayaran,
        updatedAt = updatedAt
    )

    internal fun Transaksi.toSyncDto(
        userId: String,
        remoteId: String,
        itemsSummary: String,
        itemsJson: String
    ): TransaksiSyncDto {
        val cleanNomor = nomorStruk.trim()
        return TransaksiSyncDto(
            id = remoteId,
            userId = userId,
            localId = id,
            cloudId = cloudId.trim().ifBlank { remoteId },
            nomorStruk = cleanNomor,
            noOrder = cleanNomor,
            nomorOrder = cleanNomor,
            orderNumber = cleanNomor,
            kodeAntrean = cleanNomor,
            tanggal = waktuTransaksi,
            waktuTransaksi = waktuTransaksi,
            subtotal = subtotal,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            diskonRupiah = diskonRupiah,
            diskon = diskonRupiah,
            keteranganDiskon = keteranganDiskon,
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
            pembulatanRupiah = pembulatanRupiah,
            isVoid = isVoid,
            alasanVoid = alasanVoid,
            waktuVoid = waktuVoid,
            voidOleh = voidOleh,
            itemsJson = itemsJson,
            itemsSummary = itemsSummary
        )
    }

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
