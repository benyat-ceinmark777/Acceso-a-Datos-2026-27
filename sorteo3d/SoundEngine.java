package sorteo3d;

import javax.sound.sampled.*;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SoundEngine {
    private static final float SAMPLE_RATE = 44100f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private volatile boolean muted = false;
    private volatile boolean epicPlaying = false;
    private volatile boolean drumPlaying = false;

    private Thread epicThread;
    private Thread drumThread;
    private final ExecutorService sfxPool = Executors.newCachedThreadPool();

    private final byte[] tickBuffer;
    private final byte[] clickBuffer;
    private final byte[] fanfareBuffer;

    public SoundEngine() {
        this.tickBuffer = generateRouletteTick();
        this.clickBuffer = generateUiClick();
        this.fanfareBuffer = generateCelebrationFanfare();
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stopAllLoops();
        }
    }

    public void playUiClick() {
        if (muted) return;
        playBufferAsync(clickBuffer);
    }

    public void playRouletteTick() {
        if (muted) return;
        playBufferAsync(tickBuffer);
    }

    public void playCelebrationFanfare() {
        if (muted) return;
        playBufferAsync(fanfareBuffer);
    }

    public synchronized void startEpicMusic() {
        if (muted || epicPlaying) return;
        epicPlaying = true;
        epicThread = new Thread(this::runEpicLoop, "EpicMusicThread");
        epicThread.setDaemon(true);
        epicThread.start();
    }

    public synchronized void stopEpicMusic() {
        epicPlaying = false;
        if (epicThread != null) {
            epicThread.interrupt();
            epicThread = null;
        }
    }

    public synchronized void startDrumRoll(int durationMs) {
        if (muted || drumPlaying) return;
        drumPlaying = true;
        drumThread = new Thread(() -> runDrumRoll(durationMs), "DrumRollThread");
        drumThread.setDaemon(true);
        drumThread.start();
    }

    public synchronized void stopDrumRoll() {
        drumPlaying = false;
        if (drumThread != null) {
            drumThread.interrupt();
            drumThread = null;
        }
    }

    public void stopAllLoops() {
        stopEpicMusic();
        stopDrumRoll();
    }

    public void shutdown() {
        stopAllLoops();
        sfxPool.shutdownNow();
    }

    private void playBufferAsync(byte[] data) {
        sfxPool.submit(() -> {
            if (muted) return;
            try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
                line.open(FORMAT);
                line.start();
                line.write(data, 0, data.length);
                line.drain();
            } catch (Exception ignored) {
            }
        });
    }

    // Música épica sintetizada (progresión orquestal en Re menor: Dm - Bb - C - A)
    private void runEpicLoop() {
        double[][] chords = {
            {146.83, 220.00, 293.66, 349.23}, // Dm
            {116.54, 174.61, 233.08, 293.66}, // Bb
            {130.81, 196.00, 261.63, 329.63}, // C
            {110.00, 164.81, 220.00, 277.18}  // A
        };

        int chunkSamples = 2048;
        byte[] buffer = new byte[chunkSamples * 2];
        long sampleIndex = 0;

        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, chunkSamples * 4);
            line.start();

            while (epicPlaying && !muted) {
                for (int i = 0; i < chunkSamples; i++) {
                    double t = sampleIndex / SAMPLE_RATE;
                    double beatPos = (t * 2.2); // 132 BPM aprox
                    int chordIdx = ((int) (beatPos / 4.0)) % chords.length;
                    double[] chord = chords[chordIdx];

                    // Pulso de bajo épico (timbal + subgrave)
                    double beatFrac = beatPos - Math.floor(beatPos);
                    double bassEnv = Math.exp(-beatFrac * 5.5);
                    double bassFreq = chord[0] * 0.5;
                    double bass = Math.sin(2 * Math.PI * bassFreq * t) * 0.45 * bassEnv;

                    // Pad de metales/cuerdas
                    double pad = 0;
                    for (int n = 0; n < chord.length; n++) {
                        double f = chord[n];
                        pad += (Math.sin(2 * Math.PI * f * t)
                                + 0.35 * Math.sin(2 * Math.PI * f * 2 * t)
                                + 0.15 * Math.sin(2 * Math.PI * f * 3 * t)) * 0.08;
                    }

                    // Arpegio heroico rápido
                    int arpIdx = ((int) (beatPos * 2.0)) % chord.length;
                    double arpFrac = (beatPos * 2.0) - Math.floor(beatPos * 2.0);
                    double arpEnv = Math.exp(-arpFrac * 7.0);
                    double arp = Math.sin(2 * Math.PI * chord[arpIdx] * 2.0 * t) * 0.14 * arpEnv;

                    double mixed = Math.tanh((bass + pad + arp) * 0.85) * 0.42;
                    short val = (short) (mixed * Short.MAX_VALUE);
                    buffer[2 * i] = (byte) (val & 0xFF);
                    buffer[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
                    sampleIndex++;
                }
                line.write(buffer, 0, buffer.length);
            }
            line.stop();
            line.flush();
        } catch (Exception ignored) {
        }
    }

    // Redoble de tambores creciente (caja + crescendo)
    private void runDrumRoll(int durationMs) {
        Random rnd = new Random();
        int totalSamples = (int) ((durationMs / 1000.0) * SAMPLE_RATE);
        int chunkSamples = 1024;
        byte[] buffer = new byte[chunkSamples * 2];
        double hitPhase = 0;
        double lp = 0;

        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, chunkSamples * 4);
            line.start();

            int sampleIndex = 0;
            while (drumPlaying && !muted && sampleIndex < totalSamples) {
                int len = Math.min(chunkSamples, totalSamples - sampleIndex);
                for (int i = 0; i < len; i++) {
                    double progress = (double) sampleIndex / totalSamples;
                    // Frecuencia de golpes de caja: acelera de 11 golpes/s a 28 golpes/s
                    double hitsPerSec = 11.0 + 17.0 * progress;
                    hitPhase += hitsPerSec / SAMPLE_RATE;
                    if (hitPhase >= 1.0) hitPhase -= 1.0;

                    double hitEnv = Math.exp(-hitPhase * 12.0);
                    double volume = 0.25 + 0.65 * progress;

                    // Ruido blanco filtrado (bordón de caja) + tono de parche
                    double noise = rnd.nextDouble() * 2.0 - 1.0;
                    lp = lp * 0.55 + noise * 0.45;
                    double body = Math.sin(2 * Math.PI * (185.0 + 35.0 * hitEnv) * (sampleIndex / SAMPLE_RATE));

                    double sample = (lp * 0.72 + body * 0.28) * hitEnv * volume * 0.55;
                    short val = (short) (Math.max(-1.0, Math.min(1.0, sample)) * Short.MAX_VALUE);
                    buffer[2 * i] = (byte) (val & 0xFF);
                    buffer[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
                    sampleIndex++;
                }
                line.write(buffer, 0, len * 2);
            }
            line.stop();
            line.flush();
        } catch (Exception ignored) {
        } finally {
            drumPlaying = false;
        }
    }

    // Sonido seco y nítido de clavija de ruleta
    private byte[] generateRouletteTick() {
        int samples = (int) (0.032 * SAMPLE_RATE);
        byte[] data = new byte[samples * 2];
        Random rnd = new Random(42);
        for (int i = 0; i < samples; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.exp(-t * 145.0);
            double wood = Math.sin(2 * Math.PI * 1350 * t) * 0.55
                        + Math.sin(2 * Math.PI * 2650 * t) * 0.30;
            double click = (rnd.nextDouble() * 2 - 1) * 0.35 * Math.exp(-t * 320.0);
            double val = (wood + click) * env * 0.7;
            short s = (short) (Math.max(-1, Math.min(1, val)) * Short.MAX_VALUE);
            data[2 * i] = (byte) (s & 0xFF);
            data[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return data;
    }

    private byte[] generateUiClick() {
        int samples = (int) (0.045 * SAMPLE_RATE);
        byte[] data = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.exp(-t * 95.0);
            double freq = 750 + 450 * Math.exp(-t * 80.0);
            double val = Math.sin(2 * Math.PI * freq * t) * env * 0.45;
            short s = (short) (val * Short.MAX_VALUE);
            data[2 * i] = (byte) (s & 0xFF);
            data[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return data;
    }

    // Fanfarria triunfal de celebración (Do - Mi - Sol - Do agudo + acorde brillante)
    private byte[] generateCelebrationFanfare() {
        double duration = 2.1;
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] data = new byte[samples * 2];

        double[] noteStart = {0.00, 0.14, 0.28, 0.44};
        double[] noteDur   = {0.18, 0.18, 0.20, 1.55};
        double[] noteFreq  = {523.25, 659.25, 783.99, 1046.50}; // C5, E5, G5, C6

        double[] finalChord = {261.63, 329.63, 392.00, 523.25, 659.25, 783.99, 1046.50};

        for (int i = 0; i < samples; i++) {
            double t = i / SAMPLE_RATE;
            double mix = 0;

            for (int n = 0; n < noteFreq.length; n++) {
                if (t >= noteStart[n] && t <= noteStart[n] + noteDur[n]) {
                    double nt = t - noteStart[n];
                    double attack = Math.min(1.0, nt / 0.015);
                    double decay = Math.exp(-nt * (n == 3 ? 1.8 : 6.0));
                    double f = noteFreq[n];
                    double brass = Math.sin(2 * Math.PI * f * nt)
                                 + 0.45 * Math.sin(2 * Math.PI * f * 2 * nt)
                                 + 0.22 * Math.sin(2 * Math.PI * f * 3 * nt);
                    mix += brass * attack * decay * 0.22;
                }
            }

            // Acorde majestuoso final + brillo de campanas
            if (t >= 0.44) {
                double ct = t - 0.44;
                double attack = Math.min(1.0, ct / 0.03);
                double decay = Math.exp(-ct * 1.65);
                for (double f : finalChord) {
                    mix += (Math.sin(2 * Math.PI * f * ct) + 0.25 * Math.sin(2 * Math.PI * f * 2 * ct))
                            * 0.065 * attack * decay;
                }
                // Destello agudo
                mix += Math.sin(2 * Math.PI * 2093.0 * ct) * 0.07 * Math.exp(-ct * 4.5);
            }

            double clamped = Math.tanh(mix) * 0.72;
            short s = (short) (clamped * Short.MAX_VALUE);
            data[2 * i] = (byte) (s & 0xFF);
            data[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return data;
    }
}