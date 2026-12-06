# Review Soal Puzzle Bonus B2–B4 (Status: Usulan)

- Reviewer: Antigravity
- Tanggal: 6 Desember 2026
- Acuan: `RULES.md` §15–§16 (perancangan oleh Claude)
- Catatan verifikasi: Seluruh angka aksi, indeks petak, dan celah di bawah ini diperoleh dari **penelusuran manual peta langkah demi langkah** (belum ada kode/test yang dijalankan). Semua rekomendasi perubahan bersifat **usulan**.

## Ringkasan Verifikasi Hitungan §16 & Temuan Utama

| Puzzle | Materi | Indeks Petak Kering | Hitungan Aksi Acuan §16 | Batas Aksi | Temuan Celah Kritis | Kesulitan Pemula |
| --- | --- | --- | --- | --- | --- | --- |
| **B2** | `list` + `for` | Benar (`[2,21,13]`, `[10,32,5]`, `[15,34,20]`) | **Benar** (21 gerak + 3 siram = 24/skenario, 72 total) | 34 | 7 `for` terpisah / `def` ala B1 lulus (24 aksi) tanpa `list`; `while` lulus (31 aksi); acuan pakai *list of tuples* + *nested `for`* yang agak loncat untuk pemula. | 2 / 5 |
| **B3** | `while` | Benar (`[21,16,13]`, `[28,18,3]`, `[7,25,5]`) | **Benar** (14N + 14S + 6E + 3 siram = 37/skenario, 111 total); hardcode 29 (atau 28 jika berhenti di `(6,1)`) | 52 | Dinding identik di semua skenario membuat hardcode `for` `[4,2,3,1]` **lebih hemat 8–9 aksi** daripada `while` (28–29 vs 37). | 3 / 5 |
| **B4** | `def` + `return` | Benar (`[29,3,12]`, `[8,24,33]`, `[22,10,5]`) | **Benar** (26 cabang + 5E + 3 siram = 34/skenario, 102 total) | 48 | **Klaim §16 soal "`while` saja gagal" hanya berlaku untuk `while` pulang yang naif.** Ada 4 celah tanpa `return`: hardcode (26–28), `while`+`get_pos()` (32–34), `while` murni sapu+uji dinding timur (35), dan 1 `def` variabel lokal (34). | 4 / 5 |

---

## B2 — Jalur Patroli (`list` + `for`)

### 1. Evaluasi Materi & Usulan Perubahan Peta
- **Apakah `list` + `for` benar-benar terlatih?** **Sebagian.** Peta lorong tunggal 22 petak yang berkelok 7 segmen cocok untuk menyusuri data rute secara berurutan, tetapi ada dua catatan pedagogis:
  1. **Loncatan konsep pada solusi acuan:** Solusi acuan `rute = [("east", 3), ("north", 2), ...]` menggabungkan **list**, **tuple**, **tuple unpacking**, dan **nested `for`** sekaligus. Untuk pemula yang baru masuk materi `list` + `for` setelah B1, pola `list` datar berisi string arah (`rute = ["east", "east", "east", "north", ...]`) dengan satu `for arah in rute:` jauh lebih rendah friksinya, sementara *list of tuples* lebih tepat diposisikan sebagai alternatif rapi/lanjutan.
  2. **Motivasi memakai `list` masih lemah dibanding `def` dari B1:** Karena hanya ada 7 segmen lurus, pemain yang baru lulus B1 cenderung menulis `def jalan(arah, n):` lalu memanggilnya 7 kali (24 aksi, bersih, tanpa `list`).
- **Usulan perubahan (opsional):**
  - *Opsi A (pertahankan peta saat ini — paling aman):* Pertahankan peta 22 petak karena visualnya bersih dan bebas cabang. Sesuaikan hint agar menerima baik `list` datar 21 arah maupun `list` pasangan `(arah, langkah)`.
  - *Opsi B (perkuat motivasi `list`):* Ubah lorong menjadi jalur zig-zag dengan 11–13 belokan pendek (panjang 1–2 petak per belokan) sehingga menulis `for _ in range(...)` berulang terasa melelahkan dan menaruh urutan arah di `list` menjadi pilihan paling alami.

