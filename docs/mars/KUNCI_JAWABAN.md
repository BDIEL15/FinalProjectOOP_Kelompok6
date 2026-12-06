# Kunci jawaban puzzle mars_reboot.py

Untuk guru, asisten praktikum, dan tim. **Jangan dibagikan ke pemain.** File ini ada di `docs/`, bukan di `assets/`, jadi tidak ikut terbundel ke game.

Setiap blok kode di bawah sama persis dengan `PuzzleDefinition.reference()`. Test `:core:answerKeyTest` gagal kalau isinya berbeda. Solusi acuan juga dijalankan di `waterPuzzleTest`, `puzzleDesktopTest`, dan `slowServerDesktopTest`, jadi kode ini pasti lulus. Skor = total aksi di semua skenario; makin kecil makin baik.

Biaya: `move()`, `harvest()`, `water()`, `plant()`, dan `activate()` masing-masing 1 aksi. `move()` yang menabrak dinding tetap 1 aksi dan mengembalikan `False`. Sensor `can_harvest()`, `needs_water()`, `can_plant()`, `get_targets()`, `is_blocked(x, y)`, dan `get_pos()` gratis.

## Ringkasan

| Puzzle | Materi | Batas per skenario | Skenario | Skor acuan (total aksi) | Air |
|---|---|---|---|---|---|
| P1 | urutan perintah | 6 aksi | 1 | 3 | — |
| P2 | `for` + `range` | 12 aksi | 1 | 7 | — |
| P3 | `if` + sensor | 12 aksi | 1 | 5 | — |
| P4 | `if` + `needs_water()` | 12 aksi | 2 | 10 | 4 |
| P5 | multi-skenario | 12 aksi | 3 | 15 | 6 |
| P6 | `def` + parameter, tanam | 34 aksi | 3 | 78 | — |
| P7 | `list` + `tuple` koordinat | 26 aksi | 3 | 58 | — |
| P8 | `set` + debugging (DFS) | 90 aksi | 3 | 92 | — |
| P9 | antrean (BFS) | 11 aksi | 3 | 32 | — |
| B1 Akar Kebun | `def` + parameter | 36 aksi | 2 | 50 | 4 |
| B2 Jalur Patroli | `list` + `for` | 34 aksi | 3 | 72 | 9 |
| B3 Sampai Mentok | `while` | 52 aksi | 3 | 111 | 9 |
| B4 Hitung Langkah | `def` + `return` | 48 aksi | 3 | 102 | 9 |

## P1

```python
harvest()
move("east")
harvest()
```

Dua tanaman matang di `(0,0)` dan `(1,0)`: panen, geser, panen.

## P2

```python
for x in range(4):
    harvest()
    if x < 3:
        move("east")
```

Empat tanaman matang. `if x < 3` mencegah langkah ke-4 yang menabrak dinding.

## P3

```python
for x in range(4):
    if can_harvest():
        harvest()
    if x < 3:
        move("east")
```

Hanya dua dari empat tanaman yang matang. Memanen tanaman muda itu salah, jadi periksa `can_harvest()` dulu.

## P4 dan P5

P4 dan P5 memakai kode acuan yang sama:

```python
for x in range(4):
    if needs_water():
        water()
    if x < 3:
        move("east")
```

Petak kering berbeda di tiap skenario, jadi kode yang menghafal posisi gagal di skenario berikutnya. P4: 2 skenario × 5 aksi. P5: 3 skenario × 5 aksi.

## P6 — Rutinitas Perawatan

```python
def rawat_bed(arah):
    for i in range(6):
        move(arah)
        if can_plant():
            plant()

def naik():
    move("north")
    move("north")

rawat_bed("east")
naik()
rawat_bed("west")
naik()
rawat_bed("east")
```

Tiga bed tanam di y=0, y=2, dan y=4, disambung lewat (6,1) dan (0,3). Rover mulai di (0,0). Ada 4 petak tanam per skenario, letaknya berbeda di tiap skenario. Satu fungsi berparameter arah dipakai untuk ketiga bed. Totalnya 22 gerak + 4 tanam = 26 aksi per skenario.

## P7 — Periksa Jalur Pompa

```python
def pergi_ke(tujuan):
    tx, ty = tujuan
    x, y = get_pos()
    while x < tx:
        move("east")
        x += 1
    while x > tx:
        move("west")
        x -= 1
    while y < ty:
        move("north")
        y += 1
    while y > ty:
        move("south")
        y -= 1

for titik in get_targets():
    pergi_ke(titik)
    activate()
```

Peta 7x5 terbuka. `get_targets()` memberi 3 katup sebagai list tuple, dengan urutan tetap. Skor per skenario: p7-a 16 aksi, p7-b 20 aksi, p7-c 22 aksi. Mengunjungi katup dengan urutan lain juga sah selama muat dalam 26 aksi.

## P8 — Lorong Buntu

```python
dikunjungi = set()
balik = {"north": "south", "east": "west", "south": "north", "west": "east"}

def jelajah():
    dikunjungi.add(get_pos())
    if get_pos() in get_targets():
        activate()
        return True
    for arah in ["north", "east", "south", "west"]:
        if move(arah):
            if get_pos() not in dikunjungi and jelajah():
                return True
            move(balik[arah])
    return False

jelajah()
```

Labirin tetap; pintu keluar pindah di tiap skenario. Kode awal sengaja tidak punya set `dikunjungi`, jadi rover bolak-balik sampai batas aksi habis. Perbaikannya: catat setiap petak di set, dan mundur kalau petak berikutnya sudah dikunjungi. Batas 90 aksi cukup untuk DFS yang benar dengan urutan arah apa pun. Skor acuan per skenario: 27, 42, dan 23 aksi.

