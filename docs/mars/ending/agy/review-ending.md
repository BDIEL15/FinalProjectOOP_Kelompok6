# Review kode: bar penjemputan dan cutscene penutup

Perubahan oleh Claude, 6 Desember 2026. Screenshot nyata: lwjgl3/build/reports/ending/{960x600,1280x720}/ (ending-1a..6b, habitat-bar-partial, habitat-bar-full).

## core/src/main/java/com/marsreboot/habitat/RescueProgress.java
```java
package com.marsreboot.habitat;

import com.marsreboot.runtime.PuzzleDefinition;
import java.util.Set;

/**
 * How close the rescue ship is: every finished puzzle strengthens the outpost's beacon. Counts every
 * puzzle in the game (main and bonus), so it grows on its own when puzzles are added.
 */
public record RescueProgress(int done, int total) {
    public static RescueProgress of(Set<PuzzleDefinition> completed) {
        return new RescueProgress(completed.size(), PuzzleDefinition.values().length);
    }

    public float fraction() {
        return total <= 0 ? 1f : Math.min(1f, done / (float) total);
    }

    public boolean isComplete() {
        return done >= total;
    }

    public String label() {
        return isComplete() ? "KAPAL PENYELAMAT • SIAP MENJEMPUT" : "KAPAL PENYELAMAT • " + done + "/" + total;
    }
}
```

## core/src/main/java/com/marsreboot/habitat/EndingTrigger.java
```java
package com.marsreboot.habitat;

/**
 * Decides when the ending cutscene starts: once every puzzle is done and the habitat has been quiet
 * (no Run, replay or dialogue) for {@link #QUIET_SECONDS}. The quiet wait lets the last puzzle's
 * closing dialogue, which starts 1.5 s after success, play first. Fires at most once.
 */
final class EndingTrigger {
    static final float QUIET_SECONDS = 2f;

    private float quiet;
    private boolean fired;

    /** Returns true on the one frame the ending should start. */
    boolean update(float delta, boolean allComplete, boolean busy) {
        if (fired) return false;
        if (!allComplete || busy) {
            quiet = 0f;
            return false;
        }
        quiet += delta;
        if (quiet < QUIET_SECONDS) return false;
        fired = true;
        return true;
    }
}
```

## core/src/main/java/com/marsreboot/habitat/RescueBar.java
```java
package com.marsreboot.habitat;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/** Thin HUD bar for {@link RescueProgress}; the fill slides up when a puzzle is finished. */
final class RescueBar extends Widget {
    /** Ease-out speed of the fill; a step is visibly done in about 0.6 s. */
    private static final float EASE_PER_SECOND = 5f;

    private final Drawable track;
    private final Drawable fill;
    private final Drawable fullFill;
    private float shown;
    private float target;

    RescueBar(Drawable track, Drawable fill, Drawable fullFill) {
        this.track = track;
        this.fill = fill;
        this.fullFill = fullFill;
        setName("rescueBar");
    }

    /** {@code animate} slides the fill; otherwise it jumps (first load, restored progress, reduced motion). */
    void setProgress(float fraction, boolean animate) {
        target = Math.max(0f, Math.min(1f, fraction));
        if (!animate) shown = target;
    }

    float shownFraction() {
        return shown;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (shown > target || target - shown < 0.002f) shown = target;
        else shown += (target - shown) * Math.min(1f, delta * EASE_PER_SECOND);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        Color c = getColor();
        batch.setColor(c.r, c.g, c.b, c.a * parentAlpha);
        float w = getWidth();
        float h = getHeight();
        track.draw(batch, getX(), getY(), w, h);
        if (shown > 0f) {
            Drawable bar = target >= 1f && shown >= 1f ? fullFill : fill;
            bar.draw(batch, getX(), getY(), Math.max(h + 2f, w * shown), h);
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public float getPrefWidth() {
        return 180f;
    }

    @Override
    public float getPrefHeight() {
        return 7f;
    }
}
```

