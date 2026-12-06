# RULES — mars_reboot.py

Status: rancangan lengkap untuk review; per 13 November 2026 subset kandidat p1-a diimplementasikan dan diuji pada domain Java (bagian 10). Acuan kebutuhan: [PRD](PRD.md). Keputusan pengguna tetap di [PROJECT](PROJECT.md). Semua angka, fixture, nama API, dan kebijakan rinci baru di dokumen ini berstatus **Usulan**, bukan aturan yang sudah disetujui. Implementasi eksperimen tidak menjadikan seluruh kontrak final. Aturan prototype di [arsip](docs/prototype/RULES.md) tidak berlaku otomatis.

## 1. Istilah dan sumber state

| Istilah | Arti |
| --- | --- |
| Misi besar | Bab pemulihan habitat; target 3 misi. |
| Puzzle | Level dengan tujuan dan skenario wajib; target 9, tahap pertama 1–4. |
| Skenario | Satu fixture tetap, tujuan, serta batasnya. |
| Percobaan | Satu Run, satu versi source, dan evaluasi skenario wajib puzzle. |
| Fixture | Data awal immutable; selalu disalin untuk setiap skenario/Run. |
| Habitat | State progres dan perubahan fasilitas yang sudah diperoleh. |
| Dunia percobaan | Grid robot sementara; kegagalan tidak mengubah habitat. |
| Replay | Penyajian trace simulasi; bukan perhitungan ulang aturan. |

**Rancangan kerja PROJECT:** Java memiliki state dan evaluator; runtime bahasa pemain meminta aksi/sensor, renderer hanya menyajikan snapshot. Waktu berjalan sebagai astronaut atau menulis kode tidak menghabiskan biaya puzzle. Tidak ada random atau FPS dalam aturan. Waktu watchdog adalah pengamanan eksekusi, bukan skor.

## 2. Dunia dan koordinat — Usulan

Grid persegi panjang, koordinat integer dengan (0,0) di kiri bawah; east menambah x, north menambah y. Grid tidak membungkus. Robot memiliki satu posisi di petak yang dapat dilalui; fasilitas astronaut dan robot dapat memakai representasi peta berbeda.

Setiap petak menyimpan passable, crop (empty/young/ripe), dan kebutuhan air. Tujuan adalah data terpisah, bukan ditebak dari gambar. Tanaman muda pada fixture puzzle 3 tetap muda selama percobaan: belum ada aturan kematangan berbasis aksi yang dipilih untuk Mars. Tidak ada tanam ulang, wait, atau panen manual astronaut pada tahap awal.

## 3. API robot tahap awal — Usulan

Python masih menunggu konfirmasi aslab. Signature berikut kandidat kontrak pemain, bukan API yang sudah tersedia.

| Perintah | Hasil yang diusulkan | Biaya dan kegagalan |
| --- | --- | --- |
| `move(direction)` | bool; bergerak satu petak bila valid | Arah north/east/south/west; langkah terhalang/keluar grid mengembalikan false dan tetap memakai satu aksi. |
| `harvest()` | bool; true bila crop ripe dipanen menjadi empty | Satu aksi setiap panggilan; young/empty mengembalikan false. Panen young dicatat sebagai pelanggaran pada puzzle 3. |
| `can_harvest()` | bool pada petak robot | Sensor; tidak mengubah dunia atau biaya aksi. |
| `water()` | bool; memakai satu unit air bila persediaan tersedia | Satu aksi. Menyiram petak lembap tetap membuang satu unit air. Jika air habis: false, tanpa pengurangan air lebih lanjut. |
| `needs_water()` | bool pada petak robot | Sensor; tidak mengubah dunia atau biaya aksi. |
| `get_pos()` | tuple (x,y) | Sensor; tidak mengubah dunia atau biaya aksi. |

Semua panggilan termasuk sensor dihitung sebagai apiCallCount. Argumen/tipe/arah yang tidak valid menghasilkan API_ERROR dan menghentikan skenario sebelum mutasi. Tidak ada mutasi parsial. Aksi legal tetapi tidak berhasil tetap tercatat agar umpan balik menjelaskan penyebabnya.

