# Changelog MotoLog

Semua perubahan penting pada aplikasi **MotoLog** dicatat di dokumen ini.

## [1.4] - 2026-12-20

### Perbaikan & Peningkatan
- **Teks Melingkar pada Widget "MotoLog • Dial Retro"**: Cincin kayu walnut diperlebar sehingga nama kendaraan tampil melingkar penuh warna gading di bagian atas dan pelat nomor melingkar tegak (kiri ke kanan) di bagian bawah tanpa terpotong elipsis.
- **Drum Odometer Lebih Besar**: Jendela dan digit odometer mekanis 6 digit pada dial retro diperbesar drastis agar terbaca jelas sekilas dari Home Screen.
- **Nama Kendaraan Utuh di Widget "MotoLog Status"**: Header nama kendaraan kini mendukung hingga 2 baris pada ukuran sempit agar tidak lagi terpotong.
- **Tombol Cepat Lebih Besar di Kedua Widget**: Ukuran tombol `+ BBM` dan `+ Servis` (tinggi, padding, ikon, dan teks) diperbesar pada kedua widget agar lebih nyaman ditekan.

## [1.3] - 2026-12-20

### What's New
- **Widget Lingkaran "MotoLog • Dial Retro"**: Model widget kedua berbentuk speedometer analog klasik (bezel krom, cincin kayu walnut, muka dial krem, jarum merah, busur indikator servis adaptif, serta drum odometer mekanis 6 digit) yang tersedia terpisah di daftar Widget HP tanpa bingkai kotak.
- **Panel Mengambang Cepat 80% Transparan dari Widget**: Mengetuk tombol `+ BBM` atau `+ Servis` pada kedua widget (`MotoLog Status` dan `MotoLog • Dial Retro`) kini langsung memunculkan panel input ringkas sekali layar semi-transparan 80% di atas Home Screen tanpa membuka aplikasi penuh.
- **Sinkronisasi Tema & Data Otomatis**: Panel mengambang otomatis mengikuti tema aktif aplikasi (termasuk Klasik Retro), menyimpan langsung ke database lokal beserta pemicu auto-backup, menyegarkan kedua widget otomatis, dan menutup kembali mulus ke layar utama.

## [1.2] - 2026-12-19

### What's New
- **Tema Klasik Retro pada Form Edit & Pemilih Tanggal**: Seluruh form tambah/ubah (Kendaraan, Servis, BBM), pengelola & editor preset, konfigurasi GitHub, serta kalender pemilih tanggal kini otomatis menyesuaikan gaya **panel kayu walnut, bingkai bezel krom, dan isian dial krem** saat template dasbor Klasik Retro dipilih.
- **Kontras Dua Lapis pada Modal Retro**: Menjaga keterbacaan teks gading di atas panel kayu gelap dan tinta espresso di atas isian/kartu dial krem tanpa memengaruhi template dasbor lainnya.

### Perbaikan & Peningkatan
- **Tata Letak Widget Kecil & Ganti Kendaraan**: Memperbaiki tampilan widget ukuran kecil/meninggi (2×2 & 2×3) agar tetap menampilkan KPI servis, BBM, dan tombol aksi cepat, serta memperbaiki tombol ganti kendaraan agar bekerja mandiri di widget tanpa mengubah kendaraan aktif di aplikasi.

## [1.1] - 2026-12-14

### What's New
- **Widget Home Screen "Asymmetric Floating Elements"**: Widget baru dengan wadah transparan tanpa kotak bingkai, ilustrasi vektor 3/4 Motor & Mobil yang menonjol keluar garis kartu, dukungan Material 3 Dynamic Color (otomatis gelap/terang sesuai sistem), serta tombol kapsul melayang `+ BBM` dan `+ Servis` langsung ke form input.
- **Widget Responsif & Sinkron Otomatis**: Ukuran widget dapat diatur bebas oleh pengguna (mode ringkas, standar 4×2, hingga diperbesar 4×3+ yang menampilkan odometer, servis terakhir, dan daftar estimasi servis), dilengkapi tombol ganti cepat kendaraan dan sinkronisasi otomatis tiap ada perubahan data.
- **Menu Pengaturan Kipas Radial & Kertas Lipat 3D**: Navigasi Pengaturan baru berbentuk kipas radial interaktif yang membuka panel catatan bergaya kertas lipat tiga dimensi.
- **Dukungan Restore Backup Versi Lama**: Otomatis mengenali dan memigrasi file backup JSON MotoLog versi sebelumnya termasuk rincian item servis dan sinkronisasi odometer tertinggi.

### Perbaikan & Peningkatan
- **Perbaikan Posisi Tutorial Interaktif**: Menyelaraskan koordinat kartu panduan dengan *window insets* sistem agar tidak lagi tumpang tindih dengan grafik pengeluaran maupun bilah navigasi bawah.
- **Pembaruan Pipeline Rilis Otomatis**: Upgrade workflow build & rilis GitHub ke runtime Node.js 24.

## [1.0] - 2026-12-12

### What's New
- Peluncuran perdana **MotoLog v1.0** dengan tampilan **Modern Otomotif Gelap** dan ikon adaptif roda-pena log.
- **Splash Screen Animasi**: Animasi roda berputar, sapuan busur odometer, jarum pena logbook, serta badge versi `v1.0`.
- **Multi-Kendaraan**: Mendukung pencatatan beberapa sepeda motor dan mobil lengkap dengan pengalih cepat di Dashboard.
- **Database SQL Lokal (Room)**: Menyimpan riwayat perawatan dan pembelian BBM secara terpisah dan aman di perangkat.
- **Estimasi Servis Hibrida (km + hari)**: Menghitung sisa jarak tempuh dan sisa hari menuju servis berikutnya dengan status *Aman*, *Segera*, dan *Waktunya Servis*.
- **Grafik Pengeluaran Bulanan**: Grafik batang interaktif Canvas untuk membandingkan biaya Servis vs BBM selama 6 bulan terakhir.
- **Preset Editable**: Kategori servis dan jenis BBM untuk Motor dan Mobil dapat disesuaikan, ditambah, maupun dihapus.
- **Auto-Backup Lokal (SAF + WorkManager)**: Otomatis membuat cadangan JSON ke folder pilihan di perangkat setiap ada input baru dan secara berkala.
- **Kustomisasi Tema Penuh**: 5 template tema, 3 template tata letak Dashboard (*Cockpit Modern*, *Minimalis Ringkas*, *Bento Grid*), 6 font lokal, ukuran font dinamis, serta warna teks dan aksen.
- **Tutorial Interaktif Mode Highlight**: Panduan spotlight langsung di atas elemen antarmuka.
- **In-App Auto-Update GitHub**: Cek rilis terbaru dari repositori GitHub, tampilkan *What's New*, unduh APK dengan animasi tachometer, pasang, dan hapus file installer secara otomatis.
