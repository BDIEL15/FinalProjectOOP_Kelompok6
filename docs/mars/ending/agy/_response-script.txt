# Usulan Draf Naskah Cutscene Penutup "Penjemputan"

Status: **Usulan draf naskah** (disusun oleh Antigravity untuk ditinjau dan diintegrasikan oleh Claude ke konfigurasi cutscene penutup). Belum diterapkan ke kode/aset dan belum diuji di build desktop.

## Catatan Gaya dan Batas

- Nada mengikuti `assets/cutscene/intro.json` dan dialog puzzle akhir: bahasa Indonesia santai, hangat, ringkas, dan tidak berlebihan.
- Konsistensi sudut pandang: `ASTRONAUT` memakai "aku", `ROVER` memakai "saya"/"kita" dengan nada tenang dan teknis, `RADIO KRU` sigap dan akrab.
- Semua subtitle menggunakan pembicara `ASTRONAUT`, `RADIO KRU`, atau `ROVER`, maksimal 2 baris per shot, panjang tiap baris di bawah 110 karakter, tanpa emoji dan tanpa tanda kutip miring.
- Nilai `style` dan `cps` yang tercantum bersifat **usulan** mengikuti pola `intro.json` dan dapat disesuaikan Claude dengan durasi animasi tiap shot.

---

## Shot 1 - `restored`

Visual: habitat hidup kembali saat fajar (panel bersih, kebun hijau, pipa cyan menyala).

### Teks layar (usulan)

- `style: "caption"` (usulan `cps: 14`, sejajar dengan pembuka intro `"Sol 31. Pos riset Mars."`):
  `Fajar baru. Pos riset Mars.`

### Subtitle (usulan, 2 baris)

1. `ASTRONAUT` (usulan `cps: 22`, 80 karakter):
   `Panel bersih, kebun hijau, dan air mengalir lancar. Pos ini akhirnya hidup lagi.`
2. `ROVER` (usulan `cps: 24`, 72 karakter):
   `Semua sistem hijau. Suar penyelamat sekarang memancar dengan daya penuh.`

---

## Shot 2 - `signal`

Visual: terminal menerima sinyal; kru yang dulu pergi menjawab dan berbalik arah.

### Teks terminal (usulan)

Gaya mengikuti shot `supplies` di intro (`style: "terminal"`, usulan `cps: 28`, `y: 170`):

```text
STATUS POS RISET

Komunikasi  : ONLINE
Makanan     : PULIH
Air & Pompa : OPTIMAL
Penjemputan : TIBA
```

String dengan newline untuk JSON (usulan):
`"STATUS POS RISET\n\nKomunikasi  : ONLINE\nMakanan     : PULIH\nAir & Pompa : OPTIMAL\nPenjemputan : TIBA\n"`

### Teks layar tambahan (usulan, opsional)

- `style: "alert"` atau varian status positif (usulan `cps: 24`, `y: 90`, kebalikan dari `"SINYAL RADIO TERPUTUS"` di intro):
  `SINYAL RADIO TERSAMBUNG`

### Subtitle (usulan, 2 baris)

1. `RADIO KRU` (usulan `cps: 24`, 91 karakter):
   `Pos Mars, kami terima suarmu! Kamu masih hidup? Kami sudah putar balik, siap-siap dijemput!`
2. `ASTRONAUT` (usulan `cps: 22`, 79 karakter):
   `Aku di sini, dan aku baik-baik saja! Landasan siap, kalian bisa langsung turun.`

---

## Shot 3 - `descent`

Visual: roket kru yang sama turun dan mendarat dengan api dorong dan kepulan debu.

### Subtitle (usulan, 2 baris)

1. `RADIO KRU` (usulan `cps: 24`, 85 karakter):
   `Pendorong menyala, roket turun mendekati landasan. Awas debu, sebentar lagi mendarat!`
2. `ASTRONAUT` (usulan `cps: 20`, 75 karakter):
   `Itu roket yang dulu meninggalkanku. Kali ini mereka datang untuk menjemput.`

---

## Shot 4 - `reunion`

Visual: tiga anggota kru turun dari roket, melambai, dan menyambut astronaut; rover ikut mendekat.

### Subtitle (usulan, 2 baris)

1. `RADIO KRU` (usulan `cps: 24`, 93 karakter):
   `Maaf kami sempat mengira kamu tidak selamat! Serius, kamu pulihkan seluruh pos ini sendirian?`
2. `ASTRONAUT` (usulan `cps: 22`, 75 karakter):
   `Tidak sendirian. Aku dibantu rover ini dan banyak sekali baris kode Python.`

---

## Shot 5 - `liftoff`

Visual: roket lepas landas kembali ke orbit; habitat di bawah tetap menyala terang untuk kru berikutnya.

### Subtitle (usulan, 2 baris)

1. `ROVER` (usulan `cps: 22`, 75 karakter):
   `Saya ikut pulang, dan sistem pos tetap menyala stabil untuk kru berikutnya.`
2. `ASTRONAUT` (usulan `cps: 20`, 78 karakter):
   `Sampai jumpa, Mars. Semua kode kita masih menjaga rumah kecil itu tetap hidup.`

---

## Shot 6 - `credits`

Visual: layar kredit bergulir atau berganti per kartu, diakhiri pesan terima kasih, lalu pemain kembali ke habitat.

### Usulan teks kredit

```text
mars_reboot.py

TIM PENGEMBANG
Desain Gim, Cerita, dan Puzzle  : Tim mars_reboot.py
Pemrograman dan Sistem          : Tim mars_reboot.py
Arahan Visual dan Antarmuka     : Tim mars_reboot.py
Pengujian dan Penyempurnaan     : Tim mars_reboot.py

ALAT DAN TEKNOLOGI
Engine dan Bahasa               : libGDX, Java, Python
Bantuan AI                      : Antigravity, Claude

CATATAN ASET
Aset visual, dialog, dan elemen cutscene dibuat sendiri
oleh tim serta dibantu generasi AI khusus untuk proyek ini.
```

### Teks penutup (usulan)

- `style: "title"` (usulan `cps: 14`, tampil setelah blok kredit selesai):
  `Terima kasih sudah bermain`

### Subtitle (usulan, opsional, 1 baris)

Dapat ditampilkan singkat menjelang transisi kembali ke habitat, atau dilewati jika layar kredit dipilih tanpa subtitle.

1. `ROVER` (usulan `cps: 22`, 81 karakter):
   `Misi penjemputan selesai. Kapan pun mau berlatih kode lagi, pos Mars selalu siap.`

---

## Ringkasan Pengecekan Batas Subtitle

| Shot | Baris | Pembicara | Jumlah Karakter | Status Batas (<= 110) |
| --- | --- | --- | --- | --- |
| `restored` | 1 | `ASTRONAUT` | 80 | Sesuai |
| `restored` | 2 | `ROVER` | 72 | Sesuai |
| `signal` | 1 | `RADIO KRU` | 91 | Sesuai |
| `signal` | 2 | `ASTRONAUT` | 79 | Sesuai |
| `descent` | 1 | `RADIO KRU` | 85 | Sesuai |
| `descent` | 2 | `ASTRONAUT` | 75 | Sesuai |
| `reunion` | 1 | `RADIO KRU` | 93 | Sesuai |
| `reunion` | 2 | `ASTRONAUT` | 75 | Sesuai |
| `liftoff` | 1 | `ROVER` | 75 | Sesuai |
| `liftoff` | 2 | `ASTRONAUT` | 78 | Sesuai |
| `credits` | 1 (opsional) | `ROVER` | 81 | Sesuai |
