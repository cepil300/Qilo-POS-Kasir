package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.KaryawanDao
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.PengaturanDao
import com.example.data.local.dao.ShiftDao
import com.example.data.local.dao.TransaksiDao
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepMenu
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.resolvedNamaPemilik
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Database(
    entities = [
        BahanBaku::class,
        Menu::class,
        ResepMenu::class,
        AddOn::class,
        ResepAddOn::class,
        MenuAddOnCrossRef::class,
        Kategori::class,
        PengaturanToko::class,
        Transaksi::class,
        DetailTransaksi::class,
        HoldOrder::class,
        PengeluaranKas::class,
        LogWaste::class,
        LogStok::class,
        Karyawan::class,
        ShiftKasir::class
    ],
    version = 33,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun bahanBakuDao(): BahanBakuDao
    abstract fun menuDao(): MenuDao
    abstract fun transaksiDao(): TransaksiDao
    abstract fun kategoriDao(): KategoriDao
    abstract fun pengaturanDao(): PengaturanDao
    abstract fun karyawanDao(): KaryawanDao
    abstract fun shiftDao(): ShiftDao

    suspend fun resetAndReseedDatabase() {
        withContext(Dispatchers.IO) {
            withTransaction {
                val previousPengaturan = pengaturanDao().getPengaturanOnce()
                val now = System.currentTimeMillis()
                val preservedPengaturan = if (previousPengaturan != null && previousPengaturan.userId.isNotBlank()) {
                    PengaturanToko(
                        userId = previousPengaturan.userId,
                        userEmail = previousPengaturan.userEmail,
                        username = previousPengaturan.username,
                        autoSyncEnabled = previousPengaturan.autoSyncEnabled,
                        ownerPin = previousPengaturan.ownerPin,
                        securityQuestion = previousPengaturan.securityQuestion,
                        securityAnswer = previousPengaturan.securityAnswer,
                        namaPemilik = previousPengaturan.namaPemilik,
                        activeRole = "OWNER",
                        activeKaryawanNama = previousPengaturan.resolvedNamaPemilik(),
                        updatedAt = now
                    )
                } else {
                    PengaturanToko(updatedAt = now)
                }

                transaksiDao().clearAllTransaksiData()
                shiftDao().deleteAllShifts()
                menuDao().deleteAllMenuAddOnRefs()
                menuDao().deleteAllResepMenu()
                menuDao().deleteAllResepAddOn()
                menuDao().deleteAllMenus()
                menuDao().deleteAllAddOns()
                bahanBakuDao().deleteAllBahan()
                kategoriDao().deleteAllKategori()
                karyawanDao().deleteAllKaryawan()

                pengaturanDao().upsertPengaturan(preservedPengaturan)
                kategoriDao().insertKategori(Kategori(nama = "Kopi", urutan = 0, updatedAt = now))
                kategoriDao().insertKategori(Kategori(nama = "Non-Kopi", urutan = 1, updatedAt = now))
                kategoriDao().insertKategori(Kategori(nama = "Makanan", urutan = 2, updatedAt = now))
            }
        }
    }

    suspend fun clearForAccountSwitch() {
        withContext(Dispatchers.IO) {
            withTransaction {
                val previousPengaturan = pengaturanDao().getPengaturanOnce()
                val cleanPengaturan = if (previousPengaturan != null) {
                    PengaturanToko(
                        defaultPrinterName = previousPengaturan.defaultPrinterName,
                        defaultPrinterAddress = previousPengaturan.defaultPrinterAddress,
                        kitchenPrinterName = previousPengaturan.kitchenPrinterName,
                        kitchenPrinterAddress = previousPengaturan.kitchenPrinterAddress,
                        autoPrintStruk = previousPengaturan.autoPrintStruk,
                        jumlahSalinanStruk = previousPengaturan.jumlahSalinanStruk,
                        autoPrintTiketDapur = previousPengaturan.autoPrintTiketDapur,
                        defaultKasirGrid = previousPengaturan.defaultKasirGrid,
                        notifStokMenipis = previousPengaturan.notifStokMenipis,
                        persenStokMenipis = previousPengaturan.persenStokMenipis,
                        themeMode = previousPengaturan.themeMode,
                        accentTheme = previousPengaturan.accentTheme,
                        backupFolderUri = previousPengaturan.backupFolderUri,
                        backupFolderLabel = previousPengaturan.backupFolderLabel,
                        userId = "",
                        userEmail = "",
                        username = "",
                        lastSyncTime = 0L,
                        updatedAt = 0L
                    )
                } else {
                    PengaturanToko(updatedAt = 0L)
                }

                transaksiDao().clearAllTransaksiData()
                shiftDao().deleteAllShifts()
                menuDao().deleteAllMenuAddOnRefs()
                menuDao().deleteAllResepMenu()
                menuDao().deleteAllResepAddOn()
                menuDao().deleteAllMenus()
                menuDao().deleteAllAddOns()
                bahanBakuDao().deleteAllBahan()
                kategoriDao().deleteAllKategori()
                karyawanDao().deleteAllKaryawan()

                pengaturanDao().upsertPengaturan(cleanPengaturan)
                kategoriDao().insertKategori(Kategori(nama = "Kopi", urutan = 0, updatedAt = 0L))
                kategoriDao().insertKategori(Kategori(nama = "Non-Kopi", urutan = 1, updatedAt = 0L))
                kategoriDao().insertKategori(Kategori(nama = "Makanan", urutan = 2, updatedAt = 0L))
            }
        }
    }

    fun checkpointWal() {
        try {
            openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
                cursor.moveToFirst()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        const val DB_NAME = "kopikasir_pos.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu ADD COLUMN hasAddOn INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS kategori (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nama TEXT NOT NULL,
                        urutan INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pengaturan_toko (
                        id INTEGER NOT NULL,
                        namaToko TEXT NOT NULL,
                        alamatDanTelepon TEXT NOT NULL,
                        headerTambahan TEXT NOT NULL,
                        footerStruk TEXT NOT NULL,
                        logoPath TEXT NOT NULL,
                        tampilkanLogo INTEGER NOT NULL,
                        defaultPrinterName TEXT NOT NULL,
                        defaultPrinterAddress TEXT NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS menu_add_on_cross_ref (
                        menuId INTEGER NOT NULL,
                        addOnId INTEGER NOT NULL,
                        PRIMARY KEY(menuId, addOnId),
                        FOREIGN KEY(menuId) REFERENCES menu(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(addOnId) REFERENCES add_on(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_menu_add_on_cross_ref_menuId ON menu_add_on_cross_ref(menuId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_menu_add_on_cross_ref_addOnId ON menu_add_on_cross_ref(addOnId)")
                db.execSQL("INSERT INTO kategori (nama, urutan) VALUES ('Kopi', 0), ('Non-Kopi', 1), ('Makanan', 2)")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO pengaturan_toko (
                        id, namaToko, alamatDanTelepon, headerTambahan, footerStruk,
                        logoPath, tampilkanLogo, defaultPrinterName, defaultPrinterAddress
                    ) VALUES (
                        1,
                        'Qilo',
                        'Jl. Kopi Nusantara No. 12 • 0812-3456-7890',
                        'Specialty Coffee & Eatery',
                        'Terima kasih atas kunjungan Anda!
WiFi: Qilo_Guest / qilo1234',
                        '',
                        0,
                        '',
                        ''
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN defaultKasirGrid INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN notifStokMenipis INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN lastBackupAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'LIGHT'")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN accentTheme TEXT NOT NULL DEFAULT 'QILO_BLUE'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE pengaturan_toko SET accentTheme = 'QILO_BLUE' WHERE accentTheme IN ('BLUE', 'EMERALD')")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengeluaran_kas ADD COLUMN metodePembayaran TEXT NOT NULL DEFAULT 'Cash'")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS karyawan (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nama TEXT NOT NULL,
                        pin TEXT NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN ownerPin TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN activeRole TEXT NOT NULL DEFAULT 'OWNER'")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN activeKaryawanNama TEXT NOT NULL DEFAULT 'Owner'")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN namaKasir TEXT NOT NULL DEFAULT 'Owner'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE pengaturan_toko SET ownerPin = '' WHERE ownerPin = '123456'")
                db.execSQL("UPDATE pengaturan_toko SET activeRole = 'OWNER', activeKaryawanNama = 'Owner' WHERE ownerPin = ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu ADD COLUMN isProdukJadi INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE menu ADD COLUMN stokLangsung REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE menu ADD COLUMN stokMinimumLangsung REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE menu ADD COLUMN hppLangsung INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN securityQuestion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN securityAnswer TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS log_stok (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        itemId INTEGER NOT NULL,
                        namaItem TEXT NOT NULL,
                        satuan TEXT NOT NULL,
                        tipeAksi TEXT NOT NULL,
                        kategoriItem TEXT NOT NULL,
                        jumlahTambah REAL NOT NULL,
                        stokSebelum REAL NOT NULL,
                        stokSesudah REAL NOT NULL,
                        totalHargaBeli INTEGER NOT NULL,
                        waktu INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN persenStokMenipis INTEGER NOT NULL DEFAULT 20")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN backupFolderUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN backupFolderLabel TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shift_kasir (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        namaKasir TEXT NOT NULL,
                        waktuBuka INTEGER NOT NULL,
                        waktuTutup INTEGER NOT NULL,
                        modalAwal INTEGER NOT NULL,
                        totalPenjualanTunai INTEGER NOT NULL,
                        totalPenjualanQris INTEGER NOT NULL,
                        totalKasKecilCash INTEGER NOT NULL,
                        uangDiharapkan INTEGER NOT NULL,
                        uangFisikAkhir INTEGER NOT NULL,
                        selisih INTEGER NOT NULL,
                        jumlahTransaksi INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        catatanBuka TEXT NOT NULL,
                        catatanTutup TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN qrisImagePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN pajakPersen REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN serviceChargePersen REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE hold_order ADD COLUMN tipePesanan TEXT NOT NULL DEFAULT 'Dine-In'")
                db.execSQL("ALTER TABLE hold_order ADD COLUMN nomorMeja TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN tipePesanan TEXT NOT NULL DEFAULT 'Dine-In'")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN nomorMeja TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN pajakPersen REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN pajakRupiah INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN serviceChargePersen REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN serviceChargeRupiah INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN nominalTunai INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN nominalQris INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN alasanVoid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN waktuVoid INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN voidOleh TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE pengaturan_toko SET namaToko = 'Qilo' WHERE namaToko = 'KOPI KASIR'")
                db.execSQL("UPDATE pengaturan_toko SET footerStruk = REPLACE(footerStruk, 'KopiKasir_Guest / kopi1234', 'Qilo_Guest / qilo1234') WHERE footerStruk LIKE '%KopiKasir_Guest%'")
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN shiftUseModalAwal INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE pengaturan_toko SET activeKaryawanNama = 'Pemilik' WHERE activeKaryawanNama = 'Owner'")
                db.execSQL("UPDATE shift_kasir SET namaKasir = 'Pemilik' WHERE namaKasir = 'Owner'")
                db.execSQL("UPDATE transaksi SET namaKasir = 'Pemilik' WHERE namaKasir = 'Owner'")
                db.execSQL("UPDATE transaksi SET voidOleh = 'Pemilik' WHERE voidOleh = 'Owner'")
                db.execSQL("UPDATE transaksi SET alasanVoid = 'Dibatalkan oleh Pemilik' WHERE alasanVoid = 'Dibatalkan oleh Owner'")
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN namaPemilik TEXT NOT NULL DEFAULT 'Pemilik'")
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Hapus menu bawaan selain Matcha Latte beserta relasinya
                db.execSQL(
                    """
                    DELETE FROM resep_menu WHERE menuId IN (
                        SELECT id FROM menu WHERE nama IN (
                            'Kopi Susu Gula Aren', 'Caffe Latte', 'Americano',
                            'Vanilla Latte', 'Signature Chocolate', 'Butter Croissant'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM menu_add_on_cross_ref WHERE menuId IN (
                        SELECT id FROM menu WHERE nama IN (
                            'Kopi Susu Gula Aren', 'Caffe Latte', 'Americano',
                            'Vanilla Latte', 'Signature Chocolate', 'Butter Croissant'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM menu WHERE nama IN (
                        'Kopi Susu Gula Aren', 'Caffe Latte', 'Americano',
                        'Vanilla Latte', 'Signature Chocolate', 'Butter Croissant'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE menu SET nama = 'Dummy Matcha Latte'
                    WHERE nama = 'Matcha Latte'
                      AND NOT EXISTS (SELECT 1 FROM menu WHERE nama = 'Dummy Matcha Latte')
                    """.trimIndent()
                )

                // Hapus add-on bawaan selain untuk Matcha Latte
                db.execSQL(
                    """
                    DELETE FROM resep_add_on WHERE addOnId IN (
                        SELECT id FROM add_on WHERE nama IN (
                            'Iced (Es + Cup 16oz)', 'Extra Espresso Shot', 'Extra Gula Aren'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM menu_add_on_cross_ref WHERE addOnId IN (
                        SELECT id FROM add_on WHERE nama IN (
                            'Iced (Es + Cup 16oz)', 'Extra Espresso Shot', 'Extra Gula Aren'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM add_on WHERE nama IN (
                        'Iced (Es + Cup 16oz)', 'Extra Espresso Shot', 'Extra Gula Aren'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE add_on SET nama = 'Dummy Tambah Oat Milk'
                    WHERE nama = 'Tambah Oat Milk'
                      AND NOT EXISTS (SELECT 1 FROM add_on WHERE nama = 'Dummy Tambah Oat Milk')
                    """.trimIndent()
                )

                // Hapus stok bahan baku bawaan selain untuk Matcha Latte & add-on-nya
                db.execSQL(
                    """
                    DELETE FROM resep_menu WHERE bahanId IN (
                        SELECT id FROM bahan_baku WHERE nama IN (
                            'Biji Kopi Espresso', 'Gula Aren Cair', 'Bubuk Cokelat Premium',
                            'Sirup Vanilla', 'Cup Kertas Hot 8oz', 'Croissant Butter'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM resep_add_on WHERE bahanId IN (
                        SELECT id FROM bahan_baku WHERE nama IN (
                            'Biji Kopi Espresso', 'Gula Aren Cair', 'Bubuk Cokelat Premium',
                            'Sirup Vanilla', 'Cup Kertas Hot 8oz', 'Croissant Butter'
                        )
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM bahan_baku WHERE nama IN (
                        'Biji Kopi Espresso', 'Gula Aren Cair', 'Bubuk Cokelat Premium',
                        'Sirup Vanilla', 'Cup Kertas Hot 8oz', 'Croissant Butter'
                    )
                    """.trimIndent()
                )

                val bahanRenames = listOf(
                    "Susu UHT Full Cream" to "Dummy Susu UHT Full Cream",
                    "Oat Milk Barista" to "Dummy Oat Milk Barista",
                    "Bubuk Matcha Jepang" to "Dummy Bubuk Matcha Jepang",
                    "Cup Plastik 16oz + Tutup" to "Dummy Cup Plastik 16oz + Tutup",
                    "Es Batu Kristal" to "Dummy Es Batu Kristal"
                )
                bahanRenames.forEach { (oldName, newName) ->
                    db.execSQL(
                        """
                        UPDATE bahan_baku SET nama = '$newName'
                        WHERE nama = '$oldName'
                          AND NOT EXISTS (SELECT 1 FROM bahan_baku WHERE nama = '$newName')
                        """.trimIndent()
                    )
                }

                // Tambahkan 1 snack ringan pada Produk Jadi
                db.execSQL(
                    """
                    INSERT INTO menu (nama, kategori, hargaJual, isActive, hasAddOn, isProdukJadi, stokLangsung, stokMinimumLangsung, hppLangsung)
                    SELECT 'Dummy Snack Ciki', 'Makanan', 5000, 1, 0, 1, 20.0, 5.0, 3000
                    WHERE NOT EXISTS (SELECT 1 FROM menu WHERE nama = 'Dummy Snack Ciki')
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN userEmail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN autoSyncEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN lastSyncTime INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE menu ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transaksi ADD COLUMN isSynced INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN username TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE karyawan ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE pengaturan_toko
                    SET updatedAt = CASE
                        WHEN lastSyncTime > 0 THEN lastSyncTime
                        WHEN ownerPin != '' OR namaToko != 'Qilo' THEN (CAST(strftime('%s', 'now') AS INTEGER) * 1000)
                        ELSE 0
                    END
                    """.trimIndent()
                )
                db.execSQL("UPDATE karyawan SET updatedAt = (CAST(strftime('%s', 'now') AS INTEGER) * 1000)")
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val uuidExpr =
                    "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || substr('89ab', (abs(random()) % 4) + 1, 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"
                val nowExpr = "(CAST(strftime('%s', 'now') AS INTEGER) * 1000)"

                db.execSQL("ALTER TABLE transaksi ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE transaksi SET cloudId = $uuidExpr WHERE cloudId = ''")

                db.execSQL("ALTER TABLE pengeluaran_kas ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE pengeluaran_kas SET cloudId = $uuidExpr WHERE cloudId = ''")

                db.execSQL("ALTER TABLE log_waste ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE log_waste SET cloudId = $uuidExpr WHERE cloudId = ''")

                db.execSQL("ALTER TABLE log_stok ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE log_stok SET cloudId = $uuidExpr WHERE cloudId = ''")

                db.execSQL("ALTER TABLE hold_order ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE hold_order ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE hold_order SET cloudId = $uuidExpr WHERE cloudId = ''")
                db.execSQL("UPDATE hold_order SET updatedAt = CASE WHEN waktuHold > 0 THEN waktuHold ELSE $nowExpr END WHERE updatedAt = 0")

                db.execSQL("ALTER TABLE shift_kasir ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE shift_kasir ADD COLUMN deviceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE shift_kasir ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE shift_kasir SET cloudId = $uuidExpr WHERE cloudId = ''")
                db.execSQL("UPDATE shift_kasir SET updatedAt = CASE WHEN waktuTutup > 0 THEN waktuTutup WHEN waktuBuka > 0 THEN waktuBuka ELSE $nowExpr END WHERE updatedAt = 0")

                db.execSQL("ALTER TABLE add_on ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE add_on SET updatedAt = $nowExpr WHERE updatedAt = 0")

                db.execSQL("ALTER TABLE kategori ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE kategori SET updatedAt = $nowExpr WHERE updatedAt = 0")
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val uuidExpr =
                    "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || substr('89ab', (abs(random()) % 4) + 1, 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"
                db.execSQL("ALTER TABLE menu ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE menu SET cloudId = $uuidExpr WHERE cloudId = ''")
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN qrisStaticPayload TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bahan_baku ADD COLUMN pakaiKemasan INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bahan_baku ADD COLUMN namaKemasan TEXT NOT NULL DEFAULT 'Kemasan'")
                db.execSQL("ALTER TABLE bahan_baku ADD COLUMN isiPerKemasan REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE log_stok ADD COLUMN qtyKemasan REAL")
                db.execSQL("ALTER TABLE log_stok ADD COLUMN isiPerKemasan REAL")
                db.execSQL("ALTER TABLE log_stok ADD COLUMN catatan TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transaksi ADD COLUMN keteranganDiskon TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE hold_order ADD COLUMN keteranganDiskon TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN nomorHp TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val hasIsAvailable = db.query("PRAGMA table_info(menu)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    var found = false
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx).equals("is_available", ignoreCase = true)) {
                            found = true
                            break
                        }
                    }
                    found
                }
                if (!hasIsAvailable) {
                    db.execSQL("ALTER TABLE menu ADD COLUMN is_available INTEGER NOT NULL DEFAULT 1")
                }
            }
        }

        internal val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val hasKategori = db.query("PRAGMA table_info(bahan_baku)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    var found = false
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx).equals("kategori", ignoreCase = true)) {
                            found = true
                            break
                        }
                    }
                    found
                }
                if (!hasKategori) {
                    db.execSQL("ALTER TABLE bahan_baku ADD COLUMN kategori TEXT NOT NULL DEFAULT 'Bahan Utama'")
                }
            }
        }

        internal val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingColumns = mutableSetOf<String>()
                db.query("PRAGMA table_info(pengaturan_toko)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) {
                            existingColumns.add(cursor.getString(nameIdx).lowercase())
                        }
                    }
                }
                if ("autoprintstruk" !in existingColumns) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN autoPrintStruk INTEGER NOT NULL DEFAULT 1")
                }
                if ("jumlahsalinanstruk" !in existingColumns) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN jumlahSalinanStruk INTEGER NOT NULL DEFAULT 1")
                }
                if ("autoprinttiketdapur" !in existingColumns) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN autoPrintTiketDapur INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        internal val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingColumns = mutableSetOf<String>()
                db.query("PRAGMA table_info(pengaturan_toko)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) {
                            existingColumns.add(cursor.getString(nameIdx).lowercase())
                        }
                    }
                }
                if ("kitchenprintername" !in existingColumns) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN kitchenPrinterName TEXT NOT NULL DEFAULT ''")
                }
                if ("kitchenprinteraddress" !in existingColumns) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN kitchenPrinterAddress TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        internal val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val pengaturanCols = mutableSetOf<String>()
                db.query("PRAGMA table_info(pengaturan_toko)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) {
                            pengaturanCols.add(cursor.getString(nameIdx).lowercase())
                        }
                    }
                }
                if ("cashroundingstep" !in pengaturanCols) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN cashRoundingStep INTEGER NOT NULL DEFAULT 0")
                }
                if ("cashroundingmode" !in pengaturanCols) {
                    db.execSQL("ALTER TABLE pengaturan_toko ADD COLUMN cashRoundingMode TEXT NOT NULL DEFAULT 'NEAREST'")
                }

                val transaksiCols = mutableSetOf<String>()
                db.query("PRAGMA table_info(transaksi)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) {
                            transaksiCols.add(cursor.getString(nameIdx).lowercase())
                        }
                    }
                }
                if ("pembulatanrupiah" !in transaksiCols) {
                    db.execSQL("ALTER TABLE transaksi ADD COLUMN pembulatanRupiah INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        MIGRATION_32_33
                    )
                    .fallbackToDestructiveMigration(true)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .addCallback(SeedDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        @JvmStatic
        fun getDatabase(context: Context): AppDatabase = getInstance(context)

        fun checkpointAndCloseIfOpen() {
            synchronized(this) {
                INSTANCE?.let { db ->
                    db.checkpointWal()
                    db.close()
                }
                INSTANCE = null
            }
        }
    }

    private class SeedDatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        seedInitialData(database)
                    } catch (e: Exception) {
                        com.example.util.StartupCrashLogger.logException(null, "SeedDatabaseCallback", e)
                    }
                }
            }
        }
    }
}