Untuk puzzle 7–9 diperlukan informasi peta, daftar checkpoint/tujuan, pemeriksaan checkpoint, serta aktivasi pompa. Nama/nilai balik API tambahannya belum dipilih; jangan menganggap `get_pos()` cukup untuk BFS atau menambahkan API diam-diam.

## 4. Run, Stop, Reset, dan hasil

**Rancangan kerja:** Run memulai fixture baru dan memakai source yang sama pada seluruh skenario wajib. Source dinilai sebagai snapshot; edit berikutnya berlaku pada Run baru. Skenario berikutnya memulai state dan namespace baru. Semua skenario/latihan wajib serta replay harus selesai sebelum progres dan rekor sukses diterapkan.

**Usulan rincian evaluasi:** skenario dinilai ketika program berakhir normal; tidak otomatis sukses saat target sempat tercapai. Error setelah mencapai target tetap gagal. Hentikan evaluasi pada skenario gagal pertama dan tampilkan identitasnya. Ini tidak menyatakan semua skenario sudah lulus. Solusi harus di-Run ulang seluruhnya setelah diperbaiki.

| Hasil | Penyebab | Progres/rekor sukses |
| --- | --- | --- |
| success | Seluruh skenario dan latihan wajib lulus; replay selesai | Terapkan sekali. |
| incomplete | Program berakhir normal tetapi target belum selesai/pelanggaran puzzle terjadi | Tidak. |
| limit_exceeded | Batas aksi/request/trace dilampaui | Tidak. |
| error | Syntax, runtime, API, protokol, atau proses gagal | Tidak. |
| timeout | Batas startup/komputasi terlampaui | Tidak. |
| stopped | Pemain membatalkan komputasi atau replay | Tidak. |

Stop tidak bergantung pada script merespons pesan. Batalkan identitas percobaan lebih dahulu, lalu hentikan proses; pertahankan source dan snapshot terakhir yang terlihat. Reset membatalkan percobaan aktif, mengembalikan fixture/log, serta mempertahankan source dan rekor. Hasil lama diabaikan setelah Stop/Reset/Run baru. Setelah error/timeout, pemulihan runtime harus memungkinkan Run baru tanpa restart game.

## 5. Batas dan metrik — Usulan untuk eksperimen

Angka ini dipilih sebagai kandidat awal Mars, bukan hasil pengukuran atau salinan kontrak prototype. Kalibrasi melalui eksperimen runtime dan editor sebelum dijadikan konfigurasi rilis.

| Batas | Kandidat awal | Perilaku |
| --- | --- | --- |
| Source | 16 KiB UTF-8 per Run | Tolak sebelum menjalankan, source tetap tersedia. |
| Output | 64 baris atau 8 KiB per percobaan, mana lebih dahulu | Potong pada batas karakter UTF-8, tampilkan satu pemberitahuan; lanjut drain tanpa menumpuk. |
| API request | 1.024 per skenario termasuk sensor | Request berikutnya ditolak; limit_exceeded. |
| Trace/event belum diputar | 256 per percobaan | Tolak penambahan di luar batas dan batalkan; jangan membiarkan memori tumbuh. |
| Startup runtime | 15 detik per proses | Timeout, pulihkan sebelum Run berikutnya. |
| Komputasi | 5 detik per skenario setelah ready | Timeout; stdout tidak memperpanjang waktu. |
| Aksi puzzle 1/2/3/4 | 6 / 12 / 12 / 12 per skenario | Aksi yang melampaui sisa batas tidak dimutasi. Tepat batas masih boleh lulus jika program berakhir normal. |

actionCount menghitung move/harvest/water yang tervalidasi termasuk gagal; moveCount hanya langkah yang berhasil; waterUsed adalah unit yang benar-benar dipakai. Panen berhasil dan invalidHarvestCount dicatat terpisah. Sensor tidak menambah actionCount tetapi dibatasi request/watchdog. Pengaruh sumber nondeterministik yang dapat dipakai Python harus ditangani saat runtime dipilih; belum ada jaminan sandbox atau batas memori keras.

