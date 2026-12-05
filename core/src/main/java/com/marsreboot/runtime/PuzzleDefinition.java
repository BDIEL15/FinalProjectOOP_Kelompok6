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
<<<<<<< Updated upstream
    ONE(1, 2), TWO(2, 4), THREE(3, 4), FOUR(4, 4), FIVE(5, 4);
    private final int number, columns;
=======
    ONE(1, "P1", 2, 1),
    TWO(2, "P2", 4, 1),
    THREE(3, "P3", 4, 1),
    FOUR(4, "P4", 4, 1),
    FIVE(5, "P5", 4, 1),
    SIX(6, "P6", 3, 2),
    SEVEN(7, "P7", 3, 2),
    EIGHT(8, "P8", 3, 3),
    NINE(9, "P9", 4, 2),
    B1(0, "B1", 7, 5);
>>>>>>> Stashed changes

    PuzzleDefinition(int number, int columns) {
        this.number = number;
        this.columns = columns;
    }

    public int number() { return number; }
    public int columns() { return columns; }
<<<<<<< Updated upstream

    public int targetCount() {
        return switch (this) {
            case THREE, FOUR, FIVE -> 2;
=======
    public int rows() { return rows; }

    /** Single source of truth for unlock order. */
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
            case B1 -> NINE;
        };
    }

    public int targetCount() {
        return switch (this) {
>>>>>>> Stashed changes
            case ONE, TWO -> columns;
            case THREE, FOUR, FIVE, SIX, SEVEN, B1 -> 2;
            case EIGHT, NINE -> 1;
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
<<<<<<< Updated upstream
=======
            case SIX -> 14;
            case SEVEN -> 8;
            case EIGHT -> 12;
            case NINE -> 10;
            case B1 -> 50;
>>>>>>> Stashed changes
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

<<<<<<< Updated upstream
    public boolean watering() { return this == FOUR || this == FIVE; }
=======
    public boolean watering() {
        return this == FOUR || this == FIVE || this == SIX || this == SEVEN || this == EIGHT || this == NINE || this == B1;
    }

>>>>>>> Stashed changes
    public boolean rejectsYoungHarvest() { return this == THREE; }

    public EvaluationStrategy evaluationStrategy() {
        return switch (this) {
            case ONE, TWO-> new HarvestEvaluation();
            case THREE -> new MatureHarvestEvaluation(new HarvestEvaluation());
<<<<<<< Updated upstream
            case FOUR, FIVE -> new IrrigationEvaluation();
        };
    }

=======
            case FOUR, FIVE, SIX, SEVEN, EIGHT, NINE, B1 -> new IrrigationEvaluation();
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
        };
    }

    /** Limits for one attempt, worded for players. */
    public String limits() {
        if (!watering()) return actionLimit() + " aksi";
        return actionLimit() + " aksi dan " + fixture().waterSupply() + " air per skenario, "
            + scenarioCount() + " skenario";
    }

    /** Robot functions that are useful for this puzzle. */
    public List<String> apiReference() {
        List<String> api = new ArrayList<>();
        if (watering()) {
            api.add("needs_water() - cek petak kering (gratis)");
            api.add("water() - siram petak (1 aksi, 1 air)");
        } else {
            api.add("harvest() - panen petak aktif (1 aksi)");
            if (this == THREE) api.add("can_harvest() - cek tanaman matang (gratis)");
        }
        api.add("move(\"east\") - gerak satu petak (1 aksi). Arah lain: west, north, south");
        api.add("get_pos() - posisi rover (x, y) (gratis)");
        return api;
    }

>>>>>>> Stashed changes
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

