
package com.marsreboot.runtime;

import com.marsreboot.content.PuzzleCatalog;
import com.marsreboot.robot.RobotSimulation;
import com.marsreboot.robot.EvaluationStrategy;
import com.marsreboot.robot.HarvestEvaluation;
import com.marsreboot.robot.MatureHarvestEvaluation;
import com.marsreboot.robot.IrrigationEvaluation;
import java.util.*;

/** Candidate content; concept-use verification is separate from world success. */
public enum PuzzleDefinition {
    ONE(1, "P1", 2, 1),
    TWO(2, "P2", 4, 1),
    THREE(3, "P3", 4, 1),
    FOUR(4, "P4", 4, 1),
    FIVE(5, "P5", 4, 1),
    SIX(6, "P6", 7, 5),
    SEVEN(7, "P7", 7, 5),
    EIGHT(8, "P8", 7, 5),
    NINE(9, "P9", 7, 5),
    B1(0, "B1", 7, 5),
    B2(0, "B2", 7, 5),
    B3(0, "B3", 7, 5),
    B4(0, "B4", 7, 5);

    private final int number, columns, rows;
    private final String code;

    PuzzleDefinition(int number, String code, int columns, int rows) {
        this.number = number;
        this.code = code;
        this.columns = columns;
        this.rows = rows;
    }

    public int number() { return number; }
    public String code() { return code; }
    public String fileName() { return code.toLowerCase(Locale.ROOT) + ".py"; }
    /** Bonus puzzles (B1, B2, ...) have no main-line number and show their code instead. */
    public boolean isBonus() { return number == 0; }
    public int columns() { return columns; }
    public int rows() { return rows; }

    /** Single source of truth for unlock order. Bonus B1 unlocks after P6 and is optional. */
    public PuzzleDefinition prerequisite() {
        return switch (this) {
            case ONE -> null;
            case TWO -> ONE;
            case THREE -> TWO;
            case FOUR -> THREE;
            case FIVE -> FOUR;
            case SIX -> FIVE;
            case SEVEN -> SIX;
            case EIGHT -> SEVEN;
            case NINE -> EIGHT;
            case B1 -> SIX;
            case B2 -> B1;
            case B3 -> B2;
            case B4 -> B3;
        };
    }

    public int targetCount() {
        return switch (this) {
            case THREE, FOUR, FIVE, B1 -> 2;
            case B2, B3, B4, SEVEN -> 3;
            case SIX -> 4;
            case EIGHT, NINE -> 1;
            case ONE, TWO -> columns;
        };
    }

    public int actionLimit() {
        return contentDefinition().getScenarios().get(0).getActionLimit();
    }

    /** Fewest total robot actions (all scenarios) of the reference solution; see PuzzleProgressTest. */
    public int referenceActions() {
        return switch (this) {
            case ONE -> 3;
            case TWO -> 7;
            case THREE -> 5;
            case FOUR -> 10;
            case FIVE -> 15;
            case SIX -> 78;
            case SEVEN -> 58;
            case EIGHT -> 92;
            case NINE -> 32;
            case B1 -> 50;
            case B2 -> 72;
            case B3 -> 111;
            case B4 -> 102;
        };
    }

    public int totalActionLimit() {
        return contentDefinition().getScenarios()
            .stream()
            .mapToInt(scenario -> scenario.getActionLimit())
            .sum();
    }

    /** Efficiency rating for a passing run: 3 = reference-optimal, 2 = within halfway to the limit, 1 = passes. Display only. */
    public int efficiencyStars(int totalActions) {
        if (totalActions <= referenceActions()) return 3;
        return totalActions <= (referenceActions() + totalActionLimit()) / 2 ? 2 : 1;
    }

    public String scenarioId() {
        return scenarioId(0);
    }

    public String scenarioId(int index) {
        List<com.marsreboot.content.ScenarioFixture> scenarios =
            contentDefinition().getScenarios();

        if (index < 0 || index >= scenarios.size()) {
            throw new IllegalArgumentException("Scenario index");
        }

        return scenarios.get(index).getScenarioId();
    }

    public int scenarioCount() {
        return contentDefinition().getScenarios().size();
    }

    public boolean watering() { return this == FOUR || this == FIVE || isBonus(); }
    /** P6: plant() and can_plant() are available; the goal is to plant every plant spot. */
    public boolean planting() { return this == SIX; }
    /** P7-P9: activate() and get_targets() are available; the goal is to activate every target. */
    public boolean activating() { return this == SEVEN || this == EIGHT || this == NINE; }
    /** P9 only: is_blocked(x, y) lets the program plan a route before moving. */
    public boolean mapSensor() { return this == NINE; }
    /** P1-P3: the goal is harvesting ripe crops. */
    public boolean harvesting() { return !watering() && !planting() && !activating(); }
    public boolean rejectsYoungHarvest() { return this == THREE; }

