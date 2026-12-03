<div align="center">
  <!-- Ganti src dengan path logo Qilo Anda di repositori, misal: docs/assets/qilo-logo.png -->
  <h1>Qilo POS Kasir</h1>
  <p><strong>Kasir Kilat, Bisnis Melesat — Ekosistem POS 100% Offline-First dengan Kalkulasi HPP Real-Time</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%20%26%20Web-00A2E8?style=flat-square" alt="Platform" />
    <img src="https://img.shields.io/badge/Architecture-100%25%20Offline--First-00E5A3?style=flat-square" alt="Offline-First" />
    <img src="https://img.shields.io/badge/UI-Landscape%20Optimized-0E1E38?style=flat-square" alt="Landscape UI" />
    <img src="https://img.shields.io/github/v/release/cepil300/Qilo-POS-Kasir?label=Versi%20Terbaru&color=00E5A3&style=flat-square" alt="Latest Release" />
  </p>

  <br />

<!-- Tombol Download Versi Terbaru (Ukuran Besar) -->
  <a href="https://github.com/cepil300/Qilo-POS-Kasir/releases/latest/download/QiloPOS.apk">
    <img src="https://img.shields.io/badge/Download_APK-Versi_Terbaru-8957E5?style=plastic&logo=android&logoColor=white" alt="Download Versi Terbaru Qilo" height="1550" />
  </a>
  <a href="https://github.com/cepil300/Qilo-POS-Kasir/releases">
    <img src="https://img.shields.io/badge/Riwayat_Rilis-All_Releases-0E1E38?style=plastic&logo=github&logoColor=white" alt="Riwayat Rilis Qilo" height="80" />
  </a>
</div>

---

## Tentang Qilo

**Qilo** adalah ekosistem aplikasi kasir (*Point of Sale*) modern berbasis **Android Native** yang terintegrasi dengan **Web Backoffice**. Dirancang khusus untuk mengakselerasi operasional kedai kopi, F&B, dan ritel UMKM dengan antarmuka *landscape* yang ergonomis, transaksi tanpa jeda (*zero-latency*) berkat arsitektur **100% Offline-First**, serta perhitungan Harga Pokok Penjualan (HPP) dan laba bersih secara otomatis.

---

## Mengapa Qilo Berbeda?

Berbeda dari aplikasi kasir konvensional yang sekadar mencatat transaksi atau memotong stok per barang jadi, Qilo menyelesaikan masalah inti operasional F&B:

1. **Resep Gramasi + Waste Log + HPP Real-Time**  
   Setiap penjualan menu (termasuk *add-on*) otomatis memotong takaran gramasi/mililiter bahan baku. Pemilik langsung melihat **Laba Bersih sesungguhnya** di Beranda setelah dikurangi modal bahan baku, kas kecil, dan catatan barang rusak/tumpah (*waste log*).
2. **100% Offline-First & Kebal Gangguan Sinyal**  
   Seluruh transaksi, *shift* kasir, hingga *hold order* berjalan penuh di database lokal (**Room/SQLite**) tanpa ketergantungan internet saat *rush hour*, lalu tersinkronisasi senyap ke cloud (**Supabase**) saat koneksi kembali pulih.
3. **Antarmuka Landscape Khusus Meja Kasir**  
   Tata letak dirancang presisi untuk layar tablet meja kasir—katalog menu, *add-on*, keranjang pesanan, hingga fitur *open bill* (*Hold Order*) berada dalam satu layar tanpa perlu berpindah-pindah halaman.
4. **Kedaulatan Data Penuh (Cloud + Local Backup)**  
   Selain sinkronisasi *cloud* dan ekspor laporan ke **PDF/Excel (CSV)**, pemilik usaha bebas mencadangkan (*backup*) dan memulihkan (*restore*) seluruh database langsung ke penyimpanan perangkat kapan saja.

---

## Fitur Utama