## P9 — Pulihkan Pompa Utama

```python
def cari_rute(awal, tujuan):
    langkah = {"north": (0, 1), "east": (1, 0), "south": (0, -1), "west": (-1, 0)}
    antrean = [awal]
    asal = {awal: None}
    i = 0
    while i < len(antrean):
        x, y = antrean[i]
        i += 1
        for arah, (dx, dy) in langkah.items():
            berikut = (x + dx, y + dy)
            if berikut not in asal and not is_blocked(berikut[0], berikut[1]):
                asal[berikut] = ((x, y), arah)
                antrean.append(berikut)
    rute = []
    titik = tujuan
    while asal[titik] is not None:
        titik, arah = asal[titik]
        rute.append(arah)
    rute.reverse()
    return rute

for arah in cari_rute(get_pos(), get_targets()[0]):
    move(arah)
activate()
```

Batas 11 aksi sama dengan rute terpendek terpanjang + `activate()`. Labirinnya bersiklus, jadi coba-coba, DFS, atau perencanaan dengan stack (`pop()`) akan kehabisan aksi. Rute direncanakan dulu dengan BFS: antrean berupa list + indeks, dan `is_blocked(x, y)` gratis. Setelah itu rover berjalan dan memanggil `activate()`. Skor acuan per skenario: 11, 11, dan 10 aksi.

## B1 — Akar Kebun

```python
def rawat_cabang(pergi, pulang, panjang):
    for i in range(panjang):
        move(pergi)
    if needs_water():
        water()
    for i in range(panjang):
        move(pulang)

move("south")
rawat_cabang("west", "east", 3)
rawat_cabang("east", "west", 3)
move("south")
move("south")
rawat_cabang("east", "west", 3)
rawat_cabang("south", "north", 1)
```

Mulai di `(3,4)`. Setiap cabang akar dikunjungi sampai ujung, disiram bila kering, lalu kembali. Total 25 aksi per skenario. Versi `while` juga lulus (29 aksi per skenario).

## B2 — Jalur Patroli

```python
rute = [("east", 3), ("north", 2), ("west", 3), ("north", 2), ("east", 6), ("south", 4), ("west", 1)]
for arah, langkah in rute:
    for i in range(langkah):
        move(arah)
        if needs_water():
            water()
```

Lorong satu jalur 22 petak dari `(0,0)` sampai `(5,0)`. Rute disimpan sebagai list pasangan (arah, jumlah langkah). Totalnya 21 gerak + 3 siram = 24 aksi per skenario.

Jawaban lain yang juga lulus: `for arah in [...]` + `while move(arah)` (31 aksi per skenario). Jawaban ini sudah diterima sebagai celah.

## B3 — Sampai Mentok

```python
def periksa():
    if needs_water():
        water()

for cabang in range(4):
    while move("north"):
        periksa()
    while move("south"):
        pass
    if cabang < 3:
        move("east")
        periksa()
        move("east")
        periksa()
```

Ada empat cabang buntu ke utara di x = 0, 2, 4, 6, dengan panjang 4, 2, 3, 1. `while move(...)` berjalan sampai menabrak ujung; satu tabrakan tetap dihitung 1 aksi. Petak kering juga bisa ada di lorong bawah, jadi `periksa()` dipanggil setelah tiap langkah ke timur.

Jawaban lain yang juga lulus: panjang cabang ditulis langsung (29 aksi per skenario). Ini celah yang sudah diterima karena panjang cabang sama di semua skenario.

## B4 — Hitung Langkah

```python
def ke_ujung(arah):
    langkah = 0
    while move(arah):
        langkah += 1
        if needs_water():
            water()
    return langkah

def kembali(arah, langkah):
    for i in range(langkah):
        move(arah)

for i in range(3):
    move("east")
    kembali("south", ke_ujung("north"))
    kembali("north", ke_ujung("south"))
    if i < 2:
        move("east")
```

Mulai di `(0,2)`. Di x = 1, 3, 5 ada cabang ke utara dan ke selatan. `ke_ujung` mengembalikan jumlah langkah yang ditempuh, lalu `kembali` mundur tepat sebanyak itu.

Jawaban yang **gagal**: pulang dengan `while move("south")`. Rover kebablasan masuk ke cabang selatan dan tidak pernah kembali ke lorong tengah.

## Panduan cepat saat menguji game (diperbarui 6 Des 2026)

- Salin kode dari blok di atas ke editor, lalu tekan Run. Semua 13 blok sudah dicek sama persis dengan `PuzzleDefinition.reference()` oleh `:core:answerKeyTest`.
- **Bar penjemputan** (kiri atas, di bawah panel statistik) naik 1 langkah tiap puzzle selesai. Totalnya 13: P1–P9 dan B1–B4.
- **Cutscene penutup** diputar sekali setelah ke-13 puzzle selesai, habitat tenang sekitar 2 detik, dan terminal sudah ditutup. Setelah ditonton, ulangi lewat tombol "Putar ulang penutup" di layar Home.
- **Font terminal**: Ctrl + roda mouse di atas jendela terminal, Ctrl + `+` / `-` / `0` saat editor fokus, atau A- / A+ / Reset di Pengaturan (50–160%).
- Menguji hanya penutup tanpa mengerjakan semuanya: kerjakan puzzle dengan akun uji, lalu cukup salin kode dari file ini; tiap puzzle butuh satu kali Run.
