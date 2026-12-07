# 📜 Peraturan & Alur Kerja Tim — Maze Escape (ES234317)

Dokumen ini berisi aturan kolaborasi Git dan pembagian tugas agar pengerjaan Final Project berjalan lancar tanpa *code conflict*.

Pembagian Task A–D di bawah merupakan template pembagian awal proyek. Model
maze, pergerakan, BFS, dan game arcade sekarang sudah terintegrasi; gunakan
branch perbaikan fitur atau bug untuk pekerjaan lanjutan.

---

## 👥 1. Pembagian Tugas (3 Anggota)
Agar tidak mengedit file inti secara bersamaan, tugas awal dibagi berdasarkan modul di `README.md`:

* **Anggota 1 (Nama):** Fokus pada **Task A** (`Maze.neighbours`) — Logika tetangga/jalur sah pada *grid*.
* **Anggota 2 (Nama):** Fokus pada **Task B** (`GameState.move`) — Logika perpindahan pemain & penghitung langkah.
* **Anggota 3 (Nama):** Fokus pada **Task C** (`BfsFinder.path`) — Algoritma BFS untuk *hint* / jalur terpendek.
* **Semua Anggota:** Diskusi & pengerjaan bersama untuk **Task D** (Satu fitur tambahan) setelah Task A, B, dan C lulus uji.

---

## 🌿 2. Aturan Git & Branching
1. **DILARANG *push* langsung ke branch `main`.** Branch `main` hanya berisi kode yang sudah jadi dan bebas *error*.
2. **Buat branch baru untuk setiap tugas:**
   * Format nama branch: `task-a-maze`, `task-b-gamestate`, `task-c-bfs`, atau `fitur-tambahan`.
3. **Selalu `pull` sebelum mulai ngoding:**
   ```bash
   git checkout main
   git pull origin main
   ```
4. **Gunakan Pull Request (PR) untuk menggabungkan kode:**
   * Setelah selesai di *branch* masing-masing, lakukan `push` dan buat **Pull Request** ke branch `main` milik repo `PashaHiro` (pastikan *base repository* mengarah ke repo kelompok, **bukan** ke repo asli dosen `cakshon`).
   * Minimal 1 anggota lain wajib *review* sebelum klik **Merge**.

---

## ⚠️ 3. Aturan File Rawan Conflict & Build
1. **Jangan *commit* folder `out/` atau file `.class`:**
   * Pastikan folder hasil *compile* (`out/`) dan file konfigurasi IDE (`.idea/`, `.vscode/`) sudah masuk ke dalam file `.gitignore`.
2. **Wajib lapor grup jika mengubah `sources.txt` atau `Checks.java`:**
   * Jika menambah file `.java` baru, tambahkan *path*-nya di baris paling bawah `sources.txt`.
   * Kabari di grup sebelum melakukan *merge* jika ada perubahan pada `sources.txt` atau `test/maze/Checks.java`.
3. **Wajib lolos pengecekan sebelum PR:**
   Sebelum membuat Pull Request, pastikan kode bisa di-*compile* tanpa *error* dan lulus *milestone* hingga bagianmu:
   ```bash
   javac --release 17 -d out "@sources.txt"
   java -cp "out" maze.Checks milestones
   ```

---

## 💬 4. Format Pesan Commit
Gunakan pesan *commit* yang jelas agar mudah dilacak:
* `feat: implementasi Maze.neighbours`
* `fix: perbaiki batas grid pada GameState.move`
* `test: tambah test case BFS di Checks.java`
* `docs: selaraskan README dan checkpoint`

---

## 📚 5. Dokumen dan Status Implementasi

- `README.md` berisi cara build/run, kontrol, dan ringkasan fitur game saat ini.
- `alur.md` menjelaskan tujuan tugas, struktur kode, serta kontrak algoritma
  dan pengujian.
- `checkpoint.md` mencatat implementasi per bagian, termasuk gameplay,
  background, animasi, dashboard, sound/music, dan hasil verifikasi.
- Saat mengubah perilaku game, selaraskan panduan dengan implementasi terbaru.
  Jangan mencatat fitur sebagai selesai sebelum kode dan validasinya tersedia.
