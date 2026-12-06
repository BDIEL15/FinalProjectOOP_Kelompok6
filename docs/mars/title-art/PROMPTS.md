# Prompt gambar layar judul — Antigravity Gemini 4 Neon (High)

Status: rancangan 6 Desember 2026 untuk redesign layar judul (`TitleScreen`). Belum ada gambar yang dihasilkan. Lisensi hasil AI belum diverifikasi; catat di `assets/title/asset-manifest.json` setelah dipakai.

## Alur kerja

1. Buka Antigravity, model **Gemini 4 Neon (High)**.
2. Untuk setiap prompt di bawah, lampirkan referensi gaya:
   - `C:\Users\abdie\MarsReboot-Trailer\art\keyart_a1.png` (acuan utama komposisi dan gaya)
   - `assets/cutscene/sky.png`, `assets/cutscene/mountains.png`, `assets/cutscene/dunes.png`
   - `assets/habitat/mars_rover.png`, `assets/habitat/astronaut_eva_sheet.png`, `assets/habitat/hab_airlock.png`, `assets/habitat/biodome_deck_restored.png`
3. Simpan hasil mentah ke `docs/mars/title-art/raw/` dengan nama ID prompt: `T0_sky.png`, `T1_mountains.png`, `T2_dunes.png`, `T3_foreground.png`, `T3b_lights.png`, `T4_astronaut.png`. Kalau ada beberapa percobaan, beri akhiran `_a`, `_b` dan pilih satu.
4. Claude Code memproses hasil dengan `tools/BakeCutsceneAssets.java` (mode judul) ke `assets/title/`: magenta jadi transparan, warna dikunci ke grid pixel, lalu dicek visual sebelum dipakai.

Kalau hasil tidak konsisten antar-layer, generate ulang layer itu saja dengan menambahkan hasil layer lain yang sudah bagus sebagai referensi.

## Aturan gaya (tempel di awal setiap prompt)

```text
STYLE RULES — follow exactly:
- Crisp 2D pixel art, same style as the attached reference images (keyart_a1.png is the main reference).
  Clear pixel grid, roughly 640x360 logical pixels scaled up evenly. No anti-aliasing blur, no photo or 3D render look,
  no painterly gradients; dithering only for sky gradients.
- 1-pixel dark outline on foreground objects and characters.
- Palette (shades in between are fine): night #0B0F18, deep blue #111A24 and #1C2936, Mars soil #5A2D22,
  Mars orange #CB795B, amber #F2B45A, cyan #67C5D6 and #22D3EE, plant green #8DBD75, white #F1F5F9.
- Mood: Mars at dusk turning to night; lonely but hopeful. Cyan tech light versus warm orange sunset.
- ABSOLUTELY NO text, letters, numbers, logos, signatures, watermarks or UI anywhere in the image.
- Do not copy characters, logos or signature styles from other games or films.
- Aspect ratio 16:9 (about 1376x768).
```

Kalimat untuk layer cutout (T1–T4): `Everything that is not part of this layer must be pure flat magenta #FF00FF, with hard pixel edges against the magenta (no glow or soft shadow spilling onto it).`

## T0 — Langit (opaque)

```text
[STYLE RULES]
Layer 1 of a parallax title screen: ONLY the sky, no ground, no mountains, no characters.
A Mars night sky seen from the surface just after sunset. The bottom 25% of the image is the horizon glow:
a thin band of warm amber #F2B45A fading up into dusty rose-orange, then deep violet, then night blue.
The top 35% of the image must be almost flat night colour #0B0F18 with only a few tiny 1-pixel stars, so
the game can extend it upward seamlessly and place a title there. In the middle band: sparse stars of 1-2 pixels,
a faint pale-cyan band of the Milky Way crossing diagonally, and two tiny moons (Phobos and Deimos) as
small grey-beige pixel dots. Calm, low contrast, no clouds over the top area.
```

## T1 — Gunung jauh (cutout)

