package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");

    private static final Color CANVAS = new Color(9, 13, 23);
    private static final Color PANEL = new Color(24, 33, 49);
    private static final Color OPEN = new Color(34, 39, 45);
    private static final Color WALL = new Color(19, 24, 31);
    private static final Color ENTRANCE = new Color(80, 143, 180);
    private static final Color EXIT = new Color(190, 53, 47);
    private static final Color HINT = new Color(255, 215, 96);
    private static final Color BORDER = new Color(83, 91, 101);
    private static final int FLAG_DROP_STEPS = 14;
    private static final int MOVE_ANIMATION_TICKS = 13;
    private static final String[] AE86_SPRITE = {
            "....KKKK....",
            "...KYYYYK...",
            "..KWWWWWWK..",
            ".KWWWWWWWWK.",
            "KWWWWWWWWWWK",
            "KWWKKKKKKWWK",
            "KWWKKKKKKWWK",
            "KWWWWWWWWWWK",
            ".KWWWWWWWWK.",
            "..KRR..RRK..",
            "...KK..KK..."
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
    private final Random random = new Random();
    private final List<Particle> smoke = new ArrayList<>();
    private final List<Particle> sparks = new ArrayList<>();
    private Cell hint;
    private Cell motionFrom;
    private Cell motionTo;
    private JPanel grid;
    private JLayeredPane boardLayers;
    private EffectsOverlay effectsOverlay;
    private Timer motionTimer;
    private Timer victoryTimer;
    private int motionFrame;
    private int directionRow = -1;
    private int directionCol;
    private int shakeTicks;
    private int flagDrop;
    private boolean victoryAnimationStarted;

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

        JLabel title = new JLabel("AKINA NIGHT RUN");
        title.setFont(new Font("Monospaced", Font.BOLD, 26));
        title.setForeground(new Color(239, 244, 250));

        JLabel subtitle = new JLabel("TOUGE ESCAPE  //  PANDA 86");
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

        grid = new JPanel(new GridLayout(maze.height(), maze.width(), 5, 5));
        grid.setOpaque(false);

        for (int r = 0; r < maze.height(); r++) {
            for (int c = 0; c < maze.width(); c++) {
                PixelTile tile = new PixelTile(r, c, maze);
                tile.setPreferredSize(new Dimension(54, 54));
                tiles[r][c] = tile;
                grid.add(tile);
            }
        }

        effectsOverlay = new EffectsOverlay();
        boardLayers = new JLayeredPane() {
            @Override
            public void doLayout() {
                int x = shakeOffsetX();
                int y = shakeOffsetY();
                grid.setBounds(x, y, getWidth(), getHeight());
                effectsOverlay.setBounds(x, y, getWidth(), getHeight());
                grid.doLayout();
            }
        };
        boardLayers.setLayout(null);
        boardLayers.setOpaque(true);
        boardLayers.setBackground(PANEL);
        boardLayers.setPreferredSize(grid.getPreferredSize());
        boardLayers.add(grid, JLayeredPane.DEFAULT_LAYER);
        boardLayers.add(effectsOverlay, JLayeredPane.PALETTE_LAYER);
        boardCard.add(boardLayers);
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
        actions.add(createActionButton("Restart", true, e -> restartGame()));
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
        if (key.equals("UP"))
            return 'W';
        if (key.equals("DOWN"))
            return 'S';
        if (key.equals("LEFT"))
            return 'A';
        return 'D';
    }

    private void attemptMove(int dr, int dc) {
        if (game.won()) {
            draw("Exit reached. Restart to play again.");
            return;
        }
        if (motionTo != null)
            return;

        Cell previous = game.player();
        boolean moved = game.move(dr, dc);
        if (!moved) {
            addSparks();
            shakeTicks = 10;
            startMotionTimer();
            boardLayers.doLayout();
            effectsOverlay.repaint();
            draw("Guardrail hit. Find another line.");
            return;
        }

        hint = null;
        motionFrom = previous;
        motionTo = game.player();
        motionFrame = 0;
        directionRow = dr;
        directionCol = dc;
        startMotionTimer();
        draw(game.won() ? "Final turn. Hold the line!" : "Road clear. Keep moving.");
    }

    private void restartGame() {
        if (motionTimer != null) {
            motionTimer.stop();
            motionTimer = null;
        }
        if (victoryTimer != null) {
            victoryTimer.stop();
            victoryTimer = null;
        }
        motionFrom = null;
        motionTo = null;
        smoke.clear();
        sparks.clear();
        shakeTicks = 0;
        game.reset();
        Maze maze = game.maze();
        for (PixelTile[] row : tiles) {
            for (PixelTile tile : row) {
                tile.setMaze(maze);
            }
        }
        hint = null;
        flagDrop = 0;
        victoryAnimationStarted = false;
        boardLayers.doLayout();
        draw("Fresh start. Find another route.");
    }

    @Override
    public void removeNotify() {
        if (motionTimer != null)
            motionTimer.stop();
        if (victoryTimer != null)
            victoryTimer.stop();
        super.removeNotify();
    }

    private void startMotionTimer() {
        if (motionTimer == null) {
            motionTimer = new Timer(16, event -> tickMotion());
        }
        if (!motionTimer.isRunning())
            motionTimer.start();
    }

    private void tickMotion() {
        if (motionTo != null) {
            motionFrame++;
            if (motionFrame % 2 == 0)
                addSmoke();
            if (motionFrame >= MOVE_ANIMATION_TICKS) {
                motionFrom = null;
                motionTo = null;
                if (game.won()) {
                    draw("Clean escape in " + game.moves() + " moves!");
                    startVictoryAnimation();
                }
            }
        }

        updateParticles(smoke);
        updateParticles(sparks);
        if (shakeTicks > 0) {
            shakeTicks--;
            boardLayers.doLayout();
        }
        effectsOverlay.repaint();

        if (motionTo == null && smoke.isEmpty() && sparks.isEmpty() && shakeTicks == 0) {
            motionTimer.stop();
            motionTimer = null;
        }
    }

    private void addSmoke() {
        Point2D.Double center = playerCenter();
        double x = center.x - directionCol * 13 + random.nextDouble() * 6 - 3;
        double y = center.y - directionRow * 13 + random.nextDouble() * 6 - 3;
        smoke.add(new Particle(x, y, random.nextDouble() * 0.6 - 0.3,
                random.nextDouble() * 0.6 - 0.3, 18, 7));
    }

    private void addSparks() {
        Point2D.Double center = cellCenter(game.player());
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 1.5 + random.nextDouble() * 3.5;
            sparks.add(new Particle(center.x, center.y,
                    Math.cos(angle) * speed, Math.sin(angle) * speed, 11, 3));
        }
    }

    private void updateParticles(List<Particle> particles) {
        Iterator<Particle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            Particle particle = iterator.next();
            particle.x += particle.velocityX;
            particle.y += particle.velocityY;
            particle.age++;
            if (particle.age >= particle.lifetime)
                iterator.remove();
        }
    }

    private int shakeOffsetX() {
        if (shakeTicks == 0)
            return 0;
        int[] offsets = {-4, 3, -2, 4, -1};
        return offsets[shakeTicks % offsets.length];
    }

    private int shakeOffsetY() {
        if (shakeTicks == 0)
            return 0;
        int[] offsets = {2, -3, 4, -2, 1};
        return offsets[shakeTicks % offsets.length];
    }

    private Rectangle tileBounds(Cell cell) {
        return grid.getComponent(cell.row() * game.maze().width() + cell.col()).getBounds();
    }

    private Point2D.Double cellCenter(Cell cell) {
        Rectangle bounds = tileBounds(cell);
        return new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
    }

    private Point2D.Double playerCenter() {
        if (motionTo == null)
            return cellCenter(game.player());
        Point2D.Double from = cellCenter(motionFrom);
        Point2D.Double to = cellCenter(motionTo);
        double progress = Math.min(1.0, motionFrame / (double) MOVE_ANIMATION_TICKS);
        return new Point2D.Double(
                from.x + (to.x - from.x) * progress,
                from.y + (to.y - from.y) * progress);
    }

    private void drawCar(Graphics2D graphics, int centerX, int centerY, int scale) {
        Graphics2D car = (Graphics2D) graphics.create();
        car.translate(centerX, centerY);
        car.rotate(Math.atan2(directionCol, -directionRow));
        int width = AE86_SPRITE[0].length() * scale;
        int height = AE86_SPRITE.length * scale;
        for (int row = 0; row < AE86_SPRITE.length; row++) {
            for (int col = 0; col < AE86_SPRITE[row].length(); col++) {
                Color pixel = colorForPixel(AE86_SPRITE[row].charAt(col));
                if (pixel != null) {
                    car.setColor(pixel);
                    car.fillRect(-width / 2 + col * scale,
                            -height / 2 + row * scale, scale, scale);
                }
            }
        }
        car.dispose();
    }

    private static Color colorForPixel(char pixel) {
        switch (pixel) {
            case 'H':
                return new Color(190, 86, 66);
            case 'K':
                return new Color(14, 17, 22);
            case 'S':
                return new Color(238, 184, 137);
            case 'M':
                return new Color(90, 225, 209);
            case 'B':
                return new Color(58, 75, 112);
            case 'D':
                return new Color(73, 168, 244);
            case 'L':
                return new Color(186, 231, 255);
            case 'G':
                return new Color(247, 185, 73);
            case 'Y':
                return new Color(255, 224, 92);
            case 'W':
                return new Color(238, 238, 224);
            case 'R':
                return new Color(217, 47, 42);
            default:
                return null;
        }
    }

    private void startVictoryAnimation() {
        if (victoryAnimationStarted)
            return;
        victoryAnimationStarted = true;
        victoryTimer = new Timer(55, event -> {
            flagDrop++;
            Maze maze = game.maze();
            tiles[maze.exit().row()][maze.exit().col()].setFlagDrop(flagDrop);
            if (flagDrop >= FLAG_DROP_STEPS) {
                victoryTimer.stop();
                victoryTimer = null;
            }
        });
        victoryTimer.start();
    }

    private void showHint() {
        if (game.won()) {
            draw("Already at the exit.");
            return;
        }
        List<Cell> route = game.route();
        hint = route.size() > 1 ? route.get(1) : null;
        draw(hint == null ? "No route to the exit." : "Try the tile marked +.");
    }

    private void draw(String feedback) {
        Maze maze = game.maze();
        for (int r = 0; r < tiles.length; r++) {
            for (int c = 0; c < tiles[r].length; c++) {
                Cell p = new Cell(r, c);
                PixelTile tile = tiles[r][c];

                char mark;
                Color background;

                if (p.equals(hint)) {
                    mark = '+';
                    background = HINT;
                } else if (p.equals(game.player())) {
                    mark = ' ';
                    background = OPEN;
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

                tile.setAppearance(mark, background, !maze.open(p), p.equals(maze.exit()));
                if (p.equals(maze.exit()))
                    tile.setFlagDrop(flagDrop);
            }
        }

        moveCount.setText("Moves  " + game.moves());
        status.setText("  " + (game.won() && motionTo == null ? "Escape complete" : "On the move")
                + "  |  " + feedback);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) {
                // Use the platform look and feel if Nimbus is unavailable.
            }

            JFrame frame = new JFrame("Akina Night Run - Panda 86");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            Random mazeRandom = new Random();
            GameState game = new GameState(
                    () -> Maze.randomized(5, 7, mazeRandom), new BfsFinder());
            frame.setContentPane(new MazeApp(game));
            frame.pack();
            frame.setMinimumSize(new Dimension(620, 720));
            frame.setLocationByPlatform(true);
            frame.setResizable(true);
            frame.setVisible(true);
        });
    }

    private static final class PixelTile extends JComponent {
        private final int row;
        private final int col;
        private Maze maze;
        private char marker = ' ';
        private Color fill = OPEN;
        private boolean wall;
        private boolean exit;
        private int flagDrop;

        PixelTile(int row, int col, Maze maze) {
            this.row = row;
            this.col = col;
            this.maze = maze;
        }

        void setMaze(Maze maze) {
            this.maze = maze;
            repaint();
        }

        void setAppearance(char marker, Color fill, boolean wall, boolean exit) {
            this.marker = marker;
            this.fill = fill;
            this.wall = wall;
            this.exit = exit;
            repaint();
        }

        void setFlagDrop(int flagDrop) {
            this.flagDrop = Math.min(flagDrop, FLAG_DROP_STEPS);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setColor(fill);
            g.fillRect(0, 0, getWidth(), getHeight());
            if (wall) {
                drawWallTexture(g);
            } else {
                drawFloorTexture(g);
            }

            if (exit) {
                drawExitFlag(g);
            }
            String[] sprite = spriteFor(marker);
            if (sprite != null) {
                if (marker == 'P' && exit) {
                    int scale = 2;
                    int x = getWidth() - sprite[0].length() * scale - 2;
                    int y = (getHeight() - sprite.length * scale) / 2;
                    drawSprite(g, sprite, scale, x, y);
                } else {
                    drawSprite(g, sprite);
                }
            }
            g.setColor(BORDER);
            g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            g.dispose();
        }

        private void drawWallTexture(Graphics2D g) {
            g.setColor(new Color(35, 40, 47));
            g.fillRect(3, 3, getWidth() - 6, getHeight() - 6);
            drawGuardrail(g, 4, getHeight() / 2 - 4, getWidth() - 8, true);
        }

        private void drawFloorTexture(Graphics2D g) {
            g.setColor(new Color(47, 52, 58));
            g.fillRect(8, 9, 3, 2);
            g.fillRect(getWidth() - 12, getHeight() - 13, 2, 3);

            g.setColor(new Color(190, 155, 74));
            for (int y = 7; y < getHeight(); y += 18)
                g.fillRect(getWidth() / 2 - 1, y, 2, 7);
            for (int x = 7; x < getWidth(); x += 18)
                g.fillRect(x, getHeight() / 2 - 1, 7, 2);

            if (row == 0 || !maze.open(new Cell(row - 1, col)))
                drawGuardrail(g, 0, 0, getWidth(), true);
            if (row == maze.height() - 1 || !maze.open(new Cell(row + 1, col)))
                drawGuardrail(g, 0, getHeight() - 4, getWidth(), true);
            if (col == 0 || !maze.open(new Cell(row, col - 1)))
                drawGuardrail(g, 0, 0, getHeight(), false);
            if (col == maze.width() - 1 || !maze.open(new Cell(row, col + 1)))
                drawGuardrail(g, getWidth() - 4, 0, getHeight(), false);
        }

        private void drawGuardrail(Graphics2D g, int x, int y, int length, boolean horizontal) {
            for (int offset = 0; offset < length; offset += 10) {
                g.setColor((offset / 10) % 2 == 0
                        ? new Color(214, 55, 48) : new Color(238, 232, 209));
                int segment = Math.min(10, length - offset);
                if (horizontal)
                    g.fillRect(x + offset, y, segment, 4);
                else
                    g.fillRect(x, y + offset, 4, segment);
            }
        }

        private void drawExitFlag(Graphics2D g) {
            int poleX = 6;
            int poleTop = 5;
            int poleBottom = getHeight() - 6;
            int flagY = 7 + flagDrop * 2;

            g.setColor(new Color(190, 204, 222));
            g.fillRect(poleX, poleTop, 3, poleBottom - poleTop);
            g.setColor(new Color(106, 126, 151));
            g.fillRect(poleX - 5, poleBottom, 13, 3);

            g.setColor(new Color(247, 185, 73));
            g.fillRect(poleX + 3, flagY, 24, 4);
            g.setColor(new Color(190, 86, 66));
            g.fillRect(poleX + 3, flagY + 4, 20, 4);
            g.setColor(new Color(247, 185, 73));
            g.fillRect(poleX + 3, flagY + 8, 16, 4);
        }

        private String[] spriteFor(char symbol) {
            if (symbol == 'S')
                return ENTRY_SPRITE;
            if (symbol == '+')
                return HINT_SPRITE;
            return null;
        }

        private void drawSprite(Graphics2D g, String[] sprite) {
            int scale = Math.max(2, Math.min(getWidth() / 14, getHeight() / 14));
            int spriteWidth = sprite[0].length() * scale;
            int spriteHeight = sprite.length * scale;
            int startX = (getWidth() - spriteWidth) / 2;
            int startY = (getHeight() - spriteHeight) / 2;
            drawSprite(g, sprite, scale, startX, startY);
        }

        private void drawSprite(Graphics2D g, String[] sprite, int scale, int startX, int startY) {
            for (int row = 0; row < sprite.length; row++) {
                for (int col = 0; col < sprite[row].length(); col++) {
                    Color pixel = colorForPixel(sprite[row].charAt(col));
                    if (pixel == null)
                        continue;
                    g.setColor(pixel);
                    g.fillRect(startX + col * scale, startY + row * scale, scale, scale);
                }
            }
        }

    }

    private final class EffectsOverlay extends JComponent {
        EffectsOverlay() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            for (Particle particle : smoke)
                drawParticle(g, particle, false);
            for (Particle particle : sparks)
                drawParticle(g, particle, true);

            Point2D.Double center = playerCenter();
            Rectangle bounds = tileBounds(game.player());
            int scale = Math.max(2, Math.min(3, Math.min(bounds.width, bounds.height) / 16));
            drawCar(g, (int) Math.round(center.x), (int) Math.round(center.y), scale);
            g.dispose();
        }

        private void drawParticle(Graphics2D g, Particle particle, boolean spark) {
            float opacity = 1.0f - particle.age / (float) particle.lifetime;
            if (spark) {
                g.setColor(new Color(255, 142, 35, Math.max(0, (int) (255 * opacity))));
                g.fillRect((int) particle.x, (int) particle.y,
                        particle.size, particle.size);
                g.setColor(new Color(255, 224, 100, Math.max(0, (int) (220 * opacity))));
                g.fillRect((int) particle.x + 1, (int) particle.y + 1, 2, 2);
            } else {
                int alpha = Math.max(0, (int) (135 * opacity));
                g.setColor(new Color(230, 235, 238, alpha));
                int size = particle.size + particle.age / 4;
                g.fillRect((int) particle.x - size / 2,
                        (int) particle.y - size / 2, size, size);
            }
        }
    }

    private static final class Particle {
        private double x;
        private double y;
        private final double velocityX;
        private final double velocityY;
        private final int lifetime;
        private final int size;
        private int age;

        Particle(double x, double y, double velocityX, double velocityY,
                int lifetime, int size) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.lifetime = lifetime;
            this.size = size;
        }
    }
}