## HabitatUi.syncRescue (cuplikan)
```java
    /** Rescue bar: slides up by one step per newly finished puzzle; restored progress jumps. */
    private void syncRescue() {
        RescueProgress rescue = RescueProgress.of(coordinator.completedPuzzles());
        if (rescue.done() != rescueDone) {
            boolean step = rescueDone >= 0 && rescue.done() == rescueDone + 1;
            rescueDone = rescue.done();
            rescueBar.setProgress(rescue.fraction(), step && !reducedMotion);
            rescueFlash = step && !rescue.isComplete() ? RESCUE_FLASH_SECONDS : 0f;
        }
        if (rescueFlash > 0f) rescueFlash = Math.max(0f, rescueFlash - Gdx.graphics.getDeltaTime());
        rescueLabel.setText(rescueFlash > 0f ? "+1  SINYAL KAPAL MENGUAT • " + rescue.done() + "/" + rescue.total() : rescue.label());
        rescueLabel.setColor(rescueFlash > 0f || rescue.isComplete() ? COL_EMERALD : COL_CYAN);
    }

    /** The rescue bar's text, for checks. */
    String rescueText() {
        return rescueLabel.getText().toString();
    }

    private void syncPuzzle() {
```

## HabitatScreen.updateEnding (cuplikan)
```java
    private void updateEnding(float delta) {
        if (endingAction == null) return;
        boolean allDone = RescueProgress.of(coordinator.completedPuzzles()).isComplete();
        boolean busy = dialogue.isActive() || !coordinator.view().canRun() || ui.isExitConfirmationOpen();
        if (!endingTrigger.update(delta, allDone, busy)) return;
        Runnable action = endingAction;
        endingAction = null;
        // The action replaces this screen, so run it after the current frame.
        Gdx.app.postRunnable(action);
    }
```

## MarsRebootGame (cuplikan)
```java
    private void playIntro(Runnable next) {
        playCutscene(INTRO_SCRIPT, introRecord(), next);
    }

    /** Whether the current player (account or guest) has watched the ending; Home offers a replay. */
    boolean hasSeenEnding() {
        return endingRecord().seen(scoreBackend.getUsername());
    }

    /** Replays the ending from Home, then returns there. */
    void replayEnding() {
        playCutscene(ENDING_SCRIPT, endingRecord(), this::showHome);
    }

    private void playCutscene(String script, IntroRecord record, Runnable next) {
        Screen cutscene;
        try {
            String viewer = scoreBackend.getUsername();
            cutscene = new CutsceneScreen(script, () -> {
                record.markSeen(viewer);
                next.run();
            });
        } catch (RuntimeException e) {
            // The story is optional: a broken or missing asset must not block the game.
            Gdx.app.error("Cutscene", script + " could not be loaded", e);
            next.run();
            return;
        }
        switchTo(cutscene);
    }

    private void enterHabitat() {
        HabitatScreen habitat = HabitatScreen.forGame(scoreBackend, preferencesName + "-progress");
        habitat.setReturnToTitleAction(() -> showTitle(true));
        // After the ending (and credits) the player is back in the habitat to keep playing.
        if (!hasSeenEnding()) habitat.setEndingAction(() -> playCutscene(ENDING_SCRIPT, endingRecord(), this::enterHabitat));
        switchTo(habitat);
    }

    private void switchTo(Screen next) {
```

