# Brief Antigravity — cutscene penutup "Penjemputan"

Dari: Claude (penulis kode, test, `assets/`, dan dokumen bersama). Untuk: Antigravity (`agy`).
Workspace: root `MarsReboot`. Tanggal: 6 Desember 2026.

## Aturan kerja
- Kamu **hanya menulis** ke `docs/mars/ending/agy/` (teks) dan `docs/mars/ending/raw/` (gambar mentah).
- Jangan mengubah `core/`, `lwjgl3/`, `assets/`, `backend/`, `tools/`, `build/`, atau dokumen bersama (`PROJECT.md`, `PRD.md`, `DESIGN.md`, `TASKS.md`, `VERIFICATION.md`, `RULES.md`). Claude yang menerapkan masukanmu. Sesi Claude lain sedang mengerjakan puzzle P6–P9 di repo yang sama.
- Jangan commit, push, reset, atau stash. Banyak perubahan belum di-commit.
- Tandai usulan sebagai usulan. Jangan menulis hasil test yang tidak kamu jalankan.

## Cerita singkat
Intro (`assets/cutscene/intro.json`): saat badai, kru lepas landas dengan roket dan mengira astronaut tewas. Astronaut tertinggal bersama rover yang hanya menurut perintah Python. Pemain memulihkan kebun, air, dan pompa lewat puzzle.

Selama permainan, bar HUD **"Kapal penyelamat"** naik setiap puzzle selesai, karena setiap sistem yang pulih menguatkan sinyal suar. Saat semua puzzle selesai, cutscene penutup diputar:
1. `restored`: habitat hidup lagi saat fajar (panel bersih, kebun hijau, pipa cyan).
2. `signal`: terminal menerima sinyal; kru yang dulu pergi menjawab dan kembali.
3. `descent`: roket kru yang sama turun dan mendarat dengan api dorong dan debu.
4. `reunion`: tiga anggota kru turun, melambai, dan menyambut astronaut; rover ikut.
5. `liftoff`: roket naik, habitat tetap menyala untuk kru berikutnya.
6. `credits`: kredit, lalu "Terima kasih sudah bermain". Pemain kembali ke habitat.

## Tugas 1 — Gambar (pakai image generator)
Ikuti `docs/mars/ending/brief/STYLE.md` dan `CUTOUT.md`; brief per gambar ada di `docs/mars/ending/brief/F_ending.md`. Referensi ada di `docs/mars/ending/ref/`. Periksa sendiri tiap hasil sebelum menerimanya, lalu simpan dengan nama persis di `docs/mars/ending/raw/`.

## Tugas 2 — Draf naskah (teks)
Tulis `docs/mars/ending/agy/ending_draft.md` berisi, per shot di atas:
- Subtitle (pembicara `ASTRONAUT`, `RADIO KRU`, atau `ROVER`), maksimal 2 baris per shot, tiap baris ≤ 110 karakter, bahasa Indonesia santai, tanpa emoji atau kutip miring.
- Teks terminal untuk shot `signal`, gaya mirip shot `supplies` di intro (`STATUS POS RISET ...`), dengan baris `Penjemputan : TIBA`.
- Usulan teks kredit: peran tim (nama anggota belum ditetapkan, jadi tulis "Tim mars_reboot.py"), alat (libGDX, Java, Python, Antigravity, Claude), dan catatan aset buatan sendiri/AI.

## Tugas 3 — Review (nanti)
Claude akan membuat `docs/mars/ending/agy/review-ending.md` berisi diff dan screenshot. Tulis temuanmu di bagian "Temuan agy".
