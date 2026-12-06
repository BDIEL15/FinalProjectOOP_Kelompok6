# Review diff B2–B4 (input dari Claude, 6 Des 2026)

Status: kode B2–B4 sudah ditambahkan. Test yang benar-benar dijalankan Claude: `:core:waterPuzzleTest` PASS (99 asersi), `:core:dialogueTest` PASS (6298 asersi; 1 mood dialog agy diperbaiki: ASTRONAUT tidak punya `confused` → `worried`), `:lwjgl3:puzzleDesktopTest` PASS (210 asersi, termasuk B2–B4 dengan CPython asli). Batas waktu fase smoke B2–B4 dinaikkan ke 150 detik karena replay 111 aksi.

Keputusan pengguna: celah hardcode B3/B4 diterima seperti B1; batas B2 tetap 34; dialog dan hint memakai draf agy.

Screenshot: `lwjgl3/build/reports/puzzle/b2-start.png`, `b2-success.png`, `b3-start.png`, `b3-success.png`, `b4-start.png`, `b4-success.png`.

## Diff

```diff
diff --git a/core/src/main/java/com/marsreboot/content/PuzzleCatalog.java b/core/src/main/java/com/marsreboot/content/PuzzleCatalog.java
index b2b743f..bf0ba55 100644
--- a/core/src/main/java/com/marsreboot/content/PuzzleCatalog.java
+++ b/core/src/main/java/com/marsreboot/content/PuzzleCatalog.java
@@ -126,12 +126,82 @@ public final class PuzzleCatalog {
                 )
             );
 
+            // B2 Jalur Patroli (list + for): one winding corridor, RULES.md section 16.
+            case "puzzle-b2" -> IRRIGATION_FACTORY.createPuzzle(
+                new IrrigationPuzzleConfig(
+                    puzzleId, rulesVersion, fixtureVersion,
+                    7, 5, 0, 0, 3, 34, 1024,
+                    blockedExcept(7, 5,
+                        0, 1, 2, 3, 5, 6,       // y=0: Rooo.oo
+                        10, 13,                 // y=1: ...o..o
+                        14, 15, 16, 17, 20,     // y=2: oooo..o
+                        21, 27,                 // y=3: o.....o
+                        28, 29, 30, 31, 32, 33, 34), // y=4: ooooooo
+                    List.of(
+                        List.of(2, 21, 13),
+                        List.of(10, 32, 5),
+                        List.of(15, 34, 20)
+                    ),
+                    "b2"
+                )
+            );
+
+            // B3 Sampai Mentok (while): bottom corridor with four dead-end branches north.
+            case "puzzle-b3" -> IRRIGATION_FACTORY.createPuzzle(
+                new IrrigationPuzzleConfig(
+                    puzzleId, rulesVersion, fixtureVersion,
+                    7, 5, 0, 0, 3, 52, 1024,
+                    blockedExcept(7, 5,
+                        0, 1, 2, 3, 4, 5, 6,    // y=0: corridor
+                        7, 14, 21, 28,          // x=0: length 4
+                        9, 16,                  // x=2: length 2
+                        11, 18, 25,             // x=4: length 3
+                        13),                    // x=6: length 1
+                    List.of(
+                        List.of(21, 16, 13),
+                        List.of(28, 18, 3),
+                        List.of(7, 25, 5)
+                    ),
+                    "b3"
+                )
+            );
+
+            // B4 Hitung Langkah (def + return): middle row y=2 with branches north and south.
+            case "puzzle-b4" -> IRRIGATION_FACTORY.createPuzzle(
+                new IrrigationPuzzleConfig(
+                    puzzleId, rulesVersion, fixtureVersion,
+                    7, 5, 0, 2, 3, 48, 1024,
+                    blockedExcept(7, 5,
+                        14, 15, 16, 17, 18, 19, // y=2: x=0..5
+                        22, 29, 8,              // x=1: north 2, south 1
+                        24, 10, 3,              // x=3: north 1, south 2
+                        26, 33, 12, 5),         // x=5: north 2, south 2
+                    List.of(
+                        List.of(29, 3, 12),
+                        List.of(8, 24, 33),
+                        List.of(22, 10, 5)
+                    ),
+                    "b4"
+                )
+            );
+
             default -> throw new IllegalArgumentException(
                 "Unknown puzzle: " + puzzleId
             );
         };
     }
 
+    /** Every tile of a width x height map except the listed passable indices (y*width + x). */
+    private static Set<Integer> blockedExcept(int width, int height, int... passable) {
+        Set<Integer> open = new HashSet<>();
+        for (int index : passable) open.add(index);
+        Set<Integer> blocked = new HashSet<>();
+        for (int i = 0; i < width * height; i++) {
+            if (!open.contains(i)) blocked.add(i);
+        }
+        return blocked;
+    }
+
     /**
      * 7x5 root map (top row y=4, start R at (3,4)):
      * y=4: ...R...
diff --git a/core/src/main/java/com/marsreboot/runtime/PuzzleDefinition.java b/core/src/main/java/com/marsreboot/runtime/PuzzleDefinition.java
index 2956997..f0ea4c2 100644
--- a/core/src/main/java/com/marsreboot/runtime/PuzzleDefinition.java
+++ b/core/src/main/java/com/marsreboot/runtime/PuzzleDefinition.java
@@ -16,7 +16,10 @@ public enum PuzzleDefinition {
     THREE(3, "P3", 4, 1),
     FOUR(4, "P4", 4, 1),
     FIVE(5, "P5", 4, 1),
-    B1(0, "B1", 7, 5);
+    B1(0, "B1", 7, 5),
+    B2(0, "B2", 7, 5),
+    B3(0, "B3", 7, 5),
+    B4(0, "B4", 7, 5);
 
     private final int number, columns, rows;
     private final String code;
@@ -31,7 +34,8 @@ public enum PuzzleDefinition {
     public int number() { return number; }
     public String code() { return code; }
     public String fileName() { return code.toLowerCase(Locale.ROOT) + ".py"; }
-    public boolean isBonus() { return this == B1; }
+    /** Bonus puzzles (B1, B2, ...) have no main-line number and show their code instead. */
+    public boolean isBonus() { return number == 0; }
     public int columns() { return columns; }
     public int rows() { return rows; }
 
@@ -44,12 +48,16 @@ public enum PuzzleDefinition {
             case FOUR -> THREE;
             case FIVE -> FOUR;
             case B1 -> FIVE; // Move to P6 once P6 is implemented.
+            case B2 -> B1;
+            case B3 -> B2;
+            case B4 -> B3;
         };
     }
 
     public int targetCount() {
         return switch (this) {
             case THREE, FOUR, FIVE, B1 -> 2;
+            case B2, B3, B4 -> 3;
             case ONE, TWO -> columns;
         };
     }
@@ -67,6 +75,9 @@ public enum PuzzleDefinition {
             case FOUR -> 10;
             case FIVE -> 15;
             case B1 -> 50;
+            case B2 -> 72;
+            case B3 -> 111;
+            case B4 -> 102;
         };
     }
 
@@ -102,14 +113,14 @@ public enum PuzzleDefinition {
         return contentDefinition().getScenarios().size();
     }
 
-    public boolean watering() { return this == FOUR || this == FIVE || this == B1; }
+    public boolean watering() { return this == FOUR || this == FIVE || isBonus(); }
     public boolean rejectsYoungHarvest() { return this == THREE; }
 
     public EvaluationStrategy evaluationStrategy() {
         return switch (this) {
             case ONE, TWO -> new HarvestEvaluation();
             case THREE -> new MatureHarvestEvaluation(new HarvestEvaluation());
-            case FOUR, FIVE, B1 -> new IrrigationEvaluation();
+            case FOUR, FIVE, B1, B2, B3, B4 -> new IrrigationEvaluation();
         };
     }
 
@@ -122,6 +133,9 @@ public enum PuzzleDefinition {
             case FOUR -> "Irigasi Hemat";
             case FIVE -> "Kebun Berubah";
             case B1 -> "Akar Kebun";
+            case B2 -> "Jalur Patroli";
+            case B3 -> "Sampai Mentok";
+            case B4 -> "Hitung Langkah";
         };
     }
 
@@ -164,6 +178,18 @@ public enum PuzzleDefinition {
             return "Siram ujung akar kering di peta 7x5 pada dua skenario dengan satu kode. Air 2 unit dan 36 aksi/skenario; coba pakai fungsi def untuk tiap cabang.";
         }
 
+        if (this == B2) {
+            return "Susuri seluruh lorong patroli dari (0,0) ke (5,0) dan siram 3 petak kering di tiap skenario. Simpan urutan arah di list lalu jalankan dengan for.";
+        }
+
+        if (this == B3) {
+            return "Periksa semua cabang buntu dan lorong bawah di tiap skenario, lalu siram 3 petak kering. Pakai while move(...) untuk maju sampai mentok lalu mundur.";
+        }
+
+        if (this == B4) {
+            return "Periksa semua cabang atas dan bawah dari lorong tengah, lalu siram 3 petak kering. Buat fungsi def yang mengembalikan jumlah langkah dengan return.";
+        }
+
         if (this == TWO) {
             return "Panen empat tanaman. Latihan for; penggunaan loop belum dinilai otomatis.";
         }
@@ -201,6 +227,24 @@ public enum PuzzleDefinition {
                 "Petak di luar jalur akar terhalang: move() ke dinding mengembalikan False dan tetap memakai 1 aksi.",
                 "Batas: " + actionLimit() + " aksi dan 2 air per skenario (b1-a, b1-b). Latihan fungsi def belum dinilai otomatis."
             );
+
+            case B2 -> List.of(
+                "Lorong patroli 7x5 berkelok satu jalur dari (0,0) sampai (5,0), tanpa cabang.",
+                "Tiga skenario (b2-a, b2-b, b2-c) menaruh petak kering di tempat berbeda di sepanjang lorong.",
+                "Batas: " + actionLimit() + " aksi dan 3 air per skenario. Latihan list dan for belum dinilai otomatis."
+            );
+
+            case B3 -> List.of(
+                "Empat cabang buntu naik dari lorong bawah; panjangnya berbeda-beda.",
+                "move() mengembalikan False saat mentok. Gerak gagal tetap memakai 1 aksi.",
+                "Batas: " + actionLimit() + " aksi dan 3 air per skenario (b3-a, b3-b, b3-c). Latihan while belum dinilai otomatis."
+            );
+
+            case B4 -> List.of(
+                "Lorong tengah y=2 punya cabang ke utara dan ke selatan di x=1, 3, dan 5.",
+                "Pulang dengan while saja membuat rover kebablasan ke cabang seberang. Hitung langkahnya.",
+                "Batas: " + actionLimit() + " aksi dan 3 air per skenario (b4-a, b4-b, b4-c). Latihan def dan return belum dinilai otomatis."
+            );
         };
     }
 
@@ -246,6 +290,24 @@ public enum PuzzleDefinition {
                 case 2 -> "Buat fungsi def dengan parameter arah pergi, arah pulang, dan jumlah langkah agar kode cabang tidak berulang.";
                 default -> "def rawat_cabang(pergi, pulang, panjang):\n    for i in range(panjang):\n        move(pergi)\n    # cek needs_water() lalu kembali dengan arah pulang";
             };
+
+            case B2 -> switch (tier) {
+                case 1 -> "Lorong ini hanya punya satu jalur. Simpan urutan arahnya di sebuah list, lalu jalankan berurutan dengan for.";
+                case 2 -> "move(arah) memakai 1 aksi. Panggil needs_water() (gratis) di setiap petak baru; jika True, panggil water().";
+                default -> "rute = [\"east\", \"east\", \"east\", \"north\"]  # lanjutkan\nfor arah in rute:\n    move(arah)\n    # cek air di sini\n# Lebih ringkas: [(\"east\", 3), (\"north\", 2), ...] dengan for arah, langkah in rute";
+            };
+
+            case B3 -> switch (tier) {
+                case 1 -> "Pakai while untuk terus melangkah selama jalan masih terbuka, jadi panjang tiap cabang tidak perlu dihitung.";
+                case 2 -> "move(\"north\") bernilai True saat berhasil dan False saat mentok. Cek needs_water() di tiap petak, juga saat bergerak ke timur.";
+                default -> "def cek_cabang():\n    while move(\"north\"):\n        pass  # siram bila kering\n    while move(\"south\"):\n        pass\n# panggil cek_cabang(), lalu geser ke timur";
+            };
+
+            case B4 -> switch (tier) {
+                case 1 -> "Pulang dengan while membuat rover kebablasan ke cabang seberang. Hitung langkah saat maju, lalu mundur tepat sebanyak itu.";
+                case 2 -> "Naikkan langkah += 1 hanya saat move(arah) berhasil. Kirim angkanya dengan return dan pakai for _ in range(n) untuk mundur.";
+                default -> "def ke_ujung(arah):\n    langkah = 0\n    while move(arah):\n        langkah += 1\n        # siram bila kering\n    return langkah\n\n# n = ke_ujung(\"north\"), lalu mundur n langkah ke selatan";
+            };
         };
     }
 
@@ -258,6 +320,9 @@ public enum PuzzleDefinition {
                 case FOUR -> "puzzle-4";
                 case FIVE -> "puzzle-5";
                 case B1 -> "puzzle-b1";
+                case B2 -> "puzzle-b2";
+                case B3 -> "puzzle-b3";
+                case B4 -> "puzzle-b4";
             },
             1,
             1
@@ -350,6 +415,33 @@ public enum PuzzleDefinition {
                 + "move(\"south\")\n";
         }
 
+        if (this == B2) {
+            return "# Jalur Patroli (B2): satu lorong panjang, mulai dari (0, 0).\n"
+                + "# Simpan urutan arah di list, lalu susuri dengan for (3 air/skenario).\n"
+                + "rute = [\"east\", \"east\", \"east\", \"north\"]  # lanjutkan rutenya\n"
+                + "for arah in rute:\n"
+                + "    move(arah)\n"
+                + "    # Periksa needs_water() di sini.\n";
+        }
+
+        if (this == B3) {
+            return "# Sampai Mentok (B3): cabang buntu ke utara, panjangnya berbeda.\n"
+                + "# move() mengembalikan False saat menabrak dinding (tetap 1 aksi).\n"
+                + "while move(\"north\"):\n"
+                + "    # Periksa needs_water() di setiap petak.\n"
+                + "    pass\n";
+        }
+
+        if (this == B4) {
+            return "# Hitung Langkah (B4): cabang ke utara DAN selatan dari lorong tengah y=2.\n"
+                + "def ke_ujung(arah):\n"
+                + "    langkah = 0\n"
+                + "    # Maju dengan while move(arah), hitung langkah, siram yang kering.\n"
+                + "    return langkah\n"
+                + "\n"
+                + "move(\"east\")\n";
+        }
+
         return "# Panen empat tanaman. Coba gunakan for.\nfor x in range(4):\n    harvest()\n    # Bergerak east jika masih ada petak berikutnya.\n";
     }
 
@@ -374,6 +466,53 @@ public enum PuzzleDefinition {
                 + "rawat_cabang(\"south\", \"north\", 1)";
         }
 
+        if (this == B2) {
+            return "rute = [(\"east\", 3), (\"north\", 2), (\"west\", 3), (\"north\", 2), (\"east\", 6), (\"south\", 4), (\"west\", 1)]\n"
+                + "for arah, langkah in rute:\n"
+                + "    for i in range(langkah):\n"
+                + "        move(arah)\n"
+                + "        if needs_water():\n"
+                + "            water()";
+        }
+
+        if (this == B3) {
+            return "def periksa():\n"
+                + "    if needs_water():\n"
+                + "        water()\n"
+                + "\n"
+                + "for cabang in range(4):\n"
+                + "    while move(\"north\"):\n"
+                + "        periksa()\n"
+                + "    while move(\"south\"):\n"
+                + "        pass\n"
+                + "    if cabang < 3:\n"
+                + "        move(\"east\")\n"
+                + "        periksa()\n"
+                + "        move(\"east\")\n"
+                + "        periksa()";
+        }
+
+        if (this == B4) {
+            return "def ke_ujung(arah):\n"
+                + "    langkah = 0\n"
+                + "    while move(arah):\n"
+                + "        langkah += 1\n"
+                + "        if needs_water():\n"
+                + "            water()\n"
+                + "    return langkah\n"
+                + "\n"
+                + "def kembali(arah, langkah):\n"
+                + "    for i in range(langkah):\n"
+                + "        move(arah)\n"
+                + "\n"
+                + "for i in range(3):\n"
+                + "    move(\"east\")\n"
+                + "    kembali(\"south\", ke_ujung(\"north\"))\n"
+                + "    kembali(\"north\", ke_ujung(\"south\"))\n"
+                + "    if i < 2:\n"
+                + "        move(\"east\")";
+        }
+
         if (this == ONE) return "harvest()\nmove(\"east\")\nharvest()";
 
         if (this == THREE) return "for x in range(4):\n    if can_harvest():\n        harvest()\n    if x < 3:\n        move(\"east\")";
diff --git a/core/src/test/java/com/marsreboot/runtime/WaterPuzzleTest.java b/core/src/test/java/com/marsreboot/runtime/WaterPuzzleTest.java
index 6a5f4ac..e4126ae 100644
--- a/core/src/test/java/com/marsreboot/runtime/WaterPuzzleTest.java
+++ b/core/src/test/java/com/marsreboot/runtime/WaterPuzzleTest.java
@@ -135,11 +135,72 @@ public final class WaterPuzzleTest {
             coordinator.run(PuzzleDefinition.B1.reference());finish(coordinator);
             check(coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"B1 reference completes both scenarios");
             check(coordinator.view().totalActions()==50 && coordinator.view().totalWaterUsed()==4,"B1 aggregate 50 actions / 4 water");
+
+            // --- B2-B4 bonus puzzles (RULES.md section 16) ---
+            checkBonus(runtime,coordinator,PuzzleDefinition.B2,0,0,22,34,72,
+                "kering = [(2, 0), (0, 3), (6, 1)]\n"
+                + "rute = [('east', 3), ('north', 2), ('west', 3), ('north', 2), ('east', 6), ('south', 4), ('west', 1)]\n"
+                + "for arah, langkah in rute:\n    for i in range(langkah):\n        move(arah)\n        if get_pos() in kering:\n            water()",120);
+            // Accepted gap (RULES.md section 16): seven while-loops instead of a list stay within 34 actions.
+            String b2While="for arah in ['east', 'north', 'west', 'north', 'east', 'south', 'west']:\n    while move(arah):\n        if needs_water():\n            water()";
+            var b2WhileRes=runtime.execute(PuzzleDefinition.B2,b2While,121,new AtomicBoolean(),()->{});
+            check(b2WhileRes.status()==RunCoordinator.Status.SUCCESS,"B2 while-only route passes (accepted): "+b2WhileRes.message());
+
+            checkBonus(runtime,coordinator,PuzzleDefinition.B3,0,0,17,52,111,
+                "kering = [(0, 3), (2, 2), (6, 1)]\n"
+                + "for cabang in range(4):\n    while move('north'):\n        if get_pos() in kering:\n            water()\n    while move('south'):\n        pass\n"
+                + "    if cabang < 3:\n        move('east')\n        move('east')",122);
+            // Accepted gap: branch lengths are the same in every scenario, so a hardcoded for-loop is cheaper.
+            String b3Lengths="def periksa():\n    if needs_water():\n        water()\n"
+                + "panjang = [4, 2, 3, 1]\nfor i in range(4):\n    for j in range(panjang[i]):\n        move('north')\n        periksa()\n"
+                + "    for j in range(panjang[i]):\n        move('south')\n    if i < 3:\n        move('east')\n        periksa()\n        move('east')\n        periksa()";
+            var b3LengthsRes=runtime.execute(PuzzleDefinition.B3,b3Lengths,123,new AtomicBoolean(),()->{});
+            check(b3LengthsRes.status()==RunCoordinator.Status.SUCCESS
+                && b3LengthsRes.scenarios().stream().allMatch(s->s.result().snapshot().actionCount()==29),"B3 hardcoded lengths pass with 29 actions (accepted gap)");
+
+            checkBonus(runtime,coordinator,PuzzleDefinition.B4,0,2,16,48,102,
+                "kering = [(1, 4), (3, 0), (5, 1)]\n"
+                + "def ke_ujung(arah):\n    n = 0\n    while move(arah):\n        n += 1\n        if get_pos() in kering:\n            water()\n    return n\n"
+                + "for i in range(3):\n    move('east')\n    for j in range(ke_ujung('north')):\n        move('south')\n    for j in range(ke_ujung('south')):\n        move('north')\n    if i < 2:\n        move('east')",124);
+            // Returning with while alone overshoots into the opposite branch and never reaches the next column.
+            String b4WhileOnly="for i in range(3):\n    move('east')\n    while move('north'):\n        if needs_water():\n            water()\n"
+                + "    while move('south'):\n        if needs_water():\n            water()\n    move('east')";
+            var b4WhileRes=runtime.execute(PuzzleDefinition.B4,b4WhileOnly,125,new AtomicBoolean(),()->{});
+            check(b4WhileRes.status()==RunCoordinator.Status.INCOMPLETE,"B4 while-only return overshoots and fails: "+b4WhileRes.message());
+        }
+        try(var lockedBonus=new RunCoordinator(runtime)) {
+            check(!lockedBonus.selectPuzzle(PuzzleDefinition.B2) && !lockedBonus.selectPuzzle(PuzzleDefinition.B3)
+                && !lockedBonus.selectPuzzle(PuzzleDefinition.B4),"B2-B4 locked at start");
         }
         try(var lockedCheck=new RunCoordinator(runtime)) {
             check(!lockedCheck.selectPuzzle(PuzzleDefinition.B1),"B1 locked before P5");
         }
-        System.out.println("PASS: "+checks+" P4-P5 & B1 multi-scenario/runtime/progression assertions.");
+        System.out.println("PASS: "+checks+" P4-P5 & B1-B4 multi-scenario/runtime/progression assertions.");
+    }
+
+    /**
+     * Shared checks for a bonus puzzle: unlocked by the previous one, 7x5 map with the expected
+     * start, passable tiles and action limit; a program that remembers scenario a's dry tiles
+     * fails scenario b; the reference completes all three scenarios with the expected totals.
+     */
+    private static void checkBonus(PythonRuntime runtime,RunCoordinator coordinator,PuzzleDefinition puzzle,int startX,int startY,
+            int passable,int actionLimit,int referenceActions,String rememberA,long id)throws Exception {
+        String code=puzzle.code().toLowerCase(java.util.Locale.ROOT);
+        check(puzzle.isBonus() && puzzle.columns()==7 && puzzle.rows()==5,puzzle+" is a 7x5 bonus puzzle");
+        check(coordinator.selectPuzzle(puzzle),puzzle.prerequisite()+" unlocks "+puzzle);
+        check(coordinator.view().scenarioCount()==3 && coordinator.view().scenarioId().equals(code+"-a"),puzzle+" has three scenarios");
+        check(coordinator.view().snapshot().robot().x()==startX && coordinator.view().snapshot().robot().y()==startY,puzzle+" start");
+        check(35-puzzle.fixture().blocked().size()==passable,puzzle+" passable tiles");
+        check(puzzle.actionLimit()==actionLimit && puzzle.fixture().waterSupply()==3,puzzle+" limits");
+        var remembered=runtime.execute(puzzle,rememberA,id,new AtomicBoolean(),()->{});
+        check(remembered.status()==RunCoordinator.Status.INCOMPLETE && remembered.scenarios().size()==2
+            && remembered.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS
+            && remembered.message().contains(code+"-b"),puzzle+" remembered positions pass a then fail b: "+remembered.message());
+        coordinator.run(puzzle.reference());finish(coordinator);
+        check(coordinator.view().completed() && coordinator.view().scenariosPassed()==3,puzzle+" reference completes all scenarios: "+coordinator.view().status());
+        check(coordinator.view().totalActions()==referenceActions && coordinator.view().totalWaterUsed()==9,
+            puzzle+" reference totals "+coordinator.view().totalActions()+" actions / "+coordinator.view().totalWaterUsed()+" water");
+        check(puzzle.referenceActions()==referenceActions,puzzle+" referenceActions matches the reference run");
     }
     private static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
     private static void finish(RunCoordinator coordinator)throws Exception {await(()->{coordinator.update(.35f,true);return coordinator.view().canRun();});}
diff --git a/lwjgl3/src/test/java/com/marsreboot/habitat/PuzzleDesktopSmokeTest.java b/lwjgl3/src/test/java/com/marsreboot/habitat/PuzzleDesktopSmokeTest.java
index 3662ca8..f8236b5 100644
--- a/lwjgl3/src/test/java/com/marsreboot/habitat/PuzzleDesktopSmokeTest.java
+++ b/lwjgl3/src/test/java/com/marsreboot/habitat/PuzzleDesktopSmokeTest.java
@@ -59,7 +59,8 @@ public final class PuzzleDesktopSmokeTest extends ApplicationAdapter {
     public void render() {
         try {
             screen.render(Gdx.graphics.getDeltaTime());
-            if ((System.nanoTime() - phaseStart) / 1e9 > 30) {
+            // B2-B4 replays up to 111 actions over three scenarios at normal animation speed.
+            if ((System.nanoTime() - phaseStart) / 1e9 > (phase >= 19 ? 150 : 30)) {
                 throw new AssertionError("phase timed out: " + phase + " " + screen.puzzleView());
             }
             switch (phase) {
@@ -424,7 +425,17 @@ public final class PuzzleDesktopSmokeTest extends ApplicationAdapter {
                     check(screen.puzzleView().totalActions() == 50 && screen.puzzleView().totalWaterUsed() == 4, "B1 totals 50 actions / 4 water");
                     check(field(ui, "successSummaryLabel", Label.class).getText().toString().contains("50 aksi"), "B1 success summary");
                     capture("b1-success");
-                    System.out.println("PASS: " + assertions + " Python puzzle desktop assertions; P1-P5, B1, windows, editor, real CPython and OpenGL.");
+                    startBonus(com.marsreboot.runtime.PuzzleDefinition.B2);
+                }
+                case 19 -> {
+                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.B2, 72)) startBonus(com.marsreboot.runtime.PuzzleDefinition.B3);
+                }
+                case 20 -> {
+                    if (finishBonus(com.marsreboot.runtime.PuzzleDefinition.B3, 111)) startBonus(com.marsreboot.runtime.PuzzleDefinition.B4);
+                }
+                case 21 -> {
+                    if (!finishBonus(com.marsreboot.runtime.PuzzleDefinition.B4, 102)) break;
+                    System.out.println("PASS: " + assertions + " Python puzzle desktop assertions; P1-P5, B1-B4, windows, editor, real CPython and OpenGL.");
                     Gdx.app.exit();
                 }
             }
@@ -435,6 +446,40 @@ public final class PuzzleDesktopSmokeTest extends ApplicationAdapter {
         }
     }
 
+    /** Selects a bonus puzzle unlocked by the previous one, checks its window and tab fit, and runs its reference. */
+    private void startBonus(com.marsreboot.runtime.PuzzleDefinition puzzle) {
+        String name = puzzle.code().toLowerCase(java.util.Locale.ROOT);
+        click("selectPuzzle" + puzzle.code());
+        screen.render(0);
+        check(screen.puzzleView().puzzle() == puzzle, puzzle + " unlocked after " + puzzle.prerequisite());
+        check(screen.puzzleView().scenarioCount() == 3, puzzle + " has three scenarios");
+        check(terminal.getTitleLabel().getText().toString().equals(name + ".py"), puzzle + " code window named " + name + ".py");
+        float oldMw = mission.getWidth();
+        mission.setWidth(270f);
+        mission.validate();
+        Actor tab = ui.stage().getRoot().findActor("selectPuzzle" + puzzle.code());
+        Vector2 right = tab.localToStageCoordinates(new Vector2(tab.getWidth(), 0f));
+        check(right.x <= mission.getRight() + 1f, puzzle + " tab fits at min mission width");
+        mission.setWidth(oldMw);
+        mission.validate();
+        screen.render(0);
+        capture(name + "-start");
+        editor.setText(puzzle.reference());
+        click("runPuzzle");
+        next();
+    }
+
+    private boolean finishBonus(com.marsreboot.runtime.PuzzleDefinition puzzle, int actions) {
+        if (screen.puzzleView().status() != Status.SUCCESS) return false;
+        frameSteps(0.35f);
+        check(screen.puzzleView().completed() && screen.puzzleView().scenariosPassed() == 3, puzzle + " all scenarios pass");
+        check(screen.puzzleView().totalActions() == actions && screen.puzzleView().totalWaterUsed() == 9,
+            puzzle + " totals " + actions + " actions / 9 water");
+        check(field(ui, "successSummaryLabel", Label.class).getText().toString().contains(actions + " aksi"), puzzle + " success summary");
+        capture(puzzle.code().toLowerCase(java.util.Locale.ROOT) + "-success");
+        return true;
+    }
+
     private void workspaceChecks() {
         mission = field(ui, "missionWindow", MarsWindow.class);
         output = field(ui, "outputWindow", MarsWindow.class);
```

