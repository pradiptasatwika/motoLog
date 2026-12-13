# MotoLog — Catatan Servis & BBM Kendaraan

**MotoLog** (`com.ekofebri.motolog`) adalah aplikasi Android berbasis Kotlin & Jetpack Compose untuk mencatat riwayat perawatan kendaraan, pembelian bahan bakar (BBM), memantau estimasi jadwal servis berikutnya, dan menganalisis pengeluaran bulanan secara lokal menggunakan database SQL (Room).

---

## Fitur Utama

1. **Multi-Kendaraan (Motor & Mobil)**
   - Catat lebih dari satu kendaraan lengkap dengan nama, merek/tipe, plat nomor, tahun, warna penanda, dan odometer terkini.
   - Beralih antar kendaraan secara instan melalui bilah pemilih di bagian atas Dashboard.

2. **Dashboard Informatif & Estimasi Servis Hibrida**
   - Menampilkan tanggal dan detail **Servis Terakhir** serta **Pembelian BBM Terakhir**.
   - Menghitung **Estimasi Servis Berikutnya** berdasarkan **kombinasi jarak odometer (km) dan interval hari** (mana yang lebih cepat tercapai), lengkap dengan indikator status *Aman*, *Segera*, dan *Waktunya Servis*.
   - Tersedia **3 template tata letak Dashboard**: *Cockpit Modern*, *Minimalis Ringkas*, dan *Bento Grid*.

3. **Riwayat Terpisah & Grafik Pengeluaran Bulanan**
   - Tab **Servis** dan tab **BBM** dipisahkan agar pencarian, filter per kendaraan, dan pengelolaan data lebih rapi.
   - **Grafik Pengeluaran Bulanan** interaktif membandingkan total biaya Servis vs BBM selama 6 bulan terakhir.
   - Penghitungan rata-rata efisiensi BBM (**km/L**) otomatis.

4. **Preset Perawatan & BBM yang Dapat Diedit**
   - Sudah dilengkapi preset lengkap untuk **Sepeda Motor** (Oli Mesin, Gardan, CVT, Rantai, Rem, Busi, Filter Udara) dan **Mobil** (Oli Mesin, Filter, Spooring, Rem, AC, Transmisi), serta berbagai jenis **BBM** (Pertalite, Pertamax, Turbo, Shell, Dexlite, Dex).
   - Semua preset dapat diubah, ditambah, atau dihapus sesuai kebutuhan kendaraan Anda.

5. **Auto-Backup ke Folder Lokal Perangkat**
   - Menggunakan *Storage Access Framework (SAF)* untuk memilih folder lokal tujuan tanpa izin penyimpanan berlebih.
   - Mendukung **Auto-Backup otomatis setiap ada input/perubahan data** dan **Backup Berkala** (Harian, 3 Hari, Mingguan) via `WorkManager`, plus fitur **Restore** dari file `.json`.

6. **Kustomisasi Tema, Font & Tata Letak Penuh**
   - **5 Template Tema**: *Dark Automotive*, *Midnight Neon*, *Carbon Sport*, *Clean Daylight*, *Touring Forest*.
   - **6 Pilihan Font**: *Plus Jakarta Sans*, *Space Grotesk*, *Outfit*, *Inter*, *JetBrains Mono*, *Roboto Mono*.
   - Pengaturan skala **Ukuran Font** (85%–125%), **Warna Font**, dan **Warna Aksen**.

7. **Tutorial Interaktif (Mode Highlight)**
   - Panduan spotlight langsung menyorot komponen penting di layar saat pertama kali digunakan, dan dapat diputar ulang kapan saja lewat ikon `?` atau menu Pengaturan.

8. **Auto-Update In-App dari GitHub Releases**
   - Atur alamat repositori GitHub (`owner/repo`) di **Pengaturan → Pembaruan Aplikasi**.
   - Dilengkapi animasi pengunduhan bergaya tachometer bengkel, tampilan *Changelog & What's New*, pemicu instalasi APK, serta **penghapusan file `.apk` sementara secara otomatis** setelah pembaruan selesai.

---

## Alur Build & Auto-Release GitHub

Proyek ini sudah dikonfigurasi dengan workflow GitHub Actions di `.github/workflows/release.yml` menggunakan **Gradle 9.3.1**, **Java 21**, dan **Node.js 22**:

1. Setiap kali Anda melakukan `push` ke branch `main` (atau push tag `v*`), GitHub Actions akan menjalankan `scripts/generate-release-notes.mjs` untuk menyusun **What's New** & **Changelog** otomatis dari `CHANGELOG.md` dan riwayat commit.
2. APK akan dibangun secara otomatis dan dipublikasikan ke **GitHub Releases (`latest`)** agar langsung terbaca oleh fitur Auto-Update di aplikasi MotoLog.
3. *(Opsional)* Tambahkan repository secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD` pada GitHub agar workflow menghasilkan APK rilis bertanda tangan produksi (`app-release.apk`).
