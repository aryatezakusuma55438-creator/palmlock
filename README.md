# PalmLock ✋

Lambaikan tangan di atas sensor proximity: layar nyala → mati, layar mati → nyala.
Tanpa library tambahan, tanpa internet saat dipakai.

## Cara build (hemat kuota): GitHub Actions
1. Di Termux: `cd PalmLock && git init && git add . && git commit -m "init"`
2. Buat repo kosong di GitHub, lalu `git remote add origin <url>` dan `git push -u origin main`
   (kalau branch kamu `master`, ganti sesuai itu)
3. Buka repo → tab **Actions** → tunggu "Build APK" selesai (±3–6 menit)
4. Buka run-nya → bagian **Artifacts** → unduh `PalmLock-debug-apk` → ekstrak → install `app-debug.apk`

Kalau build gagal: salin log error merahnya dan kirim ke Claude.

## Setup di HP (lakukan saat layar masih bisa disentuh)
1. Buka PalmLock → tombol 0 → ⋮ → **Izinkan setelan terbatas** (Android 13+)
2. Tombol 1 → Aksesibilitas → PalmLock → aktifkan
3. Tombol 2 → PalmLock → **Tidak dibatasi** (penting di HP Tecno/Infinix/Xiaomi/Oppo dll)
4. Tombol 3 → mulai pemantau sensor
5. Kunci PalmLock di menu Recent Apps (tahan kartu app → Kunci) dan aktifkan Autostart kalau ada
6. Tes: tombol "Tes kunci layar", lalu coba lambaikan tangan di sensor atas

## Catatan
- Sensor proximity biasanya di atas layar dekat speaker/earpiece.
- Lambaian = tutup sensor lalu angkat dalam < 1 detik. Ditahan lebih lama dianggap bukan lambaian.
- Kalau HP tanpa kunci layar sering nyala sendiri di saku/tas, aktifkan "Butuh 2x lambaian".
- Kalau seluruh sistem Android hang total, aplikasi apa pun tidak bisa menolong.
- Nyala layar bergantung HP: ada yang menonaktifkan sensor saat layar mati.
