package maze;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

public final class ArcadeSound {
    private static final float SAMPLE_RATE = 22050.0f;
    private static final AudioFormat FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_UNSIGNED, SAMPLE_RATE, 8, 1, 1,
            SAMPLE_RATE, false);
    private static final WavBackgroundMusic BACKGROUND_MUSIC = new WavBackgroundMusic();

    private static final Set<SourceDataLine> activeLines = ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean audioWarningShown = new AtomicBoolean();
    private static volatile boolean audioEnabled = true;

    public static void startBackgroundMusic() {
        BACKGROUND_MUSIC.start();
    }

    public void setEnabled(boolean enabled) {
        audioEnabled = enabled;
        BACKGROUND_MUSIC.setEnabled(enabled);
        if (!enabled)
            stopPlayback();
    }

    public boolean isEnabled() {
        return audioEnabled;
    }

    public void playTireSqueal() {
        if (audioEnabled)
            play(synthesizeTireSqueal());
    }

    public void playCollision() {
        if (audioEnabled)
            play(synthesizeCollision());
    }

    public void playFinish() {
        if (audioEnabled)
            play(synthesizeFinishBell());
    }

    public void stopPlayback() {
        for (SourceDataLine line : activeLines)
            line.close();
    }

    public static void shutdownBackgroundMusic() {
        BACKGROUND_MUSIC.shutdown();
    }

    private void play(byte[] samples) {
        if (!audioEnabled)
            return;

        Thread playback = new Thread(() -> playSamples(samples), "Arcade SFX");
        playback.setDaemon(true);
        playback.start();
    }

    private void playSamples(byte[] samples) {
        if (!audioEnabled)
            return;

        SourceDataLine line = null;
        try {
            line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, samples.length);
            if (!audioEnabled)
                return;

            activeLines.add(line);
            if (!audioEnabled)
                return;

            line.start();
            int offset = 0;
            while (offset < samples.length && audioEnabled) {
                int count = Math.min(512, samples.length - offset);
                offset += line.write(samples, offset, count);
            }
            if (audioEnabled)
                line.drain();
        } catch (LineUnavailableException | IllegalArgumentException exception) {
            reportAudioUnavailable(exception);
        } catch (IllegalStateException exception) {
            if (audioEnabled)
                reportAudioUnavailable(exception);
        } finally {
            if (line != null) {
                activeLines.remove(line);
                line.close();
            }
        }
    }

    private void reportAudioUnavailable(Exception exception) {
        if (audioWarningShown.compareAndSet(false, true))
            System.err.println("Arcade SFX unavailable: " + exception.getMessage());
    }

    private static final class WavBackgroundMusic {
        private static final String[] CANDIDATE_PATHS = {
                "/maze/dejavu.wav",
                "/dejavu.wav",
                "src/maze/dejavu.wav",
                "src/main/resources/maze/dejavu.wav",
                "assets/dejavu.wav",
                "dejavu.wav"
        };

        private final AtomicBoolean warningShown = new AtomicBoolean();
        private Clip clip;
        private boolean initialized;
        private boolean enabled = true;

        synchronized void start() {
            if (!initialized) {
                initialized = true;
                initClip();
            }
            if (clip != null && enabled && !clip.isRunning()) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }

        synchronized void setEnabled(boolean enabled) {
            this.enabled = enabled;
            if (!initialized) {
                initialized = true;
                initClip();
            }
            if (clip == null)
                return;

            if (enabled) {
                if (!clip.isRunning())
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                if (clip.isRunning())
                    clip.stop();
            }
        }

        synchronized void shutdown() {
            if (clip != null) {
                if (clip.isRunning())
                    clip.stop();
                clip.close();
                clip = null;
            }
        }

        private void initClip() {
            try (InputStream rawStream = openWavStream()) {
                if (rawStream == null) {
                    reportUnavailable("File dejavu.wav tidak ditemukan.");
                    return;
                }
                try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(
                        new BufferedInputStream(rawStream))) {
                    Clip newClip = AudioSystem.getClip();
                    newClip.open(audioStream);
                    if (newClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gain = (FloatControl) newClip.getControl(FloatControl.Type.MASTER_GAIN);
                        gain.setValue(-10.0f);
                    }
                    this.clip = newClip;
                }
            } catch (Exception exception) {
                reportUnavailable(exception.getMessage());
            }
        }

        private InputStream openWavStream() {
            for (String path : CANDIDATE_PATHS) {
                if (path.startsWith("/")) {
                    InputStream resource = ArcadeSound.class.getResourceAsStream(path);
                    if (resource != null)
                        return resource;
                } else {
                    File file = new File(path);
                    if (file.exists() && file.isFile()) {
                        try {
                            return new FileInputStream(file);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
            return null;
        }

        private void reportUnavailable(String message) {
            if (warningShown.compareAndSet(false, true))
                System.err.println("Arcade WAV BGM unavailable: " + message);
        }
    }

    private static byte[] synthesizeTireSqueal() {
        int length = (int) (SAMPLE_RATE * 0.28);
        byte[] samples = new byte[length];
        double lowBand = 0;
        double highBand = 0;
        double lowAlpha = lowPassAlpha(1050);

        for (int i = 0; i < length; i++) {
            double progress = i / (double) length;
            double noise = ThreadLocalRandom.current().nextDouble(-1.0, 1.0);
            double cutoff = 2600 + 1900 * Math.sin(progress * Math.PI);
            highBand += lowPassAlpha(cutoff) * (noise - highBand);
            lowBand += lowAlpha * (noise - lowBand);
            double filteredNoise = highBand - lowBand;
            double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.018));
            double release = Math.min(1.0, (length - i) / (SAMPLE_RATE * 0.075));
            samples[i] = toUnsignedPcm(filteredNoise * attack * release * 0.615);
        }
        return samples;
    }

    private static byte[] synthesizeCollision() {
        int length = (int) (SAMPLE_RATE * 0.24);
        byte[] samples = new byte[length];
        double phase = 0;

        for (int i = 0; i < length; i++) {
            double time = i / SAMPLE_RATE;
            double frequency = 105 - 62 * time / 0.24;
            phase += 2 * Math.PI * frequency / SAMPLE_RATE;
            double envelope = Math.exp(-time * 17);
            double impactNoise = ThreadLocalRandom.current().nextDouble(-1.0, 1.0)
                    * Math.exp(-time * 85) * 0.16;
            double thud = Math.sin(phase) * envelope * 0.88 + impactNoise;
            samples[i] = toUnsignedPcm(thud);
        }
        return samples;
    }

    private static byte[] synthesizeFinishBell() {
        int noteLength = (int) (SAMPLE_RATE * 0.24);
        int gapLength = (int) (SAMPLE_RATE * 0.065);
        byte[] samples = new byte[noteLength * 2 + gapLength];
        addBellNote(samples, 0, noteLength, 880.0);
        addBellNote(samples, noteLength + gapLength, noteLength, 659.25);
        return samples;
    }

    private static void addBellNote(byte[] samples, int start, int length, double frequency) {
        double phase = 0;
        for (int i = 0; i < length; i++) {
            double time = i / SAMPLE_RATE;
            double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.008));
            double envelope = attack * Math.exp(-time * 5.2);
            phase += 2 * Math.PI * frequency / SAMPLE_RATE;
            double tone = (Math.sin(phase) + 0.22 * Math.sin(phase * 2))
                    * envelope * 0.72;
            samples[start + i] = toUnsignedPcm(tone);
        }
    }

    private static double lowPassAlpha(double cutoff) {
        return 1 - Math.exp(-2 * Math.PI * cutoff / SAMPLE_RATE);
    }

    private static byte toUnsignedPcm(double sample) {
        int value = (int) Math.round(128 + Math.max(-1, Math.min(1, sample)) * 127);
        return (byte) value;
    }
}