**Usulan skor sederhana:** jumlah actionCount semua skenario wajib, lebih kecil lebih baik. Hanya percobaan success yang boleh menjadi rekor; simpan juga metrik air. Bandingkan rekor hanya dalam puzzleId, rulesVersion, dan fixtureVersion yang sama. Formula ini belum dipilih sebagai aturan kelompok dan harus divalidasi melalui solusi referensi/playtest. Implementasi lokal saat ini memakai jumlah aksi P1 sebagai skor dan menampilkan papan skor 10 akun teratas atas permintaan pengguna; keputusan kompetisi kelompok belum dicatat. Loop dengan aksi sama tidak otomatis menghasilkan skor lebih kecil.

## 6. Fixture puzzle 1–4 — Usulan

Semua contoh satu baris 4×1 kecuali puzzle 1 berukuran 2×1; semua petak dapat dilalui, robot mulai (0,0), y=0. Fixture ini untuk membuktikan kontrak awal, bukan peta habitat final. Air hanya relevan untuk puzzle 4. Satu baris dipilih agar tutorial fokus pada satu konsep, bukan navigasi kompleks.

| Puzzle / fixture kandidat | Kondisi awal dan target | Solusi referensi dan metrik |
| --- | --- | --- |
| 1 / p1-a | Crop ripe di x=0,1; panen keduanya | harvest, move east, harvest: 3 aksi. |
| 2 / p2-a | Crop ripe di x=0,1,2,3; panen semuanya; latihan for terpisah | 4 panen + 3 gerak = 7 aksi; batas 12. |
| 3 / p3-a | Crop ripe di x=0,2; young di x=1,3; panen semua ripe tanpa mencoba panen young | 2 panen + 3 gerak = 5 aksi; empat pembacaan sensor. |
| 4 / p4-a | Dry di x=0,2; lainnya lembap; air 2 unit | 2 siram + 3 gerak = 5 aksi, air 2. |
| 4 / p4-b | Dry di x=1,3; lainnya lembap; air 2 unit | Source yang sama: 5 aksi, air 2. |

Referensi puzzle 1:

```python
harvest()
move("east")
harvest()
```

Referensi puzzle 2 (latihan loop belum memiliki verifikator final):

```python
for x in range(4):
    harvest()
    if x < 3:
        move("east")
```

Referensi puzzle 3:

```python
for x in range(4):
    if can_harvest():
        harvest()
    if x < 3:
        move("east")
```

Referensi puzzle 4, sama untuk p4-a dan p4-b:

```python
for x in range(4):
    if needs_water():
        water()
    if x < 3:
        move("east")
```

Kasus pembeda: source kosong → incomplete; puzzle 1 hanya harvest sekali → incomplete; puzzle 3 harvest tanpa sensor di semua petak → pelanggaran young; puzzle 4 menyiram dua petak pertama atau hardcode x=0,2 → gagal salah satu skenario. Sensor tanpa akhir → limit/timeout; loop tanpa API → timeout atau stopped. Solusi referensi ini baru rancangan; belum diuji pada Java/runtime produk.

## 7. Puzzle 5–9 dan pemulihan habitat

| Puzzle | Arah konten PROJECT | Bukti yang perlu disiapkan sebelum implementasi |
| --- | --- | --- |
| 5 Kebun Berubah | Generalisasi irigasi pada variasi lebih banyak | Fixture dry berbeda; satu source lulus semua, hardcode gagal. |
| 6 Rutinitas Perawatan | def/parameter untuk rutinitas kebun | Fixture beberapa bagian dan evaluasi latihan fungsi yang dijelaskan sejak awal. |
| 7 Periksa Jalur Pompa | List/tuple koordinat dan checkpoint | Daftar target, aksi inspeksi, sensor, serta bukti semua checkpoint dikunjungi. |
| 8 Lorong Buntu | Grid/set dan debugging navigasi | Peta bercabang kecil, kerangka program, target keluar, batas aksi. |
| 9 Pulihkan Pompa Utama | Antrean/pencarian rute dan integrasi | Beberapa peta tetap, data penghalang yang tersedia ke program, syarat aktivasi pompa. Strategi selain BFS diterima jika memenuhi tujuan. |

Fixture numerik 5–9 belum ditetapkan: fase konten lanjutan harus melengkapinya sebelum pekerjaan puzzle terkait dinyatakan siap. Tidak mengurangi target 9 puzzle. Panen → irigasi → pompa adalah rancangan hubungan cerita; graf ruang rinci masih perlu dipilih.