<<<<<<< Updated upstream
=======
        if (this == SIX) {
            return "Siram petak kering di kebun 3x2 (2 baris) pada dua skenario. Buat fungsi def water_row(direction) agar bisa dipakai ulang.";
        }

        if (this == SEVEN) {
            return "Simpan langkah arah dalam list dan gunakan loop for untuk menyusuri jalur 3x2 lalu siram petak target di dua skenario.";
        }

        if (this == EIGHT) {
            return "Buat visited set untuk mencatat posisi pada peta 3x3, lewati jalur/lorong buntu, dan siram target di dua skenario.";
        }

        if (this == NINE) {
            return "Buat fungsi bantu dengan def dan gunakan loop for pada peta 4x2 untuk menuju dan menyiram pompa di dua skenario.";
        }

        if (this == B1) {
            return "Siram ujung akar kering di peta 7x5 pada dua skenario dengan satu kode. Air 2 unit dan 36 aksi/skenario; coba pakai fungsi def untuk tiap cabang.";
        }

>>>>>>> Stashed changes
        if (this == TWO) {
            return "Panen empat tanaman. Latihan for; penggunaan loop belum dinilai otomatis.";
        }

        return "Panen dua tanaman matang.";
    }

    /** Field-log story notes (3 lines) shown in the [J] log for this puzzle. */
    public List<String> logNotes() {
        return switch (this) {
            case ONE -> List.of(
                "Lokasi: Bio-Dome sektor timur. Dua tanaman matang masih bisa diselamatkan.",
                "Rover menunggu perintah. Klik rover untuk membuka editor kode.",
                "Batas: " + actionLimit() + " aksi. Perintah pertama: harvest() dan move()."
            );

            case TWO -> List.of(
                "Panen pertama berhasil, tetapi ada empat tanaman berjajar di bed.",
                "Menulis perintah yang sama empat kali melelahkan. Ulangi dengan for.",
                "Batas: " + actionLimit() + " aksi. Loop adalah latihan; penggunaannya belum dinilai otomatis."
            );

            case THREE -> List.of(
                "Sebagian tanaman masih muda. Memanennya sekarang merusak kebun.",
                "Sensor can_harvest() membaca petak aktif tanpa memakai aksi.",
                "Batas: " + actionLimit() + " aksi. Mencoba panen tanaman muda membuat percobaan gagal."
            );

            case FOUR -> List.of(
                "Panel air menunjukkan jatah terbatas: 2 unit per skenario.",
                "Hanya sebagian petak yang kering, dan posisinya berbeda di tiap skenario.",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario. Satu kode harus lulus keduanya."
            );

            case FIVE -> List.of(
                "Kebun berubah: posisi petak kering berbeda di tiga skenario (p5-a, p5-b, p5-c).",
                "Program yang menghafal satu posisi akan gagal. Generalisasikan dengan loop for dan needs_water().",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario. Satu kode harus lulus ketiganya."
            );
<<<<<<< Updated upstream
=======

            case SIX -> List.of(
                "Kebun sekarang memiliki 2 baris (3x2). Pola perawatan tiap baris sama, hanya arahnya yang berbeda.",
                "Buat fungsi def dengan parameter arah agar kamu tidak menulis loop yang sama dua kali.",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario. Latihan fungsi def belum dinilai otomatis."
            );

            case SEVEN -> List.of(
                "Jalur pompa berbentuk peta 3x2 pada dua skenario.",
                "Simpan urutan langkah dalam list lalu jalankan lewat loop for untuk memeriksa petak kering.",
                "Batas: " + actionLimit() + " aksi dan " + fixture().waterSupply() + " air per skenario (2 skenario)."
            );

            case EIGHT -> List.of(
                "Peta 3x3 memiliki percabangan dan lorong buntu; menabrak petak terhalang memakai 1 aksi dan mengembalikan False.",
                "Implementasikan visited = set() dan catat posisi dengan visited.add(get_pos()) saat menelusuri jalur.",
                "Batas: " + actionLimit() + " aksi dan " + fixture().waterSupply() + " air per skenario (2 skenario)."
            );

            case NINE -> List.of(
                "Titik pompa utama pada peta 4x2 berbeda di tiap skenario.",
                "Susun fungsi bantu dengan def agar gerak dan pengecekan air lewat for loop lebih rapi dan efisien.",
                "Batas: " + actionLimit() + " aksi dan " + fixture().waterSupply() + " air per skenario (2 skenario)."
            );

            case B1 -> List.of(
                "Saluran akar Bio-Dome membentuk jaringan 7x5 dari batang atas (3,4) ke empat ujung cabang.",
                "Petak di luar jalur akar terhalang: move() ke dinding mengembalikan False dan tetap memakai 1 aksi.",
                "Batas: " + actionLimit() + " aksi dan 2 air per skenario (b1-a, b1-b). Latihan fungsi def belum dinilai otomatis."
            );
>>>>>>> Stashed changes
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
<<<<<<< Updated upstream
=======

            case SIX -> switch (tier) {
                case 1 -> "Baris bawah bergerak ke timur (\"east\"), naik satu langkah (\"north\"), lalu baris atas ke barat (\"west\").";
                case 2 -> "Gunakan def water_row(direction): untuk mengecek needs_water() dan move(direction) sepanjang 3 petak.";
                default -> "def water_row(direction):\n    for i in range(3):\n        if needs_water():\n            # siram di sini\n        if i < 2:\n            move(direction)";
            };

            case SEVEN -> switch (tier) {
                case 1 -> "Mulai dari (0, 0) di peta 3x2; pastikan urutan langkah mencakup target di kedua skenario.";
                case 2 -> "Gunakan list steps dan loop for untuk memanggil move(direction) lalu cek needs_water().";
                default -> "steps = [\"east\", \"east\", \"north\", \"west\"]\nfor direction in steps:\n    move(direction)\n    if needs_water():\n        water()";
            };

            case EIGHT -> switch (tier) {
                case 1 -> "Mulai dari (0, 0) di peta 3x3; perhatikan jalur buntu lalu kunjungi target di kedua skenario.";
                case 2 -> "Buat visited = set(), panggil visited.add(get_pos()) di dalam loop, lalu move(direction) dan cek needs_water().";
                default -> "visited = set()\nfor direction in directions:\n    visited.add(get_pos())\n    move(direction)\n    if needs_water():\n        water()";
            };

            case NINE -> switch (tier) {
                case 1 -> "Posisi target pompa berbeda di kedua skenario pada peta 4x2.";
                case 2 -> "Buat fungsi step_and_water(direction) dengan def, lalu panggil di dalam for loop untuk rute yang dibutuhkan.";
                default -> "def step_and_water(direction):\n    move(direction)\n    if needs_water():\n        water()";
            };

            case B1 -> switch (tier) {
                case 1 -> "Semua empat ujung akar bercabang dari batang tengah x=3. Kunjungi ujungnya, cek air, lalu kembali ke batang.";
                case 2 -> "Buat fungsi def dengan parameter arah pergi, arah pulang, dan jumlah langkah agar kode cabang tidak berulang.";
                default -> "def rawat_cabang(pergi, pulang, panjang):\n    for i in range(panjang):\n        move(pergi)\n    # cek needs_water() lalu kembali dengan arah pulang";
            };
>>>>>>> Stashed changes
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
<<<<<<< Updated upstream
=======
                case SIX -> "puzzle-6";
                case SEVEN -> "puzzle-7";
                case EIGHT -> "puzzle-8";
                case NINE -> "puzzle-9";
                case B1 -> "puzzle-b1";
>>>>>>> Stashed changes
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
            scenario.getInitialWaterSupply()
        );
    }

    public String starter() {
        if (this == ONE) return reference();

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

<<<<<<< Updated upstream
=======
        if (this == SIX) {
            return "# Rutinitas Perawatan: kebun 3x2 (2 baris), 2 air/skenario.\n"
                + "# Lengkapi fungsi ini lalu panggil untuk baris bawah dan atas.\n"
                + "def water_row(direction):\n"
                + "    for i in range(3):\n"
                + "        # Cek needs_water() lalu water() di sini.\n"
                + "        if i < 2:\n"
                + "            move(direction)\n"
                + "\n"
                + "water_row(\"east\")\n"
                + "move(\"north\")\n"
                + "# Panggil water_row untuk baris atas (sesuai arahnya)\n";
        }

        if (this == SEVEN) {
            return "# Periksa Jalur Pompa (3x2, 2 skenario).\n"
                + "# Simpan arah dalam list lalu gunakan loop for untuk gerak dan cek needs_water().\n"
                + "steps = [\"east\", \"east\", \"north\"]\n\n"
                + "if needs_water():\n"
                + "    water()\n\n"
                + "for direction in steps:\n"
                + "    # Gerakkan rover dengan move(direction) lalu cek needs_water()\n";
        }

        if (this == EIGHT) {
            return "# Lorong Buntu (3x3, 2 skenario).\n"
                + "# Buat visited set untuk mencatat posisi yang sudah dikunjungi.\n"
                + "directions = [\"north\", \"north\", \"south\", \"east\", \"east\", \"north\", \"south\", \"south\"]\n\n"
                + "# Buat visited = set() di sini\n\n"
                + "for direction in directions:\n"
                + "    # Catat posisi dengan visited.add(get_pos()),\n"
                + "    # panggil move(direction), lalu water() jika needs_water()\n";
        }

        if (this == NINE) {
            return "# Pulihkan Pompa Utama (4x2, 2 skenario).\n"
                + "# Buat fungsi dengan def untuk gerak satu arah lalu cek needs_water() dan water().\n\n"
                + "# Tulis def step_and_water(direction): di sini\n\n"
                + "for direction in [\"east\", \"west\"]:\n"
                + "    # Ganti list arah di atas sesuai rute ke titik pompa,\n"
                + "    # lalu panggil fungsi bantumu di dalam loop ini\n";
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

>>>>>>> Stashed changes
        return "# Panen empat tanaman. Coba gunakan for.\nfor x in range(4):\n    harvest()\n    # Bergerak east jika masih ada petak berikutnya.\n";
    }

    public String reference() {
        if (this == FOUR || this == FIVE) return "for x in range(4):\n    if needs_water():\n        water()\n    if x < 3:\n        move(\"east\")";

<<<<<<< Updated upstream
=======
        if (this == SIX) {
            return "def water_row(direction):\n"
                + "    for i in range(3):\n"
                + "        if needs_water():\n"
                + "            water()\n"
                + "        if i < 2:\n"
                + "            move(direction)\n"
                + "\n"
                + "water_row(\"east\")\n"
                + "move(\"north\")\n"
                + "water_row(\"west\")";
        }

        if (this == SEVEN) {
            return "steps = [\"east\", \"east\", \"north\", \"west\"]\n\n"
                + "if needs_water():\n"
                + "    water()\n\n"
                + "for direction in steps:\n"
                + "    move(direction)\n"
                + "    if needs_water():\n"
                + "        water()";
        }

        if (this == EIGHT) {
            return "directions = [\"north\", \"north\", \"south\", \"east\", \"east\", \"north\", \"south\", \"south\"]\n"
                + "visited = set()\n\n"
                + "for direction in directions:\n"
                + "    visited.add(get_pos())\n"
                + "    move(direction)\n"
                + "    if needs_water():\n"
                + "        water()";
        }

        if (this == NINE) {
            return "def step_and_water(direction):\n"
                + "    move(direction)\n"
                + "    if needs_water():\n"
                + "        water()\n\n"
                + "for direction in [\"east\", \"east\", \"east\", \"north\", \"west\", \"west\"]:\n"
                + "    step_and_water(direction)";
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

>>>>>>> Stashed changes
        if (this == ONE) return "harvest()\nmove(\"east\")\nharvest()";

        if (this == THREE) return "for x in range(4):\n    if can_harvest():\n        harvest()\n    if x < 3:\n        move(\"east\")";

        return "for x in range(4):\n    harvest()\n    if x < 3:\n        move(\"east\")";
    }
}
