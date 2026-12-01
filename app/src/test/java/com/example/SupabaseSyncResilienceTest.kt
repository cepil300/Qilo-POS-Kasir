package com.example

import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.ResepMenuSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SupabaseTimestampHelper
import com.example.data.remote.TransaksiSyncDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SupabaseSyncResilienceTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Before
    fun setup() {
        SupabaseManager.clearCachedSchemaAdaptationsForTest()
    }

    @Test
    fun decodeDtos_acceptsIsoTimestamptzEpochMillisNullsAndBackofficeAliases() {
        val menuJson = """
            {
              "id": "remote-menu-1",
              "user_id": "u-1",
              "nama": "Kopi Susu",
              "kategori": null,
              "harga_jual": 18000,
              "hpp": 6500,
              "is_active": null,
              "updated_at": "2026-11-30T20:46:41.123456+00:00"
            }
        """.trimIndent()
        val menu = json.decodeFromString<MenuSyncDto>(menuJson)
        assertEquals("remote-menu-1", menu.id)
        assertEquals("Kopi Susu", menu.nama)
        assertEquals("Kopi", menu.kategori)
        assertEquals(6500L, menu.hpp)
        assertTrue(menu.isActive)
        assertTrue(menu.updatedAt > 1_700_000_000_000L)

        val bahanJson = """
            {
              "id": "remote-bahan-1",
              "user_id": "u-1",
              "nama": "Susu",
              "satuan": "ml",
              "stok": 1200.5,
              "harga_modal_satuan": 20.4,
              "updated_at": 1796080000000
            }
        """.trimIndent()
        val bahan = json.decodeFromString<BahanBakuSyncDto>(bahanJson)
        assertEquals("remote-bahan-1", bahan.id)
        assertEquals(20L, bahan.hargaModalSatuan)
        assertEquals(1796080000000L, bahan.updatedAt)

        val trxJson = """
            {
              "id": "remote-trx-1",
              "user_id": "u-1",
              "nomor_struk": "TRX-001",
              "tanggal": 1796081000000,
              "waktu_transaksi": "2026-11-30T12:00:00Z",
              "waktu_void": null,
              "metode_bayar": "QRIS / Transfer",
              "items_json": "[{\"nama\":\"Kopi\",\"qty\":1}]",
              "total_bayar": 25000
            }
        """.trimIndent()
        val trx = json.decodeFromString<TransaksiSyncDto>(trxJson)
        assertEquals("remote-trx-1", trx.id)
        assertEquals(1796081000000L, trx.tanggal)
        assertTrue(trx.waktuTransaksi > 1_700_000_000_000L)
        assertEquals(0L, trx.waktuVoid)
        assertEquals("QRIS / Transfer", trx.metodeBayar)

        val profileJson = """
            {
              "id": "u-1",
              "email": null,
              "username": "qiloid",
              "nama_toko": "Kedai Qilo",
              "updated_at": "2026-11-30T20:00:00+07:00"
            }
        """.trimIndent()
        val profile = json.decodeFromString<ProfileReadDto>(profileJson)
        assertEquals("qiloid", profile.username)
        assertEquals("", profile.email)
        assertTrue(profile.updatedAt > 1_700_000_000_000L)
    }

    @Test
    fun deterministicRemoteId_isStableAndDistinctAcrossTablesAndIds() {
        val m1 = SupabaseManager.deterministicRemoteId("menus", "user-a", 1L)
        val m1Repeat = SupabaseManager.deterministicRemoteId("menus", "user-a", 1L)
        val m2 = SupabaseManager.deterministicRemoteId("menus", "user-a", 2L)
        val b1 = SupabaseManager.deterministicRemoteId("bahan_baku", "user-a", 1L)
        assertEquals(m1, m1Repeat)
        assertFalse(m1 == m2)
        assertFalse(m1 == b1)
        assertTrue(m1.length == 36)
    }

    @Test
    fun extractMissingColumnName_handlesPostgrestAndPostgresMessages() {
        assertEquals(
            "has_add_on",
            SupabaseManager.extractMissingColumnName(
                "Could not find the 'has_add_on' column of 'menus' in the schema cache"
            )
        )
        assertEquals(
            "local_id",
            SupabaseManager.extractMissingColumnName("""column "local_id" does not exist""")
        )
        assertEquals(
            "alamat_dan_telepon",
            SupabaseManager.extractMissingColumnName(
                """column "alamat_dan_telepon" of relation "profiles" does not exist"""
            )
        )
    }

    @Test
    fun adaptSchemaState_handlesMissingColumnsTimestamptzAndMenuIdPreserved() {
        val remoteId = SupabaseManager.deterministicRemoteId("menus", "u-1", 10L)
        val dto = MenuSyncDto(
            id = remoteId,
            userId = "u-1",
            localId = 10L,
            nama = "Matcha Latte",
            kategori = "Non-Kopi",
            hargaJual = 25000L,
            hpp = 9000L,
            isActive = true,
            updatedAt = 0L
        )
        val rawObj = json.encodeToJsonElement(dto).jsonObject
        val excluded = mutableSetOf<String>()
        val isoCols = mutableSetOf<String>()
        val intCols = mutableSetOf<String>()
        val fixedNow = 1796081000000L

        var current = SupabaseManager.transformRowForTable(
            table = "menus",
            rawRow = rawObj,
            excludedCols = excluded,
            isoCols = isoCols,
            intCols = intCols,
            nowMillis = fixedNow
        )
        // updated_at == 0L must automatically normalize to non-zero nowMillis, and id must stay non-null
        assertEquals(fixedNow.toString(), current["updated_at"]?.jsonPrimitive?.content)
        assertEquals(remoteId, current["id"]?.jsonPrimitive?.content)

        // Simulate missing has_add_on and local_id
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "menus",
                current,
                "Could not find the 'has_add_on' column of 'menus' in the schema cache",
                excluded,
                isoCols,
                intCols
            )
        )
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "menus",
                current,
                """column "local_id" does not exist""",
                excluded,
                isoCols,
                intCols
            )
        )
        // Simulate timestamptz rejection of epoch millis (both Postgres messages)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "menus",
                current,
                """timestamp out of range: "$fixedNow"""",
                excluded,
                isoCols,
                intCols
            )
        )
        assertFalse(
            SupabaseManager.adaptSchemaStateFromError(
                "menus",
                current,
                """date/time field value out of range: "$fixedNow" (Perhaps you need a different "datestyle" setting.)""",
                excluded,
                isoCols,
                intCols
            )
        )

        current = SupabaseManager.transformRowForTable(
            table = "menus",
            rawRow = rawObj,
            excludedCols = excluded,
            isoCols = isoCols,
            intCols = intCols,
            nowMillis = fixedNow
        )
        assertNull(current["has_add_on"])
        assertNull(current["local_id"])
        assertEquals(remoteId, current["id"]?.jsonPrimitive?.content)
        assertEquals("9000", current["hpp"]?.jsonPrimitive?.content)
        assertEquals(
            SupabaseTimestampHelper.formatIsoUtc(fixedNow),
            current["updated_at"]?.jsonPrimitive?.content
        )
    }

    @Test
    fun adaptSchemaState_omitsWaktuVoidWhenNotVoidedInIsoMode_andExcludesStringIdIfBigint() {
        val trxId = SupabaseManager.deterministicRemoteId("transaksi", "u-1", 1L)
        val trxDto = TransaksiSyncDto(
            id = trxId,
            userId = "u-1",
            localId = 1L,
            nomorStruk = "TRX-100",
            tanggal = 1796081000000L,
            waktuTransaksi = 1796081000000L,
            totalBayar = 30000L,
            metodeBayar = "Tunai",
            isVoid = false,
            waktuVoid = 0L
        )
        val rawTrx = json.encodeToJsonElement(trxDto).jsonObject
        val excluded = mutableSetOf<String>()
        val isoCols = mutableSetOf<String>()
        val intCols = mutableSetOf<String>()

        var row = SupabaseManager.transformRowForTable("transaksi", rawTrx, excluded, isoCols, intCols)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "transaksi",
                row,
                """date/time field value out of range: "0"""",
                excluded,
                isoCols,
                intCols
            )
        )
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "transaksi",
                row,
                """date/time field value out of range: "1796081000000"""",
                excluded,
                isoCols,
                intCols
            )
        )
        row = SupabaseManager.transformRowForTable("transaksi", rawTrx, excluded, isoCols, intCols)
        assertFalse(row.containsKey("waktu_void"))
        assertEquals(
            SupabaseTimestampHelper.formatIsoUtc(1796081000000L),
            row["waktu_transaksi"]?.jsonPrimitive?.content
        )

        // If another DB uses bigint identity id, UUID string id gets excluded cleanly
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "transaksi",
                row,
                """invalid input syntax for type bigint: "$trxId"""",
                excluded,
                isoCols,
                intCols
            )
        )
        row = SupabaseManager.transformRowForTable("transaksi", rawTrx, excluded, isoCols, intCols)
        assertNull(row["id"])

        // Bahan double -> bigint fallback & hargaModalSatuan as integer
        val bahanDto = BahanBakuSyncDto(
            id = SupabaseManager.deterministicRemoteId("bahan_baku", "u-1", 1L),
            userId = "u-1",
            nama = "Gula",
            satuan = "gram",
            stok = 5000.0,
            hargaModalSatuan = 20L,
            hargaModalPerSatuan = 20.0,
            batasMinimum = 150.0
        )
        val rawBahan = json.encodeToJsonElement(bahanDto).jsonObject
        val bExcluded = mutableSetOf<String>()
        val bIso = mutableSetOf<String>()
        val bInt = mutableSetOf<String>()
        var bRow = SupabaseManager.transformRowForTable("bahan_baku", rawBahan, bExcluded, bIso, bInt)
        assertEquals("20", bRow["harga_modal_satuan"]?.jsonPrimitive?.content)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "bahan_baku",
                bRow,
                """invalid input syntax for type bigint: "5000.0"""",
                bExcluded,
                bIso,
                bInt
            )
        )
        bRow = SupabaseManager.transformRowForTable("bahan_baku", rawBahan, bExcluded, bIso, bInt)
        assertEquals("5000", bRow["stok"]?.jsonPrimitive?.content)
    }

    @Test
    fun kategoriAndResepMenu_decodeTransformAndSchemaAdaptCleanly() {
        val katJson = """
            {
              "id": "kat-1",
              "user_id": "u-1",
              "nama": "Signature",
              "updated_at": "2026-11-30T21:00:00Z"
            }
        """.trimIndent()
        val katDto = json.decodeFromString<KategoriSyncDto>(katJson)
        assertEquals("kat-1", katDto.id)
        assertEquals("Signature", katDto.nama)
        assertTrue(katDto.updatedAt > 1_700_000_000_000L)

        val resepJson = """
            {
              "id": "rsp-1",
              "user_id": "u-1",
              "menu_id": "menu-1",
              "bahan_baku_id": "bahan-1",
              "jumlah_pakai": 15.5
            }
        """.trimIndent()
        val resepDto = json.decodeFromString<ResepMenuSyncDto>(resepJson)
        assertEquals("rsp-1", resepDto.id)
        assertEquals("menu-1", resepDto.menuId)
        assertEquals("bahan-1", resepDto.bahanBakuId)
        assertEquals(15.5, resepDto.jumlahPakai, 1e-6)

        val rspId1 = SupabaseManager.deterministicResepId("u-1", "menu-1", "bahan-1")
        val rspId1Repeat = SupabaseManager.deterministicResepId("u-1", "menu-1", "bahan-1")
        val rspId2 = SupabaseManager.deterministicResepId("u-1", "menu-1", "bahan-2")
        assertEquals(rspId1, rspId1Repeat)
        assertFalse(rspId1 == rspId2)
        assertEquals(36, rspId1.length)

        // Simulate live Supabase kategori table (no local_id, no urutan, timestamptz updated_at)
        val rawKat = json.encodeToJsonElement(
            KategoriSyncDto(
                id = "kat-uuid-1",
                userId = "u-1",
                localId = 1L,
                nama = "Kopi",
                urutan = 0,
                updatedAt = 1796081000000L
            )
        ).jsonObject
        val kExcluded = mutableSetOf<String>()
        val kIso = mutableSetOf<String>()
        val kInt = mutableSetOf<String>()
        var kRow = SupabaseManager.transformRowForTable("kategori", rawKat, kExcluded, kIso, kInt)
        assertTrue(SupabaseManager.adaptSchemaStateFromError("kategori", kRow, "Could not find the 'local_id' column of 'kategori' in the schema cache", kExcluded, kIso, kInt))
        assertTrue(SupabaseManager.adaptSchemaStateFromError("kategori", kRow, "Could not find the 'urutan' column of 'kategori' in the schema cache", kExcluded, kIso, kInt))
        assertTrue(SupabaseManager.adaptSchemaStateFromError("kategori", kRow, """timestamp out of range: "1796081000000"""", kExcluded, kIso, kInt))
        kRow = SupabaseManager.transformRowForTable("kategori", rawKat, kExcluded, kIso, kInt)
        assertNull(kRow["local_id"])
        assertNull(kRow["urutan"])
        assertEquals("Kopi", kRow["nama"]?.jsonPrimitive?.content)
        assertEquals(SupabaseTimestampHelper.formatIsoUtc(1796081000000L), kRow["updated_at"]?.jsonPrimitive?.content)

        // RPC get_email_by_username handles both JSON null and quoted email string
        val nullElem = json.decodeFromString<JsonElement>("null")
        assertTrue(nullElem is JsonNull)
        val emailElem = json.decodeFromString<JsonElement>("\"kasir@qilopos.app\"")
        val resolved = (emailElem as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        assertEquals("kasir@qilopos.app", resolved)
    }
}