## ending.json: shot reunion
```json
    {"id": "reunion", "duration": 13, "cues": [
      {"type": "sound", "at": 0.2, "sound": "wind"},
      {"type": "camera", "fromX": -60, "toX": 30, "fromZ": 0, "toZ": 50},
      {"type": "sprite", "sprite": "sky", "y": 20, "width": 1400, "height": 781, "depth": 6, "tint": "FFE2CC"},
      {"type": "sprite", "sprite": "mountains", "y": -214, "width": 1460, "height": 468, "depth": 4, "tint": "D8B8B0"},
      {"type": "sprite", "sprite": "dunes", "y": -232, "width": 1500, "height": 458, "depth": 2},
      {"type": "sprite", "sprite": "pad", "x": 200, "y": -70, "width": 294, "height": 68, "depth": 1.6},
      {"type": "sprite", "sprite": "ramp", "x": 37, "y": -2, "width": 231, "height": 119, "depth": 1.58},
      {"type": "sprite", "sprite": "rocket", "x": 200, "y": 65, "width": 96, "height": 240, "depth": 1.6},
      {"type": "sprite", "sprite": "dunes", "y": -344, "width": 1700, "height": 518, "depth": 1.05, "flipX": true},
      {"type": "sprite", "sprite": "astronaut", "for": 4, "x": -330, "toX": -170, "y": -30, "width": 120, "height": 140, "frames": [12, 13, 14, 15], "fps": 6, "ease": "linear"},
      {"type": "sprite", "sprite": "emotes", "at": 4, "x": -170, "y": -30, "width": 160, "height": 140, "frames": [0, 1, 2, 3], "fps": 5},
      {"type": "sprite", "sprite": "rover", "for": 4.4, "x": -480, "toX": -300, "y": -37, "width": 144, "height": 128, "bob": 1.5, "ease": "linear"},
      {"type": "sprite", "sprite": "rover", "at": 4.4, "x": -300, "y": -37, "width": 144, "height": 128, "bob": 1.5},
      {"type": "sprite", "sprite": "crew", "at": 1.2, "for": 4.3, "x": 120, "toX": 0, "y": -38, "width": 219, "height": 125, "frames": [0], "alpha": 0, "toAlpha": 1, "bob": 1.2, "ease": "linear"},
      {"type": "sprite", "sprite": "crew", "at": 5.5, "x": 0, "y": -38, "width": 219, "height": 125, "frames": [1, 2, 3, 2], "fps": 3},
      {"type": "sprite", "sprite": "rocks", "y": -270, "width": 1900, "height": 919, "depth": 0.75},
      {"type": "portrait", "at": 4.2, "for": 4.5, "sprite": "portraits", "expression": 1},
      {"type": "subtitle", "at": 4.2, "for": 4.5, "speaker": "RADIO KRU", "text": "Maaf kami sempat mengira kamu tidak selamat! Serius, kamu pulihkan seluruh pos ini sendirian?", "cps": 30},
      {"type": "portrait", "at": 8.7, "sprite": "portraits", "expression": 7},
      {"type": "subtitle", "at": 8.7, "speaker": "ASTRONAUT", "text": "Tidak sendirian. Aku dibantu rover ini dan banyak sekali baris kode Python.", "cps": 26},
      {"type": "fade", "for": 0.8, "from": 1, "to": 0},
      {"type": "fade", "at": 12.3, "from": 0, "to": 1}
    ]},
```


## Temuan agy (Gemini 4 Neon High, `agy -p`, tanpa tool; mentah di `_response-review.txt`)

- **Loop tak berujung saat aset penutup gagal dimuat**
  - **Lokasi:** `MarsRebootGame.playCutscene` & `MarsRebootGame.enterHabitat`
  - **Masalah:** Jika `new CutsceneScreen(ENDING_SCRIPT, ...)` melempar `RuntimeException` (aset hilang/rusak), blok `catch` tidak memanggil `record.markSeen(viewer)` lalu langsung menjalankan `next.run()`, yaitu `this::enterHabitat`. `enterHabitat()` membuat `HabitatScreen` baru, melihat `hasSeenEnding()` masih `false`, dan memasang ulang `endingAction`. Dua detik kemudian `updateEnding` memicu penutup lagi, gagal lagi, dan terus menghancurkan/membangun ulang habitat setiap 2 detik—berlawanan dengan komentar bahwa kegagalan cutscene tidak boleh memblokir game.
  - **Usulan perbaikan:** Pisahkan penanganan gagal pada `playCutscene` (mis. terima callback `onFailure` atau kembalikan `boolean`). Saat gagal dipicu dari `HabitatScreen`, jangan panggil `enterHabitat()` karena layar belum berpindah (`switchTo` belum dipanggil) dan `endingAction` sudah di-`null`-kan untuk sesi itu; biarkan pemain tetap berada di `HabitatScreen` saat ini.

- **Flag `endingSeen` boolean menjadi basi ketika jumlah puzzle bertambah**
  - **Lokasi:** `MarsRebootGame.hasSeenEnding`, `MarsRebootGame.enterHabitat`, `RescueProgress.of`
  - **Masalah:** `RescueProgress` sengaja menghitung semua `PuzzleDefinition.values().length` agar otomatis membesar saat puzzle baru ditambahkan (mis. P5–P9), tetapi status penutup hanya disimpan sebagai boolean per pengguna (`endingSeen`). Pemain yang menyelesaikan 4/4 sekarang akan memiliki `endingSeen = true` permanen: setelah pembaruan menambah puzzle, Home tetap menampilkan tombol putar ulang penutup meski progres baru 4/9, dan ketika pemain akhirnya mencapai 9/9, cutscene penutup tidak akan pernah terpicu lagi.
  - **Usulan perbaikan:** Simpan jumlah total puzzle (atau versi set puzzle) saat penutup terakhir ditonton (mis. `endingSeenTotal`), lalu anggap penutup belum ditonton—dan sembunyikan/sesuaikan tombol putar ulang—jika `PuzzleDefinition.values().length > endingSeenTotal` (atau tetapkan secara eksplisit jika penutup hanya terikat ke milestone tertentu).

