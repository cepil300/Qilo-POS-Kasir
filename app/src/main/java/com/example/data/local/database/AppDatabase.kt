package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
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
    version = 14,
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
            clearAllTables()
            seedInitialData(this@AppDatabase)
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
                        'KOPI KASIR',
                        'Jl. Kopi Nusantara No. 12 • 0812-3456-7890',
                        'Specialty Coffee & Eatery',
                        'Terima kasih atas kunjungan Anda!
WiFi: KopiKasir_Guest / kopi1234',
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
                        MIGRATION_13_14
                    )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(SeedDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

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
                    seedInitialData(database)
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

    // 1. Seed Bahan Baku
    val kopiId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Biji Kopi Espresso",
            satuan = "gram",
            stok = 2000.0,
            hargaModalPerSatuan = 220.0,
            batasMinimum = 250.0
        )
    )
    val susuId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Susu UHT Full Cream",
            satuan = "gram",
            stok = 5000.0,
            hargaModalPerSatuan = 20.0,
            batasMinimum = 500.0
        )
    )
    val oatId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Oat Milk Barista",
            satuan = "gram",
            stok = 2000.0,
            hargaModalPerSatuan = 45.0,
            batasMinimum = 300.0
        )
    )
    val gulaArenId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Gula Aren Cair",
            satuan = "gram",
            stok = 1500.0,
            hargaModalPerSatuan = 35.0,
            batasMinimum = 200.0
        )
    )
    val matchaId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Bubuk Matcha Jepang",
            satuan = "gram",
            stok = 600.0,
            hargaModalPerSatuan = 350.0,
            batasMinimum = 100.0
        )
    )
    val cokelatId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Bubuk Cokelat Premium",
            satuan = "gram",
            stok = 800.0,
            hargaModalPerSatuan = 120.0,
            batasMinimum = 150.0
        )
    )
    val vanillaId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Sirup Vanilla",
            satuan = "gram",
            stok = 1000.0,
            hargaModalPerSatuan = 85.0,
            batasMinimum = 150.0
        )
    )
    val cup16Id = bahanDao.insertBahan(
        BahanBaku(
            nama = "Cup Plastik 16oz + Tutup",
            satuan = "pcs",
            stok = 120.0,
            hargaModalPerSatuan = 950.0,
            batasMinimum = 20.0
        )
    )
    val cup8Id = bahanDao.insertBahan(
        BahanBaku(
            nama = "Cup Kertas Hot 8oz",
            satuan = "pcs",
            stok = 80.0,
            hargaModalPerSatuan = 850.0,
            batasMinimum = 15.0
        )
    )
    val esBatuId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Es Batu Kristal",
            satuan = "gram",
            stok = 6000.0,
            hargaModalPerSatuan = 5.0,
            batasMinimum = 1000.0
        )
    )
    val croissantId = bahanDao.insertBahan(
        BahanBaku(
            nama = "Croissant Butter",
            satuan = "pcs",
            stok = 15.0,
            hargaModalPerSatuan = 12000.0,
            batasMinimum = 5.0
        )
    )

    // 2. Seed Varian / Add-on & Resep terlebih dahulu agar bisa dipetakan ke Menu
    val icedId = menuDao.saveAddOnWithResep(
        addOnId = null,
        nama = "Iced (Es + Cup 16oz)",
        hargaTambahan = 3000L,
        komposisi = listOf(
            esBatuId to 120.0,
            cup16Id to 1.0
        )
    )
    val extraShotId = menuDao.saveAddOnWithResep(
        addOnId = null,
        nama = "Extra Espresso Shot",
        hargaTambahan = 6000L,
        komposisi = listOf(
            kopiId to 18.0
        )
    )
    val oatMilkId = menuDao.saveAddOnWithResep(
        addOnId = null,
        nama = "Tambah Oat Milk",
        hargaTambahan = 8000L,
        komposisi = listOf(
            oatId to 100.0
        )
    )
    val extraGulaArenId = menuDao.saveAddOnWithResep(
        addOnId = null,
        nama = "Extra Gula Aren",
        hargaTambahan = 4000L,
        komposisi = listOf(
            gulaArenId to 20.0
        )
    )

    // 3. Seed Menu Utama, Resep & Add-on Spesifik per Menu
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Kopi Susu Gula Aren",
        kategori = "Kopi",
        hargaJual = 22000L,
        komposisi = listOf(
            kopiId to 18.0,
            susuId to 150.0,
            gulaArenId to 25.0,
            cup16Id to 1.0,
            esBatuId to 120.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(extraShotId, oatMilkId, extraGulaArenId)
    )
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Caffe Latte",
        kategori = "Kopi",
        hargaJual = 25000L,
        komposisi = listOf(
            kopiId to 18.0,
            susuId to 180.0,
            cup8Id to 1.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(icedId, extraShotId, oatMilkId)
    )
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Americano",
        kategori = "Kopi",
        hargaJual = 18000L,
        komposisi = listOf(
            kopiId to 18.0,
            cup8Id to 1.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(icedId, extraShotId)
    )
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Vanilla Latte",
        kategori = "Kopi",
        hargaJual = 27000L,
        komposisi = listOf(
            kopiId to 18.0,
            susuId to 170.0,
            vanillaId to 20.0,
            cup8Id to 1.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(icedId, extraShotId, oatMilkId)
    )
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Matcha Latte",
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
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Signature Chocolate",
        kategori = "Non-Kopi",
        hargaJual = 24000L,
        komposisi = listOf(
            cokelatId to 25.0,
            susuId to 180.0,
            cup16Id to 1.0,
            esBatuId to 120.0
        ),
        hasAddOn = true,
        allowedAddOnIds = listOf(oatMilkId)
    )
    menuDao.saveMenuWithResep(
        menuId = null,
        nama = "Butter Croissant",
        kategori = "Makanan",
        hargaJual = 25000L,
        komposisi = listOf(
            croissantId to 1.0
        ),
        hasAddOn = false,
        allowedAddOnIds = emptyList()
    )
}