## Temuan agy (Gemini 4 Neon High, `agy -p`, tanpa tool; mentah di `_response-review.txt`)

## Ringkasan
Implementasi peta, skenario petak kering, batas aksi/air, prasyarat, starter/hint, dan solusi referensi untuk B2–B4 secara matematis konsisten dan tidak ditemukan bug nyata pada diff ini. Ada beberapa celah pengujian di `WaterPuzzleTest.java` (terutama verifikasi kunci progresi berantai B2→B3→B4 dan bukti overshoot B4) serta satu risiko yang perlu diaudit terkait `PuzzleDefinition.number()` yang kini bernilai `0` untuk keempat puzzle bonus.

## Temuan
1. [Tingkat: saran] `WaterPuzzleTest.java` — Test progresi belum membuktikan urutan buka berantai `B1 -> B2 -> B3 -> B4`: `lockedBonus` hanya mengecek kondisi awal saat belum ada puzzle yang selesai, lalu `checkBonus` langsung menjalankan B2, B3, B4 secara berurutan tanpa mengecek apakah `B3`/`B4` masih terkunci setelah `B1` selesai atau `B4` masih terkunci setelah `B2` selesai. Jika prasyarat B2–B4 keliru diarahkan semua ke `B1`, test tetap lulus. — Tambahkan asersi `!coordinator.selectPuzzle(PuzzleDefinition.B3) && !coordinator.selectPuzzle(PuzzleDefinition.B4)` tepat sebelum `checkBonus` B2, dan `!coordinator.selectPuzzle(PuzzleDefinition.B4)` tepat sebelum `checkBonus` B3.
2. [Tingkat: saran] `WaterPuzzleTest.java` — Asersi `b4WhileOnly` hanya mengecek `b4WhileRes.status() == RunCoordinator.Status.INCOMPLETE`, sehingga belum membuktikan klaim di komentar bahwa rover benar-benar kebablasan ke cabang selatan dan macet di kolom pertama (bukan gagal karena alasan lain). — Perkuat asersi dengan memeriksa `b4WhileRes.scenarios().size() == 1`, posisi akhir rover berada di `(1, 1)`, `waterUsed == 1`, dan `actionCount <= 48`.
3. [Tingkat: saran] `PuzzleDefinition.java` — Sebelumnya hanya `B1` yang memakai `number == 0` sehingga `number()` unik untuk tiap puzzle; kini `B1`–`B4` semuanya mengembalikan `0`. Jika ada kode di luar diff (mis. penyimpanan skor/progres atau UI) yang menjadikan `number()` sebagai kunci unik, keempat puzzle bonus akan bertabrakan. — Audit seluruh pemanggil `PuzzleDefinition.number()` agar identitas/kunci selalu memakai enum atau `code()`, dan pertegas di Javadoc bahwa `number()` hanya unik untuk puzzle jalur utama (`!isBonus()`).
4. [Tingkat: nit] `WaterPuzzleTest.java` — Tidak seperti `b3Lengths` yang memverifikasi jumlah aksi eksak (`actionCount() == 29`), test `b2While` hanya mengecek `status == SUCCESS` tanpa mengunci jumlah skenario dan biaya aksinya (31 aksi/skenario). — Tambahkan cek `b2WhileRes.scenarios().size() == 3 && b2WhileRes.scenarios().stream().allMatch(s -> s.result().snapshot().actionCount() == 31)` agar regresi biaya aksi langsung terdeteksi.
5. [Tingkat: nit] `PuzzleCatalog.java` — Helper `blockedExcept(int width, int height, int... passable)` diam-diam mengabaikan indeks di luar rentang `0..width*height-1`; semua indeks B2–B4 saat ini valid, tetapi salah ketik indeks pada puzzle mendatang bisa luput tanpa exception. — Validasi `if (index < 0 || index >= width * height) throw new IllegalArgumentException(...)` saat memasukkan `passable` ke `open`.

