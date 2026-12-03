# Smart Keyboard Groq

Keyboard Android (IME) berbasis Kotlin + XML dengan bantuan AI Groq.
Tanpa Compose, tanpa Room, tanpa Hilt. Ditujukan untuk pemakaian internal
2–5 orang.

## Fitur

- QWERTY + angka + simbol, Shift, Backspace, Enter, Space
- Toolbar: AI, Clipboard, Settings
- AI Groq streaming: perbaiki teks, terjemahkan, ringkas, tulis ulang, tanya AI
- Riwayat clipboard maksimal 20 item (SharedPreferences + JSON)
- API key disimpan di EncryptedSharedPreferences
- Mode terang/gelap otomatis (Material 3 DayNight)

## Download APK (untuk user)

Buka halaman Releases repo ini:

    https://github.com/gwcheater1-hash/smart-keyboard-groq/releases

Pilih rilis terbaru → download `smart-keyboard-groq.apk` → buka file APK
di HP → izinkan "Install dari sumber tidak dikenal" untuk browser → install.

Link langsung rilis terbaru:

    https://github.com/gwcheater1-hash/smart-keyboard-groq/releases/latest/download/smart-keyboard-groq.apk

## Aktivasi keyboard

1. Buka aplikasi Smart Keyboard Groq → tombol **Aktifkan Keyboard**.
2. Di halaman *Language & Input*, aktifkan **Smart Keyboard Groq**.
3. Kembali ke aplikasi → tombol **Pengaturan** → isi Groq API key → **Simpan**.
4. Di kolom teks mana pun, tekan field → pilih keyboard ini dari notifikasi/input picker.
5. Tekan tombol **AI** di toolbar keyboard untuk memakai fitur AI.

Cara cepat pindah keyboard: tekan lama ikon keyboard di navigation bar Android.

## Build manual (opsional)

Project ini otomatis di-build oleh GitHub Actions setiap push ke `main`.
Untuk build lokal, butuh JDK 17 + Android SDK 34 + Gradle 8.7:

    gradle assembleDebug --no-daemon

APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Struktur

Lihat daftar file di repository. Semua teks UI ada di
`app/src/main/res/values/strings.xml`.

## Catatan keamanan

API key tidak pernah ditanam di kode. Setiap user memasukkan key sendiri
lewat menu Settings. Riwayat clipboard dikecualikan dari Android backup.
