# Alur dan Tugas Final Project Maze Escape

## 1. Gambaran Umum

Final Project ini meminta mahasiswa membuat game labirin desktop menggunakan Java Swing. Tim berisi 2 atau 3 orang dan mengerjakan proyek selama tiga minggu.

Tampilan game sudah disediakan oleh starter. Pemain harus:

- Memulai dari kotak **S** sebagai entrance.
- Bergerak ke kotak terbuka sampai mencapai kotak **E** sebagai exit.
- Menggunakan Hint untuk melihat Ghost AE86 melintasi jalur terpendek menuju
  exit.
- Melakukan restart untuk mengulang permainan.
- Menambahkan satu fitur kecil yang membantu kebutuhan pemain.

Implementasi repository saat ini memperluas starter menjadi game arcade
bertema balapan malam. Restart dan Next Course membuat layout maze baru,
sementara Hint menjalankan animasi Ghost, bukan lagi marker statis pada tile.
Saat aplikasi dibuka, Title Screen menahan input permainan sampai pemain
menekan tombol atau mengklik layar.

Pengerjaan utamanya adalah mengubah starter menjadi game yang lengkap serta membuktikan perilakunya melalui tes dan penjelasan algoritma.

## 2. Perintah Membuat dan Menjalankan

Gunakan JDK 17 atau yang lebih baru.

```text
javac --release 17 -d out "@sources.txt"
java -cp "out" maze.Checks
java -cp "out" maze.MazeApp
```

Untuk menjalankan seluruh pemeriksaan milestone:

```text
java -cp "out" maze.Checks milestones
```

Setiap kali membuat atau menambah class Java, tambahkan path file tersebut ke `sources.txt`.

## 3. Struktur Program

- `MazeApp` mengatur tampilan Swing, papan labirin, tombol dan keyboard,
  Title Screen, dashboard, status, rendering lintasan, serta animasi Hint.
- `GameState` menyimpan posisi pemain, jumlah langkah, state kemenangan, dan permintaan route.
- `Maze` menyimpan peta dan menentukan apakah suatu kotak terbuka serta tetangga mana yang legal.
- `Cell` menyimpan koordinat baris dan kolom berbasis nol.
- `PathFinder` adalah interface pencarian jalur.
- `BfsFinder` harus mengimplementasikan pencarian BFS.
- `Checks` berisi pengujian model dan milestone.

Labirin diperlakukan sebagai graph:

- Setiap kotak terbuka adalah sebuah vertex.
- Dua kotak bertetangga secara ortogonal memiliki edge.
- Gerakan hanya boleh ke atas, bawah, kiri, atau kanan.
- Gerakan diagonal tidak legal.

## 4. Fitur yang Wajib Dibuat

### A. Model Tetangga pada Maze

Implementasikan `Maze.neighbours(Cell p)` pada `src/maze/Maze.java`.

Tugasnya adalah:

1. Memilih urutan tetap untuk empat arah.
2. Membuat candidate destination menggunakan `Cell.offset`.
3. Hanya memasukkan candidate jika `Maze.open` menyatakan kotak tersebut terbuka.
4. Mengembalikan list kosong apabila cell asal tertutup atau berada di luar papan.

Urutan tetangga perlu didokumentasikan karena urutan itu dapat menentukan salah satu jalur terpendek yang dipilih saat ada tie.

### B. Pergerakan pada GameState

Implementasikan `GameState.move(int dr, int dc)` pada `src/maze/GameState.java`.

Gerakan hanya boleh diterapkan apabila:

- Permainan belum menang.
- Gerakan tepat satu langkah dan arahnya legal.
- Tujuan merupakan tetangga legal dari posisi pemain.

Untuk gerakan yang diterima:

- Posisi pemain diperbarui.
- Jumlah langkah bertambah satu.
- Method mengembalikan `true`.

Untuk gerakan yang ditolak:

- Posisi dan jumlah langkah tidak berubah.
- Method mengembalikan `false`.

