# Keuangan Pribadi

Aplikasi pencatatan dan pengelolaan keuangan pribadi berbasis Android yang membantu penggunanya memantau kondisi finansial secara lebih teratur — **100% offline**, semua data tersimpan lokal di HP, tanpa server atau akun cloud.

Pengguna dapat mencatat pemasukan dan pengeluaran harian dengan kategori yang bisa disesuaikan sendiri, serta mengelola pengeluaran wajib bulanan seperti listrik, air, WiFi, dan cicilan — lengkap dengan pengingat jatuh tempo dan pencatatan otomatis saat ditandai lunas.

Aplikasi ini memberikan gambaran kesehatan keuangan berdasarkan rata-rata pemasukan beberapa bulan terakhir, sehingga tetap akurat meski pemasukan tidak tentu (misalnya pekerja lepas). Saat kondisi keuangan sehat dan ada dana lebih, aplikasi menyarankan untuk mulai menabung atau menambah investasi. Sebaliknya, saat kondisi kurang stabil, aplikasi mendorong pengguna untuk menahan dulu kontribusi investasi baru dan membenahi arus kas — tanpa pernah menyarankan menjual investasi yang sudah dimiliki, karena keputusan sebesar itu sebaiknya dipikirkan matang, bukan reaksi mendadak.

Untuk pengguna yang punya emas, saham, kripto, atau investasi lain, tersedia watchlist harga real-time sekaligus pencatatan jumlah kepemilikan, sehingga nilai total kekayaan (saldo kas + nilai investasi) bisa dipantau — ditampilkan terpisah dari saldo kas supaya arus kas harian tetap jernih.

Dengan Keuangan Pribadi, pengguna dapat membuat keputusan finansial yang lebih sadar, terencana, dan aman — dilindungi kunci PIN/biometrik dan sepenuhnya privat karena tidak ada data yang meninggalkan HP.

## Fitur

- **Transaksi** — catat pemasukan & pengeluaran harian, kategori custom (ikon otomatis sesuai nama)
- **Pengeluaran Wajib** — kelola tagihan rutin bulanan, pengingat jatuh tempo, tandai lunas otomatis jadi transaksi
- **Ringkasan** — saldo bulanan, grafik pengeluaran per kategori, kartu Kesehatan Keuangan (alokasi 50/30/20 berbasis rata-rata pemasukan 3 bulan)
- **Investasi** — watchlist harga real-time (emas, kripto, saham IDX, kurs) via API publik, pencatatan jumlah kepemilikan & nilai total
- **Total Kekayaan** — saldo kas dan nilai investasi ditampilkan terpisah, tidak dicampur
- **Backup & Pemulihan** — export CSV (transaksi) atau backup lengkap JSON (semua data), plus pemulihan sekali klik — berguna saat pindah HP
- **Kunci Aplikasi** — verifikasi PIN/pola/sidik jari/wajah setiap kali dibuka

## Privasi

Tidak ada backend, tidak ada akun, tidak ada analytics. Database tersimpan di penyimpanan privat aplikasi (`/data/data/com.ali.keuangan/`). Satu-satunya lalu lintas jaringan adalah permintaan harga aset publik (CoinGecko, Yahoo Finance, dll) saat memakai fitur Investasi — tidak ada data pemasukan/pengeluaran yang pernah dikirim ke mana pun.

## Teknologi

- Kotlin + Jetpack Compose (Material 3)
- Room (SQLite) untuk penyimpanan lokal
- Navigation Compose
- AndroidX Biometric untuk kunci aplikasi

## Build

```bash
./gradlew assembleDebug
```

APK debug akan ada di `app/build/outputs/apk/debug/`. Minimum SDK 24 (Android 7.0).