### 2. Penelusuran Peta, Hitungan Aksi & Celah Solusi
- **Penelusuran peta (22 petak dapat dilalui, mulai `(0,0)`):**
  - `east 3`: `(1,0)`, `(2,0)[2]`, `(3,0)` → 3 gerak
  - `north 2`: `(3,1)[10]`, `(3,2)` → 2 gerak (total 5)
  - `west 3`: `(2,2)`, `(1,2)[15]`, `(0,2)` → 3 gerak (total 8)
  - `north 2`: `(0,3)[21]`, `(0,4)` → 2 gerak (total 10)
  - `east 6`: `(1,4)`, `(2,4)`, `(3,4)`, `(4,4)[32]`, `(5,4)`, `(6,4)[34]` → 6 gerak (total 16)
  - `south 4`: `(6,3)`, `(6,2)[20]`, `(6,1)[13]`, `(6,0)` → 4 gerak (total 20)
  - `west 1`: `(5,0)[5]` → 1 gerak (total 21)
- **Verifikasi hitungan §16:** **Benar.** 21 gerak + 3 siram = **24 aksi/skenario** (72 total). Semua 9 petak kering berada di atas jalur, saling lepas antar-skenario, dan petak terakhir `(5,0)` kering pada `b2-b` sehingga seluruh 21 langkah wajib ditempuh.
- **Celah solusi hafalan/alternatif:**
  - *Hafalan koordinat siram tanpa `needs_water()`*: **Gagal.** Total ada 9 petak kering berbeda di 3 skenario sementara air hanya 3 unit/skenario.
  - *Bypass `list` (7 blok `for _ in range(n)` terpisah, 7 panggilan `def jalan(arah, n)`, atau 21 baris `move()` copy-paste)*: **Lulus dengan 24 aksi** (setara acuan). Ini wajar selama konsep tidak dicek otomatis, tetapi perlu disadari.
  - *Bypass `list` memakai 7 `while move(...)`*: **Lulus dengan 31 aksi** (21 gerak + 7 tabrak dinding + 3 siram ≤ 34). Jika pemain sudah mengenal `while`, mereka tidak perlu menghitung panjang segmen sama sekali.

### 3. Tingkat Kesulitan & Batas Aksi
- **Tingkat kesulitan pemula:** **2 / 5** (setara atau sedikit di bawah B1 karena tidak ada percabangan/kembali).
- **Batas aksi (`34`):** **Masuk akal, dengan catatan.** Margin +10 aksi dari optimal (24) cukup lega jika pemain salah hitung panjang beberapa segmen (+1 aksi per tabrakan) hingga 7 kali (31 aksi). Namun batas 34 juga meloloskan solusi `while` (31 aksi). **Usulan:** pertahankan `34` bila ingin ramah terhadap salah hitung pemula, atau turunkan ke **`30`** bila ingin mendorong hitungan langkah yang akurat sekaligus menutup celah 7 `while` (31 aksi).

### 4. Usulan Teks Instruksi Singkat (≤ 160 karakter)
> Susuri seluruh lorong patroli dari (0,0) ke (5,0) dan siram 3 petak kering di tiap skenario. Simpan urutan arah di list lalu jalankan dengan for.
*(145 karakter)*

