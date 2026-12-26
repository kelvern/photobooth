# PhotoBoooth - Catatan diskusi
Terakhir diperbarui: 26 Des 2026

## Cara lanjut di akun lain
Upload point.md + PhotoBoooth.zip, lalu tulis: "Lanjutkan proyek ini sesuai point.md. Catat setiap poin diskusi ke point.md dan perbarui di tiap balasan."

## Permintaan pengguna
- Catat setiap poin diskusi di point.md, terutama sebelum limit token.
- Aplikasi Android native Photo Booth profesional (gaya Korea/mall), offline, benar-benar berfungsi, tanpa tombol palsu.
- Kotlin, Compose, CameraX, Room, MediaStore, MVVM + Clean Architecture, Hilt bila perlu.
- Warna: soft pink, lavender, cream, pastel blue, sedikit hitam.
- Deliverable: project lengkap, APK debug (release bila bisa), panduan instalasi & penggunaan. Jangan klaim APK berhasil jika belum.

## Status
- Tahap 1 kode ditulis. BELUM di-compile (lingkungan Claude tanpa Android SDK & internet). APK belum ada.
- Sudah: izin kamera, preview, kamera depan/belakang, mirror otomatis kamera depan, timer 3/5/10, 1-4 foto otomatis, strip vertikal, 5 filter, tanggal, simpan JPG, bagikan.
- minSdk 29, AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9, CameraX 1.4.1.

## Rencana arsitektur
Paket: ui, camera, processing, storage (ada); filters, frames, stickers, gallery, database, settings, navigation (menyusul).
ViewModel + use case + repository ditambahkan mulai tahap 2.

## Belum dikerjakan
2. ViewModel, navigasi, home lengkap (Quick Camera, Templates, Gallery, Editor, Settings, Featured, Recent)
3. Kamera: flash, zoom, resolusi, mirror toggle, burst, retake per foto, grid/guide, suara/silent, animasi, landscape
4. Semua layout + preview, random, custom collage
5. 12 filter + intensitas; 12 frame, sistem template, teks, watermark, background
6. Sticker dan editor (crop dll, undo/redo)
7. Galeri + Room (favorit, rename, hapus, sort, detail, riwayat)
8. Settings, bahasa, tema, privacy policy, PNG/kualitas, export individual, WhatsApp/Instagram, auto save
9. Uji di perangkat, APK release

## Berikutnya
Pengguna build tahap 1, kirim log error bila gagal, lalu lanjut tahap 2.