- **Menutup game di tengah cutscene penutup memaksa pemutaran ulang otomatis pada sesi berikutnya**
  - **Lokasi:** `MarsRebootGame.playCutscene`
  - **Masalah:** `record.markSeen(viewer)` hanya dijalankan pada callback selesai `CutsceneScreen`. Jika pemain menutup game (Alt+F4/tombol tutup) di tengah cutscene atau saat kredit, `endingSeen` tidak pernah tersimpan. Pada pembukaan berikutnya, Home tidak menawarkan tombol putar ulang dan masuk ke Habitat langsung memaksa pemutaran penutup dari awal setelah 2 detik.
  - **Usulan perbaikan:** Khusus untuk penutup (yang memang punya tombol putar ulang di Home), panggil `endingRecord().markSeen(viewer)` segera setelah `new CutsceneScreen(...)` berhasil dibuat sebelum `switchTo(cutscene)`, bukan menunggu callback selesai.

- **Progres 100% yang dipulihkan dari server/perangkat lain langsung memicu penutup 2 detik setelah masuk Habitat**
  - **Lokasi:** `HabitatScreen.updateEnding`, `EndingTrigger.update`, `MarsRebootGame.enterHabitat`
  - **Masalah:** `endingSeen` disimpan lokal di `Preferences`, sedangkan progres puzzle dapat dipulihkan dari server atau sesi akun lain. Jika pemain masuk dengan akun yang sudah menyelesaikan semua puzzle di perangkat baru (`hasSeenEnding() == false`), `EndingTrigger` hanya memeriksa kondisi `allComplete` saat ini—bukan transisi dari belum selesai menjadi selesai—sehingga 2 detik setelah masuk Habitat pemain tiba-tiba ditarik ke cutscene penutup tanpa menyelesaikan puzzle apa pun.
  - **Usulan perbaikan:** Bedakan status "sudah lengkap saat awal dimuat/dipulihkan" dari "baru saja menyelesaikan puzzle di sesi ini" (mis. hanya aktifkan auto-trigger jika `allComplete` sebelumnya pernah `false`, atau sinkronkan `endingSeen` dengan backend / tawarkan tombol masuk penutup alih-alih auto-pindah saat progres pulih sudah 100%).

- **Kondisi balapan `Gdx.app.postRunnable(action)` saat layar berganti pada frame yang sama**
  - **Lokasi:** `HabitatScreen.updateEnding`, `MarsRebootGame.enterHabitat`
  - **Masalah:** Ketika `endingTrigger` aktif, `action` ditunda ke akhir frame lewat `Gdx.app.postRunnable(action)`. Jika pada frame yang sama pemain menekan kembali ke Title/Home (atau `HabitatScreen` diganti/di-`dispose` sebelum runnable dieksekusi), `action` tetap berjalan dan menimpa layar Title/Home dengan `CutsceneScreen`, lalu mengembalikan pemain ke `HabitatScreen`.
  - **Usulan perbaikan:** Di dalam lambda `endingAction` pada `MarsRebootGame`, pastikan layar aktif masih `habitat` (`if (getScreen() == habitat)`) sebelum memanggil `playCutscene`.

- **`delta` tanpa batas atas dan margin `2f` vs `1.5f` dapat memotong dialog penutup puzzle terakhir**
  - **Lokasi:** `EndingTrigger.update`, `HabitatScreen.updateEnding`
  - **Masalah:** `EndingTrigger` menambahkan `delta` mentah ke `quiet` tanpa clamping dan mengandalkan konstanta `QUIET_SECONDS = 2f` yang hanya 0,5 detik lebih lama dari jeda dialog penutup puzzle terakhir (1,5 detik). Lonjakan frame tunggal (mis. drag jendela Windows, alt-tab, atau jeda GC ≥ 2 detik, atau ≥ 0,5 detik selama jendela 1,5 detik) akan langsung memicu penutup sebelum dialog penutup puzzle terakhir sempat dimulai.
  - **Usulan perbaikan:** Batasi `delta` di `EndingTrigger.update` (mis. `Math.min(delta, 0.1f)`) dan masukkan status dialog yang masih terjadwal/tertunda ke kondisi `busy` (mis. `dialogue.isActive() || dialogue.hasPending()`), tidak hanya mengandalkan selisih waktu 2 detik vs 1,5 detik.