    public EvaluationStrategy evaluationStrategy() {
        return switch (this) {
            case ONE, TWO -> new HarvestEvaluation();
            case THREE -> new MatureHarvestEvaluation(new HarvestEvaluation());
            case FOUR, FIVE, B1, B2, B3, B4 -> new IrrigationEvaluation();
            case SIX -> com.marsreboot.robot.TargetEvaluation.planting();
            case SEVEN, EIGHT, NINE -> com.marsreboot.robot.TargetEvaluation.activation();
        };
    }

    /** Short mission name shown in the mission window. */
    public String title() {
        return switch (this) {
            case ONE -> "Panen Pertama";
            case TWO -> "Panen Berulang";
            case THREE -> "Sensor Panen";
            case FOUR -> "Irigasi Hemat";
            case FIVE -> "Kebun Berubah";
            case SIX -> "Rutinitas Perawatan";
            case SEVEN -> "Periksa Jalur Pompa";
            case EIGHT -> "Lorong Buntu";
            case NINE -> "Pulihkan Pompa Utama";
            case B1 -> "Akar Kebun";
            case B2 -> "Jalur Patroli";
            case B3 -> "Sampai Mentok";
            case B4 -> "Hitung Langkah";
        };
    }

    /** Limits for one attempt, worded for players. */
    public String limits() {
        if (!watering()) {
            return scenarioCount() > 1 ? actionLimit() + " aksi per skenario, " + scenarioCount() + " skenario" : actionLimit() + " aksi";
        }
        return actionLimit() + " aksi dan " + fixture().waterSupply() + " air per skenario, "
            + scenarioCount() + " skenario";
    }

    /** Robot functions that are useful for this puzzle. */
    public List<String> apiReference() {
        List<String> api = new ArrayList<>();
        if (watering()) {
            api.add("needs_water() - cek petak kering (gratis)");
            api.add("water() - siram petak (1 aksi, 1 air)");
        } else if (planting()) {
            api.add("can_plant() - cek petak tanam kosong (gratis)");
            api.add("plant() - tanam bibit di petak aktif (1 aksi)");
        } else if (activating()) {
            api.add("get_targets() - list tuple (x, y) target belum aktif (gratis)");
            api.add("activate() - aktifkan target di petak aktif (1 aksi)");
            if (mapSensor()) api.add("is_blocked(x, y) - True jika dinding/luar peta (gratis)");
        } else {
            api.add("harvest() - panen petak aktif (1 aksi)");
            if (this == THREE) api.add("can_harvest() - cek tanaman matang (gratis)");
        }
        api.add("move(\"east\") - gerak satu petak (1 aksi). Arah lain: west, north, south");
        api.add("get_pos() - posisi rover (x, y) (gratis)");
        return api;
    }

    public String instruction() {
        if (this == FOUR) {
            return "Siram semua petak kering di dua skenario dengan kode yang sama. Air 2 unit/skenario; gunakan needs_water().";
        }

        if (this == THREE) {
            return "Panen matang di x=0,2. Jangan mencoba panen muda di x=1,3; gunakan can_harvest().";
        }

        if (this == FIVE) {
            return "Siram semua petak kering di tiga skenario yang berubah-ubah dengan satu kode yang sama. Air 2 unit/skenario; gunakan for dan needs_water().";
        }

        if (this == SIX) {
            return "Tanam bibit di semua petak tanam kosong pada tiga bed, di tiga skenario. Buat fungsi def dengan parameter arah untuk rutinitas satu bed.";
        }

        if (this == SEVEN) {
            return "get_targets() memberi list tuple (x, y) katup pipa. Datangi tiap katup lalu activate(), di tiga skenario.";
        }

        if (this == EIGHT) {
            return "Temukan pintu keluar labirin lalu activate(). Kode awal punya bug: rover bolak-balik. Catat petak yang sudah dikunjungi dengan set.";
        }

        if (this == NINE) {
            return "Nyalakan pompa utama dengan rute terpendek: aksinya hanya cukup untuk itu. Rencanakan rute dulu dengan antrean dan is_blocked(x, y).";
        }

        if (this == B1) {
            return "Siram ujung akar kering di peta 7x5 pada dua skenario dengan satu kode. Air 2 unit dan 36 aksi/skenario; coba pakai fungsi def untuk tiap cabang.";
        }

        if (this == B2) {
            return "Susuri seluruh lorong patroli dari (0,0) ke (5,0) dan siram 3 petak kering di tiap skenario. Simpan urutan arah di list lalu jalankan dengan for.";
        }

        if (this == B3) {
            return "Periksa semua cabang buntu dan lorong bawah di tiap skenario, lalu siram 3 petak kering. Pakai while move(...) untuk maju sampai mentok lalu mundur.";
        }

        if (this == B4) {
            return "Periksa semua cabang atas dan bawah dari lorong tengah, lalu siram 3 petak kering. Buat fungsi def yang mengembalikan jumlah langkah dengan return.";
        }

        if (this == TWO) {
            return "Panen empat tanaman. Latihan for; penggunaan loop belum dinilai otomatis.";
        }

        return "Panen dua tanaman matang.";
    }

