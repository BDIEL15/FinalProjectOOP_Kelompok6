# Review P6–P9 bersama Antigravity (agy) — 6 Desember 2026

Model: `gemini-4-neon-high`, dijalankan headless tanpa akses tool. Prompt dan jawaban mentahnya ada di folder ini (`_prompt-*.txt`, `_response-*.txt`). Claude yang memutuskan dan mengedit kode; agy tidak menyentuh repository.

## Peran agy

1. **Generation** (`_response-p6-p9.txt`): draf dialog before/after untuk P6–P9 (dipakai di `assets/dialogue/puzzles.json` dan lolos `DialogueTest`), review desain soal, dan usulan hint. Usulan hint tidak dipakai karena memakai arah `up`/`right` yang tidak ada di API; hint akhirnya ditulis Claude.
2. **Code review** (`_response-review-p6-p9.txt`): tujuh temuan atas diff P6–P9.

## Temuan dan keputusan

| # | Temuan agy | Keputusan |
|---|---|---|
| 1 | `is_blocked(1 << 32, 0)` wrap-around ke (0,0); `10**20` menjadi error | **Diperbaiki.** `runner.py` meng-clamp nilai di luar ±2^31 ke -1 (luar peta). Test baru `True True False True True`. |
| 2 | Peta P9 berupa tree (tanpa siklus), sehingga DFS offline juga menemukan rute terpendek | **Diperbaiki.** Peta P9 diganti labirin bersiklus hasil pencarian otomatis: untuk ketiga pompa, tidak satu pun dari 24 urutan arah DFS menemukan rute terpendek. Batas 11 aksi, acuan 32. Test baru: planner stack (`antrean.pop()`) dan DFS P8 sama-sama kehabisan aksi di P9. |
| 3 | API bocor ke namespace; `harvest`/`can_harvest` tidak dibatasi di P6–P9 | **Sebagian.** `harvest`/`can_harvest` sekarang ditolak di puzzle tanam/aktivasi (diuji). Penyaringan namespace tidak dilakukan: Java tetap otoritatif dan memanggil API terlarang sudah menjadi error yang terlihat pemain. |
| 4 | Komentar P7 menyebut urutan wajib, padahal urutan bebas | **Diperbaiki (komentar).** Urutan bebas disengaja; komentar katalog dan kunci jawaban diperjelas. |
| 5 | Validasi `GridPuzzleConfig`/`ScenarioFixture` longgar | **Ditunda.** Data katalog statis dan sudah divalidasi `RobotSimulation.Fixture` saat test; tidak ada input dari pemain. |
| 6 | Cakupan test kurang (isolasi API, batas `is_blocked`, plant ganda, DFS offline) | **Sebagian besar ditambahkan** di `WaterPuzzleTest` (169 assertion). |
| 7 | Nama file `solusi_p1.py` di traceback | **Ditunda.** Kosmetik. |

Catatan: angka P9 di temuan #2 dan di bagian "yang sudah benar" (46 aksi) merujuk ke peta lama.