- **`busy` tidak melindungi aktivitas mengedit kode, berisiko menghilangkan suntingan belum tersimpan**
  - **Lokasi:** `HabitatScreen.updateEnding`, `MarsRebootGame.enterHabitat`
  - **Masalah:** `busy` hanya memeriksa `dialogue.isActive() || !coordinator.view().canRun() || ui.isExitConfirmationOpen()`. Jika pemain selesai menutup dialog puzzle terakhir lalu langsung mengetik di editor Python (mis. mengoptimalkan skor) atau meninjau output/puzzle lain, 2 detik kemudian layar langsung diganti ke `CutsceneScreen` dan kembali lewat `HabitatScreen` baru (`this::enterHabitat`), sehingga kode yang sedang diketik hilang tanpa peringatan.
  - **Usulan perbaikan:** Reset timer `quiet` setiap ada input/aktivitas editor (atau masukkan fokus editor/panel terbuka ke `busy`), atau simpan buffer editor sebelum pindah layar; alternatif UX yang lebih aman adalah menampilkan tombol/banner pemicu penutup setelah dialog selesai agar transisi tetap di bawah kendali pemain.

- **Waktu baca subtitle pada shot `reunion` terlalu sempit, terutama baris kedua sebelum fade-out**
  - **Lokasi:** `ending.json` (shot `reunion`, cue `subtitle` di `4.2` & `8.7`, `fade` di `12.3`)
  - **Masalah:** Baris kedua (`at: 8.7`, 75 karakter, `cps: 26`) baru selesai tampil utuh pada `8.7 + 75/26 ≈ 11,58 dtk`, lalu fade ke hitam langsung dimulai pada `12,3 dtk`—hanya tersisa **~0,72 detik** untuk membaca kalimat utuh sebelum layar menggelap. Baris pertama (`at: 4.2`, `for: 4.5`, 93 karakter, `cps: 30`) selesai ketik di `7,3 dtk` dan hilang di `8,7 dtk` (hanya **1,4 detik** waktu baca setelah ketik selesai untuk dua kalimat).
  - **Usulan perbaikan:** Perpanjang `duration` shot menjadi sekitar `14.5`–`15` detik (geser `fade` akhir ke `13.8`–`14.3`), serta beri jeda minimal ~2 detik setelah teks selesai diketik untuk kedua baris (mis. baris 1 `for: 5.2`, baris 2 `at: 9.4`).

- **Teks `"KAPAL PENYELAMAT • SIAP MENJEMPUT"` membingungkan setelah cutscene penutup selesai ditonton**
  - **Lokasi:** `RescueProgress.label`, `HabitatUi.syncRescue`
  - **Masalah:** Saat semua puzzle selesai, HUD menampilkan `"KAPAL PENYELAMAT • SIAP MENJEMPUT"` secara permanen. Setelah pemain menonton cutscene penutup (kapal sudah mendarat dan menjemput) lalu kembali ke Habitat untuk terus bermain, teks ini terasa usang dan memberi kesan masih ada aksi yang harus diklik pemain untuk memulai penjemputan.
  - **Usulan perbaikan:** Bedakan teks untuk kondisi pascapenutup (mis. jika `endingSeen`, tampilkan `"POS PULIH • 4/4"` atau `"PENYELAMATAN SELESAI • 4/4"`), atau jadikan bar penuh dapat diklik untuk memutar ulang penutup dengan label yang jelas.

- **Heuristik `done == rescueDone + 1` rapuh untuk pemulihan asinkron, dan `rescueFlash` langsung terpotong pada frame pemicu**
  - **Lokasi:** `HabitatUi.syncRescue`
  - **Masalah:** (1) Jika progres dari server masuk secara asinkron setelah frame pertama dengan tepat 1 puzzle selesai (`0 -> 1`), syarat `rescueDone >= 0 && rescue.done() == rescueDone + 1` bernilai `true` dan memicu animasi serta flash palsu `"+1  SINYAL KAPAL MENGUAT"`, tidak konsisten dengan pemulihan ≥2 puzzle (`0 -> 2`). (2) `rescueFlash` langsung dikurangi `Gdx.graphics.getDeltaTime()` pada pemanggilan yang sama tepat setelah di-set; jika frame penyelesaian mengalami hitch besar (atau `syncRescue()` dipanggil lebih dari sekali per frame), durasi flash langsung berkurang drastis atau habis sebelum sempat terlihat.
  - **Usulan perbaikan:** Tentukan animasi/flash dari event penyelesaian puzzle (atau flag `progressReady` setelah pemulihan selesai), bukan heuristik `+1`, dan kurangi `rescueFlash` di cabang `else` menggunakan parameter `delta` yang di-clamp.

