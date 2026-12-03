package maze;

import java.util.List;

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

        System.out.println("Week 1 milestones passed: A and B.");
    }
}
