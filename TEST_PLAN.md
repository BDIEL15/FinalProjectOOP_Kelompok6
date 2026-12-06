# TEST_PLAN — mars_reboot.py

Status: rencana uji, diperbarui 23 November 2026; habitat/kontrol dan kandidat domain robot puzzle 1 sudah diuji pada sesi terdahulu. Home/login/leaderboard dan Spring backend sudah dikompilasi lewat Gradle, tetapi belum diuji ulang di desktop/API pada sesi terbaru. Dialog konfirmasi keluar tercatat pada UI-07. Acuan [PRD](PRD.md), [RULES](RULES.md), [ARCHITECTURE](ARCHITECTURE.md), [DESIGN](DESIGN.md). Bukti aktual dicatat terpisah di [VERIFICATION](VERIFICATION.md). Angka/fixture Usulan baru menjadi acceptance gate setelah dipilih.

## 1. Lapisan bukti dan lingkungan

- Unit domain Java: fixture/evaluator/aksi tanpa window, backend, atau Python nyata.
- Controller/protokol: runtime/clock/HTTP palsu untuk pembatalan dan pesan terlambat.
- Integrasi runtime: runner Python nyata dan simulasi Java; bukan mock.
- Integrasi backend: Spring Boot dengan storage/sesi nyata yang dipilih, transaksi dan validasi.
- Desktop manual: build libGDX aktual pada ukuran target; Playwright bukan bukti desktop.
- Distribusi/playtest: paket final di komputer lain dan pemain manusia.

Catat OS, JDK, libGDX, Python, backend/database, build/commit atau hash artefak, fixture/rulesVersion, command aktual, hasil, dan keterbatasan. Command Wrapper existing dan batas eksekusinya kini dicatat pada handoff TASKS/VERIFICATION; backend Spring ada di `backend/`. Script npm hanya untuk [prototype](PROTOTYPE.md). Jangan memasang tool global hanya untuk menandai checklist lulus.

Untuk subset habitat, jalankan `:core:controlTest` (gerak 30/60/144 FPS, diagonal, alias/oposisi arah, sweep collider/batas, range, modal, E/hold/Esc, clear input) dan `:lwjgl3:desktopSmokeTest` (window nyata, wiring Screen/Scene2D, input processor, fokus/draf, resize dan disposal). Test kedua opt-in, memerlukan desktop. Ini bukti parsial UI-01–04 saja: belum robot, hasil puzzle, EXP-02 lengkap atau AC-02/15 keseluruhan. Ulangi pengujian keyboard fisik tahan, drag, clipboard/seleksi/scroll dan keterbacaan pada ukuran minimum sebelum penerimaan UI.

Subset robot tersedia melalui `.\gradlew.bat :core:robotTest`: 81 assertion mencakup DOM-01/02, panen dan sensor DOM-03 (metrik young saja), referensi/negatif **p1-a saja** pada DOM-05/06, DOM-07/08, serta isolasi fixture/snapshot. DOM-04 siram, keputusan pelanggaran young puzzle 3, puzzle lain dan seluruh runtime/lifecycle belum tercakup. Test domain tidak membuktikan terminal/replay/progres atau sandbox Python.

## 2. Kasus uji aturan dan fixture

