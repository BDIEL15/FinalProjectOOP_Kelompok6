# Brief Antigravity (Gemini 4 Neon High) — puzzle bonus B2–B4

Dari: Claude (penulis kode, test, dan dokumen bersama). Untuk: Antigravity.
Workspace: root `MarsReboot`. Tanggal: 6 Desember 2026.

## Aturan kerja
- Kamu **hanya menulis** ke `docs/mars/bonus/agy/` (teks) dan `docs/mars/bonus/raw/` (gambar mentah).
- Jangan mengubah `core/`, `lwjgl3/`, `assets/`, `backend/`, atau dokumen bersama (`RULES.md`, `DESIGN.md`, `TASKS.md`, `VERIFICATION.md`, `PROJECT.md`). Claude yang menerapkan masukanmu.
- Jangan commit, push, reset, atau stash. Banyak perubahan belum di-commit di branch `main`.
- Tandai yang usulan sebagai usulan; jangan menulis hasil test yang tidak kamu jalankan.

## Konteks
Game: `mars_reboot.py` (Java/libGDX). Pemain menulis Python untuk rover. Puzzle utama P1–P5 sudah ada, bonus B1 "Akar Kebun" sudah ada (lihat `RULES.md` §15). Spesifikasi B2–B4 ada di **`RULES.md` §16** — baca itu dulu.

API rover (tidak boleh ditambah): `move(arah)` → `True/False`, 1 aksi (gagal ke dinding tetap 1 aksi); `water()` 1 aksi + 1 air; `needs_water()` dan `get_pos()` gratis. Arah: `north`, `east`, `south`, `west`.

## Tugas 1 — Review soal (wajib, sebelum kode)
Tulis `docs/mars/bonus/agy/review-soal.md` berisi, per puzzle B2, B3, B4:
1. Apakah materi (`list`+`for`, `while`, `def`+`return`) benar-benar terlatih? Usulkan perubahan peta bila tidak.
2. Celah: solusi hafalan/hardcode yang lulus semua skenario? Cek dengan menelusuri peta dan petak kering.
3. Tingkat kesulitan untuk pemula (1–5) dan apakah batas aksi masuk akal.
4. Kejelasan instruksi singkat (≤ 160 karakter) — usulkan teks.
5. Tiga hint bertahap (konsep → API → kerangka tanpa jawaban penuh).

## Tugas 2 — Draf dialog
Tulis `docs/mars/bonus/agy/dialog.json` meniru format entri `"B1"` di `assets/dialogue/puzzles.json`:
- Kunci `"B2"`, `"B3"`, `"B4"`, masing-masing `before` 5–7 baris dan `after` 2–4 baris.
- Tepat dua pembicara: `ASTRONAUT` dan `ROVER`; `mood` memakai nilai yang sudah ada di file itu.
- Tiap baris ≤ 130 karakter, hanya huruf/tanda baca biasa (tanpa emoji atau tanda kutip miring).
- `before` wajib memuat `{actions} aksi`, `{water} unit`, dan `{scenarios}`.
- Jangan menuliskan solusi lengkap.

## Tugas 3 — Aset (opsional, tidak memblokir)
Gambar pixel art bergaya habitat Mars yang sudah ada (navy gelap, oranye Mars, aksen cyan):
- Lencana "BONUS" kecil 32×32 untuk tab/Peta Misi.
- Ubin lorong pipa 32×32 (lantai, dinding) sebagai variasi peta bonus.
Simpan mentah di `docs/mars/bonus/raw/` beserta prompt yang dipakai di `docs/mars/bonus/agy/prompts.md`. Jangan meniru aset game lain.

## Tugas 4 — Review kode (nanti, per puzzle)
Setelah Claude mengimplementasikan tiap puzzle, Claude membuat `docs/mars/bonus/agy/review-bN.md` berisi diff dan path screenshot. Tulis temuanmu di bagian "Temuan Antigravity" file itu: bug, teks membingungkan, tampilan peta, celah solusi.

## Selesai bila
`review-soal.md` dan `dialog.json` ada. Beri tahu pengguna; pengguna menyampaikan ke Claude.