### 5. Tiga Hint Bertahap
1. **Konsep:** Lorong ini hanya punya satu jalur tanpa cabang. Daripada menulis perintah gerak berulang-ulang, simpan urutan arahnya di dalam sebuah `list`, lalu jalankan berurutan memakai perulangan `for`.
2. **API:** Setiap langkah yang berhasil memakai `move(arah)` membutuhkan 1 aksi. Panggil `needs_water()` (gratis) di setiap petak baru; jika `True`, panggil `water()`.
3. **Kerangka (tanpa jawaban penuh):**
   ```python
   # Opsi 1 (list datar): isi urutan semua langkah, mis. ["east", "east", ...]
   rute = ["east", "..."]
   for arah in rute:
       move(arah)
       if needs_water():
           water()

   # Opsi 2 (lebih ringkas): pasangan (arah, jumlah_langkah)
   # rute = [("east", 3), ("north", 2), ...]
   # for arah, langkah in rute:
   #     for _ in range(langkah): ...
   ```

---

## B3 — Sampai Mentok (`while`)

### 1. Evaluasi Materi & Usulan Perubahan Peta
- **Apakah `while` benar-benar terlatih?** **Belum kuat jika dinding identik di semua skenario.** Alasan utama memakai `while` dibanding `for` adalah ketika jumlah iterasi **tidak diketahui sebelumnya**. Karena semua 3 skenario memakai dinding yang sama (panjang cabang selalu `4, 2, 3, 1`), pemain yang baru lulus B2 justru lebih mudah dan lebih hemat aksi bila memakai `for tinggi in [4, 2, 3, 1]:` (28–29 aksi vs 37 aksi memakai `while`). Secara skor efisiensi, `while` malah "dihukum" +8 aksi akibat 8 kali menabrak dinding.
- **Usulan perubahan peta/skenario:**
  - *Usulan utama (jika engine `IrrigationPuzzleConfig` bisa mendukung dinding per skenario):* Variasikan panjang keempat cabang antar-skenario, misalnya `b3-a`: `[4, 2, 3, 1]`, `b3-b`: `[2, 4, 1, 3]`, `b3-c`: `[3, 1, 4, 2]` (jumlah panjang cabang tiap skenario tetap 10 sehingga aksi acuan tetap 37!). Dengan variasi ini, hardcode `[4, 2, 3, 1]` pasti gagal dan `while` menjadi satu-satunya pendekatan yang alami.
  - *Fallback (jika dinding wajib sama di semua skenario sesuai §16):* Pertahankan peta saat ini karena desain petak keringnya sudah bagus (mencakup ujung cabang dan lorong bawah `y=0`), tetapi nyatakan eksplisit pada dokumen bahwa hardcode `for` adalah celah yang diterima.

### 2. Penelusuran Peta, Hitungan Aksi & Celah Solusi
- **Penelusuran peta (17 petak dapat dilalui, mulai `(0,0)`):**
  - Lorong bawah `y=0`: `(0,0)..(6,0)` (termasuk kering `(3,0)[3]` di `b3-b` dan `(5,0)[5]` di `b3-c`).
  - Cabang `x=0` (panjang 4): `(0,1)[7]`, `(0,2)`, `(0,3)[21]`, `(0,4)[28]`.
  - Cabang `x=2` (panjang 2): `(2,1)`, `(2,2)[16]`.
  - Cabang `x=4` (panjang 3): `(4,1)`, `(4,2)[18]`, `(4,3)[25]`.
  - Cabang `x=6` (panjang 1): `(6,1)[13]`.
- **Verifikasi hitungan §16:** **Benar.**
  - Acuan lompat 2 timur antar-cabang:
    - Naik (`while move("north")`): `(4+1)+(2+1)+(3+1)+(1+1) = 14` aksi.
    - Turun (`while move("south")`): `(4+1)+(2+1)+(3+1)+(1+1) = 14` aksi.
    - Timur: `2 + 2 + 2 = 6` aksi (atau `8` jika perulangan 4 kali ikut mencoba 2 `east` gagal di `x=6` → 39 aksi).
    - Siram: `3` aksi.
    - Total acuan: `14 + 14 + 6 + 3 =` **37 aksi/skenario** (111 total).
  - Variasi `while` menyapu **setiap** kolom `x=0..6` (tanpa hardcode jarak 2 kolom, termasuk cek naik/turun di `x=1,3,5`): `34` aksi naik/turun + `6–7` aksi timur + `3` siram = **43–44 aksi/skenario** (lulus ≤ 52).
