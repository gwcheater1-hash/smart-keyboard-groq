# Cara mendapatkan dan memasang Groq API Key

1. Buka https://console.groq.com/keys
2. Masuk / daftar akun Groq.
3. Klik **Create API Key**, beri nama misalnya `smart-keyboard`.
4. Salin key yang muncul (awalnya `gsk_...`). Key hanya ditampilkan sekali.
5. Buka aplikasi **Smart Keyboard Groq** di HP → **Pengaturan**.
6. Tempel key ke kolom **Groq API Key**, pilih model, lalu **Simpan**.
7. Tekan **Test Connection**. Jika muncul pesan sukses, key valid.

Tanpa API key, tombol AI akan menampilkan pesan "Atur API key di Settings".

Key disimpan di `EncryptedSharedPreferences` perangkat, tidak dikirim ke
server mana pun selain `api.groq.com`. Jangan bagikan key ke user lain.