Dinding, batas papan, dan gerakan diagonal harus ditolak. Setelah pemain berada di exit, gerakan tambahan tidak boleh mengubah state.

Implementasikan pula perilaku restart:

- Pemain kembali ke `Maze.start`.
- Jumlah langkah kembali menjadi nol.
- Animasi Ghost Hint dan timer terkait dibersihkan oleh UI.

### C. BFS dan Rute Terpendek

Implementasikan `BfsFinder.path(Maze maze, Cell from, Cell to)` pada `src/maze/BfsFinder.java`.

Contract pencarian:

- Route dimulai dari `from` dan diakhiri di `to`.
- Route disimpan dalam urutan langkah yang dijalani.
- Panjang gerakan route adalah `route.size() - 1`.
- Apabila `from` sama dengan `to`, kembalikan route singleton.
- Apabila exit tidak dapat dicapai, kembalikan list kosong.
- Discovery dan queue harus lokal pada setiap pemanggilan agar pencarian baru tidak memakai hasil lama.

Langkah implementasi BFS:

1. Gunakan `ArrayDeque<Cell>` sebagai FIFO queue.
2. Simpan cell yang sudah discovered.
3. Tandai `from` sebagai discovered dan masukkan ke queue.
4. Keluarkan cell terdepan satu per satu.
5. Jika cell tersebut adalah `to`, hentikan pencarian.
6. Telusuri tetangga dari urutan yang ditetapkan pada `Maze.neighbours`.
7. Tetapkan parent hanya pada saat tetangga pertama kali discovered.
8. Jika queue habis dan target tidak ditemukan, kembalikan list kosong.

Setelah target ditemukan, rekonstruksi route:

1. Mulai dari `to`.
2. Ikuti parent sampai mencapai `from`.
3. Balik urutan cell.

Jangan menandai semua tetangga discovered pada saat removal parent karena itu dapat menyebabkan discovery berulang dan parent yang tidak stabil. Tandai tetangga saat memasukkannya ke queue.

## 5. Integrasi Hint

Pada `MazeApp`:

- Tombol **Hint** memanggil `GameState.route` untuk mendapatkan shortest path
  dari posisi pemain saat ini menuju exit.
- Jika route ditemukan, Ghost AE86 bergerak mengikuti cell-cell route. Hint
  tidak mengubah posisi pemain atau jumlah moves.
- Ghost menyisakan sampai lima afterimage dan jejak angin; seluruh efek
  memudar selama 600 ms setelah tiba di exit.
- Route yang kosong atau Hint yang tidak tersedia menghasilkan pesan status
  yang sesuai.
- Hint dapat digunakan dua kali per course. Restart membuat course baru dan
  membersihkan animasi Hint yang aktif.
- Gerakan legal pemain juga membatalkan Ghost yang sedang berjalan.
- Kunci panah, WASD, dan tombol arah memakai logika gerakan yang sama. H
  memanggil Hint dan R melakukan restart.
- Title Screen dibuka sebelum game dapat dikontrol; tombol apa pun atau klik
  menutup overlay dan memulai permainan.

## 6. Fitur Tambahan Kecil

Pilih satu improvement yang dapat diselesaikan dalam sekitar satu sesi. Sebelum implementasi, tuliskan:

- Siapa pemain sasaran.
- Kesulitan yang mereka hadapi.
- Dua pilihan treatment.
- Treatment yang dipilih dan alasannya.
- Satu pass condition yang dapat diuji.

Contoh fitur:

- Menampilkan panduan arah berikutnya dari shortest path.
- Menampilkan ringkasan langkah pemain dan membandingkannya dengan panjang route terpendek saat victory.
- Memperjelas posisi entrance, exit, dinding, atau jalur hint.

Tingkatkan satu kebutuhan spesifik; jangan menambah banyak fitur yang memperluas scope proyek.

