# Checkpoint Proyek — Akina Night Run

**Pembaruan:** 7 Desember 2026
**Status:** fitur permainan utama dan polish visual/audio telah
diimplementasikan. Ghost Car Hint sudah menggantikan highlight jalur statis.

## 1. Build dan pemeriksaan

Jalankan dari root repository menggunakan JDK 17+:

```powershell
javac --release 17 -d out "@sources.txt"
java -cp out maze.Checks
java -cp out maze.Checks milestones
java -cp out maze.MazeApp
```

`run.bat` melakukan compile dari `sources.txt`, lalu menjalankan `maze.MazeApp`.
Pemeriksaan build dan milestone terakhir lulus. Uji lifecycle headless untuk
Ghost Car juga memastikan animasi selesai, status Spotter tetap tampil, dan
restart membatalkan timer.

## 2. Title Screen

- Jendela game membuka Title Screen di atas game sebelum input permainan aktif.
- Layar menampilkan `AKINA NIGHT RUN` dengan neon glow, subtitle
  `INITIAL D TOUGE PUZZLE ARCADE`, dan prompt berkedip
  `PRESS ANY KEY OR CLICK TO START`.
- Ringkasan kontrol di bagian bawah menyebut Arrow Keys / WASD untuk drift,
  H untuk Ghost Hint, dan R untuk Restart.
- Tombol apa pun atau klik menutup layar. Timer kedip dan key dispatcher
  dibersihkan saat layar ditutup atau aplikasi ditutup.

## 3. Gameplay dan generator maze

- Maze permainan berukuran 5 × 7 dan dibuat ulang ketika aplikasi dimulai,
  pemain memilih Restart, atau memilih Next Course.
- Generator mengacak dinding dan posisi exit. Maze yang diterima tetap punya
  jalur keluar; untuk ukuran permainan ini exit berjarak setidaknya 7 langkah
  Manhattan dari start, shortest path membutuhkan minimal 12 gerakan, dan
  rintangan memaksa detour.
- `Maze.neighbours` mengembalikan tetangga terbuka dalam urutan tetap:
  atas, bawah, kiri, kanan.
- `GameState` menerapkan gerakan orthogonal, menghitung moves, mencatat
  kemenangan, dan membuat course baru saat reset.
- `BfsFinder` mencari shortest path. Hint menggunakan route dari posisi
  pemain menuju exit dan tidak mengubah posisi atau moves.
- Hint tersedia dua kali per course. Gerakan legal, restart, dan kemenangan
  membersihkan efek yang sudah tidak relevan.

## 4. Background dan lintasan

- Tema jalan pegunungan malam memakai aspal gelap, marka jalan, guardrail,
  reflektor, dan finish line kotak-kotak.
- Dinding maze dapat ditampilkan sebagai traffic cone, mobil sport rival
  pixel-art dengan lampu hazard berkedip, atau tire barrier.
- Penonton pixel-art berada di balik guardrail atas dan bawah. Mereka
  bergerak naik-turun saat mobil melintas, sesekali memicu camera flash, dan
  meloncat lebih cepat ketika pemain mencapai finish.
- Layer Blind Attack meredupkan lintasan, menyisakan siluet mobil dan finish
  yang samar. Headlight menyala singkat saat mobil berhenti atau Hint dipakai.

## 5. Mobil dan animasi

- AE86 digambar sebagai sprite vektor top-down: bodi putih, kap hitam, kaca,
  list samping, roda, spion, serta lampu depan dan belakang.
- Mobil berputar mengikuti arah gerak. Belokan memicu sudut drift, jejak ban,
  dan teks komik `ギュオオオ!`; teks drift hanya muncul ketika arah berubah.
- Benturan memunculkan percikan, teks `ガガガ!`, screen shake, dan efek suara.
- Air di Water Cup bergoyang saat benturan; efek kemenangan membuat penonton
  bersorak.
