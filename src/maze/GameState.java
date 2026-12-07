package maze;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class GameState {
    private Maze maze;
    private final PathFinder finder;
    private final Supplier<Maze> mazeFactory;
    private Cell player;
    private int moves;

    public GameState(Maze maze, PathFinder finder) {
        this(() -> maze, finder);
    }

    public GameState(Supplier<Maze> mazeFactory, PathFinder finder) {
        this.mazeFactory = Objects.requireNonNull(mazeFactory, "mazeFactory");
        this.finder = Objects.requireNonNull(finder, "finder");
        maze = Objects.requireNonNull(mazeFactory.get(), "mazeFactory result");
        player = maze.start();
        moves = 0;
    }

    public Maze maze() { return maze; }
    public Cell player() { return player; }
    public int moves() { return moves; }
    public boolean won() { return player.equals(maze.exit()); }

    public void reset() {
        maze = Objects.requireNonNull(mazeFactory.get(), "mazeFactory result");
        player = maze.start();
        moves = 0;
    }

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

    public List<Cell> route() { return finder.path(maze, player, maze.exit()); }
}