    /** Field-log story notes (3 lines) shown in the [J] log for this puzzle. */
    public List<String> logNotes() {
        return switch (this) {
            case ONE -> List.of("Lokasi: Bio-Dome sektor timur. Dua tanaman matang masih bisa diselamatkan.",
                "Rover menunggu perintah. Klik rover untuk membuka editor kode.",
                "Batas: " + actionLimit() + " aksi. Perintah pertama: harvest() dan move().");

            case TWO -> List.of("Panen pertama berhasil, tetapi ada empat tanaman berjajar di bed.",
                "Menulis perintah yang sama empat kali melelahkan. Ulangi dengan for.",
                "Batas: " + actionLimit() + " aksi. Loop adalah latihan; penggunaannya belum dinilai otomatis.");

            case THREE -> List.of("Sebagian tanaman masih muda. Memanennya sekarang merusak kebun.",
                "Sensor can_harvest() membaca petak aktif tanpa memakai aksi.",
                "Batas: " + actionLimit() + " aksi. Mencoba panen tanaman muda membuat percobaan gagal.");

            case FOUR -> List.of("Panel air menunjukkan jatah terbatas: 2 unit per skenario.",
                "Hanya sebagian petak yang kering, dan posisinya berbeda di tiap skenario.",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario. Satu kode harus lulus keduanya.");

            case FIVE -> List.of(
                "Kebun berubah: posisi petak kering berbeda di tiga skenario (p5-a, p5-b, p5-c).",
                "Program yang menghafal satu posisi akan gagal. Generalisasikan dengan loop for dan needs_water().",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario. Satu kode harus lulus ketiganya."
            );

            case SIX -> List.of(
                "Lahan tanam baru: tiga bed sejajar di y=0, y=2, dan y=4, disambung tangga di (6,1) dan (0,3).",
                "Petak tanam kosong berbeda di tiap skenario (p6-a, p6-b, p6-c). can_plant() memeriksanya tanpa biaya.",
                "Batas: " + actionLimit() + " aksi per skenario. Latihan def dengan parameter belum dinilai otomatis."
            );

            case SEVEN -> List.of(
                "Jalur pipa menuju pompa punya katup yang harus diaktifkan berurutan.",
                "get_targets() mengembalikan list tuple (x, y). Pecah tuple jadi x dan y untuk menghitung langkah.",
                "Batas: " + actionLimit() + " aksi per skenario (p7-a, p7-b, p7-c). Latihan list dan tuple belum dinilai otomatis."
            );

            case EIGHT -> List.of(
                "Lorong servis menuju pompa berbentuk labirin. Rover tidak punya peta dindingnya.",
                "Kode awal berisi bug: rover masuk lagi ke petak yang sudah dikunjungi dan bolak-balik terus.",
                "Batas: " + actionLimit() + " aksi per skenario (p8-a, p8-b, p8-c). Gunakan set untuk mencatat petak."
            );

            case NINE -> List.of(
                "Pompa utama ada di ujung labirin terakhir. Energi rover hanya cukup untuk rute terpendek.",
                "is_blocked(x, y) membaca peta tanpa biaya. Rencanakan rute dengan antrean sebelum bergerak.",
                "Batas: " + actionLimit() + " aksi per skenario (p9-a, p9-b, p9-c). Pencarian lain sah jika muat batas."
            );

            case B1 -> List.of(
                "Saluran akar Bio-Dome membentuk jaringan 7x5 dari batang atas (3,4) ke empat ujung cabang.",
                "Petak di luar jalur akar terhalang: move() ke dinding mengembalikan False dan tetap memakai 1 aksi.",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario (b1-a, b1-b). Latihan fungsi def belum dinilai otomatis."
            );

            case B2 -> List.of(
                "Lorong patroli 7x5 berkelok satu jalur dari (0,0) sampai (5,0), tanpa cabang.",
                "Tiga skenario (b2-a, b2-b, b2-c) menaruh petak kering di tempat berbeda di sepanjang lorong.",
                "Batas: " + actionLimit() + " aksi dan 3 air per skenario. Latihan list dan for belum dinilai otomatis."
            );

            case B3 -> List.of(
                "Empat cabang buntu naik dari lorong bawah; panjangnya berbeda-beda.",
                "move() mengembalikan False saat mentok. Gerak gagal tetap memakai 1 aksi.",
                "Batas: " + actionLimit() + " aksi dan 3 air per skenario (b3-a, b3-b, b3-c). Latihan while belum dinilai otomatis."
            );

            case B4 -> List.of(
                "Lorong tengah y=2 punya cabang ke utara dan ke selatan di x=1, 3, dan 5.",
                "Pulang dengan while saja membuat rover kebablasan ke cabang seberang. Hitung langkahnya.",
                "Batas: " + actionLimit() + " aksi dan 3 air per skenario (b4-a, b4-b, b4-c). Latihan def dan return belum dinilai otomatis."
            );
        };
    }

    public static final int HINT_TIERS = 3;

    /** Progressive help, tier 1..3: concept, relevant API, partial skeleton. Never the full reference solution. */
    public String hint(int tier) {
        if (tier < 1 || tier > HINT_TIERS) throw new IllegalArgumentException("Hint tier");

        return switch (this) {
            case ONE -> switch (tier) {
                case 1 -> "Panen tanaman di petak rover, lalu pindah ke petak berikutnya.";
                case 2 -> "harvest() memanen petak aktif; move(\"east\") menggeser rover satu petak.";
                default -> "harvest()\nmove(\"east\")\n# panen lagi di petak kedua";
            };

            case TWO -> switch (tier) {
                case 1 -> "Empat tanaman berjajar: pekerjaan yang sama diulang empat kali.";
                case 2 -> "for x in range(4): mengulang blok di bawahnya. Jangan bergerak setelah petak terakhir.";
                default -> "for x in range(4):\n    harvest()\n    # move east hanya jika x < 3";
            };

            case THREE -> switch (tier) {
                case 1 -> "Tanaman muda tidak boleh dipanen. Periksa dulu sebelum memanen.";
                case 2 -> "can_harvest() bernilai True hanya pada tanaman matang dan tidak memakai aksi.";
                default -> "for x in range(4):\n    if can_harvest():\n        # panen di sini\n    # lalu gerak ke petak berikutnya";
            };

            case FOUR -> switch (tier) {
                case 1 -> "Air hanya 2 unit per skenario. Siram hanya petak yang kering.";
                case 2 -> "needs_water() membaca petak aktif. water() pada petak lembap membuang air.";
                default -> "for x in range(4):\n    if needs_water():\n        # siram di sini\n    # lalu gerak ke petak berikutnya";
            };

            case FIVE -> switch (tier) {
                case 1 -> "Posisi petak kering berubah di tiga skenario. Jangan menghafal posisi satu skenario.";
                case 2 -> "Gabungkan loop for untuk memeriksa keempat petak dan sensor needs_water() sebelum water().";
                default -> "for x in range(4):\n    if needs_water():\n        # siram petak kering\n    # pindah east bila belum di petak terakhir";
            };

            case SIX -> switch (tier) {
                case 1 -> "Ketiga bed dikerjakan dengan cara yang sama, hanya arahnya berbeda. Jadikan rutinitas satu bed sebuah fungsi.";
                case 2 -> "def rawat_bed(arah): menerima arah sebagai parameter. Di tiap petak, panggil plant() hanya jika can_plant() True.";
                default -> "def rawat_bed(arah):\n    for i in range(6):\n        move(arah)\n        # tanam bila bisa\n\nrawat_bed(\"east\")\n# naik dua langkah lewat (6,1), lalu bed berikutnya ke barat";
            };

            case SEVEN -> switch (tier) {
                case 1 -> "Simpan daftar katup dari get_targets(), lalu kunjungi satu per satu dengan for.";
                case 2 -> "Tiap katup berupa tuple (x, y). tx, ty = tujuan memecahnya; bandingkan dengan get_pos() untuk memilih arah.";
                default -> "def pergi_ke(tujuan):\n    tx, ty = tujuan\n    x, y = get_pos()\n    while x < tx:\n        move(\"east\")\n        x += 1\n    # lanjutkan untuk west, north, south";
            };

            case EIGHT -> switch (tier) {
                case 1 -> "Rover terus kembali ke petak yang sama. Ingat petak mana saja yang sudah dikunjungi.";
                case 2 -> "Buat dikunjungi = set(). Tambahkan get_pos() saat masuk petak, dan jangan masuk lagi ke petak yang sudah ada di set.";
                default -> "dikunjungi = set()\n\ndef jelajah():\n    dikunjungi.add(get_pos())\n    # cek pintu, lalu coba 4 arah\n    # setelah move(arah) berhasil: jika get_pos() sudah dikunjungi, mundur";
            };

            case NINE -> switch (tier) {
                case 1 -> "Coba-coba menghabiskan aksi. Hitung rute terpendek dulu di kepala program, baru gerakkan rover.";
                case 2 -> "Pencarian melebar (BFS): ambil petak dari antrean, masukkan tetangga yang belum dikenal dan tidak is_blocked(x, y).";
                default -> "antrean = [awal]\nasal = {awal: None}\ni = 0\nwhile i < len(antrean):\n    x, y = antrean[i]\n    i += 1\n    # catat asal tiap tetangga baru, lalu telusuri balik dari pompa";
            };

            case B1 -> switch (tier) {
                case 1 -> "Semua empat ujung akar bercabang dari batang tengah x=3. Kunjungi ujungnya, cek air, lalu kembali ke batang.";
                case 2 -> "Buat fungsi def dengan parameter arah pergi, arah pulang, dan jumlah langkah agar kode cabang tidak berulang.";
                default -> "def rawat_cabang(pergi, pulang, panjang):\n    for i in range(panjang):\n        move(pergi)\n    # cek needs_water() lalu kembali dengan arah pulang";
            };

            case B2 -> switch (tier) {
                case 1 -> "Lorong ini hanya punya satu jalur. Simpan urutan arahnya di sebuah list, lalu jalankan berurutan dengan for.";
                case 2 -> "move(arah) memakai 1 aksi. Panggil needs_water() (gratis) di setiap petak baru; jika True, panggil water().";
                default -> "rute = [\"east\", \"east\", \"east\", \"north\"]  # lanjutkan\nfor arah in rute:\n    move(arah)\n    # cek air di sini\n# Lebih ringkas: [(\"east\", 3), (\"north\", 2), ...] dengan for arah, langkah in rute";
            };

            case B3 -> switch (tier) {
                case 1 -> "Pakai while untuk terus melangkah selama jalan masih terbuka, jadi panjang tiap cabang tidak perlu dihitung.";
                case 2 -> "move(\"north\") bernilai True saat berhasil dan False saat mentok. Cek needs_water() di tiap petak, juga saat bergerak ke timur.";
                default -> "def cek_cabang():\n    while move(\"north\"):\n        pass  # siram bila kering\n    while move(\"south\"):\n        pass\n# panggil cek_cabang(), lalu geser ke timur";
            };

            case B4 -> switch (tier) {
                case 1 -> "Pulang dengan while membuat rover kebablasan ke cabang seberang. Hitung langkah saat maju, lalu mundur tepat sebanyak itu.";
                case 2 -> "Naikkan langkah += 1 hanya saat move(arah) berhasil. Kirim angkanya dengan return dan pakai for _ in range(n) untuk mundur.";
                default -> "def ke_ujung(arah):\n    langkah = 0\n    while move(arah):\n        langkah += 1\n        # siram bila kering\n    return langkah\n\n# n = ke_ujung(\"north\"), lalu mundur n langkah ke selatan";
            };
        };
    }

    private com.marsreboot.content.PuzzleDefinition contentDefinition() {
        return PuzzleCatalog.createPuzzle(
            switch (this) {
                case ONE -> "puzzle-1";
                case TWO -> "puzzle-2";
                case THREE -> "puzzle-3";
                case FOUR -> "puzzle-4";
                case FIVE -> "puzzle-5";
                case SIX -> "puzzle-6";
                case SEVEN -> "puzzle-7";
                case EIGHT -> "puzzle-8";
                case NINE -> "puzzle-9";
                case B1 -> "puzzle-b1";
                case B2 -> "puzzle-b2";
                case B3 -> "puzzle-b3";
                case B4 -> "puzzle-b4";
            },
            1,
            1
        );
    }

    public RobotSimulation.Fixture fixture() { return fixture(0); }

    public RobotSimulation.Fixture fixture(int index) {
        scenarioId(index); // Validate before creating content.

        com.marsreboot.content.ScenarioFixture scenario =
            contentDefinition().getScenarios().get(index);

        Map<RobotSimulation.Position, RobotSimulation.Crop> crops =
            new HashMap<>();

        Set<RobotSimulation.Position> blocked = new HashSet<>();
        Set<RobotSimulation.Position> targets = new HashSet<>();
        Set<RobotSimulation.Position> dry = new HashSet<>();

        for (com.marsreboot.content.TileFixture tile : scenario.getTiles()) {
            RobotSimulation.Position position =
                new RobotSimulation.Position(tile.getX(), tile.getY());

            if (!tile.isPassable()) {
                blocked.add(position);
                continue;
            }

            switch (tile.getCropState()) {
                case EMPTY -> {
                    // No crop on this tile.
                }
                case YOUNG -> {
                    crops.put(position, RobotSimulation.Crop.YOUNG);
                }
                case RIPE -> {
                    crops.put(position, RobotSimulation.Crop.RIPE);
                    targets.add(position);
                }
            }

            if (tile.needsWater()) {
                dry.add(position);
            }
        }

        int width = scenario.getWidth();
        Set<RobotSimulation.Position> plant = new HashSet<>();
        for (int tile : scenario.getPlantTiles()) plant.add(new RobotSimulation.Position(tile % width, tile / width));
        List<RobotSimulation.Position> activate = new ArrayList<>();
        for (int tile : scenario.getActivateTiles()) activate.add(new RobotSimulation.Position(tile % width, tile / width));

        return new RobotSimulation.Fixture(
            scenario.getWidth(),
            scenario.getHeight(),
            new RobotSimulation.Position(
                scenario.getRobotStartX(),
                scenario.getRobotStartY()
            ),
            crops,
            blocked,
            targets,
            scenario.getActionLimit(),
            scenario.getApiCallLimit(),
            dry,
            scenario.getInitialWaterSupply(),
            plant,
            activate
        );
    }

    public String starter() {
        if (this == ONE) return "# Panen tanaman di petak ini.\nharvest()\n# Geser ke timur, panen lagi.\n";

        if (this == FOUR) return "# Dua skenario, satu kode. Periksa petak kering sebelum water().\nfor x in range(4):\n    # Gunakan needs_water() di sini.\n    if x < 3:\n        move(\"east\")\n";

        if (this == THREE) return "# Panen hanya yang matang; can_harvest() membaca petak aktif.\nfor x in range(4):\n    # Periksa sensor sebelum harvest().\n    if x < 3:\n        move(\"east\")\n";

        if (this == FIVE) {
            return "# Kebun Berubah: 3 skenario berbeda, 1 kode yang sama.\n"
                + "# Gunakan loop for dan needs_water() agar lulus semua skenario.\n"
                + "for x in range(4):\n"
                + "    # Periksa sensor air di sini.\n"
                + "    if x < 3:\n"
                + "        move(\"east\")\n";
        }

        if (this == SIX) {
            return "# Rutinitas Perawatan (P6): tiga bed tanam, mulai dari (0, 0).\n"
                + "# Buat fungsi dengan parameter arah agar rutinitas satu bed bisa dipakai ulang.\n"
                + "def rawat_bed(arah):\n"
                + "    for i in range(6):\n"
                + "        move(arah)\n"
                + "        # Tanam bibit bila can_plant() bernilai True.\n"
                + "\n"
                + "rawat_bed(\"east\")\n"
                + "# Naik ke bed berikutnya lewat (6, 1), lalu panggil rawat_bed lagi.\n"
                + "";
        }

        if (this == SEVEN) {
            return "# Periksa Jalur Pompa (P7): get_targets() memberi list tuple (x, y).\n"
                + "katup = get_targets()\n"
                + "print(katup)\n"
                + "\n"
                + "def pergi_ke(tujuan):\n"
                + "    tx, ty = tujuan\n"
                + "    x, y = get_pos()\n"
                + "    # Bergerak east/west sampai x == tx, lalu north/south sampai y == ty.\n"
                + "\n"
                + "# Kunjungi tiap katup, lalu activate().\n"
                + "";
        }

        if (this == EIGHT) {
            return "# Lorong Buntu (P8): cari pintu keluar tanpa peta. Kode ini punya bug!\n"
                + "# Rover bolak-balik terus sampai batas aksi. Temukan dan perbaiki.\n"
                + "balik = {\"north\": \"south\", \"east\": \"west\", \"south\": \"north\", \"west\": \"east\"}\n"
                + "\n"
                + "def jelajah():\n"
                + "    if get_pos() in get_targets():\n"
                + "        activate()\n"
                + "        return True\n"
                + "    for arah in [\"north\", \"east\", \"south\", \"west\"]:\n"
                + "        if move(arah):\n"
                + "            if jelajah():\n"
                + "                return True\n"
                + "            move(balik[arah])\n"
                + "    return False\n"
                + "\n"
                + "jelajah()\n"
                + "";
        }

        if (this == NINE) {
            return "# Pulihkan Pompa Utama (P9): batas aksi = rute terpendek + 1.\n"
                + "# is_blocked(x, y) gratis: rencanakan rute dulu, baru bergerak.\n"
                + "pompa = get_targets()[0]\n"
                + "awal = get_pos()\n"
                + "antrean = [awal]\n"
                + "asal = {awal: None}\n"
                + "# Ambil petak dari antrean satu per satu, periksa 4 tetangga dengan is_blocked().\n"
                + "";
        }

        if (this == B1) {
            return "# Akar Kebun (B1): peta 7x5, mulai dari (3, 4).\n"
                + "# Kunjungi ujung akar, siram hanya yang kering (2 air/skenario).\n"
                + "def rawat_cabang(pergi, pulang, panjang):\n"
                + "    for i in range(panjang):\n"
                + "        move(pergi)\n"
                + "    # Periksa needs_water(), siram bila kering, lalu kembali ke batang.\n"
                + "\n"
                + "move(\"south\")\n";
        }

        if (this == B2) {
            return "# Jalur Patroli (B2): satu lorong panjang, mulai dari (0, 0).\n"
                + "# Simpan urutan arah di list, lalu susuri dengan for (3 air/skenario).\n"
                + "rute = [\"east\", \"east\", \"east\", \"north\"]  # lanjutkan rutenya\n"
                + "for arah in rute:\n"
                + "    move(arah)\n"
                + "    # Periksa needs_water() di sini.\n";
        }

        if (this == B3) {
            return "# Sampai Mentok (B3): cabang buntu ke utara, panjangnya berbeda.\n"
                + "# move() mengembalikan False saat menabrak dinding (tetap 1 aksi).\n"
                + "while move(\"north\"):\n"
                + "    # Periksa needs_water() di setiap petak.\n"
                + "    pass\n";
        }

        if (this == B4) {
            return "# Hitung Langkah (B4): cabang ke utara DAN selatan dari lorong tengah y=2.\n"
                + "def ke_ujung(arah):\n"
                + "    langkah = 0\n"
                + "    # Maju dengan while move(arah), hitung langkah, siram yang kering.\n"
                + "    return langkah\n"
                + "\n"
                + "move(\"east\")\n";
        }

        return "# Panen empat tanaman. Coba gunakan for.\nfor x in range(4):\n    harvest()\n    # Bergerak east jika masih ada petak berikutnya.\n";
    }

    public String reference() {
        if (this == FOUR || this == FIVE) return "for x in range(4):\n    if needs_water():\n        water()\n    if x < 3:\n        move(\"east\")";

        if (this == SIX) {
            return "def rawat_bed(arah):\n"
                + "    for i in range(6):\n"
                + "        move(arah)\n"
                + "        if can_plant():\n"
                + "            plant()\n"
                + "\n"
                + "def naik():\n"
                + "    move(\"north\")\n"
                + "    move(\"north\")\n"
                + "\n"
                + "rawat_bed(\"east\")\n"
                + "naik()\n"
                + "rawat_bed(\"west\")\n"
                + "naik()\n"
                + "rawat_bed(\"east\")";
        }

        if (this == SEVEN) {
            return "def pergi_ke(tujuan):\n"
                + "    tx, ty = tujuan\n"
                + "    x, y = get_pos()\n"
                + "    while x < tx:\n"
                + "        move(\"east\")\n"
                + "        x += 1\n"
                + "    while x > tx:\n"
                + "        move(\"west\")\n"
                + "        x -= 1\n"
                + "    while y < ty:\n"
                + "        move(\"north\")\n"
                + "        y += 1\n"
                + "    while y > ty:\n"
                + "        move(\"south\")\n"
                + "        y -= 1\n"
                + "\n"
                + "for titik in get_targets():\n"
                + "    pergi_ke(titik)\n"
                + "    activate()";
        }

        if (this == EIGHT) {
            return "dikunjungi = set()\n"
                + "balik = {\"north\": \"south\", \"east\": \"west\", \"south\": \"north\", \"west\": \"east\"}\n"
                + "\n"
                + "def jelajah():\n"
                + "    dikunjungi.add(get_pos())\n"
                + "    if get_pos() in get_targets():\n"
                + "        activate()\n"
                + "        return True\n"
                + "    for arah in [\"north\", \"east\", \"south\", \"west\"]:\n"
                + "        if move(arah):\n"
                + "            if get_pos() not in dikunjungi and jelajah():\n"
                + "                return True\n"
                + "            move(balik[arah])\n"
                + "    return False\n"
                + "\n"
                + "jelajah()";
        }

        if (this == NINE) {
            return "def cari_rute(awal, tujuan):\n"
                + "    langkah = {\"north\": (0, 1), \"east\": (1, 0), \"south\": (0, -1), \"west\": (-1, 0)}\n"
                + "    antrean = [awal]\n"
                + "    asal = {awal: None}\n"
                + "    i = 0\n"
                + "    while i < len(antrean):\n"
                + "        x, y = antrean[i]\n"
                + "        i += 1\n"
                + "        for arah, (dx, dy) in langkah.items():\n"
                + "            berikut = (x + dx, y + dy)\n"
                + "            if berikut not in asal and not is_blocked(berikut[0], berikut[1]):\n"
                + "                asal[berikut] = ((x, y), arah)\n"
                + "                antrean.append(berikut)\n"
                + "    rute = []\n"
                + "    titik = tujuan\n"
                + "    while asal[titik] is not None:\n"
                + "        titik, arah = asal[titik]\n"
                + "        rute.append(arah)\n"
                + "    rute.reverse()\n"
                + "    return rute\n"
                + "\n"
                + "for arah in cari_rute(get_pos(), get_targets()[0]):\n"
                + "    move(arah)\n"
                + "activate()";
        }

        if (this == B1) {
            return "def rawat_cabang(pergi, pulang, panjang):\n"
                + "    for i in range(panjang):\n"
                + "        move(pergi)\n"
                + "    if needs_water():\n"
                + "        water()\n"
                + "    for i in range(panjang):\n"
                + "        move(pulang)\n"
                + "\n"
                + "move(\"south\")\n"
                + "rawat_cabang(\"west\", \"east\", 3)\n"
                + "rawat_cabang(\"east\", \"west\", 3)\n"
                + "move(\"south\")\n"
                + "move(\"south\")\n"
                + "rawat_cabang(\"east\", \"west\", 3)\n"
                + "rawat_cabang(\"south\", \"north\", 1)";
        }

        if (this == B2) {
            return "rute = [(\"east\", 3), (\"north\", 2), (\"west\", 3), (\"north\", 2), (\"east\", 6), (\"south\", 4), (\"west\", 1)]\n"
                + "for arah, langkah in rute:\n"
                + "    for i in range(langkah):\n"
                + "        move(arah)\n"
                + "        if needs_water():\n"
                + "            water()";
        }

        if (this == B3) {
            return "def periksa():\n"
                + "    if needs_water():\n"
                + "        water()\n"
                + "\n"
                + "for cabang in range(4):\n"
                + "    while move(\"north\"):\n"
                + "        periksa()\n"
                + "    while move(\"south\"):\n"
                + "        pass\n"
                + "    if cabang < 3:\n"
                + "        move(\"east\")\n"
                + "        periksa()\n"
                + "        move(\"east\")\n"
                + "        periksa()";
        }

        if (this == B4) {
            return "def ke_ujung(arah):\n"
                + "    langkah = 0\n"
                + "    while move(arah):\n"
                + "        langkah += 1\n"
                + "        if needs_water():\n"
                + "            water()\n"
                + "    return langkah\n"
                + "\n"
                + "def kembali(arah, langkah):\n"
                + "    for i in range(langkah):\n"
                + "        move(arah)\n"
                + "\n"
                + "for i in range(3):\n"
                + "    move(\"east\")\n"
                + "    kembali(\"south\", ke_ujung(\"north\"))\n"
                + "    kembali(\"north\", ke_ujung(\"south\"))\n"
                + "    if i < 2:\n"
                + "        move(\"east\")";
        }

        if (this == ONE) return "harvest()\nmove(\"east\")\nharvest()";

        if (this == THREE) return "for x in range(4):\n    if can_harvest():\n        harvest()\n    if x < 3:\n        move(\"east\")";

        return "for x in range(4):\n    harvest()\n    if x < 3:\n        move(\"east\")";
    }
}