### 1. Kasir & Operasional Penjualan (POS)
* **Transaksi Cepat & Mode Offline Penuh:** Checkout tanpa jeda dengan database lokal Room dan sinkronisasi latar belakang otomatis ke Supabase.
* **Varian, Add-On & Catatan Pesanan:** Dukungan harga tambahan untuk ekstra *topping*, level gula/es, dan catatan khusus per item.
* **Hold Order (Open Bill):** Simpan sementara pesanan pelanggan yang belum dibayar dan lanjutkan transaksi kapan saja.
* **Metode Pembayaran Fleksibel:** Tunai (kalkulasi kembalian otomatis) serta Non-Tunai / QRIS (menampilkan gambar QRIS toko langsung di layar kasir).
* **Void Transaksi Terkendali:** Pembatalan struk dengan alasan tercatat yang otomatis mengembalikan stok dan menyesuaikan laporan omzet.
* **Cetak Struk Thermal Bluetooth:** Kustomisasi logo toko, *header/footer* nota, pajak, serta *service charge*.

### 2. Manajemen Menu & Kalkulasi HPP Otomatis
* **Produk Racikan & Produk Jadi:** Mendukung menu berbasis resep bahan baku maupun produk jadi siap jual.
* **Pemotongan Stok Berbasis Resep:** Otomatis mengurangi stok bahan baku sesuai takaran resep setiap kali item terjual.
* **Analitik Laba Bersih Real-Time:** Menghitung modal terpakai otomatis berdasarkan harga beli bahan baku.

### 3. Kontrol Inventaris, Kulakan & Waste
* **Notifikasi Stok Menipis:** Peringatan langsung di Beranda saat bahan baku atau produk menyentuh batas minimum.
* **Riwayat Kulakan & Stok Opname:** Pencatatan belanja bahan baku beserta biaya kulakan serta penyesuaian selisih stok fisik.
* **Waste Log:** Pencatatan bahan baku rusak, tumpah, atau kedaluwarsa agar terpisah dari laporan penjualan.

### 4. Manajemen Keuangan & Shift Kasir
* **Buka & Tutup Shift:** Input modal awal laci kasir, rekap pembayaran tunai/non-tunai, hitung uang fisik akhir, dan deteksi selisih kas (*plus/minus*).
* **Kas Kecil (Petty Cash):** Catat pengeluaran operasional harian langsung dari laci kasir yang otomatis memotong perhitungan kas fisik.
* **Ekspor Laporan:** Rekap penjualan harian/bulanan dalam format **PDF** dan **Excel / CSV**.

### 5. Keamanan Multi-Peran & Ekosistem Cloud
* **Mode Pemilik (Owner) vs Karyawan:** Pembatasan hak akses untuk menjaga kerahasiaan data modal HPP dan laporan keuangan.
* **Proteksi PIN:** PIN individu untuk setiap kasir serta PIN Pemilik untuk aksi sensitif (ubah harga, *void* transaksi, hapus data).
* **Web Backoffice Terintegrasi:** Pantau omzet, kelola menu/resep, cek stok, dan audit riwayat *shift* dari jarak jauh melalui browser.
* **In-App Auto-Update:** Pengecekan versi terbaru dan pembaruan aplikasi mandiri langsung dari dalam aplikasi.

---

## Arsitektur & Teknologi

* **Mobile App:** Android Native (Kotlin & Jetpack Compose)
* **Local Storage:** Room Database (SQLite) — *Offline-First Engine*
* **Cloud & Backend:** Supabase (Auth, Database Sync, Storage)
* **Web Backoffice:** Responsive Web Dashboard
* **Hardware Integration:** ESC/POS Bluetooth Thermal Printer

---

## Identitas Visual (Brand Palette)

| Elemen | Kode Warna (HEX) | Kegunaan |
| :--- | :--- | :--- |
| **Primary Navy** | `#0E1E38` | Teks utama, elemen navigasi, dan identitas profesional |
| **Tosca / Mint** | `#00E5A3` | Aksen utama, status aktif, dan indikator pertumbuhan |
| **Electric Cyan** | `#00A2E8` | Gradasi merek dan sorotan interaktif |
| **Neutral Gray** | `#6C757D` | Teks sekunder, label, dan deskripsi pendukung |

---

## Lisensi

Hak Cipta © 2026 **Qilo POS**. Seluruh hak cipta dilindungi undang-undang.

