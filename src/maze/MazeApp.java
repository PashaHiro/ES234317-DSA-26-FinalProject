package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");

    private static final Color CANVAS = new Color(9, 13, 23);
    private static final Color PANEL = new Color(24, 33, 49);
    private static final Color OPEN = new Color(0x16, 0x19, 0x20);
    private static final Color BORDER = new Color(83, 91, 101);
    private static final Color ROAD_MARKING = new Color(0xEA, 0xB3, 0x08);
    private static final int GUARDRAIL_MARGIN = 24;
    private static final int MOVE_ANIMATION_TICKS = 13;
    private static final int SKID_MARK_ALPHA = 210;
    private static final int SKID_FADE_STEP = 5;
    private static final int SKID_FADE_INTERVAL_MS = 60;
    private static final int GHOST_AFTERIMAGE_COUNT = 5;
    private static final int GHOST_FADE_DURATION_MS = 600;
    private static final int HINTS_PER_ROUND = 2;
    private static final int BLIND_HEADLIGHT_TICKS = 32;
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
    private final GameState game;
    private final PixelTile[][] tiles;
    private final ArcadeSound arcadeSound = new ArcadeSound();
    private final JLabel status = new JLabel();
    private final JLabel moveCount = new JLabel();
    private final Random random = new Random();
    private final List<Particle> smoke = new ArrayList<>();
    private final List<Particle> sparks = new ArrayList<>();
    private final List<ComicText> comicTexts = new ArrayList<>();
    private final List<PixelTile> rivalCarTiles = new ArrayList<>();
    private final List<SkidMark> skidMarks = new ArrayList<>();
    private Cell motionFrom;
    private Cell motionTo;
    private GhostCarEffect ghostCar;
    private JButton hintButton;
    private WaterCupIndicator waterCupIndicator;
    private BlindAttackOverlay blindOverlay;
    private JPanel victoryOverlay;
    private JPanel grid;
    private JLayeredPane boardLayers;
    private ArenaBorder arenaBorder;
    private EffectsOverlay effectsOverlay;
    private Timer motionTimer;
    private Timer skidFadeTimer;
    private Timer ghostTimer;
    private Timer obstacleBlinkTimer;
    private int motionFrame;
    private int directionRow = -1;
    private int directionCol;
    private int shakeTicks;
    private int hintsUsed;
    private int spectatorFrame;
    private int finishCelebrationTicks;
    private int cameraFlashTicks;
    private int flashSpectatorGroup = -1;
    private int flashSpectatorIndex = -1;
    private int optimalMoves;
    private int waterSloshTicks;
    private int waterSloshDirection = 1;
    private int blindHeadlightTicks;
    private double driftAngle;
    private double waterLevel = 1.0;
    private boolean hazardLightsOn = true;
    private boolean blindAttack;

    public MazeApp(GameState game) {
        super(new BorderLayout(14, 14));
        this.game = game;
        optimalMoves = Math.max(0, game.route().size() - 1);
        setFocusable(true);
        setBackground(CANVAS);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        Maze maze = game.maze();
        tiles = new PixelTile[maze.height()][maze.width()];

        add(createHeader(), BorderLayout.NORTH);
        add(createBoard(), BorderLayout.CENTER);
        add(createControls(), BorderLayout.SOUTH);
        bindActionKey(KeyEvent.VK_H, "SHOW-HINT", this::showHint);
        bindActionKey(KeyEvent.VK_R, "RESTART-GAME", this::restartGame);
        draw("Instruktur: Jaga keseimbangan sejak awal.");
    }

    private void flashBlindHeadlights() {
        blindHeadlightTicks = BLIND_HEADLIGHT_TICKS;
        effectsOverlay.repaint();
        startMotionTimer();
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
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(createBlindAttackToggle());

        moveCount.setOpaque(false);
        moveCount.setFont(new Font("Monospaced", Font.BOLD, 24));
        moveCount.setForeground(new Color(0x4a, 0xde, 0x80));
        moveCount.setHorizontalAlignment(SwingConstants.CENTER);
        moveCount.setText("000");

        JLabel tachometerLabel = new JLabel("RPM / MOVES");
        tachometerLabel.setFont(new Font("Monospaced", Font.BOLD, 9));
        tachometerLabel.setForeground(new Color(0xea, 0xb3, 0x08));
        tachometerLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel readout = new JPanel(new BorderLayout(0, 2));
        readout.setOpaque(false);
        readout.add(tachometerLabel, BorderLayout.NORTH);
        readout.add(moveCount, BorderLayout.CENTER);

        JPanel tachometer = new JPanel(new BorderLayout());
        tachometer.setBackground(Color.BLACK);
        tachometer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x4a, 0xde, 0x80), 2),
                BorderFactory.createCompoundBorder(
                        new EmptyBorder(3, 3, 3, 3),
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(new Color(0xea, 0xb3, 0x08)),
                                new EmptyBorder(5, 12, 5, 12)))));
        tachometer.add(readout, BorderLayout.CENTER);

        waterCupIndicator = new WaterCupIndicator();
        JPanel instruments = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        instruments.setOpaque(false);
        instruments.add(tachometer);
        instruments.add(waterCupIndicator);
        instruments.add(createSfxToggle());

        header.add(titlePanel, BorderLayout.WEST);
        header.add(instruments, BorderLayout.EAST);
        return header;
    }

    private JToggleButton createBlindAttackToggle() {
        JToggleButton toggle = new JToggleButton("BLIND ATTACK: OFF");
        toggle.setPreferredSize(new Dimension(142, 28));
        toggle.setFont(new Font("Monospaced", Font.BOLD, 9));
        toggle.setForeground(new Color(0xf8, 0xfa, 0xfc));
        toggle.setBackground(new Color(0x1e, 0x29, 0x3b));
        toggle.setOpaque(true);
        toggle.setFocusPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x38, 0xbd, 0xf8)),
                new EmptyBorder(4, 7, 4, 7)));
        toggle.addActionListener(event -> {
            blindAttack = toggle.isSelected();
            blindHeadlightTicks = 0;
            blindOverlay.setVisible(blindAttack);
            toggle.setText(blindAttack ? "BLIND ATTACK: ON" : "BLIND ATTACK: OFF");
            toggle.setBackground(blindAttack
                    ? new Color(0x45, 0x20, 0x20) : new Color(0x1e, 0x29, 0x3b));
            toggle.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(blindAttack
                            ? new Color(0xf9, 0x73, 0x16) : new Color(0x38, 0xbd, 0xf8)),
                    new EmptyBorder(4, 7, 4, 7)));
            effectsOverlay.repaint();
            boardLayers.repaint();
        });
        return toggle;
    }

    private JToggleButton createSfxToggle() {
        boolean soundEnabled = arcadeSound.isEnabled();
        JToggleButton toggle = new JToggleButton(
                soundEnabled ? "SFX: ON" : "SFX: OFF", soundEnabled);
        toggle.setPreferredSize(new Dimension(82, 34));
        toggle.setFont(new Font("Monospaced", Font.BOLD, 9));
        toggle.setForeground(new Color(0xf8, 0xfa, 0xfc));
        toggle.setBackground(new Color(0x1e, 0x29, 0x3b));
        toggle.setOpaque(true);
        toggle.setFocusPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x38, 0xbd, 0xf8)),
                new EmptyBorder(5, 6, 5, 6)));
        toggle.addActionListener(event -> {
            boolean enabled = toggle.isSelected();
            arcadeSound.setEnabled(enabled);
            toggle.setText(enabled ? "SFX: ON" : "SFX: OFF");
        });
        return toggle;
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
        blindOverlay = new BlindAttackOverlay();
        blindOverlay.setVisible(false);
        arenaBorder = new ArenaBorder();
        boardLayers = new JLayeredPane() {
            @Override
            public void doLayout() {
                int x = GUARDRAIL_MARGIN + shakeOffsetX();
                int y = GUARDRAIL_MARGIN + shakeOffsetY();
                int width = Math.max(0, getWidth() - GUARDRAIL_MARGIN * 2);
                int height = Math.max(0, getHeight() - GUARDRAIL_MARGIN * 2);
                arenaBorder.setBounds(0, 0, getWidth(), getHeight());
                grid.setBounds(x, y, width, height);
                blindOverlay.setBounds(x, y, width, height);
                effectsOverlay.setBounds(x, y, width, height);
                if (victoryOverlay != null)
                    victoryOverlay.setBounds(0, 0, getWidth(), getHeight());
                grid.doLayout();
            }
        };
        boardLayers.setLayout(null);
        boardLayers.setOpaque(true);
        boardLayers.setBackground(PANEL);
        Dimension gridSize = grid.getPreferredSize();
        boardLayers.setPreferredSize(new Dimension(
                gridSize.width + GUARDRAIL_MARGIN * 2,
                gridSize.height + GUARDRAIL_MARGIN * 2));
        boardLayers.add(arenaBorder, JLayeredPane.DEFAULT_LAYER);
        boardLayers.add(grid, JLayeredPane.PALETTE_LAYER);
        boardLayers.add(blindOverlay, Integer.valueOf(JLayeredPane.PALETTE_LAYER + 1));
        boardLayers.add(effectsOverlay, JLayeredPane.MODAL_LAYER);
        boardCard.add(boardLayers);
        return boardCard;
    }

    private JPanel createControls() {
        JPanel controls = new JPanel(new BorderLayout(14, 8));
        controls.setOpaque(false);

        status.setOpaque(true);
        status.setBackground(new Color(0x0b, 0x10, 0x1b));
        status.setForeground(new Color(207, 218, 232));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x38, 0xbd, 0xf8)),
                new EmptyBorder(9, 12, 9, 12)));
        controls.add(status, BorderLayout.NORTH);

        JPanel lower = new JPanel(new BorderLayout(16, 8));
        lower.setOpaque(false);
        lower.add(createDirectionPad(), BorderLayout.WEST);

        JPanel actions = new JPanel(new GridLayout(2, 1, 8, 8));
        actions.setOpaque(false);
        hintButton = createActionButton("Hint (2)", false, e -> showHint());
        hintButton.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics graphics, AbstractButton button,
                    Rectangle textBounds, String text) {
                Color previous = graphics.getColor();
                graphics.setColor(button.isEnabled()
                        ? button.getForeground() : new Color(0xf8, 0xfa, 0xfc));
                FontMetrics metrics = graphics.getFontMetrics();
                javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(
                        graphics, text, button.getDisplayedMnemonicIndex(),
                        textBounds.x, textBounds.y + metrics.getAscent());
                graphics.setColor(previous);
            }
        });
        hintButton.setBackground(new Color(0x1e, 0x29, 0x3b));
        hintButton.setForeground(new Color(0xf8, 0xfa, 0xfc));
        hintButton.setOpaque(true);
        hintButton.setContentAreaFilled(true);
        hintButton.setBorderPainted(true);
        hintButton.setFocusPainted(false);
        hintButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x38, 0xbd, 0xf8)),
                new EmptyBorder(8, 12, 8, 12)));
        hintButton.setIcon(new WaterCupIcon());
        hintButton.setDisabledIcon(hintButton.getIcon());
        hintButton.setIconTextGap(7);
        actions.add(hintButton);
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

    private void bindActionKey(int keyCode, String actionKey, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(keyCode, 0), actionKey);
        getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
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
            draw("FINISH! Catatan terbaik di lintasan downhill!");
            return;
        }
        if (motionTo != null)
            return;

        Cell previous = game.player();
        boolean moved = game.move(dr, dc);
        if (!moved) {
            addSparks();
            addCollisionText(dr, dc);
            arcadeSound.playCollision();
            if (blindAttack)
                flashBlindHeadlights();
            shakeTicks = 10;
            waterSloshTicks = 36;
            waterSloshDirection = random.nextBoolean() ? 1 : -1;
            startMotionTimer();
            boardLayers.doLayout();
            effectsOverlay.repaint();
            waterCupIndicator.repaint();
            draw("An obstacle blocks your way. Find another line.");
            return;
        }

        clearGhostCar();
        addSkidMark(previous, dr, dc);
        boolean directionChanged = directionRow != dr || directionCol != dc;
        int turnDirection = directionCol * dr - directionRow * dc;
        driftAngle = turnDirection == 0 ? 0.0
                : Math.copySign(Math.toRadians(12), turnDirection);
        motionFrom = previous;
        motionTo = game.player();
        motionFrame = 0;
        directionRow = dr;
        directionCol = dc;
        if (directionChanged) {
            addDriftText();
            arcadeSound.playTireSqueal();
        }
        if (game.won()) {
            finishCelebrationTicks = 90;
            arcadeSound.playFinish();
        }
        startMotionTimer();
        String feedback = game.won()
                ? "FINISH! Catatan terbaik di lintasan downhill!"
                : random.nextBoolean()
                        ? "Pembalap: Fokus pada titik pengereman..."
                        : "Spotter: Jaga garis balap tetap bersih.";
        draw(feedback);
    }

    private void restartGame() {
        if (motionTimer != null) {
            motionTimer.stop();
            motionTimer = null;
        }
        if (skidFadeTimer != null) {
            skidFadeTimer.stop();
            skidFadeTimer = null;
        }
        if (victoryOverlay != null) {
            boardLayers.remove(victoryOverlay);
            victoryOverlay = null;
        }
        clearGhostCar();
        motionFrom = null;
        motionTo = null;
        smoke.clear();
        sparks.clear();
        comicTexts.clear();
        skidMarks.clear();
        shakeTicks = 0;
        directionRow = -1;
        directionCol = 0;
        driftAngle = 0.0;
        spectatorFrame = 0;
        finishCelebrationTicks = 0;
        cameraFlashTicks = 0;
        waterSloshTicks = 0;
        blindHeadlightTicks = 0;
        flashSpectatorGroup = -1;
        flashSpectatorIndex = -1;
        game.reset();
        optimalMoves = Math.max(0, game.route().size() - 1);
        Maze maze = game.maze();
        for (PixelTile[] row : tiles) {
            for (PixelTile tile : row) {
                tile.setMaze(maze);
            }
        }
        hintsUsed = 0;
        updateHintButton();
        boardLayers.doLayout();
        arenaBorder.repaint();
        draw("Instruktur: Jaga keseimbangan sejak awal.");
    }

    @Override
    public void removeNotify() {
        if (motionTimer != null)
            motionTimer.stop();
        arcadeSound.stopPlayback();
        if (obstacleBlinkTimer != null)
            obstacleBlinkTimer.stop();
        if (skidFadeTimer != null) {
            skidFadeTimer.stop();
            skidFadeTimer = null;
        }
        clearGhostCar();
        super.removeNotify();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!skidMarks.isEmpty())
            startSkidFadeTimer();
        updateObstacleBlinkTimer();
    }

    private void updateObstacleBlinkTimer() {
        rivalCarTiles.clear();
        for (PixelTile[] row : tiles) {
            for (PixelTile tile : row) {
                if (tile.hasRivalCarObstacle()) {
                    tile.setHazardLightsOn(hazardLightsOn);
                    rivalCarTiles.add(tile);
                }
            }
        }

        if (rivalCarTiles.isEmpty()) {
            if (obstacleBlinkTimer != null)
                obstacleBlinkTimer.stop();
            return;
        }

        if (obstacleBlinkTimer == null) {
            obstacleBlinkTimer = new Timer(420, event -> {
                hazardLightsOn = !hazardLightsOn;
                for (PixelTile tile : rivalCarTiles)
                    tile.setHazardLightsOn(hazardLightsOn);
            });
        }
        if (isDisplayable() && !obstacleBlinkTimer.isRunning())
            obstacleBlinkTimer.start();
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
                settleDriftText();
                motionFrom = null;
                motionTo = null;
                if (blindAttack)
                    flashBlindHeadlights();
                if (game.won()) {
                    draw("FINISH! Catatan terbaik di lintasan downhill!");
                    showVictoryOverlay();
                }
            }
        }

        updateParticles(smoke);
        updateParticles(sparks);
        advanceComicTexts();
        if (shakeTicks > 0) {
            shakeTicks--;
            boardLayers.doLayout();
        }
        if (finishCelebrationTicks > 0)
            finishCelebrationTicks--;
        if (waterSloshTicks > 0) {
            waterSloshTicks--;
            waterCupIndicator.repaint();
        }
        if (blindHeadlightTicks > 0) {
            blindHeadlightTicks--;
            effectsOverlay.repaint();
        }
        if (motionTo != null || finishCelebrationTicks > 0 || cameraFlashTicks > 0) {
            spectatorFrame++;
            arenaBorder.advanceSpectators();
        }
        effectsOverlay.repaint();

        if (motionTo == null && smoke.isEmpty() && sparks.isEmpty() && comicTexts.isEmpty()
                && shakeTicks == 0
                && finishCelebrationTicks == 0 && cameraFlashTicks == 0
                && waterSloshTicks == 0 && blindHeadlightTicks == 0) {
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

    private void addDriftText() {
        ComicText text = new ComicText("ギュオオオ!", false, 36, true);
        positionBehindCar(text, playerCenter());
        comicTexts.add(text);
    }

    private void addCollisionText(int dr, int dc) {
        Point2D.Double center = cellCenter(game.player());
        comicTexts.add(new ComicText("ガガガ!", true, 24, false,
                center.x + dc * 18, center.y + dr * 18 - 8));
    }

    private void positionBehindCar(ComicText text, Point2D.Double center) {
        text.x = center.x - directionCol * 27;
        text.y = center.y - directionRow * 27 - 7;
    }

    private void settleDriftText() {
        Point2D.Double center = playerCenter();
        for (ComicText text : comicTexts) {
            if (text.followsCar) {
                positionBehindCar(text, center);
                text.followsCar = false;
            }
        }
    }

    private void advanceComicTexts() {
        Iterator<ComicText> iterator = comicTexts.iterator();
        while (iterator.hasNext()) {
            ComicText text = iterator.next();
            if (text.followsCar)
                positionBehindCar(text, playerCenter());
            text.age++;
            if (text.age >= text.lifetime)
                iterator.remove();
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

    private void addSkidMark(Cell cell, int dr, int dc) {
        for (SkidMark mark : skidMarks) {
            if (mark.row == cell.row() && mark.col == cell.col()) {
                mark.directionRow = dr;
                mark.directionCol = dc;
                mark.alpha = SKID_MARK_ALPHA;
                startSkidFadeTimer();
                effectsOverlay.repaint();
                return;
            }
        }
        skidMarks.add(new SkidMark(cell.row(), cell.col(), dr, dc, SKID_MARK_ALPHA));
        startSkidFadeTimer();
        effectsOverlay.repaint();
    }

    private void startSkidFadeTimer() {
        if (skidFadeTimer != null)
            return;
        skidFadeTimer = new Timer(SKID_FADE_INTERVAL_MS, event -> fadeSkidMarks());
        skidFadeTimer.start();
    }

    private void fadeSkidMarks() {
        Iterator<SkidMark> iterator = skidMarks.iterator();
        while (iterator.hasNext()) {
            SkidMark mark = iterator.next();
            mark.alpha -= SKID_FADE_STEP;
            if (mark.alpha <= 0)
                iterator.remove();
        }
        effectsOverlay.repaint();
        if (skidMarks.isEmpty()) {
            skidFadeTimer.stop();
            skidFadeTimer = null;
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
        drawCarSprite(graphics, centerX, centerY, scale, false);
    }

    private void drawCarSilhouette(Graphics2D graphics, int centerX, int centerY, int scale) {
        drawCarSprite(graphics, centerX, centerY, scale, true);
    }

    private void drawCarSprite(Graphics2D graphics, int centerX, int centerY,
            int scale, boolean silhouette) {
        Graphics2D car = (Graphics2D) graphics.create();
        car.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        car.translate(centerX, centerY);
        double heading = Math.atan2(directionCol, -directionRow);
        if (motionTo != null) {
            double progress = Math.min(1.0, motionFrame / (double) MOVE_ANIMATION_TICKS);
            heading += driftAngle * Math.sin(Math.PI * progress);
        }
        car.rotate(heading);

        int bodyWidth = scale * 8;
        int bodyLength = scale * 13;
        int halfWidth = bodyWidth / 2;
        int halfLength = bodyLength / 2;
        int wheelWidth = scale * 2;
        int wheelLength = scale * 3;
        Color bodyColor = silhouette ? new Color(42, 47, 56) : new Color(0xf8, 0xfa, 0xfc);
        Color outlineColor = silhouette ? new Color(15, 19, 26) : new Color(71, 79, 91);
        Color hoodColor = silhouette ? new Color(11, 15, 22) : new Color(0x1e, 0x29, 0x3b);
        Color glassColor = silhouette ? new Color(8, 11, 17) : new Color(0x0f, 0x17, 0x2a);
        Color trimColor = silhouette ? new Color(7, 9, 13) : new Color(0x1e, 0x29, 0x3b);

        car.setColor(new Color(0, 0, 0, silhouette ? 100 : 130));
        car.fillRoundRect(-halfWidth + scale, -halfLength + 3 * scale,
                bodyWidth, bodyLength, 5 * scale, 5 * scale);

        int[] wheelCentersY = {-bodyLength / 3, bodyLength / 3};
        car.setColor(new Color(5, 7, 10));
        for (int wheelY : wheelCentersY) {
            car.fillRoundRect(-halfWidth - scale / 2,
                    wheelY - wheelLength / 2, wheelWidth, wheelLength, scale, scale);
            car.fillRoundRect(halfWidth - wheelWidth + scale / 2,
                    wheelY - wheelLength / 2, wheelWidth, wheelLength, scale, scale);
        }

        Path2D body = new Path2D.Double();
        body.moveTo(-halfWidth + 2 * scale, -halfLength);
        body.lineTo(halfWidth - 2 * scale, -halfLength);
        body.lineTo(halfWidth, -halfLength + 3 * scale);
        body.lineTo(halfWidth, halfLength - 3 * scale);
        body.lineTo(halfWidth - 2 * scale, halfLength);
        body.lineTo(-halfWidth + 2 * scale, halfLength);
        body.lineTo(-halfWidth, halfLength - 3 * scale);
        body.lineTo(-halfWidth, -halfLength + 3 * scale);
        body.closePath();
        car.setColor(bodyColor);
        car.fill(body);
        car.setStroke(new BasicStroke(Math.max(1.0f, scale * 0.35f)));
        car.setColor(outlineColor);
        car.draw(body);

        car.setColor(hoodColor);
        car.fillRoundRect(-halfWidth + scale, -halfLength + 2 * scale,
                bodyWidth - 2 * scale, 3 * scale, scale, scale);

        car.setColor(trimColor);
        car.fillRect(-halfWidth + scale, -scale / 2,
                scale, bodyLength / 3);
        car.fillRect(halfWidth - 2 * scale, -scale / 2,
                scale, bodyLength / 3);

        drawCarWindow(car, -halfLength + 5 * scale, 2 * scale,
                bodyWidth - 4 * scale, scale, glassColor, silhouette);
        drawCarWindow(car, halfLength - 5 * scale, 2 * scale,
                bodyWidth - 4 * scale, scale, glassColor, silhouette);

        car.setColor(silhouette ? hoodColor : new Color(0x94, 0xa3, 0xb8, 190));
        car.drawLine(-scale, 0, scale, 0);
        if (!silhouette) {
            car.setColor(hoodColor);
            car.fillRoundRect(-halfWidth - scale, -scale,
                    scale, 2 * scale, scale, scale);
            car.fillRoundRect(halfWidth, -scale,
                    scale, 2 * scale, scale, scale);

            car.setColor(new Color(0xfe, 0xfc, 0xe8));
            car.fillRect(-halfWidth + 2 * scale, -halfLength + scale,
                    2 * scale, scale);
            car.fillRect(halfWidth - 4 * scale, -halfLength + scale,
                    2 * scale, scale);

            car.setColor(new Color(0xef, 0x44, 0x44));
            car.fillRect(-halfWidth + 2 * scale, halfLength - 2 * scale,
                    2 * scale, scale);
            car.fillRect(halfWidth - 4 * scale, halfLength - 2 * scale,
                    2 * scale, scale);
        }
        car.dispose();
    }

    private void drawCarWindow(Graphics2D car, int y, int height,
            int width, int reflectionOffset, Color glassColor, boolean silhouette) {
        int left = -width / 2;
        Path2D window = new Path2D.Double();
        window.moveTo(left + 2, y);
        window.lineTo(left + width - 2, y);
        window.lineTo(left + width, y + height);
        window.lineTo(left, y + height);
        window.closePath();
        car.setColor(glassColor);
        car.fill(window);
        car.setColor(silhouette
                ? new Color(28, 33, 41) : new Color(0x94, 0xa3, 0xb8, 200));
        car.drawLine(left + 2, y + reflectionOffset,
                left + width - 3, y + reflectionOffset);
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

    private void showHint() {
        if (game.won()) {
            draw("FINISH! Catatan terbaik di lintasan downhill!");
            return;
        }
        if (hintsUsed >= HINTS_PER_ROUND) {
            draw("No hints left this round.");
            return;
        }
        List<Cell> route = game.route();
        if (route.size() <= 1) {
            draw("No route to the exit.");
            return;
        }

        hintsUsed++;
        if (blindAttack)
            flashBlindHeadlights();
        startGhostCar(route);
        updateHintButton();
        draw("Spotter: Menghitung jalur tercepat melewati tikungan...");
    }

    private void startGhostCar(List<Cell> route) {
        clearGhostCar();

        List<Point2D.Double> path = new ArrayList<>();
        path.add(playerCenter());
        int firstRouteCell = motionTo == null ? 1 : 0;
        for (int i = firstRouteCell; i < route.size(); i++)
            path.add(cellCenter(route.get(i)));

        if (path.size() < 2)
            return;

        int travelDuration = Math.max(480, (path.size() - 1) * 62);
        ghostCar = new GhostCarEffect(path, travelDuration);
        ghostTimer = new Timer(16, event -> tickGhostCar());
        ghostTimer.start();
        effectsOverlay.repaint();
    }

    private void tickGhostCar() {
        if (ghostCar == null) {
            if (ghostTimer != null) {
                ghostTimer.stop();
                ghostTimer = null;
            }
            return;
        }

        int elapsed = ghostTimer.getDelay();
        if (ghostCar.fading) {
            ghostCar.fadeElapsedMs += elapsed;
            if (ghostCar.fadeElapsedMs >= GHOST_FADE_DURATION_MS) {
                ghostCar = null;
                ghostTimer.stop();
                ghostTimer = null;
            }
        } else {
            ghostCar.afterimages.add(0,
                    new GhostPose(ghostCar.x, ghostCar.y, ghostCar.angle));
            if (ghostCar.afterimages.size() > GHOST_AFTERIMAGE_COUNT)
                ghostCar.afterimages.remove(ghostCar.afterimages.size() - 1);

            ghostCar.elapsedMs += elapsed;
            updateGhostPose(ghostCar,
                    Math.min(1.0, ghostCar.elapsedMs / ghostCar.travelDurationMs));
            if (ghostCar.elapsedMs >= ghostCar.travelDurationMs)
                ghostCar.fading = true;
        }
        effectsOverlay.repaint();
    }

    private void updateGhostPose(GhostCarEffect effect, double progress) {
        int segmentCount = effect.path.size() - 1;
        double position = progress * segmentCount;
        int segment = Math.min(segmentCount - 1, (int) position);
        double segmentProgress = progress >= 1.0 ? 1.0 : position - segment;
        Point2D.Double from = effect.path.get(segment);
        Point2D.Double to = effect.path.get(segment + 1);
        effect.x = from.x + (to.x - from.x) * segmentProgress;
        effect.y = from.y + (to.y - from.y) * segmentProgress;
        effect.angle = Math.atan2(to.x - from.x, from.y - to.y);
    }

    private void clearGhostCar() {
        if (ghostTimer != null) {
            ghostTimer.stop();
            ghostTimer = null;
        }
        ghostCar = null;
        if (effectsOverlay != null)
            effectsOverlay.repaint();
    }

    private void updateHintButton() {
        int remaining = HINTS_PER_ROUND - hintsUsed;
        hintButton.setText("Hint (" + remaining + ")");
        hintButton.setEnabled(remaining > 0);
    }

    private void updateWaterLevel() {
        int extraMoves = Math.max(0, game.moves() - optimalMoves);
        waterLevel = Math.max(0.0, 1.0 - extraMoves * 0.1);
        if (waterCupIndicator != null)
            waterCupIndicator.repaint();
    }

    private void showVictoryOverlay() {
        if (victoryOverlay != null)
            return;

        clearGhostCar();
        comicTexts.removeIf(text -> text.text.equals("ギュオオオ!"));
        effectsOverlay.repaint();

        String rank = waterLevel >= 0.75 ? "A"
                : waterLevel >= 0.50 ? "B"
                        : waterLevel >= 0.25 ? "C" : "D";
        JPanel overlay = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(4, 8, 16, 190));
                g.fillRoundRect(GUARDRAIL_MARGIN, GUARDRAIL_MARGIN,
                        Math.max(0, getWidth() - GUARDRAIL_MARGIN * 2),
                        Math.max(0, getHeight() - GUARDRAIL_MARGIN * 2), 18, 18);
                g.dispose();
            }
        };
        overlay.setOpaque(false);

        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(new Color(0x0b, 0x10, 0x1b));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x38, 0xbd, 0xf8), 2),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(0xea, 0xb3, 0x08)),
                        new EmptyBorder(18, 30, 18, 30))));

        JLabel title = new JLabel("COURSE CLEAR");
        title.setFont(new Font("Monospaced", Font.BOLD, 18));
        title.setForeground(new Color(0xea, 0xb3, 0x08));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel rankLabel = new JLabel("RANK  " + rank);
        rankLabel.setFont(new Font("Monospaced", Font.BOLD, 32));
        rankLabel.setForeground(new Color(0x4a, 0xde, 0x80));
        rankLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel waterLabel = new JLabel(
                "WATER CUP  " + (int) Math.round(waterLevel * 100) + "%");
        waterLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
        waterLabel.setForeground(new Color(0x7d, 0xe3, 0xfc));
        waterLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton nextCourse = createActionButton(
                "Next Course", true, event -> restartGame());
        nextCourse.setPreferredSize(new Dimension(180, 44));
        nextCourse.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(12));
        card.add(rankLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(waterLabel);
        card.add(Box.createVerticalStrut(18));
        card.add(nextCourse);
        overlay.add(card);

        victoryOverlay = overlay;
        boardLayers.add(victoryOverlay, JLayeredPane.DRAG_LAYER);
        boardLayers.doLayout();
        boardLayers.revalidate();
        boardLayers.repaint();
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
                    mark = ' ';
                    background = OPEN;
                } else if (p.equals(maze.exit())) {
                    mark = 'E';
                    background = OPEN;
                } else if (p.equals(maze.start())) {
                    mark = 'S';
                    background = OPEN;
                } else if (maze.open(p)) {
                    mark = ' ';
                    background = OPEN;
                } else {
                    mark = ' ';
                    background = OPEN;
                }

                tile.setAppearance(mark, background, !maze.open(p), p.equals(maze.exit()));
            }
        }

        updateObstacleBlinkTimer();
        moveCount.setText(String.format("%03d", game.moves()));
        updateWaterLevel();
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
            MazeApp app = new MazeApp(game);
            TitleScreenOverlay titleScreen = new TitleScreenOverlay(frame);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowOpened(WindowEvent event) {
                    ArcadeSound.startBackgroundMusic();
                }

                @Override
                public void windowClosing(WindowEvent event) {
                    titleScreen.dispose();
                    ArcadeSound.shutdownBackgroundMusic();
                }
            });
            frame.setContentPane(app);
            frame.setGlassPane(titleScreen);
            titleScreen.setVisible(true);
            frame.pack();
            frame.setMinimumSize(new Dimension(620, 720));
            frame.setLocationByPlatform(true);
            frame.setResizable(true);
            frame.setVisible(true);
        });
    }

    private static final class TitleScreenOverlay extends JComponent {
        private final JFrame frame;
        private final Timer blinkTimer;
        private final KeyEventDispatcher keyDispatcher;
        private boolean promptVisible = true;
        private boolean dismissed;

        TitleScreenOverlay(JFrame frame) {
            this.frame = frame;
            setOpaque(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent event) {
                    dismiss();
                }
            });

            keyDispatcher = event -> {
                if (!isVisible() || !frame.isActive()
                        || event.getID() != KeyEvent.KEY_PRESSED) {
                    return false;
                }
                dismiss();
                return true;
            };
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .addKeyEventDispatcher(keyDispatcher);

            blinkTimer = new Timer(650, event -> {
                promptVisible = !promptVisible;
                repaint();
            });
            blinkTimer.start();
        }

        private void dismiss() {
            if (dismissed)
                return;
            dismissed = true;
            blinkTimer.stop();
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .removeKeyEventDispatcher(keyDispatcher);
            setVisible(false);
            frame.getContentPane().requestFocusInWindow();
        }

        void dispose() {
            blinkTimer.stop();
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .removeKeyEventDispatcher(keyDispatcher);
            setVisible(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int centerX = width / 2;
            g.setPaint(new GradientPaint(0, 0, new Color(3, 6, 16),
                    0, height, new Color(9, 17, 35)));
            g.fillRect(0, 0, width, height);

            int horizon = (int) (height * 0.66);
            Path2D.Double road = new Path2D.Double();
            road.moveTo(centerX - 18, horizon);
            road.lineTo(centerX + 18, horizon);
            road.lineTo((int) (width * 0.94), height);
            road.lineTo((int) (width * 0.06), height);
            road.closePath();
            g.setPaint(new GradientPaint(0, horizon, new Color(20, 35, 54),
                    0, height, new Color(5, 9, 19)));
            g.fill(road);

            g.setColor(new Color(56, 189, 248, 105));
            g.setStroke(new BasicStroke(2.0f));
            g.drawLine(centerX - 18, horizon, (int) (width * 0.06), height);
            g.drawLine(centerX + 18, horizon, (int) (width * 0.94), height);
            g.setColor(new Color(234, 179, 8, 145));
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER, 10.0f, new float[] {14.0f, 16.0f}, 0.0f));
            g.drawLine(centerX, horizon + 8, centerX, height);

            g.setColor(new Color(180, 220, 255, 12));
            for (int y = 0; y < height; y += 4)
                g.drawLine(0, y, width, y);

            int titleBaseline = (int) (height * 0.34);
            int titleSize = Math.max(30, Math.min(56, width / 12));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, titleSize));
            drawNeonText(g, "AKINA NIGHT RUN", centerX, titleBaseline);

            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
            drawCenteredText(g, "INITIAL D TOUGE PUZZLE ARCADE",
                    centerX, titleBaseline + 43, new Color(180, 225, 255));

            if (promptVisible) {
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
                drawCenteredText(g, "PRESS ANY KEY OR CLICK TO START",
                        centerX, (int) (height * 0.60), new Color(250, 250, 255));
            }

            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
            int controlsY = height - 90;
            drawCenteredText(g, "ARROW KEYS / WASD  -  UNTUK DRIFT",
                    centerX, controlsY, new Color(178, 222, 243));
            drawCenteredText(g, "H  -  GHOST HINT",
                    centerX, controlsY + 24, new Color(178, 222, 243));
            drawCenteredText(g, "R  -  RESTART",
                    centerX, controlsY + 48, new Color(178, 222, 243));
            g.dispose();
        }

        private void drawNeonText(Graphics2D g, String text, int centerX, int baseline) {
            FontMetrics metrics = g.getFontMetrics();
            int x = centerX - metrics.stringWidth(text) / 2;
            g.setColor(new Color(56, 189, 248, 40));
            for (int offset = -4; offset <= 4; offset += 2) {
                g.drawString(text, x + offset, baseline + offset);
            }
            g.setColor(new Color(232, 121, 249, 150));
            g.drawString(text, x + 2, baseline + 2);
            g.setColor(new Color(224, 249, 255));
            g.drawString(text, x, baseline);
        }

        private void drawCenteredText(Graphics2D g, String text, int centerX,
                int baseline, Color color) {
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(color);
            g.drawString(text, centerX - metrics.stringWidth(text) / 2, baseline);
        }
    }

    private static final class WaterCupIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(new Color(0x38, 0xbd, 0xf8, 145));
            g.fillPolygon(
                    new int[] {x + 5, x + 13, x + 12, x + 6},
                    new int[] {y + 8, y + 8, y + 14, y + 14}, 4);
            g.setColor(new Color(0x7d, 0xe3, 0xfc));
            g.setStroke(new BasicStroke(1.4f));
            g.drawLine(x + 4, y + 5, x + 14, y + 5);
            g.drawLine(x + 5, y + 6, x + 7, y + 15);
            g.drawLine(x + 13, y + 6, x + 11, y + 15);
            g.drawLine(x + 7, y + 15, x + 11, y + 15);
            g.setColor(new Color(0xe0, 0xf2, 0xfe));
            g.drawLine(x + 5, y + 5, x + 4, y + 3);
            g.drawLine(x + 4, y + 3, x + 14, y + 3);
            g.dispose();
        }
    }

    private final class WaterCupIndicator extends JComponent {
        WaterCupIndicator() {
            setPreferredSize(new Dimension(72, 66));
            setOpaque(false);
            setToolTipText("Water cup: decreases after moves beyond the optimal route");
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x0b, 0x10, 0x1b));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g.setColor(new Color(0x38, 0xbd, 0xf8));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

            g.setFont(new Font("Monospaced", Font.BOLD, 8));
            g.setColor(new Color(0x7d, 0xe3, 0xfc));
            String label = "WATER CUP";
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, (getWidth() - metrics.stringWidth(label)) / 2, 12);

            Path2D glass = new Path2D.Double();
            glass.moveTo(26, 19);
            glass.lineTo(46, 19);
            glass.lineTo(43, 48);
            glass.lineTo(29, 48);
            glass.closePath();
            g.setColor(new Color(0x38, 0xbd, 0xf8, 32));
            g.fill(glass);

            Shape previousClip = g.getClip();
            g.clip(glass);
            if (waterLevel > 0) {
                double top = 48 - 26 * waterLevel;
                double wave = waterSloshTicks > 0
                        ? Math.sin((36 - waterSloshTicks) * 0.42) * 2.5 * waterSloshDirection
                        : 0;
                Path2D water = new Path2D.Double();
                water.moveTo(24, top + wave);
                water.curveTo(30, top - wave, 39, top + wave, 48, top);
                water.lineTo(46, 52);
                water.lineTo(26, 52);
                water.closePath();
                g.setColor(new Color(0x7d, 0xe3, 0xfc, 210));
                g.fill(water);
            }
            g.setClip(previousClip);

            g.setStroke(new BasicStroke(1.5f));
            g.setColor(new Color(0xe0, 0xf2, 0xfe));
            g.draw(glass);
            g.setFont(new Font("Monospaced", Font.BOLD, 9));
            String percent = (int) Math.round(waterLevel * 100) + "%";
            metrics = g.getFontMetrics();
            g.drawString(percent, (getWidth() - metrics.stringWidth(percent)) / 2, 62);
            g.dispose();
        }
    }

    private final class ArenaBorder extends JComponent {
        ArenaBorder() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);

            drawGuardrail(g, true, true);
            drawGuardrail(g, true, false);
            drawGuardrail(g, false, true);
            drawGuardrail(g, false, false);

            int width = getWidth();
            int height = getHeight();
            int crowdY = GUARDRAIL_MARGIN - 14;
            int[] centers = {
                    width / 3, width * 2 / 3, width / 4, width * 3 / 4
            };
            int[] positionsY = {
                    crowdY, crowdY,
                    height - GUARDRAIL_MARGIN + 2, height - GUARDRAIL_MARGIN + 2
            };
            boolean celebration = finishCelebrationTicks > 0;
            for (int group = 0; group < centers.length; group++) {
                boolean nearby = motionTo != null
                        && isCarNearSpectator(centers[group], positionsY[group] + 6);
                drawSpectatorGroup(g, centers[group], positionsY[group],
                        group, nearby, celebration);
            }
            g.dispose();
        }

        void advanceSpectators() {
            if (cameraFlashTicks > 0) {
                cameraFlashTicks--;
                if (cameraFlashTicks == 0) {
                    flashSpectatorGroup = -1;
                    flashSpectatorIndex = -1;
                }
            }
            if (motionTo != null && finishCelebrationTicks == 0
                    && cameraFlashTicks == 0 && random.nextInt(30) == 0) {
                int group = nearestSpectatorGroup();
                if (group >= 0) {
                    flashSpectatorGroup = group;
                    flashSpectatorIndex = random.nextInt(3);
                    cameraFlashTicks = 8;
                }
            }
            repaint();
        }

        private int nearestSpectatorGroup() {
            int width = getWidth();
            int height = getHeight();
            int crowdY = GUARDRAIL_MARGIN - 14;
            int[] centers = {
                    width / 3, width * 2 / 3, width / 4, width * 3 / 4
            };
            int[] positionsY = {
                    crowdY + 6, crowdY + 6,
                    height - GUARDRAIL_MARGIN + 8, height - GUARDRAIL_MARGIN + 8
            };
            Point2D.Double center = playerCenter();
            double carX = center.x + GUARDRAIL_MARGIN;
            double carY = center.y + GUARDRAIL_MARGIN;
            int nearest = -1;
            double nearestDistance = Double.MAX_VALUE;
            for (int group = 0; group < centers.length; group++) {
                double dx = carX - centers[group];
                double dy = carY - positionsY[group];
                double distance = dx * dx + dy * dy;
                if (distance < nearestDistance && distance <= 84 * 84) {
                    nearest = group;
                    nearestDistance = distance;
                }
            }
            return nearest;
        }

        private boolean isCarNearSpectator(int centerX, int centerY) {
            Point2D.Double center = playerCenter();
            double dx = center.x + GUARDRAIL_MARGIN - centerX;
            double dy = center.y + GUARDRAIL_MARGIN - centerY;
            return dx * dx + dy * dy <= 84 * 84;
        }

        private void drawGuardrail(Graphics2D g, boolean horizontal, boolean startEdge) {
            int width = getWidth();
            int height = getHeight();
            int margin = GUARDRAIL_MARGIN;
            g.setColor(OPEN);
            if (horizontal) {
                g.fillRect(0, startEdge ? 0 : height - margin, width, margin);
                int firstRail = startEdge ? 5 : height - 9;
                int secondRail = startEdge ? 15 : height - 19;
                drawMetalRail(g, true, firstRail, width);
                drawMetalRail(g, true, secondRail, width);
            } else {
                g.fillRect(startEdge ? 0 : width - margin, 0, margin, height);
                int firstRail = startEdge ? 5 : width - 9;
                int secondRail = startEdge ? 15 : width - 19;
                drawMetalRail(g, false, firstRail, height);
                drawMetalRail(g, false, secondRail, height);
            }
        }

        private void drawMetalRail(Graphics2D g, boolean horizontal, int position, int length) {
            g.setColor(new Color(39, 45, 54));
            if (horizontal) {
                g.fillRect(0, position + 3, length, 2);
            } else {
                g.fillRect(position + 3, 0, 2, length);
            }

            g.setColor(new Color(115, 124, 135));
            if (horizontal) {
                g.fillRect(0, position, length, 3);
                g.setColor(new Color(220, 225, 230));
                g.fillRect(0, position, length, 1);
                g.setColor(new Color(164, 173, 183));
                g.fillRect(0, position + 1, length, 1);
            } else {
                g.fillRect(position, 0, 3, length);
                g.setColor(new Color(220, 225, 230));
                g.fillRect(position, 0, 1, length);
                g.setColor(new Color(164, 173, 183));
                g.fillRect(position + 1, 0, 1, length);
            }

            for (int joint = 14; joint < length; joint += 28) {
                g.setColor(new Color(249, 115, 22));
                if (horizontal) {
                    g.fillRect(joint - 2, position - 1, 5, 5);
                    g.setColor(new Color(253, 186, 116));
                    g.fillRect(joint - 1, position, 2, 2);
                } else {
                    g.fillRect(position - 1, joint - 2, 5, 5);
                    g.setColor(new Color(253, 186, 116));
                    g.fillRect(position, joint - 1, 2, 2);
                }
            }
        }

        private void drawSpectatorGroup(Graphics2D g, int center, int y,
                int group, boolean nearby, boolean celebration) {
            Color[] shirts = {
                    new Color(219, 84, 76),
                    new Color(76, 158, 211),
                    new Color(238, 190, 83)
            };
            for (int i = 0; i < shirts.length; i++) {
                int x = center - 11 + i * 8;
                int bob = 0;
                if (nearby || celebration) {
                    int speed = celebration ? 2 : 5;
                    int phase = Math.floorMod(
                            spectatorFrame / speed + group * 2 + i, 4);
                    bob = phase == 2 ? 2 : phase == 1 || phase == 3 ? 1 : 0;
                }
                int personY = y - bob;
                g.setColor(new Color(233, 197, 151));
                g.fillRect(x + 1, personY, 4, 4);
                g.setColor(shirts[i]);
                g.fillRect(x + 1, personY + 4, 4, 5);
                g.fillRect(x - 1, personY + 3, 2, 4);
                g.fillRect(x + 5, personY + 3, 2, 4);
                g.setColor(new Color(34, 39, 49));
                g.fillRect(x + 1, personY + 9, 2, 3);
                g.fillRect(x + 3, personY + 9, 2, 3);
                if (cameraFlashTicks > 0 && flashSpectatorGroup == group
                        && flashSpectatorIndex == i) {
                    drawCameraFlash(g, x + 7, personY + 3);
                }
            }
        }

        private void drawCameraFlash(Graphics2D g, int x, int y) {
            int alpha = Math.min(255, cameraFlashTicks * 36);
            g.setColor(new Color(255, 255, 245, alpha));
            g.fillOval(x - 2, y - 2, 5, 5);
            g.drawLine(x, y - 5, x, y - 3);
            g.drawLine(x - 5, y, x - 3, y);
            g.drawLine(x + 3, y, x + 5, y);
            g.drawLine(x - 4, y - 4, x - 3, y - 3);
            g.drawLine(x + 3, y - 3, x + 4, y - 4);
        }
    }

    private enum ObstacleType {
        TRAFFIC_CONE,
        RIVAL_CAR,
        TIRE_BARRIER
    }

    private static final class PixelTile extends JComponent {
        private final int row;
        private final int col;
        private final ObstacleType obstacleType;
        private Maze maze;
        private char marker = ' ';
        private Color fill = OPEN;
        private boolean wall;
        private boolean exit;
        private boolean hazardLightsOn = true;

        PixelTile(int row, int col, Maze maze) {
            this.row = row;
            this.col = col;
            this.maze = maze;
            obstacleType = ObstacleType.values()[Math.floorMod(row * 2 + col, 3)];
        }

        void setMaze(Maze maze) {
            this.maze = maze;
            repaint();
        }

        boolean hasRivalCarObstacle() {
            return wall && obstacleType == ObstacleType.RIVAL_CAR;
        }

        void setHazardLightsOn(boolean hazardLightsOn) {
            if (this.hazardLightsOn != hazardLightsOn) {
                this.hazardLightsOn = hazardLightsOn;
                repaint();
            }
        }

        void setAppearance(char marker, Color fill, boolean wall, boolean exit) {
            this.marker = marker;
            this.fill = fill;
            this.wall = wall;
            this.exit = exit;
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
            drawFloorTexture(g);
            if (wall) {
                switch (obstacleType) {
                    case TRAFFIC_CONE:
                        drawTrafficCone(g);
                        break;
                    case RIVAL_CAR:
                        drawRivalCar(g);
                        break;
                    case TIRE_BARRIER:
                        drawTireBarrier(g);
                        break;
                }
            }

            if (exit) {
                drawFinishPattern(g);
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

        private void drawTrafficCone(Graphics2D g) {
            int width = getWidth();
            int height = getHeight();
            int center = width / 2;
            int top = 8;
            int base = height - 13;

            g.setColor(new Color(8, 10, 14));
            g.fillOval(center - 17, base - 1, 34, 8);
            g.setColor(new Color(38, 42, 48));
            g.fillRoundRect(center - 15, base - 2, 30, 6, 3, 3);

            g.setColor(new Color(249, 115, 22));
            g.fillPolygon(
                    new int[] {center, center + 12, center + 9, center - 9, center - 12},
                    new int[] {top, base - 2, base, base, base - 2}, 5);
            g.setColor(new Color(255, 158, 66));
            g.fillPolygon(
                    new int[] {center, center - 3, center - 7, center - 9},
                    new int[] {top + 2, top + 8, base - 4, base - 4}, 4);

            int stripeTop = top + 17;
            int stripeBottom = stripeTop + 5;
            g.setColor(new Color(243, 244, 246));
            g.fillPolygon(
                    new int[] {
                            center - 6, center + 6, center + 8, center - 8
                    },
                    new int[] {
                            stripeTop, stripeTop, stripeBottom, stripeBottom
                    }, 4);
        }

        private void drawRivalCar(Graphics2D g) {
            int scale = Math.max(1, Math.min(3,
                    Math.min(getWidth(), getHeight()) / 18));
            int carWidth = scale * 8;
            int carHeight = scale * 12;
            int left = (getWidth() - carWidth) / 2;
            int top = (getHeight() - carHeight) / 2;
            boolean darkCar = (row + col) % 2 == 0;
            Color body = darkCar ? new Color(35, 40, 48) : new Color(234, 179, 8);
            Color highlight = darkCar
                    ? new Color(107, 114, 128) : new Color(254, 240, 138);

            g.setColor(new Color(7, 9, 12));
            g.fillRect(left - scale, top + scale, carWidth + 2 * scale, carHeight);
            g.setColor(new Color(5, 7, 10));
            g.fillRect(left - 2 * scale, top + 2 * scale, scale, 3 * scale);
            g.fillRect(left + carWidth + scale, top + 2 * scale, scale, 3 * scale);
            g.fillRect(left - 2 * scale, top + 7 * scale, scale, 3 * scale);
            g.fillRect(left + carWidth + scale, top + 7 * scale, scale, 3 * scale);

            g.setColor(body);
            g.fillPolygon(
                    new int[] {
                            left + scale, left + carWidth - scale, left + carWidth,
                            left + carWidth, left + carWidth - scale, left + scale,
                            left, left
                    },
                    new int[] {
                            top, top, top + 2 * scale, top + carHeight - 2 * scale,
                            top + carHeight, top + carHeight, top + carHeight - 2 * scale,
                            top + 2 * scale
                    }, 8);
            g.setColor(highlight);
            g.fillRect(left + 2 * scale, top + 2 * scale,
                    carWidth - 4 * scale, scale);

            g.setColor(new Color(31, 54, 70));
            g.fillRect(left + 2 * scale, top + 4 * scale,
                    carWidth - 4 * scale, 2 * scale);
            g.fillRect(left + 2 * scale, top + 8 * scale,
                    carWidth - 4 * scale, 2 * scale);
            g.setColor(new Color(156, 190, 204));
            g.drawLine(left + 2 * scale, top + 7 * scale,
                    left + carWidth - 2 * scale, top + 7 * scale);

            g.setColor(hazardLightsOn
                    ? new Color(255, 145, 0) : new Color(104, 69, 25));
            g.fillRect(left + scale, top + scale, 2 * scale, scale);
            g.fillRect(left + carWidth - 3 * scale, top + scale,
                    2 * scale, scale);
        }

        private void drawTireBarrier(Graphics2D g) {
            int diameter = Math.max(9, Math.min(getWidth() / 3, getHeight() / 3));
            int overlap = diameter / 4;
            int stride = diameter - overlap;
            int totalWidth = diameter + stride * 2;
            int startX = (getWidth() - totalWidth) / 2;
            int startY = getHeight() / 2 - diameter + overlap / 2;

            for (int row = 0; row < 2; row++) {
                for (int col = 0; col < 3; col++) {
                    int x = startX + col * stride;
                    int y = startY + row * (diameter - overlap);
                    g.setColor(new Color(5, 7, 10));
                    g.fillOval(x, y + 2, diameter, diameter);
                    g.setColor(new Color(20, 23, 28));
                    g.fillOval(x, y, diameter, diameter);
                    g.setColor(new Color(209, 213, 219));
                    g.drawOval(x + 2, y + 2, diameter - 5, diameter - 5);
                    g.setColor(new Color(8, 10, 14));
                    int hole = Math.max(3, diameter / 3);
                    g.fillOval(x + (diameter - hole) / 2,
                            y + (diameter - hole) / 2, hole, hole);
                }
            }
        }

        private void drawFloorTexture(Graphics2D g) {
            if (wall)
                return;
            boolean horizontalRoad = maze.open(new Cell(row, col - 1))
                    || maze.open(new Cell(row, col + 1));
            boolean verticalRoad = maze.open(new Cell(row - 1, col))
                    || maze.open(new Cell(row + 1, col));
            if (horizontalRoad)
                drawCenterLine(g, true);
            if (verticalRoad)
                drawCenterLine(g, false);
        }

        private void drawCenterLine(Graphics2D g, boolean horizontal) {
            int length = horizontal ? getWidth() : getHeight();
            int center = horizontal ? getHeight() / 2 : getWidth() / 2;
            g.setColor(ROAD_MARKING);
            for (int offset = 0; offset < length; offset += 13) {
                int dashStart = offset + 2;
                int dashLength = Math.min(7, length - dashStart);
                if (dashLength <= 0)
                    continue;
                if (horizontal) {
                    g.fillRect(dashStart, center, dashLength, 2);
                } else {
                    g.fillRect(center, dashStart, 2, dashLength);
                }
            }
        }

        private void drawFinishPattern(Graphics2D g) {
            int squareSize = 8;
            for (int y = 0; y < getHeight(); y += squareSize) {
                for (int x = 0; x < getWidth(); x += squareSize) {
                    g.setColor((x / squareSize + y / squareSize) % 2 == 0
                            ? new Color(18, 20, 24) : new Color(242, 243, 245));
                    g.fillRect(x, y, Math.min(squareSize, getWidth() - x),
                            Math.min(squareSize, getHeight() - y));
                }
            }
        }

        private String[] spriteFor(char symbol) {
            if (symbol == 'S')
                return ENTRY_SPRITE;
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

    private final class BlindAttackOverlay extends JComponent {
        BlindAttackOverlay() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(new Color(2, 4, 10, 224));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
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
            for (SkidMark mark : skidMarks)
                drawSkidMark(g, mark);
            for (Particle particle : smoke)
                drawParticle(g, particle, false);
            for (Particle particle : sparks)
                drawParticle(g, particle, true);
            drawGhostCarEffect(g, Math.max(2, Math.min(3,
                    Math.min(getWidth(), getHeight()) / 16)));

            Point2D.Double center = playerCenter();
            Rectangle bounds = tileBounds(game.player());
            int scale = Math.max(2, Math.min(3, Math.min(bounds.width, bounds.height) / 16));
            if (!blindAttack || blindHeadlightTicks > 0) {
                int alpha = blindAttack ? 120 : 65;
                drawHeadlightBeam(g, (int) Math.round(center.x),
                        (int) Math.round(center.y), scale, alpha);
            }
            if (blindAttack) {
                drawCarSilhouette(g, (int) Math.round(center.x),
                        (int) Math.round(center.y), scale);
            } else {
                drawCar(g, (int) Math.round(center.x),
                        (int) Math.round(center.y), scale);
            }
            for (ComicText text : comicTexts)
                drawComicText(g, text);
            g.dispose();
        }

        private void drawGhostCarEffect(Graphics2D g, int scale) {
            if (ghostCar == null)
                return;

            float opacity = ghostCar.fading
                    ? (float) Math.max(0.0, 1.0
                            - ghostCar.fadeElapsedMs / GHOST_FADE_DURATION_MS)
                    : 1.0f;
            if (!ghostCar.afterimages.isEmpty()) {
                Path2D.Double windTrail = new Path2D.Double();
                GhostPose oldest = ghostCar.afterimages.get(ghostCar.afterimages.size() - 1);
                windTrail.moveTo(oldest.x, oldest.y);
                Point2D.Double previous = new Point2D.Double(oldest.x, oldest.y);
                for (int i = ghostCar.afterimages.size() - 2; i >= 0; i--) {
                    GhostPose pose = ghostCar.afterimages.get(i);
                    double midX = (previous.x + pose.x) / 2.0;
                    double midY = (previous.y + pose.y) / 2.0;
                    windTrail.quadTo(previous.x, previous.y, midX, midY);
                    previous = new Point2D.Double(pose.x, pose.y);
                }
                windTrail.quadTo(previous.x, previous.y, ghostCar.x, ghostCar.y);

                Graphics2D wind = (Graphics2D) g.create();
                wind.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                wind.setComposite(AlphaComposite.SrcOver.derive(0.72f * opacity));
                wind.setColor(new Color(34, 211, 238, 150));
                wind.setStroke(new BasicStroke(Math.max(1.0f, scale * 0.45f),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                wind.translate(-scale, 0);
                wind.draw(windTrail);
                wind.translate(2 * scale, 0);
                wind.draw(windTrail);
                wind.dispose();
            }

            for (int i = ghostCar.afterimages.size() - 1; i >= 0; i--) {
                GhostPose pose = ghostCar.afterimages.get(i);
                float afterimageOpacity = 0.42f
                        * (GHOST_AFTERIMAGE_COUNT - i) / GHOST_AFTERIMAGE_COUNT * opacity;
                drawGhostCar(g, pose.x, pose.y, scale, pose.angle, afterimageOpacity);
            }
            drawGhostCar(g, ghostCar.x, ghostCar.y, scale, ghostCar.angle, opacity);
        }

        private void drawGhostCar(Graphics2D graphics, double centerX, double centerY,
                int scale, double angle, float opacity) {
            Graphics2D ghost = (Graphics2D) graphics.create();
            ghost.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            ghost.setComposite(AlphaComposite.SrcOver.derive(
                    Math.max(0.0f, Math.min(1.0f, opacity))));
            ghost.translate(centerX, centerY);
            ghost.rotate(angle);

            int halfWidth = scale * 4;
            int halfLength = (scale * 13) / 2;
            Path2D.Double body = new Path2D.Double();
            body.moveTo(-halfWidth + 2 * scale, -halfLength);
            body.lineTo(halfWidth - 2 * scale, -halfLength);
            body.lineTo(halfWidth, -halfLength + 3 * scale);
            body.lineTo(halfWidth, halfLength - 3 * scale);
            body.lineTo(halfWidth - 2 * scale, halfLength);
            body.lineTo(-halfWidth + 2 * scale, halfLength);
            body.lineTo(-halfWidth, halfLength - 3 * scale);
            body.lineTo(-halfWidth, -halfLength + 3 * scale);
            body.closePath();

            ghost.setStroke(new BasicStroke(Math.max(1.0f, scale * 0.85f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            ghost.setColor(new Color(34, 211, 238, 85));
            ghost.draw(body);
            ghost.setColor(new Color(180, 235, 255, 190));
            ghost.fill(body);
            ghost.setStroke(new BasicStroke(Math.max(1.0f, scale * 0.5f)));
            ghost.setColor(new Color(72, 196, 232, 210));
            ghost.draw(body);

            ghost.setColor(new Color(28, 94, 132, 175));
            ghost.fillRoundRect(-halfWidth + scale, -halfLength + 4 * scale,
                    halfWidth * 2 - 2 * scale, 3 * scale, scale, scale);
            ghost.fillRoundRect(-halfWidth + scale, halfLength - 4 * scale,
                    halfWidth * 2 - 2 * scale, 2 * scale, scale, scale);
            ghost.setColor(new Color(240, 252, 255, 210));
            ghost.fillRect(-halfWidth + scale, -halfLength, scale, scale);
            ghost.fillRect(halfWidth - 2 * scale, -halfLength, scale, scale);
            ghost.dispose();
        }

        private void drawSkidMark(Graphics2D g, SkidMark mark) {
            Rectangle bounds = tileBounds(new Cell(mark.row, mark.col));
            Graphics2D skid = (Graphics2D) g.create();
            skid.translate(bounds.getCenterX(), bounds.getCenterY());
            skid.rotate(Math.atan2(mark.directionCol, -mark.directionRow));
            skid.setColor(new Color(9, 11, 15, mark.alpha));
            int trackLength = Math.max(12, bounds.height - 18);
            int offset = Math.max(4, bounds.width / 6);
            skid.fillRoundRect(-offset - 1, -trackLength / 2, 3,
                    trackLength, 2, 2);
            skid.fillRoundRect(offset - 2, -trackLength / 2, 3,
                    trackLength, 2, 2);
            skid.dispose();
        }

        private void drawHeadlightBeam(Graphics2D g, int centerX, int centerY,
                int scale, int alpha) {
            Graphics2D beam = (Graphics2D) g.create();
            beam.translate(centerX, centerY);
            beam.rotate(Math.atan2(directionCol, -directionRow));

            int carWidth = AE86_SPRITE[0].length() * scale;
            int carHeight = AE86_SPRITE.length * scale;
            int frontY = -carHeight / 2 + 1;
            int nearWidth = Math.max(6, carWidth / 4);
            beam.setColor(new Color(255, 250, 200, alpha));
            beam.fillPolygon(
                    new int[] {
                            -nearWidth, -22, 22, nearWidth
                    },
                    new int[] {
                            frontY, frontY - 48, frontY - 48, frontY
                    }, 4);
            beam.dispose();
        }

        private void drawComicText(Graphics2D g, ComicText text) {
            float opacity = Math.max(0.0f, 1.0f - text.age / (float) text.lifetime);
            Graphics2D comic = (Graphics2D) g.create();
            comic.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            comic.setComposite(AlphaComposite.SrcOver.derive(opacity));

            Font font = new Font(Font.SANS_SERIF,
                    text.collision ? Font.BOLD : Font.BOLD | Font.ITALIC,
                    text.collision ? 24 : 22);
            comic.setFont(font);
            FontMetrics metrics = comic.getFontMetrics();
            int width = metrics.stringWidth(text.text);
            int baseline = metrics.getAscent();
            comic.translate(text.x - width / 2.0,
                    text.y - metrics.getHeight() / 2.0);
            if (!text.collision)
                comic.shear(-0.14, 0);

            if (text.collision) {
                comic.setColor(new Color(90, 12, 12));
                comic.drawString(text.text, 2, baseline + 2);
                comic.setPaint(new GradientPaint(0, 0, new Color(255, 239, 96),
                        width, baseline, new Color(239, 68, 68)));
                comic.drawString(text.text, 0, baseline);
            } else {
                comic.setColor(new Color(0, 0, 0, 190));
                comic.drawString(text.text, 2, baseline + 2);
                comic.setColor(Color.WHITE);
                comic.drawString(text.text, 0, baseline);
            }
            comic.dispose();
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

    private static final class GhostCarEffect {
        private final List<Point2D.Double> path;
        private final List<GhostPose> afterimages = new ArrayList<>();
        private final int travelDurationMs;
        private double x;
        private double y;
        private double angle;
        private double elapsedMs;
        private double fadeElapsedMs;
        private boolean fading;

        GhostCarEffect(List<Point2D.Double> path, int travelDurationMs) {
            this.path = List.copyOf(path);
            this.travelDurationMs = travelDurationMs;
            Point2D.Double start = this.path.get(0);
            Point2D.Double next = this.path.get(1);
            x = start.x;
            y = start.y;
            angle = Math.atan2(next.x - start.x, start.y - next.y);
        }
    }

    private static final class GhostPose {
        private final double x;
        private final double y;
        private final double angle;

        GhostPose(double x, double y, double angle) {
            this.x = x;
            this.y = y;
            this.angle = angle;
        }
    }

    private static final class ComicText {
        private final String text;
        private final boolean collision;
        private final int lifetime;
        private double x;
        private double y;
        private int age;
        private boolean followsCar;

        ComicText(String text, boolean collision, int lifetime,
                boolean followsCar, double x, double y) {
            this.text = text;
            this.collision = collision;
            this.lifetime = lifetime;
            this.followsCar = followsCar;
            this.x = x;
            this.y = y;
        }

        ComicText(String text, boolean collision, int lifetime, boolean followsCar) {
            this(text, collision, lifetime, followsCar, 0, 0);
        }
    }

    private static final class SkidMark {
        private final int row;
        private final int col;
        private int directionRow;
        private int directionCol;
        private int alpha;

        SkidMark(int row, int col, int directionRow, int directionCol, int alpha) {
            this.row = row;
            this.col = col;
            this.directionRow = directionRow;
            this.directionCol = directionCol;
            this.alpha = alpha;
        }
    }
}
