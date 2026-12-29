# Arsitektur Rupalaris (Android, offline)

## Stack
| lapisan | pilihan | alasan |
|---|---|---|
| bahasa/UI | Kotlin + Jetpack Compose | standar Android |
| data | SQLite lewat Room | lokal, tanpa server |
| olah gambar | Bitmap, Canvas, ColorMatrix | bawaan Android, tanpa pustaka berat |
| pilih foto | Photo Picker | tanpa izin akses semua galeri |
| simpan | MediaStore | muncul di galeri |
| build | GitHub Actions, hasil APK | cocok tanpa Android Studio |
Tanpa login, server, iklan, dan pelacak di versi awal.

## Akses data
Data hanya di penyimpanan privat aplikasi (satu pengguna), jadi tanpa kolom pemilik.
Id berupa UUID teks dibuat aplikasi; waktu berupa epoch milidetik UTC; harga rupiah bulat.
Skema: schema.sql.

## Aksi (pengganti API)
| alur | aksi | input | hasil |
|---|---|---|---|
| F01 pilih | pickPhotos | maks 20 | daftar URI |
| F02 resep | saveRecipe / listRecipes / deleteRecipe | pengaturan | resep |
| F03 atur | setPhoto | harga, posisi potong | foto diperbarui |
| F04 proses | applyRecipe | job | status per foto |
| F05 hasil | shareOutputs | URI | lembar Bagikan |
Webhook dan job server: tidak ada.

## Risiko
- Memori: baca ukuran dulu, perkecil saat decode, proses satu per satu.
- Rotasi EXIF: putar sebelum dipotong.
- URI dari Photo Picker bisa kedaluwarsa: salin ke cache aplikasi.
- Proses terputus: status per foto, bisa diulang, jangan simpan dobel.
- Data lokasi: hasil JPEG tidak membawa EXIF asli.

## Urutan bangun
1. Irisan inti: 1 foto, potong 1:1, cerahkan, tulis harga, simpan. Tabel: belum perlu.
2. Banyak foto, harga dan posisi potong per foto. Tabel: jobs, job_photos.
3. Simpan resep, bagikan. Tabel: recipes.
4. Posisi harga, 4:5, ukuran file.
Editor lengkap (curves, clone, GIF, PDF) tidak dibuat.