- **Celah solusi hafalan/alternatif:**
  - *Hafalan koordinat siram tanpa `needs_water()`*: **Gagal** (9 petak kering berbeda, air 3 unit).
  - *Hardcode panjang cabang `[4, 2, 3, 1]` dengan `for` (tanpa `while`)*: **Lulus dengan 29 aksi** jika pulang dari `(6,1)` ke `(6,0)` (`10N + 10S + 6E + 3 siram`), atau **28 aksi** jika berhenti di `(6,1)` (karena tidak perlu turun lagi di cabang terakhir). Catatan minor: §16 menulis 29; minimum teoritisnya 28.
  - *Catatan positif skenario:* Peletakan `(3,0)` dan `(5,0)` di lorong bawah serta ujung cabang `(0,4)`, `(2,2)`, `(4,3)`, `(6,1)` memastikan seluruh 4 cabang sampai ujung dan lorong bawah wajib diperiksa.

### 3. Tingkat Kesulitan & Batas Aksi
- **Tingkat kesulitan pemula:** **3 / 5** (memahami nilai balik `True/False` dari `move()` sebagai syarat `while`, sekaligus ingat menyiram di lorong bawah).
- **Batas aksi (`52`):** **Masuk akal.** Acuan butuh 37 aksi (39 jika ada 2 `east` berlebih di ujung), sedangkan solusi `while` paling umum yang menyapu setiap kolom `x=0..6` butuh 43–44 aksi. Batas 52 memberi ruang aman +8 aksi di atas solusi sapu-semua-kolom tanpa terasa terlalu sempit.

### 4. Usulan Teks Instruksi Singkat (≤ 160 karakter)
> Periksa semua cabang buntu dan lorong bawah di tiap skenario, lalu siram 3 petak kering. Pakai while move(...) untuk maju sampai mentok lalu mundur.
*(148 karakter)*

### 5. Tiga Hint Bertahap
1. **Konsep:** Gunakan perulangan `while` untuk terus melangkah selama jalan di depan masih terbuka, sehingga kamu tidak perlu menghitung panjang tiap cabang satu per satu.
2. **API:** `move("north")` mengembalikan `True` saat berhasil berpindah dan `False` saat mentok dinding. Selama `while move("north"):` berjalan, cek `needs_water()` di tiap petak. Lakukan hal serupa ke `"south"` untuk kembali ke lorong bawah, dan cek juga `needs_water()` saat melangkah ke `"east"`.
3. **Kerangka (tanpa jawaban penuh):**
   ```python
   def cek_cabang():
       while move("north"):
           if needs_water():
               water()
       while move("south"):
           pass

   # Panggil cek_cabang() lalu geser ke timur sampai ujung lorong bawah
   # (jangan lupa cek needs_water() saat bergerak ke timur!)
   ```

---

## B4 — Hitung Langkah (`def` + parameter + `return`)

### 1. Evaluasi Materi & Usulan Perubahan Peta
- **Apakah `def` + parameter + `return` benar-benar terlatih?** **Cukup baik secara konseptual, tetapi ada celah besar secara teknis pada peta saat ini.**
  - Positif: Menempatkan cabang di utara dan selatan dari lorong tengah `y=2` memang membuat `while move("south")` **naif** untuk pulang ke tengah kebablasan ke cabang seberang. Selain itu, petak kering tengah-cabang (`(1,3)`, `(3,1)`, `(5,1)`) memaksa pengecekan di tiap langkah, bukan cuma di ujung.
  - Masalah: Karena lorong utama selalu lurus di `y=2` dan `get_pos()` gratis, ada beberapa solusi tanpa `return` (bahkan tanpa `def`) yang sama cepat atau lebih cepat dari solusi acuan (rincian di bagian 2). Selain itu, bahkan jika pemain menghitung langkah `n`, menaruh `while` + `for _ in range(n)` di dalam **satu** fungsi `def cek_cabang(arah, balik):` memakai variabel lokal `n` sudah cukup tanpa `return`.