private suspend fun seedInitialData(db: AppDatabase) {
    val bahanDao = db.bahanBakuDao()
    val menuDao = db.menuDao()
    val kategoriDao = db.kategoriDao()
    val pengaturanDao = db.pengaturanDao()

    // 0. Seed Pengaturan Toko & Kategori Default
    pengaturanDao.upsertPengaturan(PengaturanToko())
    kategoriDao.insertKategori(Kategori(nama = "Kopi", urutan = 0))
    kategoriDao.insertKategori(Kategori(nama = "Non-Kopi", urutan = 1))
    kategoriDao.insertKategori(Kategori(nama = "Makanan", urutan = 2))

    // 1. Seed Bahan Baku (khusus kebutuhan Dummy Matcha Latte & add-on-nya)
    val susuId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Dummy Susu UHT Full Cream",
            satuan = "gram",
            stok = 5000.0,
            hargaModalPerSatuan = 20.0,
            batasMinimum = 500.0,
            kategori = com.example.data.local.entity.BahanKategori.BAHAN_UTAMA
        )
    )
    val oatId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Dummy Oat Milk Barista",
            satuan = "gram",
            stok = 2000.0,
            hargaModalPerSatuan = 45.0,
            batasMinimum = 300.0,
            kategori = com.example.data.local.entity.BahanKategori.BAHAN_UTAMA
        )
    )
    val matchaId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Dummy Bubuk Matcha Jepang",
            satuan = "gram",
            stok = 600.0,
            hargaModalPerSatuan = 350.0,
            batasMinimum = 100.0,
            kategori = com.example.data.local.entity.BahanKategori.BUBUK_MINUMAN
        )
    )
    val cup16Id = bahanDao.insertBahan(
        BahanBaku(
            nama = "Dummy Cup Plastik 16oz + Tutup",
            satuan = "pcs",
            stok = 120.0,
            hargaModalPerSatuan = 950.0,
            batasMinimum = 20.0,
            kategori = com.example.data.local.entity.BahanKategori.PENDUKUNG_DAN_CUP
        )
    )
    val esBatuId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Dummy Es Batu Kristal",
            satuan = "gram",
            stok = 6000.0,
            hargaModalPerSatuan = 5.0,
            batasMinimum = 1000.0,
            kategori = com.example.data.local.entity.BahanKategori.BAHAN_UTAMA
        )
    )

    // 2. Seed Varian / Add-on khusus Dummy Matcha Latte
    val oatMilkId = menuDao.saveAddOnWithResep(
        addOnId = null,
        nama = "Dummy Tambah Oat Milk",
        hargaTambahan = 8000L,
        komposisi = listOf(
            oatId to 100.0
        )
    )

    // 3. Seed Menu Utama & Produk Jadi
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Dummy Matcha Latte",
        kategori = "Non-Kopi",
        hargaJual = 26000L,
        komposisi = listOf(
            matchaId to 12.0,
            susuId to 180.0,
            cup16Id to 1.0,
            esBatuId to 120.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(oatMilkId)
    )
    menuDao.insertMenu(
        Menu(
            cloudId = java.util.UUID.randomUUID().toString(),
            nama = "Dummy Snack Ciki",
            kategori = "Makanan",
            hargaJual = 5000L,
            isActive = true,
            hasAddOn = false,
            isProdukJadi = true,
            stokLangsung = 20.0,
            stokMinimumLangsung = 5.0,
            hppLangsung = 3000L
        )
    )
}
