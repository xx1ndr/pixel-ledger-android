# Pixel Ledger (Android)

Aplikasi Android offline untuk mencatat pemasukan, pengeluaran, dan tabungan. Semua data disimpan di SQLite perangkat. Tidak ada izin internet, tidak ada akun, tidak ada sinkronisasi.

Tampilannya bergaya GoPay: header hijau, kartu putih membulat, pintasan aksi di beranda, dan navbar mengambang dengan tombol `+` di tengah.

## Unduh APK

Unduh langsung (v1.3): https://github.com/xx1ndr/pixel-ledger-android/releases/download/v1.3/PixelLedger.apk

Atau buka halaman rilis: https://github.com/xx1ndr/pixel-ledger-android/releases/latest

Di HP, izinkan instal dari sumber tidak dikenal saat diminta, lalu buka file APK tersebut. APK ditandatangani dan siap dipasang. Minimum Android 7 (API 24).

## Isi aplikasi

- **Beranda**: saldo bulan ini (pemasukan − pengeluaran − setoran), total tabungan, pilihan bulan, ringkasan pemasukan/pengeluaran/tabungan, pengeluaran per kategori, dan aktivitas terakhir.
- **Buku Kas**: catat pengeluaran dan pemasukan dengan kategori, tanggal, dan catatan; filter kategori, filter bulan, dan pencarian.
- **Tabung**: target dengan progres, setoran maupun penarikan, dan riwayat per bulan. Menghapus target tidak menghapus riwayat setorannya.
- **Catatan**: judul, isi, dan sematkan.
- **Menu data** (ikon `⋮` di kanan atas): cadangkan semua data ke `.json`, pulihkan dari `.json`, dan info aplikasi.
- Semua entri bisa diubah atau dihapus lewat tombol `⋮` pada tiap baris.

Upgrade dari v1.1/v1.2 ke v1.3 **tidak menghapus data lama**.

## Bangun dari sumber

Butuh JDK 17 dan Android SDK (build-tools + platform). Jalankan di PowerShell:

```powershell
.\build.ps1
```

Script mencari JDK lewat `JAVA_HOME` dan SDK lewat `ANDROID_HOME`/`ANDROID_SDK_ROOT`, membaca versi dari `AndroidManifest.xml`, lalu menghasilkan `PixelLedger.apk`. Kunci tanda tangan dibuat otomatis sebagai `keystore.jks` di folder ini saat build pertama. Simpan file itu jika ingin update nanti dengan tanda tangan yang sama.

Struktur singkat:

- `AndroidManifest.xml` — deklarasi aktivitas, tema, dan versi.
- `res/` — tema, warna, ikon, dan id resource.
- `src/com/pixel/ledger/` — `MainActivity.java` (UI) dan `Db.java` (SQLite).
- `build.ps1` — kompilasi aapt2 → javac → d8 → zipalign → apksigner.