| ID | Kasus | Hasil yang harus diamati | Pemilik |
| --- | --- | --- | --- |
| DOM-01 | Inisialisasi dan Run ulang setiap fixture | State awal identik; perubahan Run sebelumnya tidak bocor. | 1–2 |
| DOM-02 | Empat arah, penghalang/tepi, argumen salah | Tidak wrap; biaya/false/API_ERROR sesuai RULES; tidak mutasi parsial. | 1 |
| DOM-03 | Panen ripe/young/empty dan sensor | Panen benar mengosongkan; young mencatat pelanggaran puzzle 3; sensor tidak memutasi. | 1–2 |
| DOM-04 | Siram dry/lembap/air habis | Air dan actionCount tepat; tidak ada air negatif. | 1–2 |
| DOM-05 | Solusi referensi p1–p4 | Target tercapai, aksi 3/7/5/5 per skenario, p4 air 2; berlaku jika kandidat fixture dipilih. | 2 |
| DOM-06 | Source kosong/tujuan sebagian/harvest young/hardcode p4 | incomplete atau pelanggaran; p4 hardcode gagal pada variasi pembeda. | 2 |
| DOM-07 | Batas aksi/request: bawah, tepat, melewati | Pada tepat batas masih boleh lulus; aksi over-budget tidak dimutasi; hasil melampaui batas tidak sukses. | 1–2 |
| DOM-08 | Program gagal setelah target sempat tercapai | error/incomplete, tidak memberi progres sebelum akhir normal sesuai kandidat RULES. | 1–2 |
| EDU-01 | Loop/fungsi sah, dead code, teks komentar, solusi tanpa konstruksi | Penilaian latihan terpisah dari dunia; jangan klaim lulus sebelum metode EXP-05 dipilih. | 2 |
| CONTENT-01 | Puzzle 5–9, beberapa skenario, checkpoint/pompa | Referensi lulus; strategi hardcode atau target parsial gagal; solusi non-BFS yang sah diterima. | 2 |

DOM-05 bukan pengujian engine jika hanya dihitung dengan model ilustrasi; harus diulang melalui implementasi Java/runtime produk. Menandai rencana atau menghitung contoh tidak membuktikan game berjalan.

## 3. Lifecycle, protokol, dan runtime

| ID | Kasus | Bukti yang dicari |
| --- | --- | --- |
| LIFE-01 | Stop saat preparing/running/replaying | Outcome stopped, source/snapshot terakhir ada, tidak ada sukses/skor baru; Run berikutnya bersih. |
| LIFE-02 | Reset dari aktif/selesai/error | Fixture dan output awal; source/rekor tetap. |
| LIFE-03 | Kirim frame/result lama setelah Stop/Reset/Run baru | Tidak ada mutasi dunia, UI, progres, rekor, atau pengiriman skor. |
| LIFE-04 | Fixture/source sama di kecepatan replay berbeda dan reduced motion | Hasil serta metrik sama; sukses menunggu finalSequence terlihat. |
| PROTO-01 | Versi/ID/sequence/domain nilai salah, JSON/frame terpotong atau terlalu besar | Ditolak sebelum mutasi; error terjelaskan; memori terbatas dan recovery tersedia. |
| RUN-01 | Python nyata memanggil harvest, move, sensor | Nilai balik dan state Java sesuai kontrak; source tidak dikirim server. |
| RUN-02 | while True tanpa API, sensor loop, print flood | Stop tetap bereaksi; watchdog/request/output limit sesuai kebijakan; output tidak memperpanjang waktu. |
| RUN-03 | Runtime hilang, startup hang, syntax/runtime error, process crash | Error/timeout dengan pesan; source tetap, Run ulang bisa pulih. |
| RUN-04 | Pipe macet, antrean penuh, proses tidak segera mati | Cleanup berbatas waktu; runId invalid; Run diblokir bila proses belum aman diganti. |
| RUN-05 | Source/output pada batas byte dan karakter UTF-8 multi-byte | Source ditolak sesuai batas; pemotongan output tidak merusak UTF-8; pemberitahuan sekali. |
| SAVE-01 | Buka ulang, ganti puzzle/profil, save tidak tersedia/rusak/versi lain | Data sesuai kebijakan; kode tidak ditimpa; profil terisolasi; error tidak menghancurkan cadangan. |
| SAVE-02 | Sukses/Stop berlomba dengan replay selesai dan retry score | Progres diterapkan maksimal sekali, hasil batal tidak memberi rekor. |

Pemilik LIFE/PROTO/RUN: peran 1; SAVE: integrasi peran 1/4. Uji fake memudahkan reproduksi race, kemudian buktikan jalur nyata pada desktop.

## 4. Backend, UI, distribusi, dan manusia