**Rancangan kerja:** kegagalan hanya mengubah percobaan sementara. Pemulihan diterapkan satu kali setelah hasil sah; puzzle berikutnya dimulai eksplisit. **Usulan replay:** mengulang puzzle selesai tidak menghapus akses/pemulihan, hanya dapat memperbaiki rekor. Simpan progres/kode per puzzle secara lokal jika usulannya dipilih. Kegagalan simpan skor tidak mengubah hasil lokal menjadi gagal puzzle; tampilkan status simpan terpisah.

## 8. Latihan konsep dan keputusan terbuka

Latihan loop pada puzzle 2 dan fungsi pada puzzle 6 berbeda dari tujuan dunia. Pemeriksaan teks/regex saja tidak membuktikan penggunaan konsep; kode dengan dead code tidak boleh otomatis dianggap memenuhi latihan. **Usulan eksperimen:** parsing source dan bukti jalur eksekusi yang benar-benar memakai konstruksi terkait; metode serta dukungan runtime belum dipilih. Jangan mengunci progres berdasarkan verifikator yang belum dibuktikan.

| ID | Pertanyaan yang belum dipilih | Langkah penutupan |
| --- | --- | --- |
| R-01 | Apakah API, biaya, fixture dan batas kandidat bagian 2–6 diterima? | Uji referensi/negatif di evaluator Java, tinjau bersama tim. |
| R-02 | Apakah formula actionCount sesuai tujuan optimasi? | Bandingkan strategi pada fixture sama dan playtest; jangan menyimpulkan Big O. |
| R-03 | Bagaimana latihan loop/fungsi dinilai? | Eksperimen parsing/trace, kasus dead code dan solusi sah, konfirmasi tim/aslab. |
| R-04 | Apa kontrak peta/checkpoint/pompa dan fixture 5–9? | Lengkapi sebelum tiap puzzle dikerjakan. |

Kebutuhan FR/NFR/AC tetap di [PRD](PRD.md); struktur dan pembatalan di [ARCHITECTURE](ARCHITECTURE.md); daftar test di [TEST_PLAN](TEST_PLAN.md).

## 10. Tahap domain kandidat sebelum integrasi — 13 November 2026

`com.marsreboot.robot.RobotSimulation` mengimplementasikan eksperimen `p1-a`: grid 2×1, robot `(0,0)`, dua tanaman ripe pada `(0,0)`/`(1,0)`, target keduanya, batas 6 aksi dan 1.024 panggilan API. Urutan referensi `harvest → move("east") → harvest → finish` menghasilkan 3 aksi, 1 gerak berhasil dan 2 panen.

- API **Java** saat ini: `move(String)`, `harvest()`, `canHarvest()`, `getPos()`; penghubung nama Python belum dibuat. Gerak empat arah, tepi/penghalang dan panen gagal tetap mengikuti biaya kandidat. Sensor menghitung request tanpa menambah aksi.
- `snapshot()` memberikan salinan immutable tanpa biaya request. `reset()` memulihkan fixture dan seluruh penghitung; tidak mengelola source, rekor, identitas Run atau progres aplikasi.
- `finish()` dipanggil host hanya pada akhir normal: target lengkap menjadi `SUCCESS`, target parsial `INCOMPLETE`. Target tercapai di tengah program belum berarti sukses. Argumen arah salah menetapkan `ERROR`; batas terlampaui menetapkan `LIMIT_EXCEEDED`; keduanya tidak dipromosikan oleh `finish()`. Panggilan setelah hasil terminal ditolak sampai reset.
- Nilai enum ini hasil **skenario domain**, belum status sukses aplikasi/replay. Aksi melampaui batas tidak memutasi dunia; tepat batas masih dapat sukses. API over-budget tidak menambah penghitung melewati cap. Fixture dan snapshot tidak dapat diubah dari luar.

