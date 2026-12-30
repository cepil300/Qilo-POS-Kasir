package com.example

import com.example.data.remote.AddOnSyncDto
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.HoldOrderSyncDto
import com.example.data.remote.KaryawanSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.LogStokSyncDto
import com.example.data.remote.MenuAddOnCrossRefSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PengeluaranKasSyncDto
import com.example.data.remote.ProfileDto
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.ResepAddOnSyncDto
import com.example.data.remote.ResepMenuSyncDto
import com.example.data.remote.ShiftKasirSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SupabaseTimestampHelper
import com.example.data.remote.TransaksiSyncDto
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.remote.WasteLogSyncDto
import com.example.ui.components.buildNegativeStockWarnings
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.test.runTest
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
import java.util.Base64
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

    @Test
    fun profileSettingsAndKaryawan_decodeTransformAndSchemaAdaptCleanly() {
        // Legacy/sparse profile keeps new nullable settings null so local values aren't overwritten
        val sparseProfile = json.decodeFromString<ProfileReadDto>(
            """{"id":"u-1","nama_toko":"Kedai Qilo","updated_at":1796081000000}"""
        )
        assertNull(sparseProfile.ownerPin)
        assertNull(sparseProfile.themeMode)
        assertNull(sparseProfile.pajakPersen)

        // Full profile decodes all settings
        val fullProfile = json.decodeFromString<ProfileReadDto>(
            """
            {
              "id": "u-1",
              "nama_toko": "Kedai Baru",
              "nama_pemilik": "Budi",
              "owner_pin": "654321",
              "security_question": "Kota lahir?",
              "security_answer": "Bandung",
              "theme_mode": "DARK",
              "pajak_persen": 10.0,
              "service_charge_persen": 5.0,
              "shift_use_modal_awal": false,
              "updated_at": "2026-11-30T22:00:00Z"
            }
            """.trimIndent()
        )
        assertEquals("654321", fullProfile.ownerPin)
        assertEquals("DARK", fullProfile.themeMode)
        assertEquals(10.0, fullProfile.pajakPersen ?: 0.0, 1e-6)
        assertEquals(false, fullProfile.shiftUseModalAwal)

        // ProfileDto drops unsupported columns cleanly via adaptSchemaStateFromError
        val rawProfile = json.encodeToJsonElement(
            ProfileDto(
                id = "u-1",
                email = "owner@qilo.app",
                namaToko = "Kedai Baru",
                ownerPin = "654321",
                updatedAt = 1796081000000L
            )
        ).jsonObject
        val pExcluded = mutableSetOf<String>()
        val pIso = mutableSetOf<String>()
        val pInt = mutableSetOf<String>()
        var pRow = SupabaseManager.transformRowForTable("profiles", rawProfile, pExcluded, pIso, pInt)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "profiles",
                pRow,
                "Could not find the 'owner_pin' column of 'profiles' in the schema cache",
                pExcluded,
                pIso,
                pInt
            )
        )
        pRow = SupabaseManager.transformRowForTable("profiles", rawProfile, pExcluded, pIso, pInt)
        assertNull(pRow["owner_pin"])
        assertEquals("Kedai Baru", pRow["nama_toko"]?.jsonPrimitive?.content)

        // KaryawanSyncDto decodes and transforms cleanly
        val karyawanDto = json.decodeFromString<KaryawanSyncDto>(
            """
            {
              "id": "kar-1",
              "user_id": "u-1",
              "local_id": 2,
              "nama": "Siti",
              "pin": "1234",
              "is_active": true,
              "updated_at": "2026-11-30T22:10:00Z"
            }
            """.trimIndent()
        )
        assertEquals("Siti", karyawanDto.nama)
        assertEquals("1234", karyawanDto.pin)
        assertTrue(karyawanDto.isActive)
        assertTrue(karyawanDto.updatedAt > 1_700_000_000_000L)
    }

    @Test
    fun wasteLogAndPengeluaranKas_decodeTransformAndAdaptCleanly() {
        val wasteJson = """
            {
              "id": "waste-uuid-1",
              "user_id": "u-1",
              "local_id": 5,
              "item_id": "3",
              "nama_item": "Susu UHT",
              "tipe_item": "Bahan Baku",
              "jumlah": 150.0,
              "satuan": "gram",
              "estimasi_kerugian": 3000.0,
              "keterangan": "Basi",
              "nama_kasir": "Rina",
              "tanggal": "2026-12-01T08:00:00Z"
            }
        """.trimIndent()
        val wasteDto = json.decodeFromString<WasteLogSyncDto>(wasteJson)
        assertEquals("waste-uuid-1", wasteDto.id)
        assertEquals("Susu UHT", wasteDto.namaItem)
        assertEquals("Bahan Baku", wasteDto.tipeItem)
        assertEquals(3000L, wasteDto.estimasiKerugian)
        assertEquals("Rina", wasteDto.namaKasir)
        assertTrue(wasteDto.tanggal > 1_700_000_000_000L)

        // Simulate Postgres item_id uuid rejection and tanggal timestamptz adaptation
        val rawWaste = json.encodeToJsonElement(
            WasteLogSyncDto(
                id = "waste-uuid-2",
                userId = "u-1",
                localId = 5L,
                itemId = "3",
                namaItem = "Susu UHT",
                tipeItem = "Bahan Baku",
                jumlah = 150.0,
                satuan = "gram",
                estimasiKerugian = 3000L,
                keterangan = "Basi",
                namaKasir = "Rina",
                tanggal = 1796081000000L
            )
        ).jsonObject
        val wExcluded = mutableSetOf<String>()
        val wIso = mutableSetOf<String>()
        val wInt = mutableSetOf<String>()
        var wRow = SupabaseManager.transformRowForTable("waste_log", rawWaste, wExcluded, wIso, wInt)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "waste_log",
                wRow,
                """invalid input syntax for type uuid: "3"""",
                wExcluded,
                wIso,
                wInt
            )
        )
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "waste_log",
                wRow,
                """timestamp out of range: "1796081000000"""",
                wExcluded,
                wIso,
                wInt
            )
        )
        wRow = SupabaseManager.transformRowForTable("waste_log", rawWaste, wExcluded, wIso, wInt)
        assertNull(wRow["item_id"])
        assertEquals(
            SupabaseTimestampHelper.formatIsoUtc(1796081000000L),
            wRow["tanggal"]?.jsonPrimitive?.content
        )

        val kasJson = """
            {
              "id": "kas-uuid-1",
              "user_id": "u-1",
              "local_id": 9,
              "waktu": "2026-12-01T09:15:00Z",
              "keterangan": "Beli Es Batu",
              "nominal": 25000.0,
              "metode_pembayaran": "Cash",
              "updated_at": 1796082000000
            }
        """.trimIndent()
        val kasDto = json.decodeFromString<PengeluaranKasSyncDto>(kasJson)
        assertEquals("kas-uuid-1", kasDto.id)
        assertEquals("Beli Es Batu", kasDto.keterangan)
        assertEquals(25000L, kasDto.nominal)
        assertEquals("Cash", kasDto.metodePembayaran)
        assertTrue(kasDto.waktu > 1_700_000_000_000L)
    }

    @Test
    fun addOnsShiftsLogStokHoldOrdersAndDeviceProfileFields_decodeTransformAndAdaptCleanly() {
        // 1. AddOn, ResepAddOn, & MenuAddOnCrossRef
        val addOn = json.decodeFromString<AddOnSyncDto>(
            """{"id":"ao-1","user_id":"u-1","local_id":3,"nama":"Oat Milk","harga_tambahan":7000.0,"is_active":true,"updated_at":"2026-12-01T10:00:00Z"}"""
        )
        assertEquals("Oat Milk", addOn.nama)
        assertEquals(7000L, addOn.hargaTambahan)
        assertTrue(addOn.updatedAt > 1_700_000_000_000L)

        val resepAddOn = json.decodeFromString<ResepAddOnSyncDto>(
            """{"id":"rao-1","user_id":"u-1","add_on_id":"ao-1","bahan_baku_id":"bh-1","jumlah_pakai":120.0}"""
        )
        assertEquals(120.0, resepAddOn.jumlahPakai, 1e-6)

        val crossRef = json.decodeFromString<MenuAddOnCrossRefSyncDto>(
            """{"id":"ref-1","user_id":"u-1","menu_id":"m-1","add_on_id":"ao-1"}"""
        )
        assertEquals("m-1", crossRef.menuId)
        assertEquals("ao-1", crossRef.addOnId)
        assertEquals(
            SupabaseManager.deterministicResepAddOnId("u-1", "ao-1", "bh-1"),
            SupabaseManager.deterministicResepAddOnId("u-1", "ao-1", "bh-1")
        )
        assertEquals(
            SupabaseManager.deterministicMenuAddOnId("u-1", "m-1", "ao-1"),
            SupabaseManager.deterministicMenuAddOnId("u-1", "m-1", "ao-1")
        )

        // 2. ShiftKasir: waktu_tutup = 0L omitted in ISO mode while waktu_buka converts to ISO
        val shiftDto = ShiftKasirSyncDto(
            id = SupabaseManager.deterministicRemoteId("shift_kasir", "u-1", 4L),
            userId = "u-1",
            localId = 4L,
            namaKasir = "Siti",
            waktuBuka = 1796081000000L,
            waktuTutup = 0L,
            modalAwal = 200000L,
            status = "BUKA",
            updatedAt = 1796081000000L
        )
        val rawShift = json.encodeToJsonElement(shiftDto).jsonObject
        val sExcluded = mutableSetOf<String>()
        val sIso = mutableSetOf<String>()
        val sInt = mutableSetOf<String>()
        var sRow = SupabaseManager.transformRowForTable("shift_kasir", rawShift, sExcluded, sIso, sInt)
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "shift_kasir",
                sRow,
                """date/time field value out of range: "0"""",
                sExcluded,
                sIso,
                sInt
            )
        )
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "shift_kasir",
                sRow,
                """date/time field value out of range: "1796081000000"""",
                sExcluded,
                sIso,
                sInt
            )
        )
        sRow = SupabaseManager.transformRowForTable("shift_kasir", rawShift, sExcluded, sIso, sInt)
        assertFalse(sRow.containsKey("waktu_tutup"))
        assertEquals(
            SupabaseTimestampHelper.formatIsoUtc(1796081000000L),
            sRow["waktu_buka"]?.jsonPrimitive?.content
        )

        // 3. LogStok: numeric item_id decodes cleanly to String via FlexibleStringSerializer & drops on UUID mismatch
        val logStok = json.decodeFromString<LogStokSyncDto>(
            """
            {
              "id": "ls-1",
              "user_id": "u-1",
              "local_id": 8,
              "item_id": 15,
              "nama_item": "Biji Kopi",
              "satuan": "gram",
              "tipe_aksi": "RESTOCK",
              "kategori_item": "Bahan Baku",
              "jumlah_tambah": 1000.0,
              "stok_sebelum": 200.0,
              "stok_sesudah": 1200.0,
              "total_harga_beli": 185000,
              "waktu": "2026-12-01T11:00:00Z"
            }
            """.trimIndent()
        )
        assertEquals("15", logStok.itemId)
        assertEquals(185000L, logStok.totalHargaBeli)
        assertTrue(logStok.waktu > 1_700_000_000_000L)

        // 4. HoldOrder decodes cleanly
        val holdOrder = json.decodeFromString<HoldOrderSyncDto>(
            """
            {
              "id": "hold-1",
              "user_id": "u-1",
              "local_id": 2,
              "nama_pelanggan_atau_meja": "Meja 4",
              "waktu_hold": "2026-12-01T11:30:00Z",
              "items_json": "[{\"menuId\":1,\"namaMenu\":\"Latte\",\"hargaMenu\":25000,\"addOnIds\":[],\"addOnsSummary\":\"\",\"hargaTambahanAddOn\":0,\"catatan\":\"Less sugar\",\"qty\":1}]",
              "total_estimasi": 25000,
              "catatan": "Latte: Less sugar"
            }
            """.trimIndent()
        )
        assertEquals("Meja 4", holdOrder.namaPelangganAtauMeja)
        assertEquals(25000L, holdOrder.totalEstimasi)
        assertTrue(holdOrder.waktuHold > 1_700_000_000_000L)

        // 5. ProfileDto isolates device-local role & never emits active_role, active_karyawan_nama, or local image paths
        val profileObj = json.encodeToJsonElement(
            ProfileDto(
                id = "u-1",
                namaToko = "Kedai Qilo",
                backupFolderUri = "content://com.android.externalstorage/tree/primary%3AQiloBackup",
                backupFolderLabel = "QiloBackup",
                lastBackupAt = 0L,
                updatedAt = 1796081000000L
            )
        ).jsonObject
        assertFalse(profileObj.containsKey("logo_path"))
        assertFalse(profileObj.containsKey("qris_image_path"))
        assertFalse(profileObj.containsKey("active_role"))
        assertFalse(profileObj.containsKey("active_karyawan_nama"))
        val pIso = mutableSetOf("last_backup_at", "updated_at")
        val transformedProfile = SupabaseManager.transformRowForTable(
            table = "profiles",
            rawRow = profileObj,
            excludedCols = emptySet(),
            isoCols = pIso,
            intCols = emptySet()
        )
        assertFalse(transformedProfile.containsKey("last_backup_at"))
        assertFalse(transformedProfile.containsKey("active_role"))
        assertFalse(transformedProfile.containsKey("active_karyawan_nama"))
        assertEquals("QiloBackup", transformedProfile["backup_folder_label"]?.jsonPrimitive?.content)
    }

    @Test
    fun multiDeviceCloudIdDeviceIdAliasesAndStockRpcParser_workCleanly() {
        val trxObj = json.encodeToJsonElement(
            TransaksiSyncDto(id = "cid-trx", userId = "u-1", cloudId = "cid-trx", nomorStruk = "TRX-9")
        ).jsonObject
        val wasteObj = json.encodeToJsonElement(
            WasteLogSyncDto(id = "cid-waste", userId = "u-1", cloudId = "cid-waste", namaItem = "Susu")
        ).jsonObject
        val kasObj = json.encodeToJsonElement(
            PengeluaranKasSyncDto(id = "cid-kas", userId = "u-1", cloudId = "cid-kas", keterangan = "Es")
        ).jsonObject
        val logStokObj = json.encodeToJsonElement(
            LogStokSyncDto(id = "cid-ls", userId = "u-1", cloudId = "cid-ls", namaItem = "Kopi")
        ).jsonObject
        val holdObj = json.encodeToJsonElement(
            HoldOrderSyncDto(id = "cid-hold", userId = "u-1", cloudId = "cid-hold", namaPelangganAtauMeja = "Meja 1")
        ).jsonObject
        val shiftObj = json.encodeToJsonElement(
            ShiftKasirSyncDto(id = "cid-shift", userId = "u-1", cloudId = "cid-shift", deviceId = "dev-uuid-01")
        ).jsonObject

        assertEquals("cid-trx", trxObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("cid-waste", wasteObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("cid-kas", kasObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("cid-ls", logStokObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("cid-hold", holdObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("cid-shift", shiftObj["cloud_id"]?.jsonPrimitive?.content)
        assertEquals("dev-uuid-01", shiftObj["device_id"]?.jsonPrimitive?.content)

        // Live-schema aliases
        val addOnAlias = json.decodeFromString<AddOnSyncDto>(
            """{"id":"ao-2","user_id":"u-1","nama":"Caramel","harga_tambahan":5000,"aktif":false}"""
        )
        assertFalse(addOnAlias.resolvedIsActive())

        val logStokAlias = json.decodeFromString<LogStokSyncDto>(
            """{"id":"ls-2","user_id":"u-1","nama_item":"Sirup","jenis_aktivitas":"OPNAME","jumlah_perubahan":-50.0,"total_biaya":12000}"""
        )
        assertEquals("OPNAME", logStokAlias.resolvedTipeAksi())
        assertEquals(-50.0, logStokAlias.resolvedJumlahTambah(), 1e-6)
        assertEquals(12000L, logStokAlias.resolvedTotalHargaBeli())

        val holdAlias = json.decodeFromString<HoldOrderSyncDto>(
            """{"id":"h-2","user_id":"u-1","nama_pelanggan":"Andi","waktu_simpan":1796083000000,"items_json":"[]"}"""
        )
        assertEquals("Andi", holdAlias.resolvedLabel())
        assertEquals(1796083000000L, holdAlias.resolvedWaktuHold())

        // Atomic RPC stock return parsing
        assertEquals(850.5, SupabaseManager.extractNumericStockFromRpcResponse(JsonPrimitive(850.5))!!, 1e-6)
        assertEquals(420.0, SupabaseManager.extractNumericStockFromRpcResponse(JsonPrimitive("420.0"))!!, 1e-6)
        assertNull(SupabaseManager.extractNumericStockFromRpcResponse(JsonNull))
        val objElem = json.decodeFromString<JsonElement>("""{"stok_sesudah": 910.25}""")
        assertEquals(910.25, SupabaseManager.extractNumericStockFromRpcResponse(objElem)!!, 1e-6)
        val arrElem = json.decodeFromString<JsonElement>("""[{"stok_langsung": 17}]""")
        assertEquals(17.0, SupabaseManager.extractNumericStockFromRpcResponse(arrElem)!!, 1e-6)

        // Negative stock return parsing from sesuaikan_stok_bahan / sesuaikan_stok_menu
        assertEquals(-1.0, SupabaseManager.extractNumericStockFromRpcResponse(JsonPrimitive(-1))!!, 1e-6)
        assertEquals(-150.5, SupabaseManager.extractNumericStockFromRpcResponse(JsonPrimitive("-150.5"))!!, 1e-6)
        val negObj = json.decodeFromString<JsonElement>("""{"stok_sesudah": -2}""")
        assertEquals(-2.0, SupabaseManager.extractNumericStockFromRpcResponse(negObj)!!, 1e-6)
    }

    @Test
    fun collectPendingOfflineStockDeltas_accumulatesOnlyUnsyncedOfflineSalesMissingOnServer() {
        val pendingSale = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 1L,
                cloudId = "offline-sale-1",
                nomorStruk = "TRX-OFF-1",
                waktuTransaksi = 1000L,
                subtotal = 30000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 30000L,
                totalHpp = 10000L,
                metodePembayaran = "Tunai",
                uangDiterima = 30000L,
                kembalian = 0L,
                isSynced = false,
                isVoid = false
            ),
            details = listOf(
                DetailTransaksi(
                    transaksiId = 1L,
                    menuId = 10L,
                    namaMenu = "Latte",
                    qty = 1,
                    hargaSatuanMenu = 20000L,
                    hargaTambahanAddOn = 0L,
                    addOnsSummary = "",
                    catatan = "",
                    subtotalItem = 20000L,
                    hppPerUnit = 10000L,
                    totalHppItem = 10000L,
                    rincianPotongBahan = """[{"bahanId":5,"namaBahan":"Susu UHT","satuan":"ml","jumlahTerpotong":150.0,"nilaiHpp":3000},{"bahanId":-12,"namaBahan":"Air Mineral","satuan":"pcs","jumlahTerpotong":1.0,"nilaiHpp":2500}]"""
                )
            )
        )
        val alreadyOnServer = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 2L,
                cloudId = "remote-sale-2",
                nomorStruk = "TRX-REM-2",
                waktuTransaksi = 2000L,
                subtotal = 10000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 10000L,
                totalHpp = 5000L,
                metodePembayaran = "Tunai",
                uangDiterima = 10000L,
                kembalian = 0L,
                isSynced = false,
                isVoid = false
            ),
            details = listOf(
                DetailTransaksi(
                    transaksiId = 2L,
                    menuId = 12L,
                    namaMenu = "Air Mineral",
                    qty = 1,
                    hargaSatuanMenu = 10000L,
                    hargaTambahanAddOn = 0L,
                    addOnsSummary = "",
                    catatan = "",
                    subtotalItem = 10000L,
                    hppPerUnit = 5000L,
                    totalHppItem = 5000L,
                    rincianPotongBahan = """[{"bahanId":-12,"namaBahan":"Air Mineral","satuan":"pcs","jumlahTerpotong":1.0,"nilaiHpp":2500}]"""
                )
            )
        )
        val voidedSale = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 3L,
                cloudId = "void-sale-3",
                nomorStruk = "TRX-VOID-3",
                waktuTransaksi = 3000L,
                subtotal = 10000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 10000L,
                totalHpp = 5000L,
                metodePembayaran = "Tunai",
                uangDiterima = 10000L,
                kembalian = 0L,
                isSynced = false,
                isVoid = true
            ),
            details = listOf(
                DetailTransaksi(
                    transaksiId = 3L,
                    menuId = 12L,
                    namaMenu = "Air Mineral",
                    qty = 1,
                    hargaSatuanMenu = 10000L,
                    hargaTambahanAddOn = 0L,
                    addOnsSummary = "",
                    catatan = "",
                    subtotalItem = 10000L,
                    hppPerUnit = 5000L,
                    totalHppItem = 5000L,
                    rincianPotongBahan = """[{"bahanId":-12,"namaBahan":"Air Mineral","satuan":"pcs","jumlahTerpotong":1.0,"nilaiHpp":2500}]"""
                )
            )
        )

        val (bahanDeltas, menuDeltas) = SupabaseManager.collectPendingOfflineStockDeltas(
            unsyncedTransaksi = listOf(pendingSale, alreadyOnServer, voidedSale),
            remoteTransaksi = listOf(
                TransaksiSyncDto(
                    id = "remote-sale-2",
                    cloudId = "remote-sale-2",
                    userId = "u-1",
                    nomorStruk = "TRX-REM-2"
                )
            )
        )

        assertEquals(1, bahanDeltas.size)
        assertEquals(-150.0, bahanDeltas[5L]!!, 1e-6)
        assertEquals(1, menuDeltas.size)
        assertEquals(-1.0, menuDeltas[12L]!!, 1e-6)
    }

    @Test
    fun negativeStockWarningsAndFormatting_matchExpectedMessageAndIgnoreTinyZero() {
        assertEquals("0", CurrencyFormatter.formatNumber(-0.0))
        assertEquals("0", CurrencyFormatter.formatNumber(-1e-9))
        assertEquals("-1", CurrencyFormatter.formatNumber(-1.0))
        assertEquals("-150 ml", CurrencyFormatter.formatStok(-150.0, "ml"))
        assertEquals("-1 pcs", CurrencyFormatter.formatStok(-1.0, "pcs"))

        val warnings = buildNegativeStockWarnings(
            bahanList = listOf(
                BahanBaku(id = 1L, nama = "Susu UHT", satuan = "ml", stok = -150.0, hargaModalPerSatuan = 20.0),
                BahanBaku(id = 2L, nama = "Gula", satuan = "gram", stok = -1e-9, hargaModalPerSatuan = 15.0)
            ),
            menuList = listOf(
                Menu(id = 3L, nama = "Air Mineral", kategori = "Minuman", hargaJual = 5000L, isProdukJadi = true, stokLangsung = -1.0),
                Menu(id = 4L, nama = "Latte", kategori = "Kopi", hargaJual = 25000L, isProdukJadi = false, stokLangsung = -5.0)
            )
        )
        assertEquals(2, warnings.size)
        assertEquals(
            "Peringatan Selisih Offline: Stok Air Mineral minus (-1 pcs). Harap cek fisik barang atau sesuaikan stok.",
            warnings[0].warningMessage
        )
        assertEquals(
            "Peringatan Selisih Offline: Stok Susu UHT minus (-150 ml). Harap cek fisik barang atau sesuaikan stok.",
            warnings[1].warningMessage
        )
    }

    @Test
    fun menuSyncDtoCloudId_andConciseSyncErrorFormatting_workCleanly() {
        val dtoWithCloudId = json.decodeFromString<MenuSyncDto>(
            """{"id":"row-uuid-1","cloud_id":"stable-menu-uuid","user_id":"u-1","nama":"Kopi B","kategori":"Kopi","harga_jual":22000}"""
        )
        assertEquals("stable-menu-uuid", dtoWithCloudId.cloudId)
        assertEquals("stable-menu-uuid", dtoWithCloudId.resolvedCloudId())

        val dtoFallbackId = json.decodeFromString<MenuSyncDto>(
            """{"id":"row-uuid-2","user_id":"u-1","nama":"Kopi Susu"}"""
        )
        assertEquals("row-uuid-2", dtoFallbackId.resolvedCloudId())

        val encoded = json.encodeToJsonElement(
            MenuSyncDto(id = "row-uuid-1", cloudId = "stable-menu-uuid", userId = "u-1", nama = "Kopi B")
        ).jsonObject
        assertEquals("stable-menu-uuid", encoded["cloud_id"]?.jsonPrimitive?.content)

        assertEquals(
            "sesi/token login belum aktif",
            SupabaseManager.conciseSyncError(IllegalStateException("JWT expired (401 Unauthorized)\nURL: https://example.supabase.co"))
        )
        assertEquals(
            "koneksi internet tidak terjangkau",
            SupabaseManager.conciseSyncError(IllegalStateException("Unable to resolve host example.supabase.co"))
        )
        assertEquals(
            "izin akses ditolak server (RLS)",
            SupabaseManager.conciseSyncError(IllegalStateException("new row violates row-level security policy for table menus (42501)"))
        )
        assertEquals(
            "koneksi aman (SSL) ke server gagal",
            SupabaseManager.conciseSyncError(IllegalStateException("javax.net.ssl.SSLHandshakeException: Chain validation failed"))
        )
        assertEquals(
            "server sedang sibuk atau gangguan sementara",
            SupabaseManager.conciseSyncError(IllegalStateException("HTTP 503 Service Unavailable"))
        )
        assertEquals(
            "Sebagian data gagal sinkron (menus: timeout; bahan_baku: RLS)",
            SupabaseManager.formatAggregatedSyncError(listOf("menus: timeout", "menus: timeout", "bahan_baku: RLS"))
        )
    }

    private fun buildJwtWithExp(expSeconds: Long): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(Charsets.UTF_8))
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"user-1","exp":$expSeconds}""".toByteArray(Charsets.UTF_8))
        return "$header.$payload.sig"
    }

    @Test
    fun jwtExpiryHelper_detectsExpiredNearExpiryAndValidTokensCorrectly() {
        val nowMillis = 1_800_000_000_000L
        val nowSeconds = nowMillis / 1000L

        val expiredJwt = buildJwtWithExp(nowSeconds - 10L)
        val nearExpiryJwt = buildJwtWithExp(nowSeconds + 30L)
        val validJwt = buildJwtWithExp(nowSeconds + 300L)

        assertEquals((nowSeconds - 10L) * 1000L, SupabaseManager.extractJwtExpiryMillis(expiredJwt))
        assertTrue(SupabaseManager.isJwtExpiredOrNearExpiry(expiredJwt, nowMillis = nowMillis))
        assertTrue(SupabaseManager.isJwtExpiredOrNearExpiry(nearExpiryJwt, nowMillis = nowMillis))
        assertFalse(SupabaseManager.isJwtExpiredOrNearExpiry(validJwt, nowMillis = nowMillis))
        assertFalse(SupabaseManager.isJwtExpiredOrNearExpiry("not-a-jwt", nowMillis = nowMillis))
        assertTrue(SupabaseManager.isAuthErrorText("sesi/token login belum aktif"))
    }

    @Test
    fun executeCheckoutOrVoidSync_isolatesStockFailuresAndStillUploadsAndMarksTransactionSynced() = runTest {
        var trxUploaded = false
        var markedSynced = false

        val partialResult = SupabaseManager.executeCheckoutOrVoidSync(
            updatedBahanCount = 1,
            updatedMenuCount = 1,
            syncBahanBlock = { throw IllegalStateException("duplicate key value violates unique constraint (23505)") },
            syncMenuBlock = { /* succeeds */ },
            syncTransaksiBlock = {
                trxUploaded = true
                SupabaseManager.IsolatedUpsertResult(setOf(0), emptyList())
            },
            markTransaksiSyncedBlock = {
                markedSynced = true
            }
        )

        assertTrue(trxUploaded)
        assertTrue(markedSynced)
        assertTrue(partialResult.isFailure)
        assertTrue(partialResult.exceptionOrNull()?.message.orEmpty().contains("stok_bahan"))

        var markedOnFullSuccess = false
        val fullSuccess = SupabaseManager.executeCheckoutOrVoidSync(
            updatedBahanCount = 1,
            updatedMenuCount = 0,
            syncBahanBlock = { /* succeeds */ },
            syncMenuBlock = { },
            syncTransaksiBlock = { SupabaseManager.IsolatedUpsertResult(setOf(0), emptyList()) },
            markTransaksiSyncedBlock = { markedOnFullSuccess = true }
        )
        assertTrue(fullSuccess.isSuccess)
        assertTrue(markedOnFullSuccess)
    }

    @Test
    fun loginDownloadResilience_handlesShortOffsetsJsonNullsJsonbNumericIdsAndMissingTables() {
        // 1. Short +00 / -05 offsets and date-only strings parse cleanly
        assertTrue(SupabaseTimestampHelper.parseIsoToMillis("2026-12-01T10:15:30.123456+00") > 1_700_000_000_000L)
        assertTrue(SupabaseTimestampHelper.parseIsoToMillis("2026-12-01T10:15:30-05") > 1_700_000_000_000L)
        assertTrue(SupabaseTimestampHelper.parseIsoToMillis("2026-12-01") > 1_700_000_000_000L)

        // 2. Missing optional Supabase table errors are detected cleanly (do not abort login download)
        assertTrue(SupabaseManager.isMissingTableError(IllegalStateException("""Could not find the table 'public.add_ons' in the schema cache (PGRST205)""")))
        assertTrue(SupabaseManager.isMissingTableError(IllegalStateException("""ERROR: relation "resep_add_on" does not exist (42P01)""")))
        assertFalse(SupabaseManager.isMissingTableError(IllegalStateException("Unable to resolve host example.supabase.co")))

        // 3. Row-by-row resilient decoder skips 1 corrupt row and decodes complex rows with jsonb, numeric money, numeric IDs, and JsonNull
        val rawTransaksiRows = listOf(
            json.parseToJsonElement(
                """
                {
                  "id": 101,
                  "user_id": "u-1",
                  "local_id": 5.0,
                  "nomor_struk": "TRX-999",
                  "tanggal": "2026-12-01T08:00:00+00",
                  "waktu_transaksi": "2026-12-01 08:00:00.5+07",
                  "subtotal": 25000.0,
                  "diskon_rupiah": null,
                  "total_bayar": 25000.0,
                  "uang_diterima": 50000.0,
                  "kembalian": 25000.0,
                  "is_void": false,
                  "waktu_void": null,
                  "items_json": [{"nama":"Matcha","qty":1,"harga":25000,"subtotal":25000}]
                }
                """.trimIndent()
            ).jsonObject,
            json.parseToJsonElement(
                """
                {
                  "id": {"corrupt": "object"},
                  "user_id": "u-1",
                  "total_bayar": {"nested": "bad"},
                  "items_json": []
                }
                """.trimIndent()
            ).jsonObject
        )
        // Only valid/recoverable rows are kept cleanly without throwing
        val decodedTrx = SupabaseManager.decodeRowsResilient(
            table = "transaksi",
            rawRows = rawTransaksiRows,
            deserializer = TransaksiSyncDto.serializer()
        )
        assertFalse(decodedTrx.isEmpty())
        val validTrx = decodedTrx.first()
        assertEquals("101", validTrx.id)
        assertEquals(5L, validTrx.localId)
        assertEquals(25000L, validTrx.totalBayar)
        assertEquals(0L, validTrx.diskonRupiah)
        assertEquals(0L, validTrx.waktuVoid)
        assertTrue(validTrx.itemsJson.contains("Matcha"))
        assertTrue(validTrx.waktuTransaksi > 1_700_000_000_000L)

        // 4. ProfileReadDto with float persen_stok_menipis, numeric owner_pin, string/null booleans, and null fields
        val profileRows = listOf(
            json.parseToJsonElement(
                """
                {
                  "id": "u-1",
                  "nama_toko": "Kedai Baru",
                  "persen_stok_menipis": 25.0,
                  "pajak_persen": "10,5",
                  "owner_pin": 654321,
                  "tampilkan_logo": 1,
                  "qris_static_payload": "0002010102116304ABCD",
                  "updated_at": "2026-12-01T08:00:00+00"
                }
                """.trimIndent()
            ).jsonObject
        )
        val decodedProfiles = SupabaseManager.decodeRowsResilient(
            table = "profiles",
            rawRows = profileRows,
            deserializer = ProfileReadDto.serializer()
        )
        assertEquals(1, decodedProfiles.size)
        assertEquals(25, decodedProfiles.first().persenStokMenipis)
        assertEquals(10.5, decodedProfiles.first().pajakPersen ?: 0.0, 1e-6)
        assertEquals("654321", decodedProfiles.first().ownerPin)
        assertEquals(true, decodedProfiles.first().tampilkanLogo)
        assertEquals("0002010102116304ABCD", decodedProfiles.first().qrisStaticPayload)
    }

    @Test
    fun transaksiOrderNumberSync_preservesExactOrderNumbersOnPushPullAndSchemaAdapt() {
        val posTrx = Transaksi(
            id = 11L,
            nomorStruk = "KK-261205-143000",
            waktuTransaksi = 1796481000000L,
            subtotal = 22000L,
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            diskonRupiah = 0L,
            totalBayar = 22000L,
            totalHpp = 9000L,
            metodePembayaran = "Tunai",
            uangDiterima = 25000L,
            kembalian = 3000L,
            cloudId = "trx-cloud-11"
        )
        val posDto = with(SupabaseManager) {
            posTrx.toSyncDto(
                userId = "u-1",
                remoteId = "trx-cloud-11",
                itemsSummary = "1x Latte",
                itemsJson = "[]"
            )
        }
        val posJsonObj = json.encodeToJsonElement(posDto).jsonObject
        assertEquals("KK-261205-143000", posJsonObj["nomor_struk"]?.jsonPrimitive?.content)
        assertEquals("KK-261205-143000", posJsonObj["no_order"]?.jsonPrimitive?.content)
        assertEquals("KK-261205-143000", posJsonObj["nomor_order"]?.jsonPrimitive?.content)
        assertEquals("KK-261205-143000", posJsonObj["order_number"]?.jsonPrimitive?.content)
        assertEquals("KK-261205-143000", posJsonObj["kode_antrean"]?.jsonPrimitive?.content)

        // Schema-resilient adaptation drops unsupported optional order columns while preserving nomor_struk and no_order
        val excluded = mutableSetOf<String>()
        val isoCols = mutableSetOf<String>()
        val intCols = mutableSetOf<String>()
        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "transaksi",
                posJsonObj,
                "Could not find the 'kode_antrean' column of 'transaksi' in the schema cache",
                excluded,
                isoCols,
                intCols
            )
        )
        val adaptedRow = SupabaseManager.transformRowForTable("transaksi", posJsonObj, excluded, isoCols, intCols)
        assertNull(adaptedRow["kode_antrean"])
        assertEquals("KK-261205-143000", adaptedRow["no_order"]?.jsonPrimitive?.content)
        assertEquals("KK-261205-143000", adaptedRow["nomor_struk"]?.jsonPrimitive?.content)

        // QR Web transaction keeps QL-XXXX on upload and resolves QL-XXXX on pull even if nomor_struk is blank or outdated
        val qrTrx = posTrx.copy(id = 12L, nomorStruk = "QL-7A4K", cloudId = "trx-cloud-12")
        val qrDto = with(SupabaseManager) {
            qrTrx.toSyncDto(userId = "u-1", remoteId = "trx-cloud-12", itemsSummary = "1x Latte", itemsJson = "[]")
        }
        assertEquals("QL-7A4K", qrDto.resolvedNomorStruk())
        assertEquals("QL-7A4K", qrDto.noOrder)
        assertEquals("QL-7A4K", qrDto.kodeAntrean)

        val pulledFromNoOrder = json.decodeFromString<TransaksiSyncDto>(
            """{"id":"t-web-1","user_id":"u-1","no_order":"QL-9M2K","total_bayar":18000}"""
        )
        assertEquals("QL-9M2K", pulledFromNoOrder.resolvedNomorStruk())

        val pulledPosAlias = json.decodeFromString<TransaksiSyncDto>(
            """{"id":"t-web-2","user_id":"u-1","order_number":"POS-0042","total_bayar":18000}"""
        )
        assertEquals("POS-0042", pulledPosAlias.resolvedNomorStruk())
    }

    @Test
    fun bahanBakuSyncDto_resolvesStokMinimumAndBatasStokMenipisAndPushesStokMinimum() {
        val fromWebInt = json.decodeFromString<BahanBakuSyncDto>(
            """
            {
              "id": "bh-1",
              "user_id": "u-1",
              "nama": "Biji Kopi",
              "satuan": "gram",
              "stok": 1000,
              "stok_minimum": 250,
              "batas_minimum": 150.0,
              "updated_at": "2026-12-01T10:00:00Z"
            }
            """.trimIndent()
        )
        assertEquals(250.0, fromWebInt.resolvedBatasMinimum(), 1e-6)
        assertTrue(fromWebInt.hasExplicitBatasMinimum())

        val fromWebDouble = json.decodeFromString<BahanBakuSyncDto>(
            """
            {
              "id": "bh-2",
              "user_id": "u-1",
              "nama": "Susu Oat",
              "satuan": "ml",
              "stok": 1200.5,
              "stok_minimum": 175.75,
              "batas_stok_menipis": 900
            }
            """.trimIndent()
        )
        assertEquals(175.75, fromWebDouble.resolvedBatasMinimum(), 1e-6)

        val fromFallback = json.decodeFromString<BahanBakuSyncDto>(
            """
            {
              "id": "bh-3",
              "user_id": "u-1",
              "nama": "Gula Aren",
              "satuan": "gram",
              "stok": 800,
              "stok_minimum": null,
              "batas_stok_menipis": 200
            }
            """.trimIndent()
        )
        assertEquals(200.0, fromFallback.resolvedBatasMinimum(), 1e-6)
        assertTrue(fromFallback.hasExplicitBatasMinimum())

        val local = BahanBaku(
            id = 9L,
            nama = "Sirup Caramel",
            satuan = "ml",
            stok = 1500.0,
            hargaModalPerSatuan = 40.0,
            batasMinimum = 325.0,
            updatedAt = 1_796_200_000_000L
        )
        val pushDto = with(SupabaseManager) {
            local.toSyncDto(userId = "u-1", remoteId = "bh-9")
        }
        val rawPushObj = json.encodeToJsonElement(pushDto).jsonObject
        val excluded = mutableSetOf<String>()
        val isoCols = mutableSetOf<String>()
        val intCols = mutableSetOf<String>()

        assertTrue(
            SupabaseManager.adaptSchemaStateFromError(
                "bahan_baku",
                rawPushObj,
                "Could not find the 'batas_minimum' column of 'bahan_baku' in the schema cache",
                excluded,
                isoCols,
                intCols
            )
        )
        val adaptedRow = SupabaseManager.transformRowForTable("bahan_baku", rawPushObj, excluded, isoCols, intCols)
        assertNull(adaptedRow["batas_minimum"])
        assertNull(adaptedRow["batas_stok_menipis"])
        assertEquals("325.0", adaptedRow["stok_minimum"]?.jsonPrimitive?.content)
    }

    @Test
    fun menuSyncDto_acceptsOptionalWebMetadataColumnsWithoutOverwritingOnPush() {
        val defaultJson = Json { ignoreUnknownKeys = true }

        val fullJson = """
            {
              "id": "menu-web-1",
              "user_id": "u-1",
              "nama": "Es Kopi Aren",
              "kategori": "Kopi",
              "harga_jual": 22000,
              "is_active": true,
              "is_available": true,
              "stok_langsung": 12.0,
              "gambar_url": "https://cdn.example.com/kopi-aren.jpg",
              "badge": "Best Seller",
              "deskripsi": "Espresso house blend dengan gula aren asli",
              "catatan_rasa": "Nutty, Caramel, Creamy",
              "penyajian": "Dingin",
              "updated_at": "2026-12-30T10:00:00Z"
            }
        """.trimIndent()
        val decodedFull = json.decodeFromString<MenuSyncDto>(fullJson)
        assertEquals("https://cdn.example.com/kopi-aren.jpg", decodedFull.gambarUrl)
        assertEquals("Best Seller", decodedFull.badge)
        assertEquals("Espresso house blend dengan gula aren asli", decodedFull.deskripsi)
        assertEquals("Nutty, Caramel, Creamy", decodedFull.catatanRasa)
        assertEquals("Dingin", decodedFull.penyajian)

        val decodedFullDefault = defaultJson.decodeFromString<MenuSyncDto>(fullJson)
        assertEquals("Best Seller", decodedFullDefault.badge)

        val nullJson = """
            {
              "id": "menu-web-2",
              "user_id": "u-1",
              "nama": "Americano",
              "harga_jual": 18000,
              "gambar_url": null,
              "badge": null,
              "deskripsi": null,
              "catatan_rasa": null,
              "penyajian": null
            }
        """.trimIndent()
        val decodedNull = json.decodeFromString<MenuSyncDto>(nullJson)
        assertNull(decodedNull.gambarUrl)
        assertNull(decodedNull.badge)
        assertNull(decodedNull.deskripsi)
        assertNull(decodedNull.catatanRasa)
        assertNull(decodedNull.penyajian)

        val decodedNullDefault = defaultJson.decodeFromString<MenuSyncDto>(nullJson)
        assertNull(decodedNullDefault.gambarUrl)
        assertNull(decodedNullDefault.penyajian)

        val decodedNullResilient = SupabaseManager.decodeRowsResilient(
            table = "menus",
            rawRows = listOf(json.parseToJsonElement(nullJson).jsonObject),
            deserializer = MenuSyncDto.serializer()
        ).single()
        assertNull(decodedNullResilient.gambarUrl)
        assertNull(decodedNullResilient.catatanRasa)

        val legacyJson = """
            {
              "id": "menu-legacy-1",
              "user_id": "u-1",
              "nama": "Teh Tarik",
              "harga_jual": 15000
            }
        """.trimIndent()
        val decodedLegacy = json.decodeFromString<MenuSyncDto>(legacyJson)
        assertNull(decodedLegacy.gambarUrl)
        assertNull(decodedLegacy.badge)
        assertNull(decodedLegacy.deskripsi)
        assertNull(decodedLegacy.catatanRasa)
        assertNull(decodedLegacy.penyajian)

        val localMenu = Menu(
            id = 7L,
            nama = "Es Kopi Aren",
            kategori = "Kopi",
            hargaJual = 24000L,
            stokLangsung = 8.0,
            isProdukJadi = true,
            updatedAt = 1_798_624_800_000L
        )
        val pushDto = with(SupabaseManager) {
            localMenu.toSyncDto(userId = "u-1", remoteId = "menu-web-1", effectiveHpp = 9000L)
        }
        assertNull(pushDto.gambarUrl)
        assertNull(pushDto.badge)
        assertNull(pushDto.deskripsi)
        assertNull(pushDto.catatanRasa)
        assertNull(pushDto.penyajian)

        val protectedKeys = listOf("gambar_url", "badge", "deskripsi", "catatan_rasa", "penyajian")

        // Outgoing row from Menu.toSyncDto (even with encodeDefaults = true) must omit all 5 columns
        val rawPushObj = json.encodeToJsonElement(pushDto).jsonObject
        val transformedPush = SupabaseManager.transformRowForTable(
            table = "menus",
            rawRow = rawPushObj,
            excludedCols = emptySet(),
            isoCols = emptySet(),
            intCols = emptySet()
        )
        protectedKeys.forEach { key ->
            assertFalse("Outgoing menus push must not contain '$key'", key in transformedPush)
        }
        assertEquals("24000", transformedPush["harga_jual"]?.jsonPrimitive?.content)
        assertEquals("8.0", transformedPush["stok_langsung"]?.jsonPrimitive?.content)

        // Even if a MenuSyncDto carries non-null web metadata, transformRowForTable must never emit them for menus
        val transformedFromCloudDto = SupabaseManager.transformRowForTable(
            table = "menus",
            rawRow = json.encodeToJsonElement(decodedFull).jsonObject,
            excludedCols = emptySet(),
            isoCols = emptySet(),
            intCols = emptySet()
        )
        protectedKeys.forEach { key ->
            assertFalse("Outgoing menus upsert must omit web-managed '$key'", key in transformedFromCloudDto)
        }

        // Availability patch must also omit all 5 columns
        val availabilityPatch = SupabaseManager.buildMenuAvailabilityPatch(
            isAvailable = false,
            updatedAtMillis = 1_798_624_800_000L
        )
        protectedKeys.forEach { key ->
            assertFalse("Availability patch must not contain '$key'", key in availabilityPatch)
        }
    }
}

