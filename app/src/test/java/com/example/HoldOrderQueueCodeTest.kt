package com.example

import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.remote.HoldOrderSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SyncDeleteTombstone
import com.example.data.remote.SyncDeleteTombstoneStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HoldOrderQueueCodeTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setup() {
        SyncDeleteTombstoneStore.clearAllForTest()
    }

    @After
    fun teardown() {
        SyncDeleteTombstoneStore.clearAllForTest()
    }

    @Test
    fun `extractWebOrderCode supports QL-XXXX and legacy WEB- while ignoring local ORD`() {
        assertEquals("QL-7A4K", HoldOrderItemDraft.extractWebOrderCode("QL-7A4K"))
        assertEquals("QL-9B2X", HoldOrderItemDraft.extractWebOrderCode("Pesanan QR ql-9b2x meja 3"))
        assertEquals("WEB-56800", HoldOrderItemDraft.extractWebOrderCode("WEB-56800"))
        assertEquals("", HoldOrderItemDraft.extractWebOrderCode("#ORD-0005"))
        assertEquals("", HoldOrderItemDraft.extractWebOrderCode("QL-12345"))

        assertTrue(HoldOrderItemDraft.isOnlineQueueOrderCode("QL-7A4K"))
        assertTrue(HoldOrderItemDraft.isOnlineQueueOrderCode("WEB-56800"))
        assertFalse(HoldOrderItemDraft.isOnlineQueueOrderCode("#ORD-0005"))
        assertFalse(HoldOrderItemDraft.isOnlineQueueOrderCode("POS-0005"))
    }

    @Test
    fun `enrichHoldOrderDtoFromRaw preserves QL-XXXX from web fields and metadata without WEB prefix`() {
        val items = """[{"menuId":1,"namaMenu":"Kopi Susu","hargaMenu":22000,"qty":1}]"""
        val base = HoldOrderSyncDto(
            id = "web-uuid-1",
            userId = "u-1",
            cloudId = "web-uuid-1",
            namaPelangganAtauMeja = "Budi",
            itemsJson = items,
            totalEstimasi = 22000L,
            tipePesanan = "QR Menu"
        )

        val fromKodeAntrean = json.parseToJsonElement("""{"kode_antrean":"ql-7a4k"}""").jsonObject
        val enriched1 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromKodeAntrean, fromWebOrdersTable = true)
        assertEquals("QL-7A4K", enriched1.resolvedOrderCode)

        val fromOrderNumber = json.parseToJsonElement("""{"order_number":"QL-8Z1P"}""").jsonObject
        val enriched2 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromOrderNumber, fromWebOrdersTable = true)
        assertEquals("QL-8Z1P", enriched2.resolvedOrderCode)

        val fromMetadataObj = json.parseToJsonElement("""{"metadata":{"no_order":"QL-3M9Q"}}""").jsonObject
        val enriched3 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromMetadataObj, fromWebOrdersTable = true)
        assertEquals("QL-3M9Q", enriched3.resolvedOrderCode)

        val fromMetadataStr = json.parseToJsonElement("""{"metadata":"{\"kode_antrean\":\"QL-4P2R\"}"}""").jsonObject
        val enriched4 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromMetadataStr, fromWebOrdersTable = true)
        assertEquals("QL-4P2R", enriched4.resolvedOrderCode)

        val fromCatatan = json.parseToJsonElement("""{"catatan":"Pesanan online QR antrean QL-6T2W"}""").jsonObject
        val enriched5 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromCatatan, fromWebOrdersTable = true)
        assertEquals("QL-6T2W", enriched5.resolvedOrderCode)

        val fromLegacyWeb = json.parseToJsonElement("""{"no_order":"WEB-56800"}""").jsonObject
        val enriched6 = SupabaseManager.enrichHoldOrderDtoFromRaw(base, fromLegacyWeb, fromWebOrdersTable = true)
        assertEquals("WEB-56800", enriched6.resolvedOrderCode)
    }

    @Test
    fun `resolveDisplayOrderNumber keeps QL-XXXX for web and #ORD-XXXX for manual cashier hold`() {
        val webItems = """[{"menuId":1,"namaMenu":"Americano","hargaMenu":18000,"qty":1,"noOrder":"QL-7A4K"}]"""
        val webHold = HoldOrder(
            id = 5L,
            namaPelangganAtauMeja = "Sari",
            itemsJson = webItems,
            totalEstimasi = 18000L
        )
        assertEquals("QL-7A4K", HoldOrderItemDraft.resolveDisplayOrderNumber(webHold))

        val legacyWebItems = """[{"menuId":1,"namaMenu":"Americano","hargaMenu":18000,"qty":1,"noOrder":"WEB-56800"}]"""
        val legacyWebHold = HoldOrder(
            id = 6L,
            namaPelangganAtauMeja = "Dina",
            itemsJson = legacyWebItems,
            totalEstimasi = 18000L
        )
        assertEquals("WEB-56800", HoldOrderItemDraft.resolveDisplayOrderNumber(legacyWebHold))

        val manualItems = """[{"menuId":1,"namaMenu":"Americano","hargaMenu":18000,"qty":1}]"""
        val manualHold = HoldOrder(
            id = 5L,
            namaPelangganAtauMeja = "Meja 2",
            itemsJson = manualItems,
            totalEstimasi = 18000L
        )
        assertEquals("#ORD-0005", HoldOrderItemDraft.resolveDisplayOrderNumber(manualHold))
    }

    @Test
    fun `tombstone matching blocks resurrected web hold order`() {
        val now = 1_796_500_000_000L
        val tombstones = listOf(
            SyncDeleteTombstone(
                table = "hold_orders",
                userId = "u-cloud-ql",
                cloudId = "deleted-hold-cloud",
                nameKey = "Deleted User",
                timestampKey = now
            )
        )
        val deletedDto = HoldOrderSyncDto(
            id = "deleted-hold-cloud",
            cloudId = "deleted-hold-cloud",
            userId = "u-cloud-ql",
            namaPelangganAtauMeja = "Deleted User",
            waktuHold = now
        )
        val activeDto = HoldOrderSyncDto(
            id = "active-hold-cloud",
            cloudId = "active-hold-cloud",
            userId = "u-cloud-ql",
            namaPelangganAtauMeja = "Active User",
            waktuHold = now + 5000L,
            resolvedOrderCode = "QL-7A4K"
        )
        assertTrue(SyncDeleteTombstoneStore.matchesHoldOrder(tombstones, deletedDto))
        assertFalse(SyncDeleteTombstoneStore.matchesHoldOrder(tombstones, activeDto))
    }

    @Test
    fun `holdOrder toSyncDto populates explicit order code columns for manual and QR holds`() {
        val manualHold = HoldOrder(
            id = 5L,
            namaPelangganAtauMeja = "Meja 2",
            itemsJson = """[{"menuId":1,"namaMenu":"Americano","hargaMenu":18000,"qty":1}]""",
            totalEstimasi = 18000L,
            cloudId = "hold-manual-5"
        )
        val manualDto = with(SupabaseManager) {
            manualHold.toSyncDto(userId = "u-1", remoteId = "hold-manual-5", updatedAt = 1000L)
        }
        assertEquals("#ORD-0005", manualDto.noOrder)
        assertEquals("#ORD-0005", manualDto.nomorOrder)
        assertEquals("#ORD-0005", manualDto.orderNumber)
        assertEquals("#ORD-0005", manualDto.kodeAntrean)
        assertEquals("#ORD-0005", manualDto.resolvedOrderCode)
        assertTrue(manualDto.catatan.contains("#ORD-0005"))

        val qrHold = HoldOrder(
            id = 8L,
            namaPelangganAtauMeja = "Sari",
            itemsJson = """[{"menuId":1,"namaMenu":"Americano","hargaMenu":18000,"qty":1,"noOrder":"QL-7A4K"}]""",
            totalEstimasi = 18000L,
            tipePesanan = "QR Menu",
            cloudId = "hold-qr-8"
        )
        val qrDto = with(SupabaseManager) {
            qrHold.toSyncDto(userId = "u-1", remoteId = "hold-qr-8", updatedAt = 2000L)
        }
        assertEquals("QL-7A4K", qrDto.noOrder)
        assertEquals("QL-7A4K", qrDto.nomorOrder)
        assertEquals("QL-7A4K", qrDto.orderNumber)
        assertEquals("QL-7A4K", qrDto.kodeAntrean)
        assertEquals("QL-7A4K", qrDto.resolvedOrderCode)

        val rawManualHold = json.parseToJsonElement("""{"no_order":"#ORD-0005"}""").jsonObject
        val enrichedManual = SupabaseManager.enrichHoldOrderDtoFromRaw(
            manualDto.copy(resolvedOrderCode = ""),
            rawManualHold,
            fromWebOrdersTable = false
        )
        assertEquals("#ORD-0005", enrichedManual.resolvedOrderCode)
    }
}
