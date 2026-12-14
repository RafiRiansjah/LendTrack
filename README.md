# LendTrack , Item Lending & Borrowing Tracker
 
Aplikasi Android untuk mencatat barang yang dipinjamkan ke orang lain atau dipinjam dari orang lain, seperti charger dan buku, supaya tidak ada lagi barang yang lupa dikembalikan.
 
Final Project mata kuliah **Pemrograman Perangkat Bergerak (M)** – Institut Teknologi Sepuluh Nopember.
 
## Anggota Tim – Lavita 03
 
| NRP | Nama |
| --- | --- |
| 5053251014 | Muhammad Rafi Riansjah |
| 5053251035 | Azendra Kenar Arviant |
 
## Fitur
 
- Tambah, ubah, dan hapus catatan pinjaman (dengan tombol **Batalkan** setelah hapus)
- Status otomatis: **Dipinjam**, **Terlambat**, **Dikembalikan**
- Ringkasan jumlah per status, bisa diklik untuk memfilter
- Pencarian berdasarkan nama barang atau nama orang
- Keterangan sisa hari, misalnya "3 hari lagi" atau "Terlambat 2 hari"
- Pilihan cepat jatuh tempo: 3 hari, 1 minggu, 2 minggu
- Notifikasi pengingat harian untuk pinjaman terlambat atau jatuh tempo
- Tombol **Ingatkan via WhatsApp** dengan pesan otomatis

## Teknologi
 
- Kotlin + Jetpack Compose (Material 3)
- Arsitektur MVVM
- Room Database (penyimpanan lokal)
- WorkManager (pengingat harian)
- Navigation Compose