Catatan implementasi repository: selain fitur tambahan minimum pada tugas,
game sekarang juga memiliki generator maze dinamis, dashboard RPM / MOVES,
Water Cup dan rank A/B/C/D, variasi rintangan, efek penonton, mode Blind
Attack, Ghost Hint, serta SFX dan BGM. Rincian perilaku saat ini tersedia di
[README.md](./README.md) dan [checkpoint.md](./checkpoint.md).

## 7. Daftar Verifikasi

Perluas `test/maze/Checks.java` atau tambahkan class test yang dipanggil dari runner.

### A. Structural check

- Maze mengenali dinding.
- Maze mengenali koordinat di luar batas sebagai tidak terbuka.
- Exit adalah cell terbuka.
- Maze awal memiliki satu entrance dan satu exit.
- State awal berada pada start dengan langkah nol.

### B. Neighbour check

Uji corner, dinding, corridor, dan junction. Pastikan setiap edge legal dapat dipakai dua arah.

Contoh map:

```text
S#E
...
```

Harus menghasilkan:

- Entrance `(0,0)` mempunyai satu tetangga `(1,0)`.
- Cell `(1,1)` memiliki tetangga kiri, kanan, atas, dan bawah yang terbuka.

### C. Movement check

- Gerakan ke dinding ditolak dan langkah tetap nol.
- Gerakan legal diterapkan dan langkah bertambah satu.
- Gerakan diagonal ditolak.
- Gerakan dari entrance ke exit pada `SE` berhasil dalam satu langkah.
- Gerakan setelah menang ditolak.
- Restart mengembalikan entrance dan langkah nol.

### D. BFS check

Gunakan map dengan detour:

```text
S#E
...
```

Route dari entrance ke exit harus terdiri dari lima cell dan mempunyai empat gerakan. Hint pada entrance harus menuju bawah.

Gunakan map siklus:

```text
S.
.E
```

- Route terpendek memiliki dua gerakan.
- Kedua lintasan pertama yang mungkin sama-sama valid.
- BFS berhenti meskipun graph memiliki cycle.

Gunakan map unreachable:

```text
S#E
```

- Route harus berupa list kosong.
- UI menyatakan bahwa exit tidak dapat dicapai.

Gunakan equal endpoint:

```text
S
```

- Route direct berisi tepat satu cell.
- Panjang route sama dengan nol gerakan.

### E. Path validation

Untuk setiap route yang dikembalikan, pemeriksaan harus membuktikan:

- Cell pertama sama dengan `from`.
- Cell terakhir sama dengan `to`.
- Setiap dua cell berurutan adalah tetangga legal.
- Jumlah edge sesuai dengan panjang terpendek.

Panjang terpendek boleh memiliki lebih dari satu route. Jika route alternatif sama panjangnya, semuanya diterima selama valid.

### F. Hint lifecycle

- Meminta hint tidak mengubah posisi atau jumlah langkah.
- Hint yang valid menjalankan Ghost mengikuti route BFS; setelah tiba, efek
  memudar dan berhenti.
- Gerakan legal dan restart membatalkan Ghost serta timer terkait.
- Hint maksimal dua kali per course.
- Tombol panah dan tombol kunci menghasilkan hasil yang sama.

## 8. Keputusan Algoritma yang Harus Dipertahankan

Kelompok harus dapat menjelaskan secara lisan:

1. Mengapa FIFO queue pada BFS menjamin penemuan cell minimum move count.
2. Mengapa discovery pada saat enqueue mencegah cycle diproses berulang kali.
3. Mengapa parent link membentuk pohon atas semua discovered cell.
4. Mengapa dua urutan tetangga dapat menghasilkan hint awal yang berbeda meskipun keduanya shortest route.
5. Kompleksitas BFS untuk `V` walkable cell dan `E` edge:
   - Traversal: `O(V + E)`.
   - Storage parent dan discovered: `O(V)`.
   - Jika representasi map memakai array dua dimensi untuk seluruh board, storage menjadi `O(rows × columns)`, termasuk wall cell.

