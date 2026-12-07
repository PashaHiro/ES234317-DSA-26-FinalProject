# Checkpoint Minggu 1 - Maze Escape

## Pembaruan 6 Desember 2026 - Maze Dinamis

Game sekarang membuat maze baru saat pertama kali dimulai dan setiap tombol
Restart ditekan. Ukuran board tetap 5 x 7, tetapi posisi dinding dan exit
diacak. Restart juga mengatur ulang posisi pemain, jumlah langkah, hint, dan
animasi.

Generator tidak lagi membuka jalur lurus secara paksa untuk board game. Layout
acak hanya diterima jika memenuhi syarat kesulitan:

- Exit berjarak minimal 2/3 jarak Manhattan maksimum dari start. Pada board
  5 x 7, jarak langsung minimum exit adalah 7 langkah.
- Dinding diacak dengan peluang 32% per tile.
- Jalur terpendek membutuhkan minimal 12 langkah dan setidaknya 3 langkah
  lebih panjang daripada jarak langsung ke exit.
- Generator mencoba layout lain jika syarat tersebut belum terpenuhi; setiap
  maze yang diterima tetap mempunyai jalur menuju exit.

Pembaruan ini ada di `src/maze/Maze.java`, `src/maze/GameState.java`, dan
`src/maze/MazeApp.java`. Pemeriksaan di `test/maze/Checks.java` menguji
persyaratan jarak dan panjang rute pada 50 seed berbeda, serta memastikan
layout dan exit dapat berubah antar-maze.

Validasi terakhir berhasil:

```powershell
javac --release 17 -d out "@sources.txt"
java -cp out maze.Checks milestones
```

## Status Agenda

Minggu 1 telah diselesaikan pada bagian:

- Setup dan menjalankan starter.
- Pemodelan maze sebagai graph.
- Implementasi tetangga legal pada `Maze`.
- Implementasi pergerakan dan penghitung langkah pada `GameState`.
- Restart untuk membuat maze baru dan mengembalikan pemain ke entrance.
- Pengujian wall, boundary, gerakan diagonal, victory, dan reset.
- Build starter dan runner.

Bagian BFS/hint yang awalnya direncanakan untuk Minggu 2 kini sudah
diimplementasikan dan diuji.

## Build dan Test

```powershell
javac --release 17 -d out "@sources.txt"
java -cp out maze.Checks
java -cp out maze.Checks milestones
java -cp out maze.MazeApp
```

## File dan Perubahannya

| File | Perubahan |
| --- | --- |
| `src/maze/Maze.java` | Tetangga legal serta generator maze dengan dinding dan exit acak; layout board game disaring agar exit jauh dan dinding memaksa detour. |
| `src/maze/GameState.java` | Pergerakan, penghitung langkah, dan factory maze agar `reset()` memulai maze baru serta mengembalikan pemain ke start. |
| `test/maze/Checks.java` | Pemeriksaan movement, BFS, restart, variasi maze, jarak exit, dan batas minimum panjang rute maze acak. |
| `src/maze/MazeApp.java` | UI pixel-art, kontrol keyboard/tombol, hint, animasi, dan pembaruan tile saat restart menghasilkan maze baru. |
| `.gitignore` | Mengabaikan `out/`, `.idea/`, `.vscode/`, dan file `.class` agar hasil build tidak ikut commit. |
| `sources.txt` | Tetap memuat seluruh source yang dibutuhkan build. Belum ada source Java baru pada bagian ini. |

Starter UI dan input sudah tersedia:

- `src/maze/MazeApp.java`: menampilkan P, E, wall, jumlah langkah, pesan kemenangan, tombol arah, tombol Hint, dan tombol Restart.
- Tombol panah dan tombol GUI memakai action yang sama melalui `direction(...)`.
- Restart memanggil `GameState.reset()` untuk membuat maze baru, mengembalikan posisi dan langkah, serta menghapus marker hint dan animasi lama.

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

## Agenda Minggu 2 - Status Terkini

Item berikut yang sebelumnya ditunda dari checkpoint Minggu 1 kini sudah
diselesaikan:

- Implementasi `BfsFinder.path` untuk mencari jalur terpendek.
- Penggunaan route dari posisi pemain saat ini untuk Hint.
- Integrasi marker hint pada `MazeApp`.
- Penanganan equal endpoint dan exit yang tidak terjangkau.
- Pengujian BFS dan hint pada `test/maze/Checks.java`.

## Kode UI Lengkap

Kode berikut adalah isi lengkap file `src/maze/MazeApp.java`.

```java
package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");

    private static final Color CANVAS = new Color(13, 18, 31);
    private static final Color PANEL = new Color(24, 33, 49);
    private static final Color OPEN = new Color(39, 51, 70);
    private static final Color WALL = new Color(9, 13, 23);
    private static final Color PLAYER = new Color(64, 211, 183);
    private static final Color ENTRANCE = new Color(88, 174, 255);
    private static final Color EXIT = new Color(244, 181, 74);
    private static final Color HINT = new Color(255, 215, 96);
    private static final Color BORDER = new Color(56, 73, 96);
    private static final String[] BURGLAR_SPRITE = {
            "....HHHH....",
            "...HKKKKH...",
            "..HKKKKKKH..",
            "..HKSSSSKH..",
            "..HKMMMMKH..",
            "...HKKKKH...",
            "....HBBH....",
            "...HBBBBH...",
            "..HBBBBBBH..",
            "..HBB..BBH..",
            "..HBB..BBH..",
            "....HHHH...."
    };
    private static final String[] ENTRY_SPRITE = {
            "...DDDD...",
            "...D..LD..",
            "...D...D..",
            "...D...D..",
            "...D...D..",
            "...D...D..",
            "...D...D..",
            "...D...D..",
            "...D...D..",
            "..DDDDDD..",
            "..........",
            ".........."
    };
    private static final String[] EXIT_SPRITE = {
            "...GGGG...",
            "...G..YG..",
            "...G...G..",
            "...G...G..",
            "...G...G..",
            "...G...G..",
            "...G...G..",
            "...G...G..",
            "...G...G..",
            "..GGGGGG..",
            "..........",
            ".........."
    };
    private static final String[] HINT_SPRITE = {
            ".....Y.....",
            "....YYY....",
            "...YYYYY...",
            "....YYY....",
            ".YYYYYYYYY.",
            "..YYYYYYY..",
            "...YYYYY...",
            "....YYY....",
            ".....Y....."
    };

    private final GameState game;
    private final PixelTile[][] tiles;
    private final JLabel status = new JLabel();
    private final JLabel moveCount = new JLabel();
    private Cell hint;

    public MazeApp(GameState game) {
        super(new BorderLayout(14, 14));
        this.game = game;
        setBackground(CANVAS);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        Maze maze = game.maze();
        tiles = new PixelTile[maze.height()][maze.width()];

        add(createHeader(), BorderLayout.NORTH);
        add(createBoard(), BorderLayout.CENTER);
        add(createControls(), BorderLayout.SOUTH);
        draw("Move carefully. Find the exit.");
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 10));
        header.setOpaque(false);

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Night Run");
        title.setFont(new Font("Monospaced", Font.BOLD, 26));
        title.setForeground(new Color(239, 244, 250));

        JLabel subtitle = new JLabel("PIXEL STEALTH ESCAPE");
        subtitle.setFont(new Font("Monospaced", Font.PLAIN, 12));
        subtitle.setForeground(new Color(159, 174, 194));

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(subtitle);

        moveCount.setOpaque(true);
        moveCount.setBackground(PANEL);
        moveCount.setFont(new Font("Segoe UI", Font.BOLD, 15));
        moveCount.setForeground(new Color(239, 244, 250));
        moveCount.setHorizontalAlignment(SwingConstants.CENTER);
        moveCount.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(10, 16, 10, 16)));

        header.add(titlePanel, BorderLayout.WEST);
        header.add(moveCount, BorderLayout.EAST);
        return header;
    }

    private JPanel createBoard() {
        Maze maze = game.maze();
        JPanel boardCard = new JPanel(new GridBagLayout());
        boardCard.setBackground(PANEL);
        boardCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(14, 14, 14, 14)));

        JPanel grid = new JPanel(new GridLayout(maze.height(), maze.width(), 5, 5));
        grid.setOpaque(false);

        for (int r = 0; r < maze.height(); r++) {
            for (int c = 0; c < maze.width(); c++) {
                PixelTile tile = new PixelTile();
                tile.setPreferredSize(new Dimension(54, 54));
                tiles[r][c] = tile;
                grid.add(tile);
            }
        }

        boardCard.add(grid);
        return boardCard;
    }

    private JPanel createControls() {
        JPanel controls = new JPanel(new BorderLayout(14, 8));
        controls.setOpaque(false);

        status.setOpaque(true);
        status.setBackground(PANEL);
        status.setForeground(new Color(207, 218, 232));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(9, 12, 9, 12)));
        controls.add(status, BorderLayout.NORTH);

        JPanel lower = new JPanel(new BorderLayout(16, 8));
        lower.setOpaque(false);
        lower.add(createDirectionPad(), BorderLayout.WEST);

        JPanel actions = new JPanel(new GridLayout(2, 1, 8, 8));
        actions.setOpaque(false);
        actions.add(createActionButton("Hint", false, e -> showHint()));
        actions.add(createActionButton("Restart", true, e -> {
            game.reset();
            hint = null;
            draw("Fresh start. Find another route.");
        }));
        lower.add(actions, BorderLayout.EAST);

        controls.add(lower, BorderLayout.CENTER);
        return controls;
    }

    private JPanel createDirectionPad() {
        JPanel pad = new JPanel(new GridBagLayout());
        pad.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 3, 3, 3);

        gc.gridx = 1;
        gc.gridy = 0;
        pad.add(directionButton("UP", "\u25B2", -1, 0), gc);
        gc.gridx = 0;
        gc.gridy = 1;
        pad.add(directionButton("LEFT", "\u25C0", 0, -1), gc);
        gc.gridx = 1;
        pad.add(directionButton("DOWN", "\u25BC", 1, 0), gc);
        gc.gridx = 2;
        pad.add(directionButton("RIGHT", "\u25B6", 0, 1), gc);
        return pad;
    }

    private JButton directionButton(String key, String symbol, int dr, int dc) {
        JButton button = new JButton(symbol);
        styleDirectionButton(button);
        bindDirection(button, key, dr, dc);
        return button;
    }

    private void styleDirectionButton(JButton button) {
        button.setPreferredSize(new Dimension(56, 44));
        button.setFont(new Font("Monospaced", Font.BOLD, 16));
        button.setForeground(new Color(224, 233, 244));
        button.setBackground(PANEL);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(6, 10, 6, 10)));
    }

    private JButton createActionButton(String label, boolean accent,
                                       java.awt.event.ActionListener listener) {
        JButton button = new JButton(label);
        button.setPreferredSize(new Dimension(112, 44));
        button.setFont(new Font("Monospaced", Font.BOLD, 12));
        button.setBackground(accent ? new Color(194, 139, 54) : PANEL);
        button.setForeground(accent ? new Color(22, 27, 38) : new Color(224, 233, 244));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent ? new Color(194, 139, 54) : BORDER),
                new EmptyBorder(8, 12, 8, 12)));
        button.addActionListener(listener);
        return button;
    }

    private void bindDirection(JButton button, String key, int dr, int dc) {
        Action action = new AbstractAction() {
            public void actionPerformed(ActionEvent event) {
                attemptMove(dr, dc);
            }
        };

        button.addActionListener(action);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, action);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(wasdKey(key), 0), "WASD-" + key);
        getActionMap().put("WASD-" + key, action);
    }

    private char wasdKey(String key) {
        if (key.equals("UP")) return 'W';
        if (key.equals("DOWN")) return 'S';
        if (key.equals("LEFT")) return 'A';
        return 'D';
    }

    private void attemptMove(int dr, int dc) {
        if (game.won()) {
            draw("Exit reached. Restart to play again.");
            return;
        }

        boolean moved = game.move(dr, dc);
        if (moved) hint = null;
        draw(game.won() ? "Clean escape in " + game.moves() + " moves!"
                : moved ? "Path clear. Keep moving."
                : "A wall blocks your way.");
    }

    private void showHint() {
        if (game.won()) { draw("Already at the exit."); return; }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            draw(hint == null ? "No route to the exit." : "Try the tile marked +.");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    private void draw(String feedback) {
        Maze maze = game.maze();
        for (int r = 0; r < tiles.length; r++) {
            for (int c = 0; c < tiles[r].length; c++) {
                Cell p = new Cell(r, c);
                PixelTile tile = tiles[r][c];

                char mark;
                Color background;

                if (p.equals(game.player())) {
                    mark = 'P';
                    background = PLAYER;
                } else if (p.equals(hint)) {
                    mark = '+';
                    background = HINT;
                } else if (p.equals(maze.exit())) {
                    mark = 'E';
                    background = EXIT;
                } else if (p.equals(maze.start())) {
                    mark = 'S';
                    background = ENTRANCE;
                } else if (maze.open(p)) {
                    mark = ' ';
                    background = OPEN;
                } else {
                    mark = ' ';
                    background = WALL;
                }

                tile.setAppearance(mark, background, !maze.open(p));
            }
        }

        moveCount.setText("Moves  " + game.moves());
        status.setText("  " + (game.won() ? "Escape complete" : "On the move")
                + "  |  " + feedback);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) {
                // Use the platform look and feel if Nimbus is unavailable.
            }

            JFrame frame = new JFrame("Night Run - Pixel Stealth Escape");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new MazeApp(new GameState(DEMO, new BfsFinder())));
            frame.pack();
            frame.setMinimumSize(new Dimension(620, 720));
            frame.setLocationByPlatform(true);
            frame.setResizable(true);
            frame.setVisible(true);
        });
    }

    private static final class PixelTile extends JComponent {
        private char marker = ' ';
        private Color fill = OPEN;
        private boolean wall;

        void setAppearance(char marker, Color fill, boolean wall) {
            this.marker = marker;
            this.fill = fill;
            this.wall = wall;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(fill);
            g.fillRect(0, 0, getWidth(), getHeight());
            if (wall) {
                drawWallTexture(g);
            } else {
                drawFloorTexture(g);
            }

            String[] sprite = spriteFor(marker);
            if (sprite != null) drawSprite(g, sprite);
            g.setColor(BORDER);
            g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            g.dispose();
        }

        private void drawWallTexture(Graphics2D g) {
            g.setColor(new Color(20, 28, 43));
            int brickHeight = 8;
            for (int y = 5; y < getHeight(); y += brickHeight) {
                int offset = (y / brickHeight % 2) * 9;
                for (int x = -offset; x < getWidth(); x += 18) {
                    g.fillRect(x, y, 16, 2);
                }
            }
        }

        private void drawFloorTexture(Graphics2D g) {
            g.setColor(new Color(48, 63, 84));
            g.fillRect(5, 5, 3, 3);
            g.fillRect(getWidth() - 9, getHeight() - 9, 3, 3);
        }

        private String[] spriteFor(char symbol) {
            if (symbol == 'P') return BURGLAR_SPRITE;
            if (symbol == 'S') return ENTRY_SPRITE;
            if (symbol == 'E') return EXIT_SPRITE;
            if (symbol == '+') return HINT_SPRITE;
            return null;
        }

        private void drawSprite(Graphics2D g, String[] sprite) {
            int scale = Math.max(2, Math.min(getWidth() / 14, getHeight() / 14));
            int spriteWidth = sprite[0].length() * scale;
            int spriteHeight = sprite.length * scale;
            int startX = (getWidth() - spriteWidth) / 2;
            int startY = (getHeight() - spriteHeight) / 2;

            for (int row = 0; row < sprite.length; row++) {
                for (int col = 0; col < sprite[row].length(); col++) {
                    Color pixel = pixelColor(sprite[row].charAt(col));
                    if (pixel == null) continue;
                    g.setColor(pixel);
                    g.fillRect(startX + col * scale, startY + row * scale, scale, scale);
                }
            }
        }

        private Color pixelColor(char pixel) {
            switch (pixel) {
                case 'H': return new Color(190, 86, 66);
                case 'K': return new Color(26, 29, 42);
                case 'S': return new Color(238, 184, 137);
                case 'M': return new Color(90, 225, 209);
                case 'B': return new Color(58, 75, 112);
                case 'D': return new Color(73, 168, 244);
                case 'L': return new Color(186, 231, 255);
                case 'G': return new Color(247, 185, 73);
                case 'Y': return new Color(255, 231, 151);
                default: return null;
            }
        }
    }
}
```