- Teks drift dibersihkan ketika overlay kemenangan muncul.

## 6. Hint — Ghost AE86

- Saat Hint ditekan, Ghost AE86 mengikuti shortest path BFS dari posisi mobil
  menuju petak exit. Timer Swing tersendiri berjalan setiap 16 ms.
- Ghost menggunakan warna biru-putih bercahaya, menyimpan maksimal lima
  afterimage, dan meninggalkan garis angin cyan melengkung.
- Setelah Ghost mencapai exit, seluruh efek memudar selama 600 ms.
- Status bar menampilkan
  `Spotter: Menghitung jalur tercepat melewati tikungan...` saat Hint dipakai
  dan mempertahankannya sampai ada aksi yang memperbarui pesan.
- Efek dan timer dibersihkan ketika pemain bergerak, restart, mencapai finish,
  atau komponen game dilepas.

## 7. Dashboard, Water Cup, dan status

- Panel kanan atas menampilkan digital tachometer bergaya arcade dengan label
  `RPM / MOVES` dan angka neon.
- Water Cup menampilkan air biru; level turun jika moves melampaui panjang
  shortest path.
- Rank kemenangan menggunakan empat tingkat: A, B, C, dan D. Overlay
  `COURSE CLEAR` menampilkan rank, persentase air, dan tombol `Next Course`.
- Tombol Hint memakai ikon gelas dan kontras gelap/cyan; tersedia dua hint
  per course.
- Dialog status berubah sesuai awal/restart, gerakan, Hint, dan finish.

## 8. Sound dan music

- `ArcadeSound` membuat SFX decitan ban (filtered noise), benturan rendah,
  dan bel finish dua nada menggunakan `javax.sound.sampled`.
- Musik latar dimuat dari aset WAV `dejavu.wav` dan diputar berulang melalui
  singleton audio ketika jendela game dibuka. Restart dan Next Course tidak
  memulai ulang musik.
- Tombol `SFX: ON/OFF` mengaktifkan atau membisukan audio; musik dihentikan
  saat aplikasi ditutup. Jika aset atau perangkat audio tidak tersedia, game
  tetap bisa berjalan dan masalah audio dilaporkan.
- Pastikan aset WAV yang diharapkan oleh `ArcadeSound` ikut tersedia ketika
  memindahkan atau membagikan build.

## 9. Peta file

| File | Tanggung jawab |
| --- | --- |
| `src/maze/Maze.java` | Model maze dan generator layout acak dengan syarat kesulitan. |
| `src/maze/GameState.java` | Pergerakan, moves, victory, dan reset course. |
| `src/maze/BfsFinder.java`, `PathFinder.java`, `Cell.java` | Pencarian route BFS dan model koordinat. |
| `src/maze/MazeApp.java` | Swing UI, kontrol, dashboard, background, efek, dan animasi. |
| `src/maze/ArcadeSound.java` | SFX sintetis dan playback musik latar. |
| `test/maze/Checks.java` | Pemeriksaan model, maze acak, movement, dan BFS. |
| `sources.txt`, `run.bat` | Daftar source dan launcher build. |

## 10. Hasil verifikasi terakhir

- `javac --release 17 -d out "@sources.txt"` — berhasil.
- `java -cp out maze.Checks milestones` — berhasil.
- Uji headless lifecycle Ghost Car — berhasil: afterimage terbentuk, efek
  berakhir dan dibersihkan, status Spotter bertahan, dan restart membatalkan
  animasi aktif.
- Uji headless Title Screen — rendering dan binding shortcut H/R berhasil.
- `git diff --check` pada perubahan kode terakhir — tidak menemukan masalah
  whitespace.

## 11. Catatan pemeliharaan

- Jika menambah source Java, daftarkan path-nya di `sources.txt`.
- Pertahankan tes untuk batas jarak exit, detour, variasi maze, dan rute BFS.
- Perbarui bagian fitur di README dan checkpoint ketika perilaku game berubah.