- **Usulan perubahan peta/skenario:**
  - *Usulan 1 (prioritas tinggi jika engine mendukung):* Variasikan panjang cabang utara/selatan antar-skenario (sama seperti B3) agar hardcode 26 aksi tidak bisa lulus.
  - *Usulan 2 (memperlemah celah `get_pos()[1] == 2` dan uji dinding timur):* Buat lorong utama **berundak** (bukan satu garis konstan `y=2`, misalnya segmen di `y=2` lalu naik/turun ke `y=3` atau `y=1` bila ukuran grid mendukung) — meski pada grid 7×5 ruang vertikal untuk cabang atas+bawah terbatas di `y=2`. Jika grid tetap 7×5, peta saat ini sudah paling optimal secara tata letak, asalkan klaim di §16 dikoreksi (lihat bagian 2).
  - *Koreksi catatan §16:* Kalimat *"Hanya `while` untuk pulang membuat rover kebablasan ke cabang seberang dan gagal"* perlu dipersempit menjadi *"Memakai `while` secara naif untuk pulang dari cabang utara ke lorong tengah membuat rover kebablasan ke cabang selatan"*, karena solusi `while` murni dengan sapu utara→selatan lalu probe dinding timur ternyata lulus dalam 35 aksi.

### 2. Penelusuran Peta, Hitungan Aksi & Celah Solusi
- **Penelusuran peta (16 petak dapat dilalui, mulai `(0,2)`, kolom `x=6` terhalang):**
  - Lorong tengah `y=2`: `(0,2)..(5,2)` (tidak ada petak kering di sini pada ketiga skenario).
  - `x=1`: utara 2 `(1,3)[22], (1,4)[29]`; selatan 1 `(1,1)[8]`.
  - `x=3`: utara 1 `(3,3)[24]`; selatan 2 `(3,1)[10], (3,0)[3]`.
  - `x=5`: utara 2 `(5,3), (5,4)[33]`; selatan 2 `(5,1)[12], (5,0)[5]`.
  - Seluruh 6 ujung cabang wajib dicapai di minimal satu skenario, dan 3 petak tengah cabang (`(1,3)`, `(3,1)`, `(5,1)`) mencegah solusi "hanya cek di ujung".
- **Verifikasi hitungan §16:** **Benar.**
  - `x=1`: utara `(2+1)+2 = 5`, selatan `(1+1)+1 = 3` → 8 aksi.
  - `x=3`: utara `(1+1)+1 = 3`, selatan `(2+1)+2 = 5` → 8 aksi.
  - `x=5`: utara `(2+1)+2 = 5`, selatan `(2+1)+2 = 5` → 10 aksi.
  - Total cabang: `8 + 8 + 10 = 26` aksi.
  - Timur: `1 + 2 + 2 = 5` aksi (`(0,2)->(1,2)->(3,2)->(5,2)`).
  - Siram: `3` aksi.
  - Total acuan: `26 + 5 + 3 =` **34 aksi/skenario** (102 total).
  - Jika pemain menjalankan `ke_ujung` + `kembali` di semua kolom `x=0..5` (termasuk `x=0,2,4` yang kosong): `34 + 6 = 40` aksi (41 jika ada 1 `east` gagal di akhir) ≤ 48.
