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
import com.example.data.remote.WasteLogSyncDto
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

        // 5. ProfileDto includes backup & role device settings and never emits local image paths
        val profileObj = json.encodeToJsonElement(
            ProfileDto(
                id = "u-1",
                namaToko = "Kedai Qilo",
                backupFolderUri = "content://com.android.externalstorage/tree/primary%3AQiloBackup",
                backupFolderLabel = "QiloBackup",
                lastBackupAt = 0L,
                activeRole = "KARYAWAN",
                activeKaryawanNama = "Siti",
                updatedAt = 1796081000000L
            )
        ).jsonObject
        assertFalse(profileObj.containsKey("logo_path"))
        assertFalse(profileObj.containsKey("qris_image_path"))
        val pIso = mutableSetOf("last_backup_at", "updated_at")
        val transformedProfile = SupabaseManager.transformRowForTable(
            table = "profiles",
            rawRow = profileObj,
            excludedCols = emptySet(),
            isoCols = pIso,
            intCols = emptySet()
        )
        assertFalse(transformedProfile.containsKey("last_backup_at"))
        assertEquals("KARYAWAN", transformedProfile["active_role"]?.jsonPrimitive?.content)
        assertEquals("Siti", transformedProfile["active_karyawan_nama"]?.jsonPrimitive?.content)
        assertEquals("QiloBackup", transformedProfile["backup_folder_label"]?.jsonPrimitive?.content)
    }
}