| ID | Skenario | Kriteria |
| --- | --- | --- |
| API-01 | Registrasi/login benar/salah, username duplikat, logout/sesi habis | Response sesuai kontrak terpilih, password hash, sesi invalid ditolak. |
| API-02 | Dua akun membaca/menulis skor; userId palsu di body | Akses hanya milik sesi; field asing/versi tidak dikenal/metrik salah ditolak. |
| API-03 | Simpan, ambil setelah restart, kirim ulang submissionId | Skor bertahan; retry sama tidak duplikasi; payload berbeda dengan ID sama ditolak. |
| API-04 | Backend mati/timeout/5xx/401/403 | Status simpan terpisah, retry eksplisit, login ulang tanpa menghapus kode; tidak mengklaim tersimpan sebelum respons. |
| API-05 | Papan skor untuk P1 dengan beberapa akun, skor sama, skor lebih baik dan lebih buruk | Satu baris per akun, skor lebih kecil di atas, peringkat konsisten, maksimal 10 akun; daftar dapat dibaca tanpa login. |
| SEC-01 | Inspeksi paket, payload, log, dan konfigurasi | Tidak ada source/output di HTTP, password/secret tidak bocor; tidak mengklaim sandbox atau anticheat. |
| UI-01 | Habitat → inspeksi → terminal → hasil → habitat | Petunjuk relevan, tidak perlu inspeksi ulang setiap gagal, progres terlihat. |
| UI-02 | Multiline, indentasi, seleksi, clipboard, scrolling, error panjang | Source tetap utuh; fokus keluar/masuk; input gerak tidak aktif saat mengetik. |
| UI-03 | Keyboard-only dan semua fase kontrol | Fokus terlihat; Stop bisa dicapai; tidak ada keyboard trap atau aksi ganda. |
| UI-04 | 1280×720, 1440×900 dan resize | Kontrol/pesan tidak terpotong; teks terbaca; koordinat simulasi tidak berubah. Ukuran kandidat perlu dipilih. |
| UI-05 | Kontras, indikator nonwarna, reduced motion, audio | Ukur warna aktual; state terbaca tanpa warna; motion tidak mengubah skor. |
| UI-06 | Home, login/daftar, mulai sebagai tamu, setelan dan papan skor Home/Peta Misi | Alur jelas, pilihan setelan tersimpan, papan skor bisa dimuat ulang setelah skor baru dikirim, layout tidak terpotong. |
| UI-07 | Tombol Keluar kanan atas dan tutup jendela dari Home/habitat/layar judul; navigasi keyboard pada dialog | Tombol Keluar di Home/habitat membuka "Kembali ke layar judul?"; Ke layar judul membuka menu judul tanpa cerita, akun tetap masuk, draf/progres tetap. X/Alt+F4 di layar mana pun membuka "Keluar dari game?" dan Keluar menutup game. Lanjut bermain/Batal/Esc membatalkan; dialog memblokir input gameplay. Otomatis sebagian: `:lwjgl3:titleDesktopTest` (konfirmasi di layar judul). Home/habitat ke judul perlu dicek manusia. |
| UI-10 | Layar judul: pembukaan, lewati, menu Mulai/Keluar, kembali dari game, Kurangi Animasi, 960×600 dan jendela besar | Urutan fade, turun kamera, lampu, logo, cerita, menu; Enter/klik melewati tanpa memulai; Mulai sekali saja setelah fade; Keluar minta konfirmasi; kembali dari game langsung ke menu; teks terbaca di atas gambar. Otomatis: `:core:titleTest` dan `:lwjgl3:titleDesktopTest` (screenshot `title-*.png`). Kesan visual dan tempo perlu diperiksa manusia. |
| UI-08 | Cutscene pembuka: misi pertama, misi kedua, putar ulang, Spasi/klik/Esc/Lewati, Kurangi Animasi, mute, 960×600 dan 1280×720 | Otomatis sekali per akun (tamu: sekali per perangkat; akun dengan skor di server: tidak diputar); putar ulang kembali ke Home; skip selesai sekali; teks terbaca; audio mengikuti mute dan berhenti saat pindah layar. Otomatis: `:core:cutsceneTest`, `:core:introRecordTest`, dan `:lwjgl3:cutsceneDesktopTest` (audio dimatikan). Audio dan tempo perlu diperiksa manusia. |
| UI-09 | Percakapan P1–P5: pembuka, gagal, sukses, pindah puzzle cepat, Cerita, Spasi/klik/Esc, konfirmasi keluar, Kurangi Animasi, mute, 960×600 dan 1280×720 | Pembuka dan penutup masing-masing otomatis sekali per sesi; tidak ada penutup setelah gagal; urutan benar; teks muat; draf, fokus editor, dan progres tetap. Otomatis: `:core:dialogueTest` dan `:lwjgl3:dialogueDesktopTest` (audio dimatikan; P1 memakai Python nyata). Cerita, tempo, dan pemahaman pemula perlu diperiksa manusia. |
| BUILD-01 | Paket desktop pada komputer kedua | Login, satu puzzle, Stop, dan skor berjalan dengan panduan prasyarat; catat OS/runtime/backend. |
| OOP-01 | Demo empat pilar dan minimal enam pattern | Relasi kelas dan perilaku nyata; cocok dengan materi kelas/aslab, bukan nama saja. |
| ASSET-01 | Manifest dan kredit | Asal/lisensi/ukuran/versi jelas; aset terbaca pada skala game. |
| PLAY-01 | Pemain baru mencoba tahap 1 | Catat dapat/tidak: aksi pertama, pemakaian temuan, pemahaman gagal, hubungan kode–habitat. |