- **Lebar isi `RescueBar` dapat melampaui lebar lintasan**
  - **Lokasi:** `RescueBar.draw`
  - **Masalah:** `Math.max(h + 2f, w * shown)` memaksa lebar isi minimal `h + 2f` (9 px) selama `shown > 0f` tanpa membatasinya terhadap `w`. Pada frame sebelum layout menentukan lebar (`w == 0`) atau pada ukuran sempit (`w < h + 2f`), isi bar tergambar keluar dari batas lintasan.
  - **Usulan perbaikan:** Batasi dengan lebar widget: `Math.min(w, Math.max(h + 2f, w * shown))` (dan lewati gambar isi jika `w <= 0f`).

- **Label pembicara `"RADIO KRU"` kurang selaras saat kru sudah berhadapan langsung di layar**
  - **Lokasi:** `ending.json` (shot `reunion`, cue `subtitle` di `4.2`)
  - **Masalah:** Pada detik `4.2`–`8.7`, sprite `crew` sudah berjalan mendekat dan berdiri di depan astronaut, tetapi label pembicaranya masih `"RADIO KRU"` sementara astronaut berlabel `"ASTRONAUT"`. Ini sedikit membingungkan apakah suara masih berasal dari radio kapal/orbit atau dari kru di depan mata.
  - **Usulan perbaikan:** Ubah label pembicara menjadi `"KRU PENYELAMAT"` atau `"KRU"` agar konsisten dengan `"ASTRONAUT"` (kecuali efek radio memang sengaja ditekankan di kedua pihak).

Catatan singkat: Perhitungan fraksi pada `RescueProgress`, struktur easing dasar `RescueBar.act`, dan urutan depth layer sprite pada shot `reunion` di `ending.json` tidak memiliki masalah serius lain selain butir di atas.

## Keputusan Claude atas temuan agy

12 temuan. **Dipakai (8):**
- *Loop saat aset penutup gagal dimuat* — benar. Kegagalan memuat penutup kini menandainya sudah ditonton, sehingga habitat tidak memicunya berulang (`MarsRebootGame.playCutscene`).
- *Flag `endingSeen` basi saat jumlah puzzle bertambah* — benar, dan relevan karena sesi lain menambah P6–P9. Flag kini `endingSeen.<jumlah puzzle>` (`IntroRecord.ending(store, n)`); test memeriksa 9 vs 13.
- *Balapan `postRunnable` saat pindah layar* — action hanya berjalan bila layar aktif masih habitat itu.
- *`delta` tanpa batas* — `EndingTrigger` membatasi 0,1 dtk per frame; test memakai langkah 0,1 dtk dan satu frame 10 dtk.
- *Penutup memutus pemain yang mengetik* — penutup menunggu terminal ditutup (`world.mode() == TERMINAL` ikut `busy`).
- *Flash "+1" palsu saat progres dipulihkan* — animasi hanya bila status Run `SUCCESS` pada frame itu; pemulihan langsung melompat. Pengurang `rescueFlash` juga dibatasi 0,1 dtk.
- *Isi `RescueBar` melebihi lintasan* — dibatasi `min(w, ...)` dan dilewati bila `w <= 0`.
- *Label "RADIO KRU" saat kru sudah tampil* — diganti "KRU" pada shot reunion.

**Tidak dipakai atau ditunda (4):**
- *Tandai ditonton di awal cutscene* — ditolak: [Esc] sudah melewati cutscene, dan pemain yang menutup game di tengah penutup wajar melihatnya lagi.
- *Penutup otomatis saat progres 100% dipulihkan dari server* — ini perilaku yang direncanakan (diputar sekali per akun/tamu); dicatat sebagai keputusan, bukan bug. Alternatif tombol/banner dapat dipilih tim.
- *Waktu baca reunion terlalu sempit* — memenuhi aturan `cutsceneTest` yang sama dengan intro (1,2 dtk setelah ketik); tidak diubah sampai playtest.
- *Label "SIAP MENJEMPUT" usang setelah penutup* — ditunda; perlu kabar status "ditonton" ke HUD. Usulan: "POS PULIH" setelah penutup.
