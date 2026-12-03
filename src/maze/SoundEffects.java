package maze;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import javazoom.jl.player.Player;
import javazoom.jl.decoder.JavaLayerException;

final class SoundEffects implements AutoCloseable {
    private final Consumer<String> errorHandler;
    private Player activePlayer;
    private Thread playbackThread;

    SoundEffects(Consumer<String> errorHandler) {
        this.errorHandler = errorHandler;
    }

    synchronized void play(String fileName) {
        stopPlayback();

        Path soundPath = Path.of("bahan sound", fileName);
        InputStream input = null;
        try {
            input = new BufferedInputStream(Files.newInputStream(soundPath));
            Player player = new Player(input);
            InputStream stream = input;
            activePlayer = player;
            playbackThread = new Thread(() -> play(player, stream, fileName),
                    "maze-sound-" + fileName);
            playbackThread.setDaemon(true);
            playbackThread.start();
        } catch (IOException | JavaLayerException error) {
            closeInput(input);
            report("Cannot play " + fileName + ": " + error.getMessage());
        }
    }

    private void play(Player player, InputStream input, String fileName) {
        try {
            player.play();
        } catch (JavaLayerException error) {
            report("Cannot play " + fileName + ": " + error.getMessage());
        } finally {
            try {
                input.close();
            } catch (IOException error) {
                report("Cannot close " + fileName + ": " + error.getMessage());
            }
            synchronized (this) {
                if (activePlayer == player) {
                    activePlayer = null;
                    playbackThread = null;
                }
            }
        }
    }

    private void stopPlayback() {
        if (activePlayer != null) {
            activePlayer.close();
            activePlayer = null;
        }
        if (playbackThread != null) {
            playbackThread.interrupt();
            playbackThread = null;
        }
    }

    private void closeInput(InputStream input) {
        if (input == null) return;
        try {
            input.close();
        } catch (IOException error) {
            report("Cannot close sound file: " + error.getMessage());
        }
    }

    private void report(String message) {
        SwingUtilities.invokeLater(() -> errorHandler.accept(message));
    }

    @Override
    public synchronized void close() {
        stopPlayback();
    }
}