Peran 4 memegang API/SEC/BUILD, peran 3 memegang UI/ASSET, semua peran OOP dan playtest. Rating, waktu penyelesaian, dan jumlah partisipan hanya ditulis dari observasi nyata; target jumlah partisipan belum ditetapkan. Tidak ada hasil teman rekaan.

## 5. Pemetaan seluruh kriteria PRD

| AC PRD | Kasus pengujian |
| --- | --- |
| AC-01 | API-01, SEC-01 |
| AC-02 | UI-01, RUN-01, DOM-03 |
| AC-03 | DOM-05, DOM-06, EDU-01 |
| AC-04 | RUN-02, LIFE-01, RUN-03 |
| AC-05 | DOM-01, LIFE-04 |
| AC-06 | UI-01, SAVE-02 |
| AC-07 | SAVE-01, UI-02 |
| AC-08 | API-03, API-04 |
| AC-09 | LIFE-03, SAVE-02 |
| AC-10 | BUILD-01 |
| AC-11 | OOP-01 |
| AC-12 | LIFE-02, DOM-01 |
| AC-13 | RUN-03, UI-02, DOM-06 |
| AC-14 | DOM-07, RUN-02, RUN-04, RUN-05, PROTO-01 |
| AC-15 | UI-02, UI-03, UI-04, UI-05 |
| AC-16 | SEC-01 |
| AC-17 | UI-01, SAVE-01, PLAY-01 |
| AC-18 | CONTENT-01, EDU-01, UI-01 |
| AC-19 | DOM-01, DOM-05, DOM-06 |
| AC-20 | ASSET-01 |
| AC-21 | UI-06, API-05 |

Setiap FR/NFR terhubung ke AC di PRD; tabel ini meneruskan AC ke kasus uji. Pemetaan bukan hasil lulus. Case Usulan yang belum dipilih dicatat menunggu keputusan, bukan dilewati lalu dianggap memenuhi penerimaan.

## 6. Gerbang dan format bukti

1. Fondasi: build dan unit domain berjalan; EXP-01/02 membuktikan runtime/editor.
2. Integrasi pertama: login → panel → terminal → aksi robot → hasil → simpan/ambil skor nyata.
3. Demo 1–4: referensi/negatif, lifecycle, UI, save/backend, dan OOP teruji sesuai cakupan terpilih.
4. Lengkap 1–9: konten lanjutan dan progres diuji, playtest nyata dicatat.
5. Distribusi: paket final komputer kedua dan halaman/luaran ditinjau; publikasi hanya jika diotorisasi.

Format catatan: tanggal, target/build, ID test, command/langkah, hasil PASS/FAIL/BELUM DIJALANKAN, bukti, keterbatasan, pemilik tindak lanjut. Jangan mengganti laporan bug dengan checklist sukses. Jalankan test fokus dan gate terdekat; ulangi luas hanya setelah perubahan/temuan yang relevan.

## 7. Pemeriksaan integrasi p1 yang tersedia

