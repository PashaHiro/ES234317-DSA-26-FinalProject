package maze;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public final class Checks {
    static void require(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        Maze m = new Maze("S#E", "...");
        GameState g = new GameState(m, new BfsFinder());
        require(!m.open(new Cell(0, 1)), "wall");
        require(!m.open(new Cell(-1, 0)), "boundary");
        require(m.open(m.exit()), "exit is walkable");
        require(g.moves() == 0 && g.player().equals(m.start()), "initial state");
        System.out.println("Supplied model checks passed.");

        Maze randomMaze = Maze.randomized(5, 7, new Random(42));
        require(randomMaze.start().equals(new Cell(0, 0)),
                "random maze keeps the entrance in the corner");
        List<Cell> randomRoute = new BfsFinder().path(
                randomMaze, randomMaze.start(), randomMaze.exit());
        int directDistance = randomMaze.exit().row() + randomMaze.exit().col();
        require(directDistance >= 7, "random maze exit is far from the entrance");
        require(randomRoute.size() - 1 >= 12,
                "random maze route requires at least twelve moves");
        require(randomRoute.size() - 1 >= directDistance + 3,
                "random walls force a detour of at least three moves");

        for (int seed = 0; seed < 50; seed++) {
            Maze generated = Maze.randomized(5, 7, new Random(seed));
            int routeMoves = new BfsFinder().path(
                    generated, generated.start(), generated.exit()).size() - 1;
            int direct = generated.exit().row() + generated.exit().col();
            require(direct >= 7 && routeMoves >= 12 && routeMoves >= direct + 3,
                    "every generated game maze meets the difficulty requirements");
        }

        Maze anotherRandomMaze = Maze.randomized(5, 7, new Random(43));
        require(!randomMaze.exit().equals(anotherRandomMaze.exit()),
                "random maze changes the exit between generated maps");
        boolean wallsDiffer = false;
        for (int r = 0; r < randomMaze.height(); r++) {
            for (int c = 0; c < randomMaze.width(); c++) {
                wallsDiffer |= randomMaze.open(new Cell(r, c))
                        != anotherRandomMaze.open(new Cell(r, c));
            }
        }
        require(wallsDiffer, "random maze changes wall placement between generated maps");

        Maze nextMaze = new Maze("...", "#.E", "S..");
        AtomicInteger mazeIndex = new AtomicInteger();
        GameState changingGame = new GameState(
                () -> mazeIndex.getAndIncrement() == 0 ? m : nextMaze, new BfsFinder());
        changingGame.move(1, 0);
        changingGame.reset();
        require(changingGame.maze() == nextMaze
                        && changingGame.player().equals(nextMaze.start())
                        && changingGame.moves() == 0,
                "reset loads the next maze and resets the player");

        if (args.length == 0) return;

        require(m.neighbours(m.start()).equals(List.of(new Cell(1, 0))),
                "A: entrance neighbour");

        Maze corner = new Maze("SE", "..");
        require(corner.neighbours(corner.start()).equals(List.of(
                        new Cell(1, 0), new Cell(0, 1))),
                "A: corner fixed direction order");

        Maze corridor = new Maze("S..", "###", "..E");
        require(corridor.neighbours(new Cell(0, 1)).equals(List.of(
                        new Cell(0, 0), new Cell(0, 2))),
                "A: corridor neighbours");

        Maze junction = new Maze("S#.", "...", "..E");
        require(junction.neighbours(new Cell(1, 1)).equals(List.of(
                        new Cell(2, 1), new Cell(1, 0), new Cell(1, 2))),
                "A: junction neighbours");

        for (int r = 0; r < junction.height(); r++) {
            for (int c = 0; c < junction.width(); c++) {
                Cell from = new Cell(r, c);
                if (!junction.open(from)) continue;
                for (Cell neighbour : junction.neighbours(from)) {
                    require(junction.neighbours(neighbour).contains(from),
                            "A: legal edge works in both directions");
                }
            }
        }

        require(!g.move(0, 1) && g.moves() == 0,
                "B: wall leaves state unchanged");
        require(!g.move(-1, 0) && g.moves() == 0,
                "B: boundary leaves state unchanged");
        require(!g.move(1, 1) && g.moves() == 0,
                "B: diagonal move leaves state unchanged");
        require(g.move(1, 0) && g.moves() == 1,
                "B: legal move is applied once");
        g.reset();
        require(g.moves() == 0 && g.player().equals(g.maze().start()),
                "B: restart restores entrance and zero moves");

        Maze oneRow = new Maze("SE");
        GameState oneRowState = new GameState(oneRow, new BfsFinder());
        require(!oneRowState.move(-1, 0) && oneRowState.moves() == 0,
                "B: boundary at entrance is ignored");
        require(!oneRowState.move(0, -1) && oneRowState.moves() == 0,
                "B: left move at entrance is ignored");
        require(oneRowState.move(0, 1) && oneRowState.moves() == 1
                        && oneRowState.won(),
                "B: moving right reaches exit");
        require(!oneRowState.move(0, 1) && oneRowState.moves() == 1,
                "B: further moves after victory are ignored");
        oneRowState.reset();
        require(oneRowState.moves() == 0
                        && oneRowState.player().equals(oneRow.start()),
                "B: victory restart restores entrance");

        // Week 2: BFS and shortest-path checks
        PathFinder finder = new BfsFinder();
        
        // Fixture: S#E / ... (Detour map)
        // (0,0) -> (1,0) -> (1,1) -> (1,2) -> (0,2) [Exit] (length 4 moves, 5 cells)
        List<Cell> detourRoute = finder.path(m, m.start(), m.exit());
        require(detourRoute.size() == 5, "C: detour route size is 5 (4 moves)");
        require(detourRoute.get(0).equals(m.start()), "C: detour starts at start");
        require(detourRoute.get(detourRoute.size() - 1).equals(m.exit()), "C: detour ends at exit");
        require(detourRoute.get(1).equals(new Cell(1, 0)), "C: hint from (0,0) points down to (1,0)");

        GameState detourGame = new GameState(m, finder);
        detourGame.move(1, 0); // move to (1,0)
        List<Cell> detourRoute2 = detourGame.route();
        require(detourRoute2.get(1).equals(new Cell(1, 1)), "C: hint from (1,0) points to (1,1)");

        // Fixture: S. / .E (Two rows, loop/cycle handling)
        Maze cycleMaze = new Maze("S.", ".E");
        List<Cell> cycleRoute = finder.path(cycleMaze, cycleMaze.start(), cycleMaze.exit());
        require(cycleRoute.size() == 3, "C: cycle maze route size is 3 (2 moves)");

        // Unreachable exit (one row wall blocking or similar)
        Maze unreachableMaze = new Maze("S#E");
        List<Cell> unreachableRoute = finder.path(unreachableMaze, unreachableMaze.start(), unreachableMaze.exit());
        require(unreachableRoute.isEmpty(), "C: unreachable exit returns empty list");

        // Equal endpoints
        List<Cell> equalRoute = finder.path(m, m.start(), m.start());
        require(equalRoute.size() == 1 && equalRoute.get(0).equals(m.start()), "C: equal endpoints return singleton list");

        System.out.println("Week 2 milestones passed: C (BFS and shortest path hints).");

        System.out.println("Week 1 milestones passed: A and B.");
    }
}