```text
[STYLE RULES] [MAGENTA LINE]
Layer 2 of a parallax title screen: ONLY a band of distant Martian mountains and crater rims across the
full width, occupying the lower 40% of the image; everything above is magenta. Low contrast silhouettes in
desaturated purple-brown and dusty blue (#1C2936 to #5A2D22), lit softly on their right-facing slopes by a thin
amber rim from the sunset. Two overlapping ridges for depth, the farther one paler. The left and right edges
must tile loosely (similar height at both edges). No buildings, no characters.
```

## T2 — Bukit pasir tengah (cutout)

```text
[STYLE RULES] [MAGENTA LINE]
Layer 3 of a parallax title screen: ONLY rolling Martian sand dunes across the full width, occupying the
lower 35% of the image; everything above is magenta. Dunes in Mars orange #CB795B and soil #5A2D22, with
warm amber highlights on the crests facing right and soft wind ripples drawn with pixel lines. A few small
dark rocks. Slightly more contrast than distant mountains but still a background layer. No buildings, no characters.
```

## T3 — Foreground: punggung bukit + outpost, lampu mati (cutout)

```text
[STYLE RULES] [MAGENTA LINE]
Layer 4 (front) of a parallax title screen, same composition as keyart_a1.png but WITHOUT any characters:
- Left third, bottom: a rocky ridge / dune crest where an astronaut and a small rover will later be placed
  (leave an empty flat spot on top of the ridge around 20-30% from the left edge).
- Right third, bottom: a small research outpost in a shallow valley: cream-white airlock module with an orange
  stripe, a glass bio-dome, solar panels, a small radar dish and antenna (match hab_airlock.png and the outpost
  in keyart_a1.png).
- IMPORTANT: the outpost is POWERED DOWN: dome glass is dark teal-grey, windows dark, no glow, no lamps lit.
- Ground in Mars orange and soil tones, darker toward the bottom edge.
- Upper 60% of the image is magenta.
```

## T3b — Lampu outpost menyala (cutout, harus pas di atas T3)

```text
[STYLE RULES] [MAGENTA LINE]
Use the attached T3_foreground.png. Produce the EXACT same image, same size, same positions, but now the outpost
is POWERED ON: the glass bio-dome glows bright cyan #22D3EE with green plants #8DBD75 visible inside, airlock
windows and door light glow cyan/amber, small warning lamps on the antenna and solar frame lit amber.
Then remove everything that did not change: every pixel that is not a lit light, glowing glass or plants
must be magenta #FF00FF. The result is only the glowing parts, aligned pixel-perfect to T3.
```

## T4 — Astronaut duduk (cutout, sprite)

```text
[STYLE RULES] [MAGENTA LINE]
A single character sprite for a title screen, matching astronaut_eva_sheet.png and the astronaut in keyart_a1.png:
an astronaut in a white EVA suit with orange accents and a grey backpack, sitting on the ground hugging their knees,
seen from behind and slightly to the side, looking right toward a distant outpost. Curly dark hair visible
through the clear helmet like in keyart_a1.png. Cyan rim light on the right side, warm orange rim on the left.
Draw TWO poses side by side in one image, same size, same position inside two equal halves:
left half = neutral, right half = head turned slightly up toward the sky (for a subtle idle animation).
Character only, about 60% of each half's height, centered; everything else magenta.
```

## Logo

Tidak digenerate. Pakai logo trailer `C:\Users\abdie\MarsReboot-Trailer\itch\export\logo.png` (1600×400, `> mars_reboot.py` + "TULIS KODE. BERTAHAN HIDUP.") supaya identitas sama dengan trailer dan halaman itch.io.

## Cadangan

Kalau kuota habis sebelum semua layer jadi: layer yang belum ada diganti aset cutscene yang sudah ada (`cutscene/sky.png`, `mountains.png`, `dunes.png`, `rocks.png`), sprite `habitat/hab_airlock.png` dan `habitat/astronaut_eva_sheet.png`. `TitleScreen` harus tetap jalan tanpa file baru apa pun.