`:core:runtimeTest` (ikut check) menguji controller/replay, byte/protokol, pembatalan, hasil lama dan blok cleanup. `:core:pythonIntegrationTest` memakai CPython bundel nyata, opt-in tanpa OpenGL. `:lwjgl3:puzzleDesktopTest` memakai pointer events Scene2D, source snapshot, Stop/Reset/error, Esc/reopen dan resize bersama interpreter nyata. Task desktop existing tetap tersedia. Ini subset LIFE/PROTO/RUN/UI p1, bukan bukti backend, seluruh save, komputer kedua atau playtest.

Uji ZIP memakai JAR dari paket dan Python di folder ekstraksi berisi spasi, PATH hanya Windows System32 dan tanpa PYTHONHOME/PYTHONPATH. Jalur pengujian serta batas di [kontrak runtime](docs/mars/PYTHON_RUNTIME.md), bukti aktual di VERIFICATION. Jangan menganggap menjalankan test dari classpath development sebagai bukti paket ZIP.

## 8. Dukungan P1/P2

`:core:puzzleProgressTest` adalah test opt-in memakai Python bundel nyata: referensi P2 4 panen/7 aksi, parsial, error sesudah target, batas 12, unlock P1/replay, larangan pindah saat Run, isolasi/reset/progres, serta penolakan frame P1 pada skenario P2. `:lwjgl3:puzzleDesktopTest` kini juga mengklik pemilih P2, menjalankan referensi, memeriksa hasil dinamis serta kembali P1/P2 dengan draf/pencapaian tetap. EDU-01 belum dipenuhi; keberhasilan dunia bukan verifikasi penggunaan for. Uji paket menggunakan classpath JAR ZIP dan Python di folder ekstraksi, bukan kelas main development.

## 9. Pemeriksaan P3

PuzzleProgressTest kini memeriksa referensi P3 (2 panen/5 aksi/9 request), sensor tidak mencatat pelanggaran, young tetap YOUNG, program panen semua petak gagal walaupun target habis, kesesuaian outcome domain/runtime, error sesudah referensi, unlock P2→P3, tanpa progres pada pelanggaran, Reset/Run ulang, dan completion P1/P2 tetap ada. PuzzleDesktopSmokeTest mengklik pemilih P3, membuktikan hasil naif ditolak dan pesan muda khusus, menjalankan referensi nyata, serta memeriksa draf/completion saat pindah P2/P3. Paket ZIP diuji terpisah dari kelas main development; komputer kedua tetap menunggu uji manusia.

## 10. Editor Python

`:core:editorTest` ikut check dan memeriksa teks/kursor/seleksi pada autoindent for/if, inherited indentation, continuation, colon dalam string/komentar, tab stop, dedent, pasangan kurung/kutip, skip closer, paired Backspace, wrapping dan multiline selection. Aturan ini bukan validator Python.

PuzzleDesktopSmokeTest memakai helper PythonEditorDesktopChecks melalui InputMultiplexer/Stage nyata: pasangan/Undo, Enter/Tab/Shift+Tab, fokus tetap, wrapping/seleksi, blok 100 baris serta kode loop/if yang diketik tanpa spasi manual lalu benar-benar dieksekusi sebagai solusi P2. Modifier Ctrl/Shift disimulasikan melalui proxy pembacaan Input pada harness; ini bukan bukti penekanan keyboard fisik OS. Pengujian UI P1–P3 existing tetap dijalankan. Distribusi ZIP diperiksa dengan JAR paket sebagai kelas aplikasi dan Python paket tanpa PATH Python sistem.

## 11. Penyiraman dan multi-skenario

Regresi setelah perubahan Command/Strategy juga harus menjalankan core:patternTest (ikut core:check): kesetaraan command dengan receiver domain pada aksi valid/gagal/error/limit; pemilihan evaluasi panen/strict/irigasi, evaluasi read-only, finish idempoten dan tidak mempromosikan error/limit, serta overload legacy. verifyDemo menjalankan suite ini dan integrasi Python; verifyDesktopDemo menambah regresi UI/replay existing. Jika JAR berubah, uji ulang ZIP dengan kelas aplikasi dari JAR paket, folder spasi dan PATH tanpa Python sistem; jangan memakai hash/bukti paket lama.

