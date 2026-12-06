# DESIGN — mars_reboot.py

Status: spesifikasi UX/visual diperbarui 12 November 2026; arah visual (**crisp pixel art 2D top-down 3/4** + pencahayaan 2D ringan ala *MewnBase*/*Pathway*) dan tata letak **floating draggable terminal** (*The Farmer Was Replaced* style) berstatus **Dipilih** berdasarkan acuan blueprint Figma (`z5Q44g0NLnulWXFMaA4Hlz` & FigJam `1cSWTDnhTvzMJjk8jb15vI`), dan kini satu adegan habitat representatif beserta panel inspeksi serta terminal sementara telah diimplementasikan pada proyek desktop libGDX dengan aset pixel-art placeholder konsisten (`assets/habitat/`). Skala tile kandidat (`32×32`), palette, dan aset placeholder masih berstatus **Usulan** (menunggu review pengguna sebelum produksi aset penuh). Kebutuhan: [PRD](PRD.md); perilaku: [RULES](RULES.md); implementasi kandidat: [ARCHITECTURE](ARCHITECTURE.md).

## 1. Pengalaman dan arah visual

Pemain memahami masalah lewat inspeksi, mengubah program, lalu melihat akibatnya pada habitat. Robot dan kondisi fasilitas harus terbaca sebelum dekorasi. Terminal adalah meja kerja; ruang habitat membawa suasana sci-fi yang tenang ala *The Martian* (terdampar dan memulihkan habitat). Tidak ada timer oksigen/kelaparan, combat, atau perjalanan wajib berulang setelah Run gagal.

**Arah visual yang dipilih:** **Crisp pixel art 2D top-down 3/4 ortogonal** (sumbu N/E/S/W tegak lurus dengan grid simulasi) yang memadukan struktur modul putih-abu dan pipa penghubung ala *MewnBase*, tanah/debu Mars sebagai aksen luar, tanaman sebagai penanda pemulihan, serta **shading 3/4 + pencahayaan 2D ringan ala *Pathway*** (ambient tint tipis + cahaya lembut di sekitar terminal, panel, rover, dan pipa aktif; tanpa membangun *custom voxel lighting engine* penuh). Render pixel memakai `TextureFilter.Nearest`. Jangan menyalin aset/source game referensi.

## 2. Alur pemain dan layar

```mermaid
flowchart LR
    S[Layar judul: Mulai / Keluar] --> A[Home: login / daftar / tamu]
    A -->|Keluar| S
    H -->|Keluar| S
    A --> H[Habitat astronaut]
    H --> I[Inspeksi fasilitas]
    I --> H
    H --> T[Terminal dan tujuan puzzle]
    T --> R[Run dan amati robot]
    R --> F[Hasil / error / stopped]
    F --> T
    F -->|Sukses sah| P[Pemulihan dan progres]
    P --> H
    T -->|Keluar saat idle| H
```

Home menampilkan form akun, tombol mulai sebagai tamu, setelan dasar, dan papan skor P1. Peta Misi `[M]` juga memuat rekor pribadi dan papan skor supaya dapat dicek setelah bermain. Pilihan Home dan papan skor adalah implementasi atas permintaan pengguna; persetujuan kelompok belum dicatat. Setelan pilihan disimpan di komputer pemain. Tiga permukaan utama permainan tetap: habitat, terminal, hasil. Inspeksi berupa panel singkat di atas habitat, bukan cutscene panjang. Ringkasan temuan dan bantuan bertahap mengikuti status Usulan PRD.

## 3. Wireframe habitat — Usulan

```text
+---------------------------------------------------------------+
| mars_reboot.py    Misi 1 / Puzzle 1       Profil   Pengaturan   |
| Tujuan singkat: periksa panel kebun                            |
|                                                               |
|              Peta habitat dan astronaut                       |
|        [panel air]     [kebun]       [terminal robot]           |
|                                                               |
| Dekat panel: [E] Periksa                                       |
| Temuan / petunjuk singkat                     Status fasilitas |
+---------------------------------------------------------------+
```

HUD tidak menutupi jalur atau objek interaksi. Area dekat objek memiliki label teks. Usulan kontrol awal: WASD/panah untuk gerak, E untuk interaksi, Esc menutup panel; saat editor fokus, input gerak tidak aktif. Tidak ada rebind/gamepad yang ditambahkan sebagai fitur wajib.

Tombol **Keluar** selalu tersedia di kanan atas Home dan HUD habitat. Sejak 6 Desember 2026 (keputusan pengguna) tombol itu membuka dialog **Kembali ke layar judul?** dengan pilihan **Lanjut bermain** atau **Ke layar judul**; login dan progres tetap, dan layar judul langsung menampilkan menu tanpa animasi pembuka. Game hanya ditutup dari menu **Keluar** di layar judul. Tombol tutup jendela/Alt+F4 di layar mana pun tetap membuka dialog **Keluar dari game?** lalu menutup game. Esc membatalkan dan fokus awal berada pada pilihan aman. Dialog menjelaskan bahwa skor yang sudah tersimpan tetap aman. Skor yang belum berhasil dikirim belum dijamin tersimpan.

**Implementasi adegan representatif 12 November 2026 (di atas baseline kontrol Codex):**
- **Kontrol & kontrak collider tetap utuh:** WASD/panah mengikuti sumbu layar ortogonal dengan normalisasi diagonal; `FLOOR = Box(40,40,880,520)`, `PARTITION = Box(480,160,32,200)`, `GARDEN = Box(620,160,180,100)`, `PANEL = Box(240,400,100,40)`, `TERMINAL = Box(720,400,100,52)`, dan astronaut `24×28` di `(160,200)` dipertahankan 1:1 tanpa menggeser collider atau jangkauan `INTERACT_MARGIN = 18f`.
- **Hierarki visual dunia habitat (`HabitatRenderer`):** Eksterior tanah Mars (`#5A2D22`), dinding hull 3/4 titanium di sekeliling lantai, ubin lantai teknis `32×32` (`#1D2935`), pipa saluran air/hidroponik di lantai yang menghubungkan Panel Air → Terminal → Kebun, dan pencahayaan 2D lembut ala *Pathway* di sekitar fasilitas. Objek interaktif (`PANEL AIR [E]` dan `TERMINAL ROBOT [E]`) dibedakan secara tegas lewat bracket sudut interaktif, glow, dan badge `[E]` yang menyala cyan terang saat astronaut berada dalam jangkauan. Objek solid non-interaktif (`SEKAT MODUL` dan `KEBUN: 2 Kering [!] | 2 Lembap [~]`) tidak memakai bracket interaktif; kebun menampilkan indikator non-warna (`[!]` retak kering, ikon tetesan air, tunas muda, dan tanaman matang).
- **HUD, Panel Inspeksi, dan Floating Terminal (`HabitatUi`):**
  - Top bar (`y=566..600`) dan bottom bar (`y=0..34`) ditempatkan di luar area jalan `FLOOR` (`y=40..560`) sehingga 100% lantai dan dinding bebas dari tutupan UI. Menampilkan badge `HABITAT | PLACEHOLDER`, tujuan singkat, indikator mode (`MODE: EKSPLORASI` / `INSPEKSI PANEL` / `TERMINAL EDITOR`), prompt kedekatan dinamis, dan legenda kontrol.
  - **Panel Inspeksi (`Window` modal `590×384`)**: menyusun temuan fasilitas dalam 3 kartu terstruktur (status aliran air & kandidat jatah, kondisi 2 petak kering `[!]` & 2 lembap `[~]`, serta kandidat sensor API), dilengkapi badge `FOKUS KEYBOARD: PANEL INSPEKSI [Esc]` dan tombol `Kembali ke habitat [Esc]`.
  - **Floating Draggable Terminal (`Window` modal `556×492` di kiri, `x=36, y=54`)**: membiarkan area kebun dan astronaut di kanan (`x=600..920`) tetap terlihat sesuai pola *The Farmer Was Replaced*. Dilengkapi badge jujur `[!] Kode belum dieksekusi`, `Robot/Python belum aktif`, dan `FOKUS: EDITOR AKTIF`, ringkasan temuan + kandidat API, gutter nomor baris `1..8`, `TextArea` berbingkai fokus cyan `2px` (`#67C5D6`), catatan konsol pasif, serta tombol `Kembali ke habitat [Esc]`. Tidak ada tombol Run/evaluasi semu; draf kode bertahan selama layar aktif.

World/UI memakai `FitViewport(960,600)` terpisah agar proporsi dan koordinat tetap saat resize; ruang kosong di pinggir normal, dan posisi window di-clamp agar tidak keluar dari kanvas virtual. Pemeriksaan desktop otomatis dan screenshot aktual pada `1280×720`, `1440×900`, `900×600`, dan `640×480` dicatat di [VERIFICATION](VERIFICATION.md). Pada `640×480` teks mengecil karena downscaling bitmap font bawaan; ukuran minimum jendela, font produksi beresolusi tinggi, keyboard fisik tahan, clipboard/seleksi/scroll panjang, dan drag manual oleh pengguna belum dinyatakan lolos final.

## 4. Wireframe terminal — Dipilih (Floating Window) / Usulan Rincian

Mengadaptasi pola *The Farmer Was Replaced*, kanvas dunia game (habitat & kebun percobaan dengan robot aktif) tampil penuh di layar, sementara **terminal coding berupa floating draggable window** (`Scene2D Window`) yang default berada di **kiri** dan dapat digeser bebas ke posisi mana saja agar tidak menutupi petak atau robot di **kanan**:

```text
+-------------------------------------------------------------------+
| mars_reboot.py   Misi 2 / Puzzle 4            [Profil] [Tutup Esc]|
+-------------------------------+-----------------------------------+
| [=] terminal.py       [-][□][x]|  Dunia Puzzle (2D Top-Down 3/4)  |
| [Run] [Stop] [Reset] [1x]     |  Grid (0,0)..(3,0), koordinat,    |
| ● RUNNING (p4-a)              |  Robot Rover, dry/lembap, legenda |
|-------------------------------|                                   |
| 1  # solution_puzzle4.py      |  Monitor Sensor & Aksi Real-Time  |
| 2  for x in range(4):         |  Aksi: 3/12 · Air: 1/2 · API: 4   |
| 3      if needs_water():      |                                   |
| 4          water()            |  Tujuan, Referensi API, Bantuan,  |
|-------------------------------|  Skenario p4-a / p4-b             |
| Output Teks / Error (lipat)   |                                   |
+-------------------------------+-----------------------------------+
```

Tujuan, batas, latihan konsep, dan skenario wajib diketahui sebelum Run. Label skenario membedakan yang ditampilkan dan yang sedang dievaluasi; pergantian tampilan tidak berarti source diuji hanya pada skenario itu. Mode uji satu skenario belum dipilih. Source adalah snapshot per Run; usulan awal editor read-only saat preparing/running/replaying agar tidak membingungkan versi yang dinilai.

Jangan tampilkan sukses ketika trace masih diputar. Metrik yang tampak pada replay mengikuti snapshot terlihat; hasil akhir berada di panel hasil setelah replay selesai. Kecepatan adalah kontrol tampilan dan tidak menambah/mengurangi biaya aksi.

## 5. State dan perilaku kontrol

| Fase | Informasi pemain | Run / Stop / Reset |
| --- | --- | --- |
| ready | Tujuan, source, status runtime siap | Run aktif; Stop nonaktif; Reset aktif. |
| preparing | Menyiapkan runtime; tidak menjanjikan waktu unduh yang belum diukur | Run nonaktif; Stop/Reset aktif. |
| running | Skenario aktif, aksi dan output terbatas | Run nonaktif; Stop/Reset aktif. |
| replaying | Menyajikan trace; evaluasi belum menjadi progres sah | Run nonaktif; Stop/Reset aktif. |
| success | Semua syarat wajib lulus; ringkasan metrik dan pemulihan | Run ulang jika replay dipilih; Reset tidak menghapus rekor. |
| incomplete | Target tersisa, skenario gagal, atau latihan belum terpenuhi | Edit/Run ulang; source tetap. |
| stopped | Dibatalkan; snapshot terakhir terlihat dipertahankan | Run setelah cleanup siap; Reset ke fixture awal. |
| error / timeout / limit_exceeded | Penyebab dan tindakan pemulihan; lokasi error bila ada | Run setelah runtime siap; tawarkan coba pulihkan jika gagal. |

Reset aktif membatalkan sebelum mengembalikan fixture. Keluar terminal saat percobaan aktif: usulan awal sediakan dialog “Hentikan percobaan dan keluar?”; Batal kembali ke percobaan, Hentikan mengikuti Stop lalu kembali habitat. Source tidak dihapus. Jangan membuat konfirmasi untuk Stop biasa.

Status simpan skor terpisah: belum dikirim / menyimpan / tersimpan / gagal. Retry eksplisit memakai submissionId sama. Sesi habis meminta login ulang tanpa menghapus kode/hasil lokal. Tidak memberi pesan “tersimpan” sebelum response sah diterima.

## 6. Editor, output, dan bantuan

Kandidat editor Scene2D TextArea diuji pada multiline, empat spasi, selection, clipboard, scrolling, dan teks panjang. Usulan Ctrl+Enter menjalankan ketika ready; Tab keluar editor dan Shift+Tab kembali, sementara indentasi memakai spasi. Jika ingin Tab untuk indentasi, sediakan cara keluar yang jelas dan uji ulang; jangan membuat keyboard trap. Syntax highlighting/autocomplete/debugger per baris tidak wajib tahap awal.

Output dibatasi sesuai RULES dan dirender sebagai teks, tidak sebagai markup atau perintah UI. Error menunjukkan kategori, skenario, baris jika tersedia, dan saran singkat; bukan stacktrace internal. Contoh: “Petak (1,0) belum matang; periksa can_harvest().” Source pemain tetap terlihat.

Usulan bantuan bertahap: tujuan masalah → sensor terkait → contoh sebagian. Solusi referensi lengkap disimpan untuk tim/test, tidak otomatis menjadi tombol jawaban. Bantuan dan latihan loop/fungsi harus jelas dipisahkan dari tantangan optimasi opsional.

## 7. Layout, fokus, dan aksesibilitas — Usulan

Target desktop awal untuk inspeksi: 1280×720 dan 1440×900. Pada jendela lebih kecil, gunakan panel yang dapat discroll/ditata ulang; jangan menutupi Stop. Angka ini ukuran uji kandidat, bukan bukti dukungan semua perangkat. Habitat memakai kamera/viewport sendiri, UI memakai layout container agar resize tidak mengubah koordinat simulasi.

Urutan fokus terminal: kembali → tujuan/bantuan bila interaktif → editor → Run → Stop → Reset → kecepatan → referensi/output yang dapat discroll. Saat membuka terminal fokus ke editor; saat error fokus tidak direbut berulang; saat panel inspeksi ditutup fokus kembali ke kontrol sebelumnya. Fokus terlihat dan state disabled dibedakan dari fokus aktif.

Usulan target kontras: teks normal 4,5:1; teks besar/indikator penting 3:1. Ukur pada warna hasil render; jangan menyatakan lulus dari nama token. Crop ripe memakai bentuk/ikon selain warna; dry/lembap memakai tekstur/label. Robot ditandai bentuk/arah/koordinat. Editor memakai font monospace dan ukuran yang tetap dapat dibaca pada ukuran uji.

Reduced motion meniadakan gerak kamera/flash berlebihan dan mempersingkat transisi tanpa mengubah trace/skor. Tidak menggunakan getaran/screen shake sebagai satu-satunya tanda gagal. Dukungan pembaca layar penuh pada libGDX belum dibuktikan; jangan menyalin klaim aksesibilitas DOM prototype.

## 8. Token dan aset — kandidat arah

| Peran visual | Kandidat nilai / prinsip | Kontras terukur terhadap `#111A24` / `#14202C` (Usulan) |
| --- | --- | --- |
| Background terminal / inspeksi | `#111A24` / `#14202C` | Basis permukaan gelap utama (editor `#0B1219` / fokus `#0D1620`). |
| Surface panel / kartu | `#1C2936` / `#0F1A24` | Dibedakan dengan border NinePatch `1px`–`2px` tajam (`TextureFilter.Nearest`). |
| Teks utama | `#F1F5F9` | ~`15.2:1` pada `#111A24` (melampaui target usulan 4,5:1). |
| Teks sekunder / muted | `#CBD5E1` / `#94A3B8` | ~`11.1:1` / ~`5.9:1` pada `#111A24`. |
| Aksen Mars | `#CB795B` | ~`4.7:1` pada `#111A24` (dipakai bersama label/badge, bukan warna tunggal). |
| Air / interaksi / fokus | `#67C5D6` | ~`8.4:1` pada `#111A24` (bingkai fokus aktif `2px` + badge `[E]`). |
| Tanaman pulih | `#8DBD75` | ~`7.6:1` pada `#111A24` (didampingi ikon tunas/tanaman & teks). |
| Error / warning | `#E06C53` + `[!]` + teks | ~`4.6:1` pada `#111A24`; selalu disertai prefix `[!]` dan label eksplisit. |

Palette di atas telah diterapkan pada adegan representatif desktop namun tetap berstatus **Usulan** sampai disetujui final oleh pengguna. Blueprint layout, token awal, dan contoh floating terminal tersedia di Figma (`z5Q44g0NLnulWXFMaA4Hlz`) dan FigJam (`1cSWTDnhTvzMJjk8jb15vI`) sebagai referensi alur/layout/aset.

| Keluarga aset | Kebutuhan minimum | Status adegan representatif (`assets/habitat/` & `assets/ui/`) |
| --- | --- | --- |
| Astronaut | Idle/jalan empat arah | **Aset 2× sprite sheet (`astronaut_eva_sheet.png`, `192×224`, 4 arah × 4 frame `48×56`) + `astronaut_eva.png`**: selaras 1:1 dengan collider `PLAYER_WIDTH/HEIGHT` (`24×28`). |
| Robot | Idle/gerak/panen/siram | Belum diimplementasikan (menunggu kontrak runtime/puzzle). |
| Habitat & Outpost | Lantai/dinding/kawah/batu/walkway/panel/terminal/pompa/rover | **Aset 2× crisp pixel art (`TextureFilter.Nearest`)**: `mars_soil_0..3.png` (`64×64`), `floor_tile.png` (`64×64`), `mars_crater_sm/lg.png`, `mars_rock_a/b.png`, `cargo_crate.png`, `walkway_h/v.png`, `solar_array_dusty/clean.png`, `partition_wall(_restored).png` (`64×400`), `water_panel.png` (`200×80`), `robot_terminal.png` (`200×104`), `hab_airlock.png` (`288×224`), `pump_station.png` (`192×176`), `biodome_deck(_restored).png` (`576×304`), `biodome_canopy.png` (`576×304`), `mars_rover.png` (`72×64`), dan `light_glow.png` (`128×128`). |
| Tanaman/petak | Empty/young/ripe, dry/lembap | **Aset 2× (`hydro_garden.png` & `hydro_garden_restored.png`, `360×200`)** + **render lokal 2×1 P1 (`74×64` per petak di `HabitatRenderer`)**: bed hidroponik dengan pemisahan petak kiri `roverTexture` dan petak kanan crop matang/kosong, label `(0,0)`/`(1,0)`, serta penanda lokal `PANEN P1 SELESAI (SESI)` tanpa menutupi rover maupun tanaman. |
| UI | Tombol, fokus, status, ikon air/aksi, font | **Hi-DPI BMFont (`ui_sans.fnt`, `ui_sans_bold.fnt` `36px` skala `0.50f`; `ui_mono.fnt` `34px` skala `0.53f` → `~18` unit UI / `~12px` di `640×480`, `MipMapLinearLinear`)** + **NinePatch 3× supersampled mipmapped** (`HabitatUi` pada stage `960×600`): panel inspeksi (`680×424`), terminal kiri geser (`556×518` di `(12,42)`) berurutan tujuan/status → API 2 kolom → editor scroll dgn gutter baris terlihat → kontrol `Run`/`Stop`/`Reset` → output scroll berbatas → ringkasan sukses (`Coba lagi` + `Kembali ke habitat`), Peta Misi P1 berbasis `RunCoordinator.View` + P2–9 `BELUM TERSEDIA`, serta `Preview Visual` dipindahkan ke `[O] Setelan`. |
| Audio | Interaksi, gerak/aksi, hasil, ambience opsional | Belum ada aset audio pada tahap ini. |

Aset adegan Outpost Mars di `assets/habitat/` dan font/UI di `assets/ui/` dibuat secara prosedural oleh proyek (tanpa aset pihak ketiga; tanpa dependensi Gradle baru) dengan skala sprite `2×` untuk raster `TextureFilter.Nearest`, serta didokumentasikan lengkap di `assets/habitat/asset-manifest.json` dan `assets/assets.txt`. Skala tile final, tata letak terminal `556×518` (~`18` unit UI), indikator lokal Bio-Dome P1, serta frame animasi robot/tanaman lanjutan berstatus **Usulan / implementasi kandidat** sampai review tim/pengguna final.

## 9. Pemeriksaan dan keputusan desain

Lihat UI-01–05 dan PLAY-01 di [TEST_PLAN](TEST_PLAN.md). Urutan kerja: flow/wireframe (acuan Figma selesai sebagai blueprint awal) → uji editor & floating `Window` libGDX → satu adegan contoh pixel art + lighting 2D ringan (**diimplementasikan pada desktop libGDX dan diverifikasi pada 1280×720, 1440×900, 900×600, 640×480**) → integrasi satu puzzle → iterasi visual → aset keluarga → playtest. Fitur yang belum bekerja tidak ditutupi dengan mockup final.

**Dipilih:** gaya visual **crisp pixel art 2D top-down 3/4** (referensi struktur *MewnBase*, premis *The Martian*, lighting ringan ala *Pathway*) dan terminal **floating draggable window** ala *The Farmer Was Replaced*. **Usulan (diimplementasikan sebagai kandidat adegan representatif, belum keputusan final):** skala tile `32×32`, palette terukur di §8, aset placeholder konsisten di `assets/habitat/`, serta tata letak HUD top/bottom bar di luar area lantai `FLOOR`. **Belum dipilih:** ukuran minimum jendela, font produksi untuk resolusi kecil (`640×480`), shortcut final, jumlah bantuan, penyimpanan temuan/progres, dan mode lokal/login wajib. Dokumen ini menjadi acuan review untuk peran 3 dan lintas AI.

## 10. Outpost Permukaan Mars & Referensi Visual (`docs/mars/design-refs/`)

Sesuai persetujuan rencana desain *Outpost Permukaan Mars* (12 November 2026), arena bermain diarahkan dari satu ruangan tertutup menjadi **kompleks pos Mars ringkas di ruang terbuka**:

- **Tiga zona terhubung pipa & jalur jalan:** `Hab Utama / Airlock` (titik awal & panel surya berdebu) ↔ `Bio-Dome / Base Tanaman` (platform hidroponik terbuka **Opsi A** dengan kubah transparan parsial agar grid `4×4`, tanaman, tangki air, dan rover tetap terbaca jelas) ↔ `Stasiun Pompa Utama` (terkunci untuk Misi 3). Tanpa timer oksigen/lapar *real-time* atau *open-world* besar.
- **Layar & state UI lengkap (Figma `z5Q44g0NLnulWXFMaA4Hlz`):** selain alur awal (`01`–`06` dan `05c`/`05d`), desain dilengkapi perbandingan *Before vs After* pemulihan pipa/base (`07`), *Floating Terminal* bergaya HUD sci-fi (`08`), *Error / Timeout / Stopped* + *Drawer Bantuan 3 Langkah* (`09`), *Field Log* `[J]` + *Peta Misi & Rekor 1–9* (`10`), serta *Modal Pengaturan & Aksesibilitas* (`11`). Fitur-fitur ini berstatus **Rancangan kerja / target visual** sampai diimplementasikan di libGDX dan Spring Boot.

Seluruh ekspor gambar referensi disimpan lokal di `docs/mars/design-refs/` agar dapat dibaca langsung oleh Codex maupun kontributor tanpa akses Figma MCP:

| Berkas di `docs/mars/design-refs/` | Peran / Layar |
| --- | --- |
| [00_art_direction_mars_outpost.jpg](docs/mars/design-refs/00_art_direction_mars_outpost.jpg) | Target *Art Direction* pixel art top-down 3/4 (*MewnBase* × *Pathway*) Outpost Mars & Bio-Dome terbuka |
| [01_foundations.png](docs/mars/design-refs/01_foundations.png) | Token warna, skala, dan *sprite* dasar |
| [02_login.png](docs/mars/design-refs/02_login.png) | Layar Login bertema *The Martian* |
| [03_habitat.png](docs/mars/design-refs/03_habitat.png) | Blueprint awal habitat top-down |
| [04_inspection.png](docs/mars/design-refs/04_inspection.png) | Overlay inspeksi fasilitas |
| [05_terminal.png](docs/mars/design-refs/05_terminal.png) | Wireframe awal terminal coding |
| [05c_tfwr_left.png](docs/mars/design-refs/05c_tfwr_left.png) | *Floating Draggable Terminal* di kiri (*The Farmer Was Replaced* style) |
| [05d_tfwr_dragged.png](docs/mars/design-refs/05d_tfwr_dragged.png) | *Floating Draggable Terminal* saat digeser |
| [06_result.png](docs/mars/design-refs/06_result.png) | Layar hasil & pemulihan misi |
| [07_outpost_before_after.png](docs/mars/design-refs/07_outpost_before_after.png) | Perbandingan Outpost Mars *Before vs After* pemulihan pipa & tanaman |
| [08_scifi_floating_terminal_hud.png](docs/mars/design-refs/08_scifi_floating_terminal_hud.png) | Upgrade HUD sci-fi *Floating Terminal* + *Bio-Dome Base Platform* (`4×4`) |
| [09_terminal_error_and_help_drawer.png](docs/mars/design-refs/09_terminal_error_and_help_drawer.png) | State *Error / Timeout / Stopped* di terminal + *Drawer Bantuan 3 Langkah* (`FR-020`) |
| [10_field_log_and_mission_map.png](docs/mars/design-refs/10_field_log_and_mission_map.png) | *Field Log Astronaut* `[J]` + *Peta Misi & Rekor Skor (Puzzle 1–9)* |
| [11_settings_modal.png](docs/mars/design-refs/11_settings_modal.png) | Modal Pengaturan Audio, *Reduced Motion* (`UI-05`), & Akun Spring Boot |

## Integrasi puzzle 1 — 13 November 2026

Floating terminal kini M1-P1 Panen, berisi tujuan dua tanaman/6 aksi, empat API nyata, editor, output scroll serta Run/Stop/Reset. State preview error/timeout diganti hasil runtime nyata; bantuan akhir membuka referensi tiga aksi. Robot memakai tekstur rover existing pada grid 2x1 di kebun, indikator ripe hilang setelah panen. Seluruh gerak/collider astronaut, font, aset dan viewport existing dipertahankan.

Run memakai source saat ditekan; editor tetap dapat diubah untuk percobaan berikutnya. Esc menutup tanpa Stop; buka kembali menampilkan hasil/draf sama. Penanda selesai p1 hanya progres sesi, bukan pemulihan seluruh habitat. Peta Misi menampilkan status puzzle, rekor pribadi dan papan skor P1 dari backend lokal; konten puzzle lain tetap diberi status belum tersedia/rancangan. Preview Before/After berlabel visual dan tidak mengubah progres. Ukuran desktop historis diperiksa; perubahan Home/scoreboard sesi 22 Nov belum dapat diperiksa visual karena Gradle gagal start, dan playtest manusia masih terbuka. Detail perilaku di [kontrak runtime](docs/mars/PYTHON_RUNTIME.md).

## 11. Desain ulang Outpost 1680×1040, Follow Camera, Interaksi Rover & Terminal Resizable — 15 November 2026

Menindaklanjuti masukan pengguna atas desain visual awal yang masih terasa sempit (seluruh peta terlihat sekaligus), kotak-kotak, terpisah antara terminal dan Rover, serta penuh di terminal:

- **Ekspansi dunia & aset vektor halus (`HabitatWorld`, `AssetBaker`, `assets/habitat/`):** Arena diperluas ke `1680×1040` (`FLOOR = (64,64,1552,912)`) dengan zona `HAB_AIRLOCK` `(110,480,190,140)`, `SOLAR_WING` `(150,760,220,92)`, `PARTITION` `(650,340,44,300)`, `PANEL` `(510,680,96,52)`, `GARDEN` / `ROVER` `(960,360,360,200)`, dan `PUMP_STATION` `(1390,760,140,116)`. Aset `assets/habitat/` (`asset-manifest.json` v3) dibake ulang memakai Java2D `Graphics2D` anti-aliased (`TextureFilter.Linear`, tanpa batas kotak tajam) dan `biodome_deck(_restored).png` / `biodome_canopy.png` `960×640` berdesain konservatori organik melengkung; petak panen 2×1 tetap digambar prosedural di `HabitatRenderer` sehingga posisi robot, crop, dan penanda `PANEN BIO-DOME SELESAI` terbaca jelas.
- **Follow Camera dinamis (`FollowCamera`):** Kamera dunia memakai `ExtendViewport(720, 450)` sehingga pemain melihat area sekitar astronaut, bukan seluruh peta sekaligus. Kamera mengikuti astronaut memakai deadzone horizontal/vertikal (`24×15`), *velocity look-ahead* (`0.16s`), peredaman eksponensial (`1 - exp(-rate * dt)`), *clamping* batas dunia `[0..1680, 0..1040]`, efek getar trauma kuadratik (`reducedMotion` otomatis menonaktifkan getar/look-ahead dan langsung mengunci kamera), serta *smart terminal framing* yang menggeser pusat kamera ke Bio-Dome saat editor terminal terbuka agar kebun tampak utuh di sisi kanan.
- **Klik langsung Rover & penyederhanaan booth (`HabitatWorld`, `HabitatInput`, `HabitatRenderer`):** Booth `TERMINAL` terpisah dihapus dari dunia. Untuk membuka editor Python, pemain berjalan ke area Bio-Dome (`INTERACTION_RANGE = 82`) lalu **mengklik langsung** sprite Rover di dalam dunia (menggunakan `ExtendViewport(720, 450)` hit-test `isRoverHit(...)`, diblokir jika pointer berada di atas elemen HUD/overlay Scene2D) atau menekan `[E]` dekat Bio-Dome; klik langsung pada `PANEL` dalam jangkauan juga membuka inspeksi telemetri.
- **UI kapsul lembut & terminal sederhana resizable (`HabitatUi`):** Stage UI memakai `ExtendViewport(960, 600)` dengan HUD top-bar/bottom-hint berbentuk pill mengambang transparan (`24px` / 3× supersampled anti-aliased SDF rounded drawables). Terminal default terbuka lebih ringkas di kiri (`430×470`, dapat digeser dan di-**resize** bebas dari tepi/sudut dengan border hit `14px` dan grip diagonal, batas minimal `350×280`), menyembunyikan referensi API ke popover `[?] API` (`336×294`) serta otomatis melipat boks `[Log]` ketika kosong saat mode standar. Tombol `Stop` memakai warna teks krem kontras tinggi di atas kapsul amber.
- **Animasi halus berbasis presentasi (`HabitatWorld`, `HabitatRenderer`):** Gerak astronaut memakai percepatan/perlambatan deterministik sub-step (`1/120s`, `ACCEL_RATE = 18f`, `DECEL_RATE = 15f`) + jejak debu langkah EVA (`StepParticle`). Saat replay Python berjalan, `HabitatRenderer` melakukan interpolasi posisi dan rotasi haluan Rover ke snapshot `RunCoordinator.View`, menyalakan sinar pemindai panen (*harvest beam*), animasi ring spora panen (`+1 PANEN`), dan denyut halo emerald/amber/koral pada perubahan state—tanpa menyentuh aturan simulasi Java, fixture, biaya aksi, maupun protokol runtime Python.

Status: diimplementasikan & diverifikasi di build desktop LWJGL3/OpenGL per 15 November 2026 (`VERIFICATION.md` §10); snapshot eksperimen vektor disimpan di branch `backup/vector-redesign`.

## 12. Refocus Dunia ke 2× Crisp Pixel Art di Atas Sistem Outpost Baru — 15 November 2026

Sesuai permintaan pengguna untuk mengembalikan gaya visual dunia ke **Crisp Pixel Art** (*MewnBase × Pathway × `00_art_direction_mars_outpost.jpg`*) sambil mempertahankan peta `1680×1040`, `FollowCamera`, gerak EVA halus, klik langsung Rover, UI kapsul non-kotak, serta terminal ringkas *resizable*:

- **Aset Dunia 2× Crisp Pixel Art (`assets/habitat/` & `asset-manifest.json` v4):**
  - Seluruh sprite tekstur utama (*regolith* `mars_soil_0..3.png`, `floor_tile.png`, `hab_airlock.png` `288×224`, `solar_array_*`, `pump_station.png`, `water_panel.png`, `walkway_*`, `mars_crater_*`, `mars_rock_*`, `cargo_crate.png`, `partition_wall*`, dan sprite sheet 4 arah `astronaut_eva_sheet.png` `192×224` frame `48×56`) memakai aset 2× crisp pixel art dari baseline `b97eb55` dengan **`TextureFilter.Nearest`**.
  - Aset Bio-Dome dan Rover baru (`PixelAssetBaker`) dibake pada grid piksel murni + *nearest-neighbor* 2× upscale: `biodome_deck.png` / `biodome_deck_restored.png` (`600×390`, konservatori oktagonal berundak + tangki nutrien kiri + flora sudut + tangga penghubung airlock), `biodome_canopy.png` (`600×390`, rangka lengkung kaca geodesik 1px berundak), `mars_rover.png` (`72×64`, rover kuning-amber hadap Timur `+X` dengan roda berulir & scanner cyan), serta `hydro_crops.png` (`192×64`, strip 3 frame `64×64`: `RIPE`, `YOUNG`, `EMPTY`).
- **Renderer Dunia Pixel Art (`HabitatRenderer`):** Memuat seluruh aset dunia via `loadPixel(...)` (`TextureFilter.Nearest`) sementara `light_glow.png` tetap `Linear` untuk pencahayaan radial lembut ala *Pathway*. Pipa saluran industri berflensa sudut, braket sudut L piksel saat hover/dekat, bed hidroponik bermargin logam oktagonal/bevel, partikel debu EVA & spora panen persegi piksel, sinar pemindai panen piksel ganda, serta *world badge* ber-bevel tajam menampilkan status replay `RunCoordinator.View` tanpa merusak kehalusan interpolasi kamera & rover.
- **UI & Fitur Tetap Dipertahankan:** `HabitatUi` mempertahankan HUD kapsul mengambang `ExtendViewport(960, 600)`, terminal ringkas *resizable* (`min 350×280`), `[?] API` popover, auto-collapse `[Log]`, serta `FollowCamera` `ExtendViewport(720, 450)`.

Status: diverifikasi pada build desktop LWJGL3/CPython (`VERIFICATION.md` §11); penyesuaian gaya sudut UI lanjutan (bezel pixel vs kapsul saat ini) serta playtest manual tetap terbuka.

## Integrasi UI puzzle 2 — 19 November 2026

Desain pixel art/follow camera/terminal resizable 15 November dipertahankan. Tambahan: pemilih P1 Panen/P2 Loop pada terminal, P2 terkunci sampai completion P1, tujuan/batas/nomor puzzle/hasil dinamis dan petunjuk for pada [?] API. Empat petak P2 dirender dalam Bio-Dome; socket tanaman disusun ulang di dalam petak sempit, hit test mengikuti geometri yang sama. Perpindahan mengembalikan draf puzzle terkait; peta misi mempertahankan status P1 dan menampilkan ketersediaan/selesainya P2. Tidak membuka puzzle lain atau menerapkan pemulihan seluruh habitat.

## UI sensor P3 — 19 November 2026

Pemilih P3 Sensor terbuka setelah P2, draf/reference tersendiri, peta misi menampilkan status P3 dan konten P4–P9 tetap belum tersedia. Tujuan dua target pada empat petak; sprite YOUNG existing menampilkan tanaman muda yang tetap ada setelah sukses. Pesan tidak lulus menyebut pelanggaran muda secara spesifik, tanpa menyebut target belum habis ketika panen 2/2 sudah tercapai. Semua desain pixel art/follow camera/interaksi/terminal resizable dipertahankan.

## Bantuan editor Python — 19 November 2026

TextArea editor diganti subclass PythonCodeArea dengan tampilan/style/ukuran yang sama. Enter mengulang indentasi baris dan menambah empat spasi setelah colon blok atau pembuka kurung lanjutan. Enter di tengah pasangan kosong memisahkan isi dan penutup. Tab memakai spasi ke tab stop empat kolom; Tab/Shift+Tab pada seleksi bekerja per baris, tidak memindahkan fokus. Auto-pair (), [], {}, kutip serta wrap selection, skip closer, dan paired Backspace diterapkan dengan konteks string/komentar sederhana. Tab/Shift+Tab bukan formatter seluruh source; tidak ada LSP atau pelengkapan keyword/nama fungsi.

PythonEditing adalah transformasi teks tanpa libGDX; PythonCodeArea mengirim perubahan kecil melalui listener native sehingga Undo tidak dihapus oleh setText. Indentasi banyak baris mengedit whitespace saja, bukan mengetik ulang blok. Clipboard/navigation existing tetap native. Source dengan indent tab yang sudah ditempel mempertahankan indent lama ketika Enter, sedangkan Tab baru memasukkan spasi. Perubahan ini tidak mengubah runtime, puzzle, protokol, aset atau shortcut game.

## UI irigasi P4 — 19 November 2026

Pemilih P4 Irigasi terbuka setelah P3. Draf/pencapaian sesi tetap terpisah. Tujuan/hasil berubah menjadi penyiraman: petak KERING/LEMBAP memakai warna berbeda dan label teks; HUD menampilkan sisa air/nomor skenario/aksi per skenario. Hasil akhir menyebut 2/2 skenario dan total aksi/air, bukan metrik panen. Kegagalan menyebut p4-a/p4-b. Replay menampilkan skenario berurutan dengan fixture/air awal masing-masing; tidak ada pemberian pencapaian baru hanya karena skenario pertama lulus.

Panel [?] API kini dapat digulir dan menjelaskan needs_water/water khusus P4. Font, kamera, aset pixel art, editor autoindent dan layout terminal existing dipertahankan. Efek panen sebelumnya dihapus ketika berganti skenario; tidak membuat aset baru atau mengaktifkan seluruh habitat melalui preview.

## Polish presentasi — 23 November 2026

- **Petak:** kering = retakan zig-zag + bintik amber; lembap = kilau cyan + tetes; label teks tetap ada agar tidak bergantung warna. Saat kering→basah ada kilat 0,6 dtk dan percik.
- **Kegagalan:** petak belum selesai diberi bingkai koral berdenyut + siku; baris error diberi penanda `!N` di gutter selama source belum diubah.
- **Bantuan [?]:** tiga tingkat bertahap (konsep, API, kerangka sebagian) lewat tombol "Petunjuk berikutnya (n/3)"; solusi referensi tidak pernah ditampilkan (sesuai §6).
- **Sukses:** ledakan partikel di Bio-Dome, guncangan ringan, dan bintang efisiensi 1–3 pada ringkasan. Semua efek gerak mati bila Kurangi Animasi aktif.
- **Judul:** diganti 6 Desember 2026, lihat bagian "Layar judul" di bawah. Field Log `[J]` menampilkan tiga catatan puzzle aktif.
- **Audio:** klik UI, siram, panen, sukses, gagal; dapat dimatikan di Setelan ("Efek Suara"). Suara tidak mengikuti Kurangi Animasi.
- Status: usulan desain saya, belum disetujui tim; tidak mengubah mekanik atau fixture.

## Layar judul — 6 Desember 2026

Permintaan pengguna; persetujuan tim belum dicatat. Timing di `TitleSequence`, gambar di `TitleScreen`.

- **Gaya:** sama dengan trailer dan halaman itch.io: logo trailer (`assets/title/logo.png`), palet `MarsReboot-Trailer/itch/art/BRIEF.md`, pixel art berlapis. Gambar layer baru dibuat dengan Antigravity Gemini 4 Neon (High) dari [docs/mars/title-art/PROMPTS.md](docs/mars/title-art/PROMPTS.md). Sampai gambar itu ada, layar memakai cadangan: langit/gunung/bukit cutscene, airlock, astronaut, dan rover habitat.
- **Pembukaan pertama:** fade dari hitam, kamera turun dari langit ke cakrawala dengan parallax per layer, lampu outpost berkedip lalu menyala, logo terungkap kiri ke kanan dengan kursor lalu berpendar, tiga baris cerita diketik ala terminal, lalu menu **Mulai/Keluar** muncul. Enter/Spasi/Esc/klik melewati ke menu.
- **Gerak terus-menerus:** bintang berkelip, bintang jatuh tiap 7 dtk, debu melayang, parallax kecil mengikuti mouse, rover bergoyang dengan lampu antena berkedip, glow outpost. Kurangi Animasi mematikan turun kamera, kedip lampu, sapuan logo, bintang jatuh, debu, dan parallax; fade dan ketikan tetap.
- **Menu:** Atas/Bawah/W/S/Tab memilih, Enter/Spasi/klik memilih, hover mouse ikut memilih. **Mulai** fade ke Home. **Keluar** dan Esc membuka konfirmasi di layar (Batal/Keluar); Keluar fade lalu menutup game.
- **Kembali dari game:** layar judul langsung ke menu dengan fade singkat, tanpa cerita.

## Cutscene pembuka — 30 November 2026

- **Alur:** Title → Home → cutscene (otomatis sekali per akun; tamu memakai satu penanda per perangkat; akun yang sudah punya skor di server dianggap sudah menonton) → Habitat. Tombol **Putar ulang cerita** di Home memutar cutscene lalu kembali ke Home. Posisi ini dan subtitle + blip adalah permintaan pengguna; persetujuan tim belum dicatat. Aturan inspeksi singkat (bukan cutscene panjang) tetap berlaku.
- **Isi:** 8 shot, 80 detik, tentang astronaut yang tertinggal saat evakuasi badai. "Sol 31" dan "Pos riset Mars" masih placeholder.
- **Visual:** sprite 2D diletakkan sebagai decal pada beberapa kedalaman di depan `PerspectiveCamera`, sehingga gerak kamera menghasilkan parallax. Posisi ditulis dalam satuan layar 960×600. Window yang terlalu lebar atau sempit mendapat bar hitam.
- **Kontrol:** Spasi/Enter/klik menampilkan seluruh teks, lalu lanjut ke shot berikutnya. Esc atau **Lewati** mengakhiri cutscene. Kurangi Animasi menghilangkan guncangan, kilat, dan gerak kamera; fade, gerak sprite (misalnya roket), dan debu yang lebih sedikit dan lambat tetap ada.
- **Mengubah adegan:** edit `assets/cutscene/intro.json`, lalu jalankan `:core:cutsceneTest`. Jika varian potret tersedia, daftarkan sprite `portraits_talk` dan `portraits_blink` dengan grid 4×2 yang sama.
- **Kode:** paket `com.marsreboot.cutscene`. Setiap jenis `CutsceneCue` mengisi `CutsceneFrame` atau memicu audio sendiri (polimorfisme). `CutsceneTimeline` tidak memakai OpenGL.

## Percakapan puzzle P1–P5 — 30 November 2026

- **Bentuk:** dialog gaya visual novel di atas Habitat yang digelapkan. Astronaut di kiri, rover di kanan, dan tokoh yang bicara lebih terang. Tokoh dan waktu munculnya adalah permintaan pengguna; persetujuan tim belum dicatat.
- **Pembuka:** muncul sekali per puzzle saat terminal terbuka, berisi cerita singkat, tujuan, batas, dan konsep Python. **Penutup:** muncul 1,5 detik setelah sukses pertama. Kalau pemain langsung pindah puzzle, penutup lama tampil sebelum pembuka baru. Riwayatnya berlaku per sesi Habitat, sama seperti progres puzzle.
- **Kontrol:** Spasi/Enter/klik menampilkan seluruh teks, lalu lanjut. Esc/**Lewati** mengakhiri percakapan aktif; percakapan berikutnya dalam antrean tetap tampil. Tombol **Cerita** di dock bawah mode kode memutar ulang; penutup hanya ikut jika puzzle sudah selesai. Input game dan editor terkunci selama dialog, draf kode tidak berubah, dan konfirmasi keluar tetap tampil paling depan.
- **Mengubah naskah:** edit `assets/dialogue/puzzles.json`, lalu jalankan `:core:dialogueTest`. `{actions}`, `{targets}`, `{scenarios}`, dan `{water}` diisi dari aturan puzzle. Jangan menulis solusi lengkap.

## Perbaikan UI/renderer dan tampilan B1 — 30 November 2026

- **Peta Misi `[M]` scrollable:** isi `missionMapWindow` dibungkus `ScrollPane` (`missionMapScroll`), ukuran jendela menyesuaikan viewport, dan tombol `Tutup [Esc]` (`closeMissionMap`) berada di luar guliran sehingga selalu terlihat pada 1280×720, 900×600, dan 640×480.
- **Permintaan backend non-blocking:** `HabitatUi` dan `HomeScreen` menjalankan panggilan akun/skor/papan skor melalui satu worker daemon berurutan dan menerapkan hasil di thread render (mengabaikan hasil setelah layar ditutup atau tab diganti); `ScoreBackendClient` mengamankan `username` (`volatile`) dan lock permintaan CSRF/JSON tanpa memblokir `isLoggedIn()`/`getUsername()`.
- **Renderer multi-baris B1 & perbaikan P2/P3:** `HabitatRenderer` kini menggunakan jumlah kolom/baris puzzle untuk sinar panen (memperbaiki target sinar 4 kolom di P2/P3) dan map timer FX per posisi `(x,y)`. Khusus B1 (`7×5`), petak terhalang tidak digambar, 14 petak akar disambungkan saluran akar dengan ukuran petak/rover lebih ringkas di dalam area kebun `360×200`, dan tampilan P1–P5 tidak diubah. `HabitatWorld.hydroCellBox`/`roverBayBox`/`isRoverHit` mendukung parameter baris agar klik rover cocok dengan gambar.
- **Tab, label, dan dialog B1:** kode UI/Home/skor memakai `PuzzleDefinition.code()` (`P1`..`P5`, `B1`), keenam tab muat pada lebar minimum jendela Misi (`270f`), header Catatan Lapangan B1 tidak memakai `PUZZLE n / 9`, batas panggilan API dibedakan dari batas aksi di jendela Output, dan naskah `B1` ditambahkan ke `assets/dialogue/puzzles.json`.
- **Gambar:** astronaut memakai `cutscene/portraits.png`. Rover memakai `habitat/mars_rover.png` selama `cutscene/rover_portraits.png` (2×2: normal, happy, confused, alert) belum ada. Varian `_talk` dan `_blink` dipakai otomatis jika filenya tersedia.
- **Kode:** paket `com.marsreboot.dialogue`. `PuzzleStory` hanya membaca puzzle aktif dan status, tidak mengubah progres. `DialoguePlayer` tidak memakai OpenGL. Jika dialog gagal dimuat, puzzle tetap bisa dimainkan.

## Jendela Kode, Misi, Output dan zoom — 30 November 2026

Bagian ini menggantikan keterangan lama tentang terminal tunggal, panel [?] API, toggle Log, badge mode, dan kamera 720×450. Pilihan di bawah berasal dari pengguna; review kelompok belum dicatat. *The Farmer Was Replaced* hanya menjadi referensi cara kerja jendela, bukan sumber warna, ikon, atau aset.

- **Jendela:** Kode (Run/Stop/Reset, `p1.py`–`p5.py` sebagai label, editor), Misi (tab P1–P5, tujuan, batas, fungsi, petunjuk), dan Output (hasil, `print`, error, ringkasan). Ketiganya bisa digeser, diubah ukurannya, dan diminimalkan. Tombol tutup pada Kode kembali ke habitat; Misi dan Output dibuka lagi dari dock bawah. Output terbuka satu kali per Run. Tata letak bertahan selama layar habitat terbuka, tidak lintas restart. Saat ukuran layar berubah, jendela mempertahankan jarak dari sisi kiri/kanan dan atas selama ruangnya cukup.
- **Gaya:** rangka logam gelap bersudut pixel, isi navy, aksen karat, dan ikon 8×8 buatan sendiri dari `Pixmap`. Rangka pixel juga dipakai jendela habitat lain; pill HUD tetap membulat. Tidak ada aset PNG baru.
- **Editor:** warna keyword, fungsi robot, builtin, angka, string, dan komentar. Nomor dan sorotan memakai baris sumber walaupun baris terlipat. Ini pewarnaan sederhana, bukan parser Python.
- **Sorotan replay:** baris pemanggil aksi dan sensor. Sorotan hilang bila teks berbeda dari kode yang dijalankan. Baris tanpa panggilan rover tidak disorot; ini bukan debugger langsung.
- **Kamera:** view dasar 960×600. Scroll zoom ke kursor dari 0,5× sampai batas peta menurut rasio layar. Tahan klik kanan menggeser peta saat menjelajah dan mode kode. WASD kembali mengikuti astronaut tanpa mengubah zoom; ganti mode menghapus geseran dan mempertahankan zoom. Scroll di atas jendela hanya untuk jendela itu. Overlay memblokir kontrol peta. Zoom langsung berubah saat Kurangi Animasi aktif.
- **Status:** label "SELESAI" dan bingkai hijau hanya mengikuti percobaan yang tampil. Progres yang pernah lulus tetap tersimpan dan ditandai `LULUS`; pipa pulih tetap menyala. Panel telemetri mengikuti puzzle aktif. Kode awal P1 hanya berisi contoh sebagian.
- **Belum dikerjakan:** autocomplete, ukuran teks, banyak file kode, animasi jendela, dan perbaikan visual Bio-Dome. Ide Bio-Dome (usulan): lantai dan bed tanam, gerak tanaman, aliran air, lampu bertahap, lalu pantulan kaca.

## Lompatan astronaut dengan gravitasi Mars — 30 November 2026

Lompatan diminta pengguna; angka selain gravitasi Mars adalah pilihan implementasi dan belum direview kelompok.

- **Fisika:** gravitasi 3,71 m/s², kecepatan awal 2,7 m/s, dan skala 24 unit dunia per meter. Puncaknya sekitar 0,98 m (23,6 unit) dan durasinya sekitar 1,46 detik. Dengan kecepatan awal yang sama di Bumi (9,81 m/s²), hasilnya sekitar 0,37 m dan 0,55 detik.
- **Kontrol:** Spasi hanya saat menjelajah dan tanpa overlay. Menahan tombol tidak mengulang lompatan, dan tidak ada lompatan kedua di udara. Tekanan dalam 0,12 detik sebelum mendarat dipakai satu kali. Di editor, Spasi tetap mengetik.
- **Gerak:** kecepatan mendatar terbawa di udara dan kemampuan berbelok dibatasi. Ketinggian hanya visual: posisi x/y dan collision tetap di tanah, jadi lompatan tidak menembus bangunan. Emote dibatalkan saat melompat dan tidak bisa dimulai di udara. Membuka panel di udara tetap membuat astronaut mendarat.
- **Tampilan:** badan terangkat, sedangkan bayangan pixel tetap di tanah. Saat melompat dan mendarat ada suara langkah, debu, dan efek menekuk. Kamera tidak mengikuti ketinggian. Kurangi Animasi mematikan debu dan efek menekuk tanpa mengubah fisika. Tidak ada aset baru.

## Tab puzzle dua baris dan bonus B2–B4 — 6 Desember 2026

- **Tab Misi:** tab puzzle dibuat lewat loop `PuzzleDefinition.values()`. Baris 1 berisi P1–P5, baris 2 berisi bonus B1–B4. Nama aktor tetap `selectPuzzle<kode>`. Sembilan tab muat di lebar minimum jendela Misi `270f`; dibuktikan `puzzleDesktopTest` untuk B1–B4.
- **Peta Misi:** label bonus dibuat generik dari data puzzle: "SELESAI (n SKENARIO)", "TERSEDIA — peta WxH, n skenario.", dan "TERKUNCI — selesaikan <prasyarat>." Tidak ada lagi field UI khusus B1.
- **Papan skor Home:** tab juga dua baris, bonus di baris kedua.
- **Peta B2–B4:** memakai renderer petak 7×5 B1; petak terhalang tidak digambar sehingga lorong (B2), cabang buntu (B3), dan cabang atas-bawah (B4) terlihat langsung. Tidak ada aset baru; aset bonus dari Antigravity masih opsional.
- **Badge Bio-Dome:** label dunia memakai `code()` ("BIO-DOME B2 (0/3 target)"); sebelumnya puzzle bonus tampil "BIO-DOME P0".

## Ingat akun di Home — 6 Desember 2026

- Nama dan sandi login sukses terakhir terisi otomatis saat Home dibuka, jadi pemain cukup menekan **Masuk**. Sandi tetap tampil sebagai `*`.
- **Keluar akun** menghapus sandi yang tersimpan; nama tetap terisi. Menutup game atau tombol Keluar ke judul tidak menghapusnya.
- Batas: sandi disimpan di folder pengguna dalam Base64 (bukan enkripsi). Di komputer bersama, pemain sebaiknya menekan Keluar akun sebelum pergi.
## Bar "Kapal penyelamat" dan cutscene penutup — 6 Desember 2026

- **Bar HUD:** pill kedua di bawah statistik puzzle kiri atas (`rescueLabel` + `RescueBar`). Teks `KAPAL PENYELAMAT • n/total`; total = semua `PuzzleDefinition` (utama + bonus), jadi P6–P9 otomatis ikut. Isi cyan bergerak halus (~0,6 dtk) saat satu puzzle baru selesai dan label sementara berbunyi `+1  SINYAL KAPAL MENGUAT` berwarna emerald selama 2,5 dtk. Progres yang dipulihkan dari simpanan atau server langsung melompat tanpa animasi; reduced motion juga melompat. Saat penuh: emerald, `KAPAL PENYELAMAT • SIAP MENJEMPUT`.
- **Pemicu penutup:** setelah semua puzzle selesai dan habitat tenang 2 dtk (tidak ada Run/replay, dialog, atau konfirmasi keluar), sehingga dialog "after" puzzle terakhir tampil lebih dulu. Hanya untuk akun/tamu yang belum menonton penutup (`endingSeen` di Preferences, pola sama dengan `introSeen`).
- **Cutscene `assets/cutscene/ending.json`** (6 shot, ~79 dtk, dapat dilewati [Esc]): `restored` habitat pulih saat fajar, `signal` terminal "Penjemputan : TIBA", `descent` roket kru yang sama mendarat, `reunion` astronaut dan rover menyambut, `liftoff` roket naik sementara habitat tetap menyala, `credits` kredit lalu "Terima kasih sudah bermain". Setelah selesai pemain kembali ke habitat untuk main ulang.
- **Home:** tombol `Putar ulang penutup` aktif setelah penutup pernah ditonton; sebelum itu tertulis `Penutup: selesaikan semua puzzle`.
- **Naskah:** draf Antigravity (`docs/mars/ending/agy/ending_draft.md`), waktu tampil subtitle disesuaikan agar lulus aturan baca `cutsceneTest`. Kredit memakai "Tim mars_reboot.py" karena nama anggota belum ditetapkan.

## Puzzle utama P6–P9 — 6 Desember 2026

- **Tab Misi dan papan skor:** sekarang tiga baris: P1–P5, P6–P9, dan bonus B1–B4.
- **Ubin baru di renderer:**
  - Petak tanam yang belum ditanam bertag TANAM; setelah ditanam muncul bibit hijau zamrud.
  - Target aktivasi berupa cincin katup koral, dengan tag KATUP (P7), PINTU (P8), atau POMPA (P9).
- **Lencana selesai:** PENANAMAN BIO-DOME SELESAI, KATUP PIPA AKTIF, PINTU LORONG TERBUKA, POMPA UTAMA MENYALA.
- **Statistik HUD:** menampilkan Tanam atau Aktif sesuai puzzle. Ringkasan multi-skenario menjadi "N aksi • 3 skenario".

## Ukuran font terminal (6 Des 2026)

Teks editor kode, nomor baris, jendela Misi, dan jendela Output memakai satu ukuran yang bisa diatur pemain: 50–160% (langkah 10%, awal 100%). Cara: Ctrl + roda mouse di atas jendela terminal, Ctrl + `+` / `-` / `0` saat editor fokus, atau tombol A- / A+ / Reset di Pengaturan. Pilihan disimpan di pengaturan lokal (`codeFontPercent`). Interpretasi: "scroll" diartikan sebagai Ctrl+roda; roda biasa tetap menggulir.
