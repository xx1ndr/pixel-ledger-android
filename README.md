# Pixel Ledger (Android)

Aplikasi Android untuk mencatat pengeluaran dan tabungan, dengan catatan. Semua data disimpan di SQLite perangkat. Tidak ada izin internet, tidak ada akun, tidak ada sinkronisasi.

Tampilannya bergaya GoPay: header hijau, kartu putih membulat, pintasan aksi di beranda, dan navbar mengambang dengan tombol `+` di tengah.

## Unduh APK

Unduh langsung (v1.2): https://github.com/xx1ndr/pixel-ledger-android/releases/download/v1.2/PixelLedger.apk

Atau buka halaman rilis: https://github.com/xx1ndr/pixel-ledger-android/releases/latest

Perubahan v1.2: tampilan hijau-putih ala GoPay, dialog tidak langsung tertutup saat validasi gagal, keyboard tidak menutup tombol, target tabungan tidak hilang saat menyunting setoran, ikon tidak terpotong, dan nominal hanya menerima angka.

Di HP, izinkan instal dari sumber tidak dikenal saat diminta, lalu buka file APK tersebut.

APK ini ditandatangani dan siap dipasang. Minimum Android 7 (API 24).

## Isi aplikasi

- **Beranda**: total tabungan, pengeluaran bulan ini, rasio tabung/keluar, aktivitas terakhir.
- **Keluar**: catat pengeluaran dengan kategori, tanggal, dan catatan; filter per kategori.
- **Tabung**: target dengan progres, setoran per target, riwayat setoran.
- **Catatan**: judul, isi, dan sematkan.
- Semua entri bisa diubah atau dihapus lewat tombol `⋮`.

## Bangun dari sumber

Butuh JDK 17 dan Android SDK (build-tools + platform). Jalankan di PowerShell:

```powershell
.\build.ps1
```

Script akan mencari JDK lewat `JAVA_HOME` dan SDK lewat `ANDROID_HOME`/`ANDROID_SDK_ROOT`, lalu menghasilkan `PixelLedger.apk`. Kunci tanda tangan dibuat otomatis sebagai `keystore.jks` di folder ini saat build pertama. Simpan file itu jika ingin update nanti dengan tanda tangan yang sama.

Struktur singkat:

- `AndroidManifest.xml` — deklarasi aktivitas dan tema.
- `res/` — tema, warna, ikon, dan id resource.
- `src/com/pixel/ledger/` — `MainActivity.java` (UI) dan `Db.java` (SQLite).
- `build.ps1` — kompilasi aapt2 → javac → d8 → zipalign → apksigner.