waterSimulationTest (ikut core check): sensor, petak dry/lembap, pemborosan air, air habis, biaya gagal, immutable snapshot/fixture, Reset, referensi, batas aksi/request, target invalid dan panen tidak memenuhi goal irigasi. waterPuzzleTest (opt-in, CPython nyata): dua skenario dari source sama, namespace/air/fixture baru, hardcode lolos A gagal B, fail-fast, error/Stop/timeout skenario kedua, batas output gabungan dan penolakan frame lintas skenario.

Coordinator diuji pada replay: pertama saja tidak memberi progres, Stop di antaranya, Reset ke fixture awal, kegagalan kedua tanpa completion, dan metrik total setelah sukses. Desktop test memakai pemilih P4, hardcode gagal, warna/label dry/lembap, air reset, replay kedua, agregasi 10 aksi/4 air serta draf/progres P3/P4. Paket final diuji dari folder spasi dengan JAR/Python ZIP dan PATH tanpa Python sistem. Ini bukan bukti komputer fisik kedua atau playtest manusia.

## 12. Jendela, editor berwarna, sorotan replay dan zoom

- `controlTest`: batas zoom/geser di beberapa rasio, titik kursor tetap saat zoom, reset, ganti mode, input tidak valid, resize, dan Kurangi Animasi.
- `editorTest`: token sintaks, string/komentar yang belum selesai, dan cakupan teks penuh.
- `runtimeTest`, `pythonIntegrationTest`, `waterPuzzleTest`: baris aksi/sensor, loop, fungsi buatan pemain, nilai baris tidak valid, batas 64 sensor pada replay, Stop/Reset, dan ganti skenario. Hasil serta jumlah panggilan tidak berubah.
- `desktopSmokeTest`: scroll dan drag klik kanan melalui input game, klik Rover saat zoom berubah, overlay, Reset view, resize.
- `puzzleDesktopTest`: geser/minimize/tutup/buka jendela, scroll panel, resize, jarak dan nomor baris terlipat, posisi kursor editor, sorotan replay P4, serta alur P1–P5.
- **Manual:** mouse dan touchpad fisik, keterbacaan, kecocokan sorotan dengan gerak rover, dan pixel yang berkedip saat kamera bergerak atau di-zoom. Screenshot otomatis tidak membuktikan kondisi bergerak.

## 13. Lompatan astronaut

- `controlTest`: tinggi dan durasi pada 30/60/144 FPS, frame panjang, satu kali mendarat, tidak ada lompatan ganda, tekanan sebelum mendarat, momentum dan kendali udara, dinding, emote, membuka editor di udara, tahan Spasi, dan Spasi di mode kode.
- `desktopSmokeTest`: Spasi melalui input game, puncak, kamera diam, overlay, Kurangi Animasi, dan Spasi saat mengetik di editor. Screenshot `jump-0` sampai `jump-4` perlu dilihat.
- **Manual:** rasa lompatan dengan keyboard fisik, lompat sambil berjalan ke empat arah, dan suara. Setelah dialog digabung, pastikan Spasi hanya melanjutkan dialog dan tidak membuat astronaut melompat.

## 14. Perbaikan bug, server lambat, dan puzzle akar B1 — 30 November 2026