Jelaskan dan demonstrasikan satu hand trace. Gunakan map siklus `S. / .E` dan catat:

- Queue pertama dan queue setelah setiap removal.
- Cell yang pertama kali discovered.
- Parent setiap cell.
- Route yang direkonstruksi.
- Perbedaan hasil jika urutan tetangga diubah.

## 9. Playtest

Mintalah satu teman sekelas mencoba fitur tambahan tanpa instruksi atau coaching.

Catat:

- Tugas yang diberikan.
- Aksi pertama yang dilakukan pemain.
- Apa yang terjadi.
- Kendala atau kebingungan yang ditemukan.
- Satu revisi yang dilakukan atau alasan merevisi tidak dilakukan.

Jika ada revisi, mintalah pemain melakukan tugas yang sama lagi. Bukti playtest harus dimasukkan ke laporan.

## 10. Dokumen dan Submission

Siapkan repository GitHub yang dapat dibuild dari fresh checkout.

Repository harus berisi:

- Seluruh source code.
- Source test.
- `sources.txt` yang lengkap.
- Perintah build dan run.
- Commit final dan commit hash.
- Catatan desain dua halaman.

Isi halaman 1:

- UML final yang sesuai dengan code.
- Penjelasan BFS.
- BFS trace untuk satu fixture.

Isi halaman 2:

- Hasil tie-break dari dua urutan tetangga.
- Bukti FIFO dan kompleksitas.
- Hasil tes.
- Observasi playtest.
- Kontribusi anggota.

Sebelum submit:

1. Pastikan repository dapat clone dan build dari kondisi bersih.
2. Pastikan semua Java source baru masuk `sources.txt`.
3. Jalankan perintah `javac`, `maze.Checks`, dan `maze.MazeApp`.
4. Mintalah satu anggota kelompok memverifikasi checkout milik anggota lain.
5. Pastikan setiap anggota dapat menjelaskan satu keputusan code dan satu test yang dapat menangkap kesalahannya.

## 11. Timeline Pengerjaan

### Minggu 1

- Setup JDK dan repository.
- Implementasikan `Maze.neighbours`.
- Implementasikan `GameState.move`.
- Uji gerakan legal dan ilegal.
- Buat build yang dapat mencapai exit.

Checkpoint:

- Game dapat bergerak dan restart.
- Jumlah langkah benar.
- Milestone A dan B pada `Checks` lulus.

### Minggu 2

- Implementasikan BFS.
- Implementasikan parent reconstruction.
- Hubungkan route BFS ke Hint.
- Uji route shortest, endpoint sama, dan unreachable exit.
- Buat satu hand trace.

Checkpoint:

- Hint menunjukkan langkah pertama pada shortest route.
- BFS menyelesaikan map normal, cycle, dan unreachable target.
- Milestone C lulus.

### Minggu 3

- Pilih satu fitur kecil.
- Implementasikan dan uji.
- Lakukan playtest satu teman.
- Perbaiki masalah yang ditemukan.
- Lengkapi dua halaman design note.
- Lakukan final demo rehearsal.

## 12. Ringkasan Kriteria Penilaian

| Poin | Kriteria | Bukti minimum |
|---|---|---|
| 20 | Playable game | Gerakan legal dan count benar, win dan reset benar, kontrol mudah dipakai |
| 20 | Graph dan OOP | Neighbour model benar, class memiliki tanggung jawab jelas, UML cocok code |
| 25 | BFS dan hint | FIFO discovery benar, cycle ditangani, route direkonstruksi, endpoint dan failure case benar |
| 15 | Verification | Checks dapat dijalankan, trace dan tie-break dijelaskan, complexity dibuktikan |
| 10 | Creative decision | Improvement berfungsi, ada bukti playtest dan alasan |
| 10 | Team delivery | Repository reproducible, penjelasan individu, kontribusi terdokumentasi |