Belum tercakup: `water`/`needs_water`, kebijakan gagal panen young puzzle 3 (baru metrik), evaluator multi-skenario/latihan, skor, timeout/Stop, runtime dan progres. Bukti 81 assertion ada di [VERIFICATION](VERIFICATION.md#7-domain-robot-dan-kandidat-puzzle-1--13-november-2026); jangan menganggap puzzle 1–4 atau penerimaan produk selesai.

## 11. Integrasi kandidat p1-a ke terminal

Per 22 November 2026, kandidat puzzle 1 panen terhubung ke terminal Python nyata, robot/replay/hasil, Run/Stop/Reset dan progres sesi. Paket Windows x64 menyertakan CPython 3.15.2; Java 21+ masih diperlukan. Akun/skor Spring Boot dan leaderboard P1 lokal sudah dibuat, tetapi build/run terbaru, ranking multiakun, puzzle 5–9, save lintas restart dan komputer kedua belum diverifikasi. Untuk subset p1, API Python `move(direction)`, `harvest()`, `can_harvest()`, `get_pos()` sudah meneruskan request ke domain Java. Tidak memakai parser Python buatan atau urutan aksi hardcode. Biaya/fixture/batas bagian 10 tetap kandidat yang sama. Kandidat lifecycle dan batas waktu/output kini diimplementasikan untuk p1 sesuai [kontrak runtime](docs/mars/PYTHON_RUNTIME.md); bagian 10 mencatat tahap domain sebelumnya, bukan batas implementasi terbaru. Source snapshot, akhir normal + exit 0, replay selesai dan identitas Run sah wajib sebelum progres sesi. Stop/Reset/error mempertahankan draf; reset tidak menghapus pencapaian sesi. Verifikator konsep dan puzzle 5–9 belum tersedia; P2–P4 dijelaskan pada bagian 12–14.

## 12. Kandidat p2-a terimplementasi — 19 November 2026

Fixture p2-a pada bagian 6 kini diimplementasikan: grid 4x1, ripe x=0..3, start (0,0), empat target, actionLimit 12, apiCallLimit 1024. Referensi for menghasilkan empat panen/tiga move (7 aksi). Mekanik, biaya sensor/aksi gagal, error dan syarat akhir normal mengikuti implementasi yang sama dengan p1.

P2 tersedia setelah P1 selesai dan replay sah. Pemilihan diblokir saat komputasi/replay/cleanup aktif; perpindahan membuat fixture baru, menjaga pencapaian dan draf tiap puzzle selama sesi. Reset tidak menghapus pencapaian. Hasil hanya menunjukkan tujuan dunia; latihan konsep for/EDU-01 tetap belum terverifikasi otomatis. Tidak menolak source unrolled menggunakan regex atau mengklaim dead code loop sebagai bukti konsep.

## 13. Kandidat p3-a terimplementasi — 19 November 2026

Grid 4x1: RIPE x=0,2 adalah dua target; YOUNG x=1,3 bukan target dan tetap muda selama Run. Robot mulai (0,0), batas 12 aksi/1.024 request. can_harvest() false pada young tanpa biaya aksi; referensi membaca sensor empat kali, dua panen + tiga gerak (5 aksi, 9 request).

Panen young mengembalikan false, memakai satu aksi, tidak mengubah tanaman, dan menambah invalidHarvestCount. Pada akhir normal, target lengkap hanya SUCCESS jika invalidHarvestCount==0. Pelanggaran young menjadi INCOMPLETE dengan pesan khusus, termasuk bila seluruh ripe sudah habis. Error/limit/Stop tetap tidak bisa menjadi sukses. P1/P2 tidak mendapat larangan young baru. Reset memulihkan semua metrik. P2 selesai setelah replay membuka P3. Tidak ada penilaian source berbasis regex untuk memaksa sensor/loop.

## 14. Kandidat p4-a/p4-b terimplementasi — 19 November 2026

P4: grid 4x1 tanpa target panen, start (0,0), dryTargets x=0,2 pada p4-a dan x=1,3 pada p4-b; lainnya lembap. Satu source snapshot diuji pada dua proses/fixture/namespace baru. Tiap skenario memiliki 2 air, 12 aksi dan 1.024 request. Target selesai ketika seluruh dry awal menjadi lembap. Panen tidak dapat menggantikan tujuan penyiraman.

needs_water() adalah sensor Java yang menghitung request tanpa aksi/air. water() selalu memakai 1 aksi. Jika air ada: kurangi air 1, tambah waterUsed, petak dry menjadi lembap; pada petak sudah lembap tetap membuang air. Jika air habis: false, air/counter pemakaian tidak bertambah, action tetap dihitung. Tidak ada kematangan/timer atau air negatif. Reset memulihkan fixture/air/metrik.

Referensi sensor yang sama menghasilkan 5 aksi/2 air/9 request per skenario, total 10 aksi/4 air. P4 gagal pada kegagalan pertama (tidak mengklaim skenario berikutnya diuji). Frame lintas p4-a/p4-b ditolak sebelum mutasi. Kegagalan, Stop, timeout/error setelah target, atau hanya lulus skenario pertama tidak memberi pencapaian. Progres baru diberikan setelah dua hasil sah dan replay terakhir selesai. Output global tetap 64 baris/8 KiB ditambah pemberitahuan pemotongan; subhasil tidak menahan salinan output per skenario.

Posisi hardcode 0,2 lulus p4-a tetapi gagal p4-b. Tidak ada klaim pencegahan seluruh strategi hardcode/penilaian konsep Python; hanya dua fixture wajib ini yang diuji. Target game tetap 9 puzzle/3 misi, tahap awal 1–4.

## 15. Kandidat P5 dan puzzle tambahan B1 (Akar Kebun) — 30 November 2026

- **P5 (`p5-a`, `p5-b`, `p5-c`):** grid 4×1, tiga skenario irigasi (dry `[0,3]`, `[1,2]`, `[2,3]`), 2 air/12 aksi/1.024 request per skenario; referensi 15 aksi/6 air total. Kegagalan khusus pada `p5-b` dan `p5-c` telah diuji. *Catatan desain:* solusi acuan P4 juga lulus P5; belum diubah karena menunggu keputusan tim.
- **B1 — Akar Kebun (`b1-a`, `b1-b`, status Usulan rincian):** puzzle tambahan grid 7×5 (14 petak akar dapat dilalui, 21 petak terhalang, mulai di `(3,4)` baris atas `y=4`), empat ujung akar `(0,3)`, `(6,3)`, `(6,1)`, `(3,0)`. Dry `b1-a`: `(0,3)` & `(3,0)` (`[21,3]`); `b1-b`: `(6,3)` & `(6,1)` (`[27,13]`). Anggaran per skenario: 2 air, 36 aksi, 1.024 request. `move()` ke petak terhalang mengembalikan `False` dan memakai 1 aksi. Solusi acuan `def` menghabiskan 25 aksi/2 air per skenario (total 50 aksi/4 air); alternatif `while move(...)` lulus dengan 29 aksi/skenario (58 total). Penggunaan `def` belum dinilai otomatis. Kode skor/UI memakai `code()` (`"B1"`), tidak diberi nomor 6; terbuka sementara setelah P5 sampai P6 tersedia.

## 16. Puzzle tambahan B2–B4 (materi pra-P6) — 6 Desember 2026

**Status: Diimplementasikan** (dirancang Claude, direview Antigravity, disetujui pengguna 6 Desember 2026; dibuktikan `waterPuzzleTest` dan `puzzleDesktopTest`, lihat VERIFICATION.md §30). Celah hafalan yang tersisa diterima pengguna seperti B1 (lihat catatan per puzzle). Keputusan pengguna: tiga puzzle bonus seperti B1 dengan materi `list`, `while`, dan `def` + `return`. P6–P9 dan target 9 puzzle tidak berubah. Semua memakai jenis irigasi (`IrrigationPuzzleConfig`), dinding sama di semua skenario, API robot yang sudah ada (tidak ada API baru), 1.024 request per skenario. Konsep tidak dinilai otomatis; skenario berbeda membuat solusi hafalan gagal. Koordinat `(x,y)`, `y=0` baris bawah, indeks petak `y*7+x`. Angka aksi di bawah dibuktikan test.

Urutan buka: P5 → B1 → B2 → B3 → B4.

### B2 — Jalur Patroli (`list` + `for`)

Lorong berkelok satu jalur tanpa cabang (22 petak), mulai `(0,0)`:

```text
y=4: ooooooo
y=3: o.....o
y=2: oooo..o
y=1: ...o..o
y=0: Rooo.oo
```

Jalur: east 3 → north 2 → west 3 → north 2 → east 6 → south 4 → west 1 (berakhir di `(5,0)`). Air 3, batas 34 aksi per skenario, 3 skenario:
- `b2-a`: `(2,0)`, `(0,3)`, `(6,1)` → `[2,21,13]`
- `b2-b`: `(3,1)`, `(4,4)`, `(5,0)` → `[10,32,5]`
- `b2-c`: `(1,2)`, `(6,4)`, `(6,2)` → `[15,34,20]`

Acuan: `rute = [("east",3), ("north",2), ("west",3), ("north",2), ("east",6), ("south",4), ("west",1)]` disusuri dengan dua `for`, `needs_water()` tiap petak → 21 gerak + 3 siram = 24 aksi/skenario, total 72. Celah diterima: tujuh `while move(arah)` tanpa list juga lulus dalam 34 aksi; batas tetap 34 atas keputusan pengguna.

### B3 — Sampai Mentok (`while`)

Lorong bawah `y=0` (x 0..6) dengan empat cabang buntu ke atas di x=0 (panjang 4), x=2 (2), x=4 (3), x=6 (1). Mulai `(0,0)`. Air 3, batas 52 aksi per skenario, 3 skenario:
- `b3-a`: `(0,3)`, `(2,2)`, `(6,1)` → `[21,16,13]`
- `b3-b`: `(0,4)`, `(4,2)`, `(3,0)` → `[28,18,3]`
- `b3-c`: `(0,1)`, `(4,3)`, `(5,0)` → `[7,25,5]`

Acuan: tiap cabang `while move("north")` (cek air tiap langkah), `while move("south")` kembali, lalu dua kali `move("east")` dengan cek air. Tiap `while` berakhir dengan satu gerak gagal (1 aksi). 14 naik + 14 turun + 6 timur + 3 siram = 37 aksi/skenario, total 111. Solusi panjang-cabang hardcode lebih hemat (29) dan tetap sah.

### B4 — Hitung Langkah (`def` + parameter + `return`)

Baris tengah `y=2` (x 0..5) dengan cabang ke atas dan ke bawah di x=1 (atas 2, bawah 1), x=3 (atas 1, bawah 2), x=5 (atas 2, bawah 2); kolom x=6 terhalang. Mulai `(0,2)`. Air 3, batas 48 aksi per skenario, 3 skenario:
- `b4-a`: `(1,4)`, `(3,0)`, `(5,1)` → `[29,3,12]`
- `b4-b`: `(1,1)`, `(3,3)`, `(5,4)` → `[8,24,33]`
- `b4-c`: `(1,3)`, `(3,1)`, `(5,0)` → `[22,10,5]`

Acuan: `ke_ujung(arah)` memakai `while move(arah)`, menyiram bila kering, dan **mengembalikan** jumlah langkah; `kembali(arah, n)` mundur tepat n langkah. 26 aksi cabang + 5 timur + 3 siram = 34 aksi/skenario, total 102. Pulang dengan `while` naif (naik sampai mentok, turun sampai mentok, lalu ke timur) membuat rover kebablasan ke cabang seberang dan gagal — dibuktikan oleh test. Celah diterima: panjang cabang sama di semua skenario, jadi `for` dengan panjang hardcode tetap sah.

## 17. Puzzle utama P6–P9 dan API baru — 6 Desember 2026

**Status: Diimplementasikan.** Pengguna meminta semua puzzle selesai, termasuk penanaman. Desain dan angka dibuat Claude; Antigravity mereview desain, menulis dialog, dan mereview kode. Semua angka di bawah dibuktikan `waterPuzzleTest` (lihat VERIFICATION §32). Ini menutup R-04 (bagian 8) untuk P6–P9. Ketentuan umum:
- Peta 7×5, start `(0,0)`, 3 skenario, 1.024 request per skenario.
- Dinding sama di semua skenario; hanya target yang berubah.
- Penggunaan konsep tidak dinilai otomatis (sama seperti B1–B4).

**API baru** (pengecualian dari larangan API baru di bagian 3, atas permintaan pengguna):

| Perintah | Puzzle | Biaya dan hasil |
|---|---|---|
| `plant()` | P6 | 1 aksi. `True` dan bibit tertanam bila rover di petak tanam kosong; selain itu `False`. |
| `can_plant()` | P6 | Sensor gratis. `True` di petak tanam yang belum ditanami. |
| `activate()` | P7–P9 | 1 aksi. `True` bila rover di target yang belum aktif; selain itu `False` tanpa perubahan. |
| `get_targets()` | P7–P9 | Sensor gratis. List tuple `(x, y)` target yang belum aktif, dalam urutan fixture. |
| `is_blocked(x, y)` | P9 | Sensor gratis. `True` untuk dinding atau luar peta, termasuk koordinat sangat besar. Argumen bukan bilangan bulat menjadi error. |

Memanggil API di luar puzzle-nya menghasilkan error dan skenario berhenti (juga `harvest()`/`can_harvest()` di P6–P9). Penilaian: sukses bila semua target tanam/aktivasi selesai saat program berakhir normal (`TargetEvaluation`).

Urutan buka: P5 → P6 → P7 → P8 → P9. B1 kini terbuka setelah P6 (sebelumnya P5); B2–B4 tetap berantai dari B1.

### P6 — Rutinitas Perawatan (`def` + parameter, tanam)

```text
y=4: ooooooo
y=3: o......
y=2: ooooooo
y=1: ......o
y=0: Roooooo
```

Tiga bed (`y=0`, `y=2`, `y=4`) disambung `(6,1)` dan `(0,3)`; 23 petak terbuka. Batas 34 aksi. Petak tanam (indeks `y*7+x`):
- `p6-a`: `[3,19,15,32]`
- `p6-b`: `[1,6,17,34]`
- `p6-c`: `[5,14,30,33]`

Acuan: `rawat_bed(arah)` (6 langkah, tanam bila `can_plant()`) + naik 2 langkah. 22 gerak + 4 tanam = 26 aksi per skenario, total 78.

### P7 — Periksa Jalur Pompa (`list` + `tuple`)

Peta terbuka tanpa dinding, batas 26 aksi. Tiga katup per skenario, dalam urutan `get_targets()`:
- `p7-a`: `(2,3) (5,4) (6,1)`
- `p7-b`: `(4,0) (1,4) (6,3)`
- `p7-c`: `(3,2) (0,4) (5,0)`

Acuan: `pergi_ke(tujuan)` memecah tuple lalu bergerak x dulu, kemudian y. Total 16 + 20 + 22 = 58 aksi.

### P8 — Lorong Buntu (`set` + debugging)

```text
y=4: ...#...
y=3: .#.#.#.
y=2: .#...#.
y=1: .####..
y=0: R..#...
```

Pintu keluar: `p8-a (6,4)`, `p8-b (6,0)`, `p8-c (4,4)`. Batas 90 aksi, sehingga DFS benar dengan urutan arah apa pun (24 urutan, maksimum 89 aksi) lulus.
- Kode awal sengaja ber-bug: tanpa set `dikunjungi`, rover bolak-balik sampai `LIMIT_EXCEEDED` (diuji).
- Acuan: DFS rekursif dengan set; 27 + 42 + 23 = 92 aksi.

### P9 — Pulihkan Pompa Utama (antrean / BFS)

```text
y=4: ......#
y=3: .....#.
y=2: .##....
y=1: #......
y=0: R...#..
```

Labirin bersiklus, 29 petak terbuka. Pompa: `p9-a (0,4)`, `p9-b (0,2)`, `p9-c (0,3)`. Batas 11 aksi = rute terpendek terpanjang (10) + `activate()`.
- Peta dipilih dengan pencarian otomatis: untuk ketiga pompa, tidak satu pun dari 24 urutan arah DFS (rekursif atau stack) menemukan rute terpendek. Jadi perencanaan rute harus memakai pencarian melebar (antrean).
- Acuan: BFS dengan list + indeks dan `is_blocked`, lalu jalan; 11 + 11 + 10 = 32 aksi.
- Diuji: DFS acuan P8 kehabisan aksi, dan versi acuan dengan stack (`antrean.pop()`) juga kehabisan aksi. Strategi lain sah jika muat batas.
- Masukan review Antigravity: peta P9 versi pertama tidak punya siklus, sehingga DFS offline juga menemukan rute terpendek. Peta sudah diganti.

**Celah yang tersisa (sama seperti bonus):** pemain bisa membaca peta dari layar lalu menulis rute per skenario dengan `if get_targets() == ...`. Kode yang hanya menghafal skenario pertama gagal di skenario kedua (diuji untuk P6–P9).
