package sorteo3d;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import java.util.List;

public class Dado3DVentana extends JFrame {
    private final SoundEngine soundEngine;
    private final Dado3DPanel dadoPanel;
    private final JPanel historialPanel;
    private final List<Integer> historial = new ArrayList<>();
    private final JButton btnLanzar;
    private final JButton btnSonido;

    public Dado3DVentana(SoundEngine soundEngine) {
        this.soundEngine = soundEngine;
        setTitle("DADO 3D INTERACTIVO · 2º DE DAM");
        setSize(1040, 740);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(10, 12, 24));

        // Barra superior
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(14, 17, 34));
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JButton btnVolver = createStyledButton("← MENÚ PRINCIPAL", new Color(60, 75, 115), Color.WHITE);
        btnVolver.addActionListener(e -> volverAlMenu());

        JLabel lblTitulo = new JLabel("DADO 3D · SORTEO 2º DE DAM", SwingConstants.CENTER);
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblTitulo.setForeground(new Color(0, 225, 255));

        btnSonido = createStyledButton(soundEngine.isMuted() ? "🔇 SONIDO: OFF" : "🔊 SONIDO: ON",
                new Color(45, 55, 85), Color.WHITE);
        btnSonido.addActionListener(e -> {
            soundEngine.setMuted(!soundEngine.isMuted());
            btnSonido.setText(soundEngine.isMuted() ? "🔇 SONIDO: OFF" : "🔊 SONIDO: ON");
        });

        topBar.add(btnVolver, BorderLayout.WEST);
        topBar.add(lblTitulo, BorderLayout.CENTER);
        topBar.add(btnSonido, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Panel central 3D
        dadoPanel = new Dado3DPanel();
        add(dadoPanel, BorderLayout.CENTER);

        // Barra inferior (botón + historial de alumnos)
        JPanel bottomBar = new JPanel(new BorderLayout(15, 0));
        bottomBar.setBackground(new Color(14, 17, 34));
        bottomBar.setBorder(BorderFactory.createEmptyBorder(12, 20, 14, 20));

        btnLanzar = createStyledButton("🎲 LANZAR DADO 3D", new Color(0, 200, 255), new Color(10, 14, 28));
        btnLanzar.setFont(new Font("SansSerif", Font.BOLD, 18));
        btnLanzar.setPreferredSize(new Dimension(240, 46));
        btnLanzar.addActionListener(e -> dadoPanel.lanzarDado());

        historialPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        historialPanel.setOpaque(false);
        JLabel lblHist = new JLabel("Últimos elegidos:");
        lblHist.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblHist.setForeground(new Color(180, 195, 225));
        historialPanel.add(lblHist);

        bottomBar.add(btnLanzar, BorderLayout.WEST);
        bottomBar.add(historialPanel, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dadoPanel.stopTimer();
                soundEngine.shutdown();
            }
        });
    }

    private void volverAlMenu() {
        soundEngine.playUiClick();
        soundEngine.stopAllLoops();
        dadoPanel.stopTimer();
        dispose();
        SwingUtilities.invokeLater(() -> new MenuVentana().setVisible(true));
    }

    private void registrarResultado(int alumnoIdx) {
        historial.add(0, alumnoIdx);
        if (historial.size() > 7) historial.remove(historial.size() - 1);

        historialPanel.removeAll();
        JLabel lblHist = new JLabel("Últimos elegidos:");
        lblHist.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblHist.setForeground(new Color(180, 195, 225));
        historialPanel.add(lblHist);

        for (int i = 0; i < historial.size(); i++) {
            int idx = historial.get(i);
            JLabel badge = new JLabel(Alumnos.NOMBRES[idx], SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setPreferredSize(new Dimension(80, 32));
            badge.setFont(new Font("SansSerif", Font.BOLD, 13));
            badge.setBackground(i == 0 ? new Color(255, 200, 30) : Alumnos.getColor(idx).darker());
            badge.setForeground(i == 0 ? new Color(15, 15, 25) : Color.WHITE);
            badge.setBorder(BorderFactory.createLineBorder(
                    i == 0 ? new Color(255, 245, 150) : Alumnos.getColor(idx), i == 0 ? 2 : 1));
            historialPanel.add(badge);
        }
        historialPanel.revalidate();
        historialPanel.repaint();
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ==================== MOTOR DEL DADO 3D ====================
    private class Dado3DPanel extends JPanel {
        private final double[][] vertices = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1,  1}, {1, -1,  1}, {1, 1,  1}, {-1, 1,  1}
        };

        private final int[][] faces = {
            {3, 2, 1, 0}, // 0: Frontal (muestra al alumno ganador)
            {6, 7, 4, 5}, // 1: Trasera
            {2, 6, 5, 1}, // 2: Derecha
            {7, 3, 0, 4}, // 3: Izquierda
            {7, 6, 2, 3}, // 4: Superior
            {0, 1, 5, 4}  // 5: Inferior
        };

        private final int[] faceAlumnoIdx = new int[6];
        private final Random rnd = new Random();
        private final ConfettiSystem confetti = new ConfettiSystem();
        private final javax.swing.Timer timer;

        private double rotX = -0.32, rotY = 0.42, rotZ = 0.08;
        private double startRotX, startRotY, startRotZ;
        private double targetRotX, targetRotY, targetRotZ;

        private boolean spinning = false;
        private boolean hoverCube = false;
        private long spinStartMs = 0;
        private static final long SPIN_DURATION_MS = 4000;

        private int winningAlumnoIdx = 0;
        private boolean showCelebrationBanner = false;
        private double bannerPulse = 0;
        private double shockwaveRadius = 0;
        private double bounceHeight = 0;
        private int lastFaceShuffleStep = -1;

        private Rectangle cubeHitBox = new Rectangle();

        Dado3DPanel() {
            setBackground(new Color(10, 12, 24));
            for (int i = 0; i < 6; i++) {
                faceAlumnoIdx[i] = i % Alumnos.NOMBRES.length;
            }

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    hoverCube = cubeHitBox.contains(e.getPoint());
                    setCursor(hoverCube && !spinning
                            ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (cubeHitBox.contains(e.getPoint())) {
                        lanzarDado();
                    }
                }
            });

            timer = new javax.swing.Timer(16, e -> updateAnimation());
            timer.start();
        }

        void stopTimer() {
            timer.stop();
        }

        void lanzarDado() {
            if (spinning) return;
            spinning = true;
            showCelebrationBanner = false;
            btnLanzar.setEnabled(false);
            confetti.clear();

            winningAlumnoIdx = rnd.nextInt(Alumnos.NOMBRES.length);
            spinStartMs = System.currentTimeMillis();
            lastFaceShuffleStep = -1;

            startRotX = rotX;
            startRotY = rotY;
            startRotZ = rotZ;

            int turnsX = 4 + rnd.nextInt(3);
            int turnsY = 5 + rnd.nextInt(3);
            int turnsZ = 2 + rnd.nextInt(2);

            targetRotX = Math.floor(rotX / (2 * Math.PI)) * 2 * Math.PI + turnsX * 2 * Math.PI - 0.16;
            targetRotY = Math.floor(rotY / (2 * Math.PI)) * 2 * Math.PI + turnsY * 2 * Math.PI + 0.22;
            targetRotZ = Math.floor(rotZ / (2 * Math.PI)) * 2 * Math.PI + turnsZ * 2 * Math.PI;

            soundEngine.startEpicMusic();
            soundEngine.startDrumRoll((int) SPIN_DURATION_MS);
        }

        private void updateAnimation() {
            confetti.update();
            if (shockwaveRadius > 0) {
                shockwaveRadius += 14;
                if (shockwaveRadius > 550) shockwaveRadius = 0;
            }

            if (spinning) {
                long elapsed = System.currentTimeMillis() - spinStartMs;
                double t = Math.min(1.0, (double) elapsed / SPIN_DURATION_MS);
                double ease = 1.0 - Math.pow(1.0 - t, 3.6);

                rotX = startRotX + (targetRotX - startRotX) * ease;
                rotY = startRotY + (targetRotY - startRotY) * ease;
                rotZ = startRotZ + (targetRotZ - startRotZ) * ease;

                bounceHeight = Math.abs(Math.sin(t * Math.PI * 3.0)) * (1.0 - t) * 1.45;

                int shuffleStep = (int) (t * 26);
                if (shuffleStep != lastFaceShuffleStep && t < 0.72) {
                    lastFaceShuffleStep = shuffleStep;
                    for (int i = 0; i < 6; i++) {
                        faceAlumnoIdx[i] = rnd.nextInt(Alumnos.NOMBRES.length);
                    }
                }
                if (t >= 0.72) {
                    faceAlumnoIdx[0] = winningAlumnoIdx;
                    for (int i = 1; i < 6; i++) {
                        faceAlumnoIdx[i] = (winningAlumnoIdx + i) % Alumnos.NOMBRES.length;
                    }
                }

                if (t >= 1.0) {
                    spinning = false;
                    bounceHeight = 0;
                    faceAlumnoIdx[0] = winningAlumnoIdx;
                    showCelebrationBanner = true;
                    bannerPulse = 0;
                    shockwaveRadius = 20;
                    btnLanzar.setEnabled(true);

                    soundEngine.stopAllLoops();
                    soundEngine.playCelebrationFanfare();
                    confetti.burst(getWidth() / 2.0, getHeight() / 2.0 - 20, 160);
                    registrarResultado(winningAlumnoIdx);
                }
            } else {
                bannerPulse += 0.08;
                if (!showCelebrationBanner) {
                    rotY += 0.008;
                    rotX = -0.32 + Math.sin(bannerPulse * 0.4) * 0.08;
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            double cx = w / 2.0;
            double cy = h / 2.0 + 18;

            // Fondo con foco de escenario
            RadialGradientPaint bg = new RadialGradientPaint(
                    (float) cx, (float) (cy - 30), w * 0.65f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(22, 34, 72), new Color(11, 15, 34), new Color(5, 7, 16)}
            );
            g2.setPaint(bg);
            g2.fillRect(0, 0, w, h);

            // Rejilla de perspectiva del suelo
            g2.setColor(new Color(0, 200, 255, 25));
            for (int i = -6; i <= 6; i++) {
                g2.drawLine((int) (cx + i * 65), (int) (cy + 110), (int) (cx + i * 170), h);
            }
            for (int row = 0; row < 5; row++) {
                int gy = (int) (cy + 125 + row * row * 12);
                if (gy < h) g2.drawLine(0, gy, w, gy);
            }

            // Onda expansiva al salir el ganador
            if (shockwaveRadius > 0) {
                float alpha = (float) Math.max(0, 1.0 - shockwaveRadius / 550.0);
                g2.setColor(new Color(255, 215, 40, (int) (alpha * 180)));
                g2.setStroke(new BasicStroke(6f * alpha + 1f));
                g2.drawOval((int) (cx - shockwaveRadius), (int) (cy - shockwaveRadius * 0.65),
                        (int) (shockwaveRadius * 2), (int) (shockwaveRadius * 1.3));
            }

            // Sombra proyectada
            double shadowScale = Math.max(0.45, 1.0 - bounceHeight * 0.28);
            int sw = (int) (240 * shadowScale);
            int sh = (int) (65 * shadowScale);
            g2.setColor(new Color(0, 0, 0, (int) (135 * shadowScale)));
            g2.fillOval((int) (cx - sw / 2.0), (int) (cy + 148 - sh / 2.0), sw, sh);

            // Transformación 3D
            double cameraDist = 5.4;
            double fov = 490.0;
            double[][] transformed = new double[8][3];
            double[][] projected = new double[8][2];

            double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

            for (int i = 0; i < 8; i++) {
                double[] p = rotate3D(vertices[i][0], vertices[i][1], vertices[i][2], rotX, rotY, rotZ);
                p[1] += bounceHeight;
                transformed[i] = p;

                double factor = fov / (cameraDist + p[2]);
                double sx = cx + p[0] * factor;
                double sy = cy - p[1] * factor;
                projected[i][0] = sx;
                projected[i][1] = sy;

                minX = Math.min(minX, sx);
                maxX = Math.max(maxX, sx);
                minY = Math.min(minY, sy);
                maxY = Math.max(maxY, sy);
            }
            cubeHitBox = new Rectangle((int) minX, (int) minY, (int) (maxX - minX), (int) (maxY - minY));

            List<Integer> visibleFaces = new ArrayList<>();
            double[] faceDepth = new double[6];
            double[][] faceNormals = new double[6][3];

            for (int f = 0; f < 6; f++) {
                int[] idx = faces[f];
                double[] v0 = transformed[idx[0]];
                double[] v1 = transformed[idx[1]];
                double[] v2 = transformed[idx[2]];
                double[] v3 = transformed[idx[3]];

                double[] e1 = {v1[0] - v0[0], v1[1] - v0[1], v1[2] - v0[2]};
                double[] e2 = {v2[0] - v0[0], v2[1] - v0[1], v2[2] - v0[2]};
                double[] n = {
                    e1[1] * e2[2] - e1[2] * e2[1],
                    e1[2] * e2[0] - e1[0] * e2[2],
                    e1[0] * e2[1] - e1[1] * e2[0]
                };
                double len = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
                if (len > 0) {
                    n[0] /= len; n[1] /= len; n[2] /= len;
                }
                faceNormals[f] = n;

                double fcx = (v0[0] + v1[0] + v2[0] + v3[0]) / 4.0;
                double fcy = (v0[1] + v1[1] + v2[1] + v3[1]) / 4.0;
                double fcz = (v0[2] + v1[2] + v2[2] + v3[2]) / 4.0;
                faceDepth[f] = fcz;

                double vx = -fcx, vy = -fcy, vz = -cameraDist - fcz;
                if (n[0] * vx + n[1] * vy + n[2] * vz > 0) {
                    visibleFaces.add(f);
                }
            }

            visibleFaces.sort((a, b) -> Double.compare(faceDepth[b], faceDepth[a]));

            double lx = -0.38, ly = 0.65, lz = -0.66;

            for (int f : visibleFaces) {
                int[] idx = faces[f];
                int[] xs = new int[4];
                int[] ys = new int[4];
                for (int k = 0; k < 4; k++) {
                    xs[k] = (int) Math.round(projected[idx[k]][0]);
                    ys[k] = (int) Math.round(projected[idx[k]][1]);
                }

                double[] n = faceNormals[f];
                double diffuse = Math.max(0.32, n[0] * lx + n[1] * ly + n[2] * lz);
                double spec = Math.pow(Math.max(0, diffuse), 10) * 0.42;

                boolean isWinnerFace = (f == 0 && showCelebrationBanner);
                Color studentColor = Alumnos.getColor(faceAlumnoIdx[f]);
                Color baseColor = isWinnerFace
                        ? new Color(255, 195, 28)
                        : (hoverCube && !spinning ? studentColor.brighter() : studentColor);

                int r = (int) Math.min(255, baseColor.getRed() * diffuse + 255 * spec);
                int gr = (int) Math.min(255, baseColor.getGreen() * diffuse + 255 * spec);
                int b = (int) Math.min(255, baseColor.getBlue() * diffuse + 255 * spec);

                g2.setColor(new Color(r, gr, b));
                g2.fillPolygon(xs, ys, 4);

                g2.setStroke(new BasicStroke(3.2f));
                g2.setColor(isWinnerFace ? new Color(255, 250, 175) : new Color(220, 245, 255));
                g2.drawPolygon(xs, ys, 4);

                // Proyectar marco y nombre sobre la cara 3D
                double[] p0 = projected[idx[0]];
                double[] p1 = projected[idx[1]];
                double[] p3 = projected[idx[3]];

                double S = 100.0;
                double m00 = (p1[0] - p0[0]) / S;
                double m10 = (p1[1] - p0[1]) / S;
                double m01 = (p3[0] - p0[0]) / S;
                double m11 = (p3[1] - p0[1]) / S;
                double det = m00 * m11 - m01 * m10;

                if (Math.abs(det) > 0.02) {
                    AffineTransform oldTx = g2.getTransform();
                    g2.transform(new AffineTransform(m00, m10, m01, m11, p0[0], p0[1]));

                    g2.setColor(new Color(255, 255, 255, 85));
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.drawRoundRect(8, 8, 84, 84, 16, 16);

                    // Etiqueta pequeña superior
                    g2.setFont(new Font("SansSerif", Font.BOLD, 9));
                    FontMetrics fmTag = g2.getFontMetrics();
                    String tag = "2º DAM";
                    g2.setColor(isWinnerFace ? new Color(60, 40, 5, 190) : new Color(255, 255, 255, 190));
                    g2.drawString(tag, (100 - fmTag.stringWidth(tag)) / 2, 24);

                    // Nombre del alumno autoajustado al ancho de la cara
                    String nombre = Alumnos.NOMBRES[faceAlumnoIdx[f]];
                    int fontSize = 21;
                    g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
                    FontMetrics fm = g2.getFontMetrics();
                    while (fm.stringWidth(nombre) > 76 && fontSize > 10) {
                        fontSize--;
                        g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
                        fm = g2.getFontMetrics();
                    }

                    int nx = (100 - fm.stringWidth(nombre)) / 2;
                    int ny = (100 + fm.getAscent() - fm.getDescent()) / 2 + 2;

                    g2.setColor(new Color(0, 0, 0, 145));
                    g2.drawString(nombre, nx + 1, ny + 2);
                    g2.setColor(isWinnerFace ? new Color(25, 18, 5) : Color.WHITE);
                    g2.drawString(nombre, nx, ny);

                    // Detalle inferior
                    g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                    FontMetrics fmStar = g2.getFontMetrics();
                    String star = "★";
                    g2.setColor(isWinnerFace ? new Color(40, 25, 5) : new Color(255, 255, 255, 180));
                    g2.drawString(star, (100 - fmStar.stringWidth(star)) / 2, 84);

                    g2.setTransform(oldTx);
                }
            }

            // Mensaje superior dinámico
            if (showCelebrationBanner) {
                float scaleGlow = (float) (0.7 + 0.3 * Math.sin(bannerPulse));
                String msg = "★ ¡LE TOCA A: " + Alumnos.NOMBRES[winningAlumnoIdx] + "! ★";
                g2.setFont(new Font("SansSerif", Font.BOLD, 35));
                FontMetrics fm = g2.getFontMetrics();
                int mx = (w - fm.stringWidth(msg)) / 2;
                g2.setColor(new Color(255, 215, 0, (int) (130 * scaleGlow)));
                g2.drawString(msg, mx + 2, 62);
                g2.setColor(new Color(255, 235, 90));
                g2.drawString(msg, mx, 60);
            } else if (spinning) {
                String msg = "🥁 GIRANDO EL DADO DE 2º DE DAM...";
                g2.setFont(new Font("SansSerif", Font.BOLD, 26));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(new Color(0, 230, 255));
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, 56);
            } else {
                String msg = "Haz CLIC sobre el dado 3D para sortear un alumno";
                g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(new Color(185, 210, 240));
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, 54);
            }

            confetti.draw(g2);
            g2.dispose();
        }

        private double[] rotate3D(double x, double y, double z, double rx, double ry, double rz) {
            double y1 = y * Math.cos(rx) - z * Math.sin(rx);
            double z1 = y * Math.sin(rx) + z * Math.cos(rx);
            double x2 = x * Math.cos(ry) + z1 * Math.sin(ry);
            double z2 = -x * Math.sin(ry) + z1 * Math.cos(ry);
            double x3 = x2 * Math.cos(rz) - y1 * Math.sin(rz);
            double y3 = x2 * Math.sin(rz) + y1 * Math.cos(rz);
            return new double[]{x3, y3, z2};
        }
    }
}