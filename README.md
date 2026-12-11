/*
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251155 - Fayyadh Satria Utama (Rexx-ID)
 * 2 - 5026251205 - Muhammad Haekal Pashahudin (Pashahiro)
 * 3 - 5026251163 - Axelle Ananda Beta Perdana (axelanandaa)
 */

 Link GitHub: [Final Project Kelompok 2 kelas C "SUDAH WARGA"!!!](https://github.com/PashaHiro/ES234317-DSA-26-FinalProject.git)

# Akina Night Run — Panda 86

Game maze arcade berbasis Java Swing, dibuat untuk Final Project ES234317.
Pemain mengemudikan AE86 melewati lintasan malam, mencari exit, dan menjaga
air di Water Cup dengan menyelesaikan rute seefisien mungkin.

## Menjalankan

Gunakan JDK 17 atau lebih baru dari direktori repository:

```powershell
.\run.bat
```

Atau compile dan jalankan secara manual:

```powershell
javac --release 17 -d out "@sources.txt"
java -cp out maze.MazeApp
```

Menjalankan pemeriksaan model dan milestone:

```powershell
java -cp out maze.Checks
java -cp out maze.Checks milestones
```

## Gameplay dan kontrol

- Title Screen tampil saat aplikasi dibuka. Tekan tombol apa pun atau klik
  layar untuk mulai.
- Maze 5 × 7 dibuat ulang saat aplikasi dimulai atau pemain memilih Restart /
  Next Course. Generator mengacak dinding dan exit sambil memastikan exit
  cukup jauh dan rute solusi tetap menantang.
- Gerakkan mobil dengan tombol panah atau WASD. Tekan H untuk Ghost Hint dan R
  untuk Restart. Dinding menghentikan mobil; benturan menampilkan percikan dan
  menggoyangkan papan.
- Hint dapat dipakai dua kali per course. Ghost AE86 melesat mengikuti rute
  solusi, meninggalkan afterimage dan jejak angin, lalu memudar setelah tiba.
- Water Cup berkurang saat jumlah langkah melewati rute optimal. Hasil course
  memberi rank A, B, C, atau D dan menyediakan tombol Next Course.

## Fitur visual

- Lintasan malam, garis jalan, guardrail, penonton pixel-art, dan garis finish
  kotak-kotak.
- Title Screen bergaya arcade 90-an menampilkan judul neon, prompt berkedip,
  dan ringkasan kontrol.
- Rintangan bervariasi: traffic cone, mobil rival dengan hazard berkedip,
  serta tire barrier.
- Penonton bergerak saat mobil melintas, sesekali mengambil camera flash, dan
  bersorak lebih cepat ketika pemain mencapai finish.
- Sprite vektor AE86 berputar mengikuti arah gerak. Belokan memicu efek drift,
  jejak ban, dan teks komik; mode BLIND ATTACK menggelapkan lintasan.
- Header bergaya dashboard arcade menampilkan RPM / MOVES, Water Cup, toggle
  audio, dan tombol BLIND ATTACK.

## Audio

Efek suara decitan ban, benturan, dan bel finish dibuat secara prosedural
menggunakan `javax.sound.sampled`. Musik latar diputar berulang dari aset
`dejavu.wav`; tombol SFX mengaktifkan atau membisukan audio, dan musik berhenti
ketika jendela game ditutup. Letakkan aset musik pada lokasi yang dikenali
`ArcadeSound` jika ingin musik tersedia; game tetap dapat berjalan jika aset
atau perangkat audio tidak tersedia.

## Konteks tugas kuliah

Proyek ini mencakup model tetangga legal pada `Maze`, pergerakan dan hitungan
langkah pada `GameState`, serta pencarian shortest path dengan BFS.
`test/maze/Checks.java` menguji perilaku model dan milestone. Penugasan,
kontrak algoritma, timeline, serta panduan playtest dijelaskan lebih lengkap
di [alur.md](./alur.md).

## Struktur kode

- `src/maze/Maze.java`, `GameState.java`, `BfsFinder.java`, `PathFinder.java`,
  dan `Cell.java`: model maze, state permainan, serta pencarian rute BFS.
- `src/maze/MazeApp.java`: UI Swing, kontrol, dashboard, rendering, dan
  animasi.
- `src/maze/ArcadeSound.java`: SFX prosedural dan pengelolaan musik latar.
- `test/maze/Checks.java`: pemeriksaan model dan milestone.
- `sources.txt`: daftar source yang dikompilasi oleh `run.bat`.

Lihat [alur.md](./alur.md) untuk gambaran tugas dan [checkpoint.md](./checkpoint.md)
untuk status implementasi yang dikelompokkan per fitur. Aturan kolaborasi tim
ada di [PERATURAN.md](./PERATURAN.md).
