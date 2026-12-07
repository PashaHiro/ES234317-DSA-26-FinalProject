package maze;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Maze {
    private final List<String> rows;
    private final Cell start;
    private final Cell exit;

    public Maze(String... lines) {
        rows = List.of(lines);
        if (rows.isEmpty() || rows.get(0).isEmpty()) {
            throw new IllegalArgumentException("Supply a non-empty map.");
        }
        Cell s = null;
        Cell e = null;
        for (int r = 0; r < height(); r++) {
            String line = rows.get(r);
            if (line.length() != width() || !line.matches("[.#SE]+")) {
                throw new IllegalArgumentException("Check row widths and map symbols.");
            }
            for (int c = 0; c < width(); c++) {
                char symbol = line.charAt(c);
                if (symbol == 'S') {
                    if (s != null) throw new IllegalArgumentException("Multiple starts.");
                    s = new Cell(r, c);
                }
                if (symbol == 'E') {
                    if (e != null) throw new IllegalArgumentException("Multiple exits.");
                    e = new Cell(r, c);
                }
            }
        }
        if (s == null || e == null) throw new IllegalArgumentException("Require S and E.");
        start = s;
        exit = e;
    }

    public static Maze randomized(int height, int width, Random random) {
        if (height <= 0 || width <= 0 || height + width <= 2) {
            throw new IllegalArgumentException("Maze dimensions must allow a distinct exit.");
        }
        if (random == null) {
            throw new IllegalArgumentException("A random generator is required.");
        }

        int maximumExitDistance = height + width - 2;
        int minimumExitDistance = (2 * maximumExitDistance + 2) / 3;
        List<Cell> exitCandidates = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                if (r + c >= minimumExitDistance) {
                    exitCandidates.add(new Cell(r, c));
                }
            }
        }

        boolean requireDetour = height >= 4 && width >= 4;
        int minimumRouteMoves = Math.min(12, maximumExitDistance + 2);
        int minimumDetourMoves = requireDetour
                ? Math.min(3, maximumExitDistance - minimumExitDistance) : 0;
        BfsFinder finder = new BfsFinder();

        for (int attempt = 0; attempt < 4096; attempt++) {
            Cell exit = exitCandidates.get(random.nextInt(exitCandidates.size()));
            char[][] layout = new char[height][width];
            for (int r = 0; r < height; r++) {
                for (int c = 0; c < width; c++) {
                    layout[r][c] = random.nextDouble() < 0.32 ? '#' : '.';
                }
            }

            layout[0][0] = 'S';
            layout[exit.row()][exit.col()] = 'E';

            if (!requireDetour) {
                int row = 0;
                int col = 0;
                while (row != exit.row() || col != exit.col()) {
                    boolean moveDown = row < exit.row()
                            && (col == exit.col() || random.nextBoolean());
                    if (moveDown) {
                        row++;
                    } else {
                        col++;
                    }
                    layout[row][col] = '.';
                }
                layout[exit.row()][exit.col()] = 'E';
            }

            String[] lines = new String[height];
            for (int r = 0; r < height; r++) {
                lines[r] = new String(layout[r]);
            }
            Maze maze = new Maze(lines);
            int moves = finder.path(maze, maze.start(), maze.exit()).size() - 1;
            int directDistance = exit.row() + exit.col();
            if (moves >= Math.max(minimumRouteMoves, directDistance + minimumDetourMoves)) {
                return maze;
            }
        }
        throw new IllegalStateException("Could not generate a maze with the required difficulty.");
    }

    public int height() { return rows.size(); }
    public int width() { return rows.get(0).length(); }
    public Cell start() { return start; }
    public Cell exit() { return exit; }

    public boolean open(Cell p) {
        return p.row() >= 0 && p.row() < height() && p.col() >= 0 && p.col() < width()
                && rows.get(p.row()).charAt(p.col()) != '#';
    }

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
}