- **Empat celah solusi yang lulus semua skenario tanpa `return`:**
  1. **Hardcode panjang cabang tanpa `while`/`def`/`return` (26–28 aksi):**
     - `E1` (1) → `x=1`: `N2, S3, N1` (6) → `E2` (2) → `x=3`: `N1, S3, N2` (6) → `E2` (2) → `x=5`: `N2, S4` (6, berhenti di `(5,0)`) + 3 siram = **26 aksi** (28 jika pulang ke `(5,2)`). Lebih hemat 6–8 aksi dari acuan!
  2. **Sapu `while` + `get_pos()` tanpa `def`/`return` (32–34 aksi):**
     - Di tiap kolom `x=1,3,5`: `while move("north")` sampai ujung utara, lalu `while move("south")` menembus `y=2` sampai ujung selatan, lalu `while get_pos()[1] < 2: move("north")` untuk tepat berhenti di `y=2`.
     - Hitungan: utara `(3+2+3=8)` + selatan `(4+4+5=13)` + balik `y=2` `(1+2+2=5)` + timur `5` + siram `3` = **34 aksi** (atau **32 aksi** jika tidak balik di `x=5`).
  3. **`while` murni tanpa `def`, `return`, maupun `get_pos()` (35 aksi):**
     - Sama seperti celah #2, tetapi setelah mentok di ujung selatan `x=1` dan `x=3`, cari pintu lorong tengah dengan `while not move("east"): move("north")`, lalu tambah 1 `move("east")` untuk tiba di kolom cabang berikutnya; di `x=5` cukup berhenti di `(5,0)`.
     - Hitungan: `E1` (1) + `x=1` `(3N + 4S + E_gagal + N + E_ok + E_ok = 11)` + `x=3` `(2N + 4S + E_gagal + N + E_gagal + N + E_ok + E_ok = 12)` + `x=5` `(3N + 5S = 8)` + siram `3` = **35 aksi ≤ 48**!
  4. **Satu fungsi `def cek_cabang(arah, balik):` dengan variabel lokal `n` tanpa `return` (34 aksi):**
     - Menghitung `n` di dalam `while` lalu langsung menjalankan `for _ in range(n): move(balik)` dalam fungsi yang sama. Tetap melatih `def` + parameter, hanya belum memakai `return`.

### 3. Tingkat Kesulitan & Batas Aksi
- **Tingkat kesulitan pemula:** **4 / 5** (menggabungkan `while`, `def` berparameter, `return`, dan pemanggilan dua fungsi yang saling terhubung; risiko bug *off-by-one* pada hitungan `n` jika menghitung gerak gagal).
- **Batas aksi (`48`):** **Masuk akal.** Acuan memakai 34 aksi, dan versi sapu setiap kolom `x=0..5` memakai 40–41 aksi. Batas 48 memberi ruang untuk 1–2 kesalahan kecil tanpa terlalu longgar.

### 4. Usulan Teks Instruksi Singkat (≤ 160 karakter)
> Periksa semua cabang atas dan bawah dari lorong tengah, lalu siram 3 petak kering. Buat fungsi def yang mengembalikan jumlah langkah dengan return.
*(147 karakter)*

### 5. Tiga Hint Bertahap
1. **Konsep:** Karena cabang memanjang ke atas dan ke bawah dari lorong tengah, memakai `while` untuk mundur akan membuat rover bablas ke cabang seberang. Hitung berapa langkah yang berhasil ditempuh saat maju, kembalikan angka itu dengan `return`, lalu mundur tepat sebanyak angka tersebut.
2. **API:** Di dalam `while move(arah):`, naikkan penghitung `langkah += 1` hanya saat `move(arah)` bernilai `True` (gerak gagal saat mentok tidak dihitung), dan cek `needs_water()` di tiap petak. Gunakan nilai `return langkah` sebagai argumen untuk fungsi mundur memakai `for _ in range(n):`.
3. **Kerangka (tanpa jawaban penuh):**
   ```python
   def ke_ujung(arah):
       langkah = 0
       while move(arah):
           langkah += 1
           if needs_water():
               water()
       return langkah

   def kembali(arah, n):
       for _ in range(n):
           move(arah)

   # Contoh untuk satu cabang:
   # n = ke_ujung("north")
   # kembali("south", n)
   ```
