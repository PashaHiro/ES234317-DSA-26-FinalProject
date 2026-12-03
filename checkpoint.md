# Checkpoint Minggu 1 - Maze Escape

## Status Agenda

Minggu 1 telah diselesaikan pada bagian:

- Setup dan menjalankan starter.
- Pemodelan maze sebagai graph.
- Implementasi tetangga legal pada `Maze`.
- Implementasi pergerakan dan penghitung langkah pada `GameState`.
- Restart untuk mengembalikan pemain ke entrance.
- Pengujian wall, boundary, gerakan diagonal, victory, dan reset.
- Build starter dan runner.

Bagian BFS/hint tetap untuk Minggu 2.

## Build dan Test

```powershell
javac --release 17 -d out "@sources.txt"
java -cp out maze.Checks
java -cp out maze.Checks milestones
java -cp out maze.MazeApp
```

## File dan Perubahannya

| File | Perubahan |
|---|---|
| `src/maze/Maze.java` | Implementasi `Maze.neighbours(Cell p)` agar mengembalikan tetangga legal dengan urutan atas, bawah, kiri, kanan. |
| `src/maze/GameState.java` | Implementasi `GameState.move(int dr, int dc)`, penghitung langkah, penolakan gerakan ilegal, dan penggunaan state kemenangan. |
| `test/maze/Checks.java` | Penambahan pemeriksaan Week 1 untuk entrance, corner, wall, boundary, corridor, junction, gerakan dua arah, victory, dan restart. |
| `.gitignore` | Mengabaikan `out/`, `.idea/`, `.vscode/`, dan file `.class` agar hasil build tidak ikut commit. |
| `sources.txt` | Tetap memuat seluruh source yang dibutuhkan build. Belum ada source Java baru pada bagian ini. |

Starter UI dan input sudah tersedia:

- `src/maze/MazeApp.java`: menampilkan P, E, wall, jumlah langkah, pesan kemenangan, tombol arah, tombol Hint, dan tombol Restart.
- Tombol panah dan tombol GUI memakai action yang sama melalui `direction(...)`.
- Restart mengembalikan posisi dan langkah melalui `GameState.reset()` serta menghapus marker hint.

## Kode Lengkap yang Ditambahkan untuk Task A

```java
/** Legal destinations one move from an open cell. */
public List<Cell> neighbours(Cell p) {
    if (!open(p)) return List.of();

    // Fixed order: up, down, left, right.
    int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    java.util.ArrayList<Cell> neighbours = new java.util.ArrayList<>(4);
    for (int[] direction : directions) {
        Cell candidate = p.offset(direction[0], direction[1]);
        if (open(candidate)) neighbours.add(candidate);
    }
    return List.copyOf(neighbours);
}
```

Urutan tetap atas, bawah, kiri, kanan membuat urutan tetangga dapat diprediksi. Urutan ini akan menentukan salah satu hint yang dipilih jika ada beberapa jalur terpendek pada Minggu 2.

## Kode Lengkap yang Ditambahkan untuk Task B

```java
/** Return true only when the move is applied. */
public boolean move(int dr, int dc) {
    if (won()) return false;
    if (Math.abs(dr) + Math.abs(dc) != 1) return false;

    Cell destination = player.offset(dr, dc);
    if (!maze.neighbours(player).contains(destination)) return false;

    player = destination;
    moves++;
    return true;
}
```

Restart menyimpan posisi awal dan menghitung langkah dari nol:

```java
public void reset() {
    player = maze.start();
    moves = 0;
}
```

Guard pada `won()` memastikan gerakan setelah mencapai exit tidak mengubah state pemain maupun jumlah langkah.

## Peta Graph Minggu 1

Fixture:

```text
S#E
...
```

- Vertex terbuka: `(0,0)`, `(1,0)`, `(1,1)`, `(1,2)`, dan `(0,2)`.
- Entrance `(0,0)` hanya mempunyai tetangga `(1,0)` karena atas dan kiri keluar papan, sedangkan kanan merupakan dinding.
- Jumlah vertex adalah lima.
- Jumlah edge yang menghubungkan mereka adalah empat pada jalur `(0,0)-(1,0)-(1,1)-(1,2)-(0,2)`.
- Perpindahan legal hanya ke atas, bawah, kiri, atau kanan. Tidak ada gerakan diagonal.

## Ringkasan Pengujian Week 1

Pemeriksaan pada `test/maze/Checks.java` mencakup:

1. Maze mengenali dinding.
2. Maze mengenali koordinat di luar batas sebagai tidak terbuka.
3. Exit merupakan cell terbuka.
4. State awal berada pada start dan langkah bernilai nol.
5. Entrance pada fixture detour mempunyai tetangga bawah.
6. Contoh corner memakai urutan tetangga bawah lalu kanan sesuai urutan tetap arah atas, bawah, kiri, kanan.
7. Contoh corridor mengembalikan tetangga horizontal yang benar.
8. Contoh junction mengembalikan tetangga yang terbuka.
9. Setiap edge legal dapat dilihat dari kedua arah.
10. Gerakan ke dinding ditolak.
11. Gerakan ke batas papan ditolak.
12. Gerakan diagonal ditolak.
13. Gerakan legal menambah langkah tepat satu.
14. Restart mengembalikan pemain ke entrance dan langkah ke nol.
15. Pada fixture `SE`, gerakan kiri dan gerakan dari luar papan tidak mengubah state.
16. Gerakan kanan menang dalam satu langkah.
17. Gerakan setelah menang diabaikan.

Contoh kode pemeriksaan milestone:

```java
require(!g.move(0, 1) && g.moves() == 0,
        "B: wall leaves state unchanged");
require(!g.move(-1, 0) && g.moves() == 0,
        "B: boundary leaves state unchanged");
require(!g.move(1, 1) && g.moves() == 0,
        "B: diagonal move leaves state unchanged");
require(g.move(1, 0) && g.moves() == 1,
        "B: legal move is applied once");

Maze oneRow = new Maze("SE");
GameState oneRowState = new GameState(oneRow, new BfsFinder());
require(oneRowState.move(0, 1) && oneRowState.moves() == 1
        && oneRowState.won(),
        "B: moving right reaches exit");
require(!oneRowState.move(0, 1) && oneRowState.moves() == 1,
        "B: further moves after victory are ignored");
```

## Commit yang Sudah Tercatat

- `46356f9 update main`
- `b39d5fc TO DO A DAN B`

## Belum Dilakukan

Agenda Minggu 1 sudah selesai pada implementasi dan pengujian. Item berikut ini sengaja ditunda untuk Minggu 2:

- Implementasi `BfsFinder.path`.
- Route terpendek dari posisi pemain.
- Integrasi marker hint pada `MazeApp`.
- Penanganan equal endpoint dan unreachable exit.
- Hand trace BFS serta pengujian algoritma.