## Yang sudah benar
- **Geometri peta & keterjangkauan**: B2 membentuk satu lorong tunggal 22 petak dari `(0,0)` ke `(5,0)` tanpa cabang tak sengaja; B3 memiliki 17 petak (lorong `y=0` + 4 cabang utara berjarak 2 kolom dengan panjang 4, 2, 3, 1); B4 memiliki 16 petak (lorong tengah `y=2` + cabang utara/selatan yang berseberangan langsung di `x=1, 3, 5`).
- **Validitas petak kering**: Seluruh 27 indeks petak kering di B2–B4 berada di petak yang dapat dilalui, tidak bertumpuk di petak start, saling lepas antar-skenario `a`/`b`/`c`, dan menguji ujung lorong/cabang serta lorong bawah pada B3 (`(3,0)` dan `(5,0)`).
- **Hitungan aksi, air, dan `referenceActions()`**: Solusi referensi tepat cocok dengan angka yang dideklarasikan—B2 `24 × 3 = 72` (batas 34), B3 `37 × 3 = 111` (batas 52), dan B4 `34 × 3 = 102` (batas 48), masing-masing memakai 3 air/skenario (total 9).
- **Keselarasan teks, starter, dan hint**: Koordinat, jumlah cabang, dan potongan kode awal di `instruction()`, `briefing()`, `hint()`, serta `starter()` konsisten dengan peta aktual tanpa membocorkan solusi penuh.
- **Konfigurasi evaluasi & prasyarat**: `isBonus()`, `watering()`, `targetCount()`, `evaluationStrategy()`, `contentDefinition()`, dan rantai `prerequisite()` (`B1 -> B2 -> B3 -> B4`) terpasang konsisten di `PuzzleDefinition.java` dan `PuzzleCatalog.java`.

## Keputusan Claude atas temuan agy

1. **Dipakai.** `WaterPuzzleTest` kini memeriksa B3/B4 tetap terkunci setelah B1, dan B4 tetap terkunci setelah B2.
2. **Dipakai.** Uji `while` naif B4 kini memeriksa satu skenario saja yang dijalankan, rover berhenti di `(1,1)`, air terpakai 1, dan aksi ≤ 48.
3. **Diaudit; ditemukan satu bug nyata.** `HabitatRenderer` menulis badge "BIO-DOME P" + `number()`, jadi semua puzzle bonus (sejak B1) tampil "BIO-DOME P0". Sekarang memakai `code()`. Dua pemakai lain (`HabitatUi`: nama tab dan header log) sudah membedakan bonus.
4. **Dipakai.** Celah `while` B2 kini dikunci 31 aksi per skenario di 3 skenario.
5. **Dipakai.** `blockedExcept` melempar `IllegalArgumentException` untuk indeks di luar peta.

Temuan tambahan Claude saat verifikasi penuh: `SlowServerDesktopCheck` mengasumsikan 2 air per skenario; diganti `targetCount() * scenarioCount()`.