- `:lwjgl3:slowServerDesktopTest` (masuk `verifyDesktopDemo`): server HTTP tiruan `127.0.0.1` berjeda 700 ms/permintaan, menyelesaikan seluruh puzzle (P1–P5, B1) dan membuka `[M]`; memverifikasi frame terlama < 450 ms serta semua skor tiba berurutan dengan ID `code()`, total aksi, dan air yang tepat tanpa mengirim apa pun ke server produksi.
- `:core:waterPuzzleTest`: menambah uji kegagalan khusus `p5-c`, pesan error API air bukan hardcode P4, serta rangkaian B1 (solusi acuan 25/50 aksi, versi `while` 29/58 aksi, kode hafalan gagal `b1-b`, siram semua gagal `b1-a`, tabrak dinding mengembalikan `False` + 1 aksi, batas 36 aksi, batas 1.024 panggilan API pada 0 aksi, dan syarat buka setelah P5).
- `:lwjgl3:puzzleDesktopTest`: memverifikasi Peta Misi `[M]` dan tombol `Tutup [Esc]` tetap dalam viewport pada 1280×720, 900×600, 640×480; target sinar panen P2 pada 4 kolom; pesan batas API berbeda dari batas aksi; pemilih B1 (`b1.py`, 6 tab muat di lebar minimum 270, header log B1 tanpa `/ 9`), klik Rover B1 di `(3,4)` grid 7×5, serta penyelesaian B1 penuh.
- `:core:dialogueTest` & `:lwjgl3:dialogueDesktopTest`: otomatis memverifikasi naskah, glyph, batas panjang, dan pemutaran dialog `B1`.
- **Bonus B2–B4 (6 Desember 2026):** `:core:waterPuzzleTest` memeriksa untuk tiap puzzle: prasyarat berurutan (B1→B2→B3→B4) dan terkunci di awal, peta 7×5, posisi mulai, jumlah petak lorong (22/17/16), batas aksi (34/52/48) dan air 3, tiga skenario, kode yang menghafal petak kering `-a` lulus `-a` lalu gagal `-b`, serta solusi acuan lulus semua skenario dengan total tepat (72/111/102 aksi, 9 air). Celah yang diterima ikut diuji: B2 dengan tujuh `while` lulus, B3 dengan panjang cabang hardcode lulus dengan 29 aksi; B4 dengan `while` naif untuk pulang gagal. `:lwjgl3:puzzleDesktopTest` memilih B2, B3, B4 berurutan, memeriksa judul `bN.py`, tab muat di lebar 270, menjalankan acuan dengan CPython asli, dan menyimpan `bN-start.png`/`bN-success.png`. Batas waktu fase smoke bonus 150 detik karena replay hingga 111 aksi. `:core:dialogueTest` memeriksa naskah B2–B4.
- **Bar penjemputan dan penutup (6 Desember 2026):** `:core:rescueProgressTest` memeriksa hitungan/teks bar terhadap jumlah `PuzzleDefinition` dan `EndingTrigger` (tunggu tenang 2 dtk, reset saat sibuk, hanya sekali). `:core:introRecordTest` memeriksa flag `endingSeen` per akun dan terpisah dari intro. `:core:cutsceneTest` memvalidasi `ending.json` (6 shot, 65–85 dtk, file/glyph ada, waktu baca subtitle, shot terakhir `credits`). `:lwjgl3:endingDesktopTest` (960×600, 1280×720) menyimpan screenshot setiap shot di `lwjgl3/build/reports/ending/`, memeriksa bar `1/total` lalu penuh, penutup terputar otomatis dari habitat lalu kembali ke habitat, tidak terulang di habitat berikutnya, dan putar ulang dari Home kembali ke Home. Masuk `verifyDesktopDemo`.

## 15. Puzzle utama P6–P9 — 6 Desember 2026

Di `WaterPuzzleTest` (bundled CPython), untuk setiap puzzle:
- Grid, prasyarat, batas aksi, dan acuan lulus di semua skenario dengan total aksi tepat (`checkMain`).
- Kode hafalan untuk skenario a gagal di skenario lain.

Kasus khusus:
- **P6:** `can_plant`/`plant` dua kali mencetak `True True False False`. `plant()` di luar petak tanam gagal. `plant` dan `activate` ditolak di puzzle lain.
- **P7:** `get_targets()` mengembalikan list tuple dalam urutan fixture. `activate()` di petak salah gagal. `is_blocked` ditolak.
- **P8:** starter DFS tanpa set `dikunjungi` mengembalikan `LIMIT_EXCEEDED`. Urutan arah DFS lain tetap lulus.
- **P9:**
  - DFS P8 dan planner stack (`antrean.pop()`) mengembalikan `LIMIT_EXCEEDED`.
  - `is_blocked` untuk koordinat negatif, di luar peta, `1 << 32`, dan `10 ** 20` mengembalikan `True`.
  - `harvest`/`can_harvest` ditolak di P6–P9.

Di `PuzzleDesktopSmokeTest`: tab P6–P9 dipilih, acuan dijalankan dengan aksi 78/58/92/32, dan screenshot `p6..p9-start/success.png` dibuat. `answerKeyTest` mencocokkan 13 kode acuan dengan `docs/mars/KUNCI_JAWABAN.md`.
