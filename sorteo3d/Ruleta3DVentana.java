package sorteo3d;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.util.*;
import java.util.List;

public class Ruleta3DVentana extends JFrame {
    private final SoundEngine soundEngine;
    private final Ruleta3DPanel ruletaPanel;
    private final JPanel historialPanel;
    private final List<Integer> historial = new ArrayList<>();
    private final JButton btnGirar;
    private final JButton btnSonido;

    public Ruleta3DVentana(SoundEngine soundEngine) {
        this.soundEngine = soundEngine;
        setTitle("RULETA 3D INTERACTIVA · 2º DE DAM");
        setSize(1060, 760);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(14, 10, 18));

        // Barra superior
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(24, 14, 24));
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JButton btnVolver = createStyledButton("← MENÚ PRINCIPAL", new Color(95, 45, 65), Color.WHITE);
        btnVolver.addActionListener(e -> volverAlMenu());

        JLabel lblTitulo = new JLabel("RULETA 3D · ALUMNOS DE 2º DE DAM", SwingConstants.CENTER);
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblTitulo.setForeground(new Color(255, 210, 65));

        btnSonido = createStyledButton(soundEngine.isMuted() ? "🔇 SONIDO: OFF" : "🔊 SONIDO: ON",
                new Color(70, 42, 60), Color.WHITE);
        btnSonido.addActionListener(e -> {
            soundEngine.setMuted(!soundEngine.isMuted());
            btnSonido.setText(soundEngine.isMuted() ? "🔇 SONIDO: OFF" : "🔊 SONIDO: ON");
        });

        topBar.add(btnVolver, BorderLayout.WEST);
        topBar.add(lblTitulo, BorderLayout.CENTER);
        topBar.add(btnSonido, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Panel central Ruleta 3D
        ruletaPanel = new Ruleta3DPanel();
        add(ruletaPanel, BorderLayout.CENTER);

        // Barra inferior
        JPanel bottomBar = new JPanel(new BorderLayout(15, 0));
        bottomBar.setBackground(new Color(24, 14, 24));
        bottomBar.setBorder(BorderFactory.createEmptyBorder(12, 20, 14, 20));

        btnGirar = createStyledButton("🎡 GIRAR RULETA 3D", new Color(255, 195, 35), new Color(25, 15, 10));
        btnGirar.setFont(new Font("SansSerif", Font.BOLD, 18));
        btnGirar.setPreferredSize(new Dimension(250, 46));
        btnGirar.addActionListener(e -> ruletaPanel.girarRuleta());

        historialPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        historialPanel.setOpaque(false);
        JLabel lblHist = new JLabel("Últimos elegidos:");
        lblHist.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblHist.setForeground(new Color(225, 205, 185));
        historialPanel.add(lblHist);

        bottomBar.add(btnGirar, BorderLayout.WEST);
        bottomBar.add(historialPanel, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                ruletaPanel.stopTimer();
                soundEngine.shutdown();
            }
        });
    }

    private void volverAlMenu() {
        soundEngine.playUiClick();
        soundEngine.stopAllLoops();
        ruletaPanel.stopTimer();
        dispose();
        SwingUtilities.invokeLater(() -> new MenuVentana().setVisible(true));
    }

    private void registrarResultado(int alumnoIdx) {
        historial.add(0, alumnoIdx);
        if (historial.size() > 7) historial.remove(historial.size() - 1);

        historialPanel.removeAll();
        JLabel lblHist = new JLabel("Últimos elegidos:");
        lblHist.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblHist.setForeground(new Color(225, 205, 185));
        historialPanel.add(lblHist);

        for (int i = 0; i < historial.size(); i++) {
            int idx = historial.get(i);
            JLabel badge = new JLabel(Alumnos.NOMBRES[idx], SwingConstants.CENTER);
            badge.setOpaque(true);
            badge.setPreferredSize(new Dimension(80, 32));
            badge.setFont(new Font("SansSerif", Font.BOLD, 13));
            badge.setBackground(Alumnos.getColor(idx));
            badge.setForeground(Color.WHITE);
            badge.setBorder(BorderFactory.createLineBorder(
                    i == 0 ? new Color(255, 230, 75) : new Color(220, 200, 170), i == 0 ? 2 : 1));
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

    // ==================== MOTOR DE LA RULETA 3D ====================
    private class Ruleta3DPanel extends JPanel {
        // Repetimos los 4 nombres 3 veces (12 casillas) para tener 25% exacto cada uno y un giro espectacular
        private final int repeticiones = Math.max(1, (int) Math.ceil(12.0 / Alumnos.NOMBRES.length));
        private final int numSectors = Alumnos.NOMBRES.length * repeticiones;
        private final double step = (2.0 * Math.PI) / numSectors;

        private static final double TILT = Math.toRadians(36.0);
        private static final double R_OUTER = 290.0;
        private static final double R_RIM = 252.0;
        private static final double R_LABELS = 194.0;
        private static final double R_POCKET = 138.0;
        private static final double R_INNER = 92.0;

        private final Random rnd = new Random();
        private final ConfettiSystem confetti = new ConfettiSystem();
        private final javax.swing.Timer timer;

        private double wheelAngle = -Math.PI / 2.0 - step * 0.5;
        private double startWheelAngle = wheelAngle;
        private double targetWheelAngle = wheelAngle;

        private boolean spinning = false;
        private long spinStartMs = 0;
        private static final long SPIN_DURATION_MS = 6200;

        private int winningSector = 0;
        private int winningAlumnoIdx = 0;
        private int lastPointerSector = -1;
        private double flapperKick = 0;

        // Bola 3D
        private boolean showBall = false;
        private double ballAngle = 0;
        private double ballRadius = R_RIM;
        private double ballZ = 18;
        private double ballTotalTurns = 9.0;

        private boolean showWinnerBanner = false;
        private double pulseTime = 0;

        Ruleta3DPanel() {
            setBackground(new Color(14, 10, 18));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    double dx = e.getX() - getWidth() / 2.0;
                    double dy = e.getY() - (getHeight() / 2.0 + 18);
                    if (dx * dx + dy * dy <= R_OUTER * R_OUTER) {
                        girarRuleta();
                    }
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    double dx = e.getX() - getWidth() / 2.0;
                    double dy = e.getY() - (getHeight() / 2.0 + 18);
                    boolean inside = (dx * dx + dy * dy <= R_OUTER * R_OUTER) && !spinning;
                    setCursor(inside ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                }
            });

            timer = new javax.swing.Timer(16, e -> updateAnimation());
            timer.start();
        }

        void stopTimer() {
            timer.stop();
        }

        void girarRuleta() {
            if (spinning) return;
            spinning = true;
            showWinnerBanner = false;
            showBall = true;
            btnGirar.setEnabled(false);
            confetti.clear();

            winningSector = rnd.nextInt(numSectors);
            winningAlumnoIdx = winningSector % Alumnos.NOMBRES.length;

            startWheelAngle = wheelAngle;
            double desiredMod = normalizeAngle(-Math.PI / 2.0 - (winningSector + 0.5) * step);
            double currentMod = normalizeAngle(startWheelAngle);
            double delta = desiredMod - currentMod;
            if (delta <= 0) delta += 2.0 * Math.PI;

            int extraTurns = 5 + rnd.nextInt(3);
            targetWheelAngle = startWheelAngle + extraTurns * 2.0 * Math.PI + delta;

            ballTotalTurns = 9.0 + rnd.nextInt(3);
            lastPointerSector = getSectorUnderPointer(wheelAngle);
            spinStartMs = System.currentTimeMillis();

            soundEngine.startEpicMusic();
        }

        private double normalizeAngle(double a) {
            double r = a % (2.0 * Math.PI);
            return r < 0 ? r + 2.0 * Math.PI : r;
        }

        private int getSectorUnderPointer(double angle) {
            double rel = normalizeAngle(-Math.PI / 2.0 - angle);
            return ((int) (rel / step)) % numSectors;
        }

        private void updateAnimation() {
            confetti.update();
            pulseTime += 0.08;
            flapperKick *= 0.78;

            if (spinning) {
                long elapsed = System.currentTimeMillis() - spinStartMs;
                double t = Math.min(1.0, (double) elapsed / SPIN_DURATION_MS);

                double easeWheel = 1.0 - Math.pow(1.0 - t, 3.8);
                wheelAngle = startWheelAngle + (targetWheelAngle - startWheelAngle) * easeWheel;

                int currentSector = getSectorUnderPointer(wheelAngle);
                if (currentSector != lastPointerSector) {
                    lastPointerSector = currentSector;
                    soundEngine.playRouletteTick();
                    flapperKick = -0.45;
                }

                double pocketAngle = wheelAngle + (winningSector + 0.5) * step;
                if (t < 0.88) {
                    double bt = t / 0.88;
                    double ballOffset = -ballTotalTurns * 2.0 * Math.PI * Math.pow(1.0 - bt, 2.3);
                    ballAngle = pocketAngle + ballOffset;

                    if (t < 0.58) {
                        ballRadius = R_RIM - 8;
                        ballZ = 22;
                    } else {
                        double dropT = (t - 0.58) / 0.30;
                        ballRadius = (R_RIM - 8) + (R_POCKET - (R_RIM - 8)) * (dropT * dropT);
                        ballZ = 22 * (1.0 - dropT) + 7 + Math.abs(Math.sin(dropT * Math.PI * 3.0)) * 12 * (1.0 - dropT);
                    }
                } else {
                    double settleT = (t - 0.88) / 0.12;
                    ballAngle = pocketAngle + Math.sin(settleT * Math.PI * 3.0) * 0.03 * (1.0 - settleT);
                    ballRadius = R_POCKET;
                    ballZ = 7;
                }

                if (t >= 1.0) {
                    spinning = false;
                    wheelAngle = targetWheelAngle;
                    ballAngle = wheelAngle + (winningSector + 0.5) * step;
                    ballRadius = R_POCKET;
                    ballZ = 7;
                    showWinnerBanner = true;
                    btnGirar.setEnabled(true);

                    soundEngine.stopAllLoops();
                    soundEngine.playCelebrationFanfare();
                    confetti.burst(getWidth() / 2.0, getHeight() / 2.0 - 40, 180);
                    registrarResultado(winningAlumnoIdx);
                }
            } else if (!showWinnerBanner) {
                wheelAngle += 0.004;
            }
            repaint();
        }

        private Point2D.Double project(double wx, double wy, double wz, double cx, double cy) {
            double yTilted = wy * Math.cos(TILT) - wz * Math.sin(TILT);
            double zDepth = wy * Math.sin(TILT) + wz * Math.cos(TILT);
            double persp = 980.0 / (980.0 - zDepth);
            return new Point2D.Double(cx + wx * persp, cy + yTilted * persp);
        }

        private Point2D.Double projectPolar(double r, double angle, double z, double cx, double cy) {
            return project(r * Math.cos(angle), r * Math.sin(angle), z, cx, cy);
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
            double cy = h / 2.0 + 36;

            // Fondo estilo casino
            RadialGradientPaint bg = new RadialGradientPaint(
                    (float) cx, (float) (cy - 20), w * 0.65f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(55, 16, 36), new Color(22, 10, 24), new Color(8, 5, 12)}
            );
            g2.setPaint(bg);
            g2.fillRect(0, 0, w, h);

            // Sombra 3D bajo la mesa
            g2.setColor(new Color(0, 0, 0, 155));
            g2.fillOval((int) (cx - R_OUTER * 1.07), (int) (cy - R_OUTER * Math.cos(TILT) * 0.85 + 48),
                    (int) (R_OUTER * 2.14), (int) (R_OUTER * 2 * Math.cos(TILT) * 1.06));

            // 1. Pared lateral 3D extruida
            int rimSteps = 72;
            for (int i = 0; i < rimSteps; i++) {
                double a1 = (Math.PI * i) / rimSteps;
                double a2 = (Math.PI * (i + 1)) / rimSteps;
                Point2D.Double t1 = projectPolar(R_OUTER, a1, 22, cx, cy);
                Point2D.Double t2 = projectPolar(R_OUTER, a2, 22, cx, cy);
                Point2D.Double b2 = projectPolar(R_OUTER, a2, -32, cx, cy);
                Point2D.Double b1 = projectPolar(R_OUTER, a1, -32, cx, cy);

                double shade = 0.55 + 0.45 * Math.sin((a1 + a2) * 0.5);
                g2.setColor(new Color((int) (135 * shade), (int) (62 * shade), (int) (24 * shade)));
                g2.fillPolygon(
                        new int[]{(int) t1.x, (int) t2.x, (int) b2.x, (int) b1.x},
                        new int[]{(int) t1.y, (int) t2.y, (int) b2.y, (int) b1.y}, 4);
            }

            // 2. Anillos exteriores de madera caoba y oro
            drawRing3D(g2, R_OUTER, R_RIM, 22, 22, cx, cy, new Color(110, 42, 18), new Color(235, 185, 60));
            drawRing3D(g2, R_RIM, R_RIM - 12, 22, 8, cx, cy, new Color(195, 145, 45), new Color(255, 220, 110));

            // 3. Casillas de los alumnos en 3D
            for (int i = 0; i < numSectors; i++) {
                double a1 = wheelAngle + i * step;
                double a2 = a1 + step;
                int alumnoIdx = i % Alumnos.NOMBRES.length;
                boolean isWinnerSector = showWinnerBanner && (i == winningSector);

                Point2D.Double p1 = projectPolar(R_INNER, a1, 4, cx, cy);
                Point2D.Double p2 = projectPolar(R_RIM - 12, a1, 8, cx, cy);
                Point2D.Double p3 = projectPolar(R_RIM - 12, a2, 8, cx, cy);
                Point2D.Double p4 = projectPolar(R_INNER, a2, 4, cx, cy);

                // Tono ligeramente más oscuro para contraste elegante con letras blancas
                Color base = Alumnos.getColor(alumnoIdx);
                Color sectorColor = new Color(
                        (int) (base.getRed() * 0.78),
                        (int) (base.getGreen() * 0.78),
                        (int) (base.getBlue() * 0.78)
                );

                if (isWinnerSector) {
                    float glow = (float) (0.5 + 0.5 * Math.sin(pulseTime * 2.0));
                    sectorColor = blendColor(sectorColor, new Color(255, 225, 65), 0.50f + 0.35f * glow);
                }

                g2.setColor(sectorColor);
                g2.fillPolygon(
                        new int[]{(int) p1.x, (int) p2.x, (int) p3.x, (int) p4.x},
                        new int[]{(int) p1.y, (int) p2.y, (int) p3.y, (int) p4.y}, 4);

                // Separador dorado
                g2.setColor(new Color(245, 200, 85, 220));
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawLine((int) p1.x, (int) p1.y, (int) p2.x, (int) p2.y);

                // Nombre proyectado en perspectiva
                double midA = (a1 + a2) * 0.5;
                Point2D.Double np = projectPolar(R_LABELS, midA, 10, cx, cy);
                double depthScale = 0.80 + 0.32 * ((Math.sin(midA) + 1.0) / 2.0);
                int fontSize = Math.max(11, (int) (14.5 * depthScale));
                g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
                String label = Alumnos.NOMBRES[alumnoIdx];
                FontMetrics fm = g2.getFontMetrics();

                int tx = (int) (np.x - fm.stringWidth(label) / 2.0);
                int ty = (int) (np.y + fm.getAscent() / 2.6);

                g2.setColor(new Color(0, 0, 0, 185));
                g2.drawString(label, tx + 1, ty + 2);
                g2.setColor(isWinnerSector ? new Color(20, 15, 5) : Color.WHITE);
                g2.drawString(label, tx, ty);
            }

            // 4. Aro interior donde encaja la bola
            drawCircleOutline3D(g2, R_POCKET + 18, 7, cx, cy, new Color(255, 210, 90, 185), 2.2f);

            // 5. Clavijas doradas 3D
            for (int i = 0; i < numSectors; i++) {
                double a = wheelAngle + i * step;
                Point2D.Double base = projectPolar(R_RIM - 10, a, 10, cx, cy);
                Point2D.Double top = projectPolar(R_RIM - 10, a, 22, cx, cy);
                g2.setColor(new Color(255, 225, 110));
                g2.setStroke(new BasicStroke(3.0f));
                g2.drawLine((int) base.x, (int) base.y, (int) top.x, (int) top.y);
                g2.fillOval((int) top.x - 4, (int) top.y - 4, 8, 8);
            }

            // 6. Bola de marfil 3D giratoria
            if (showBall) {
                Point2D.Double ballShadow = projectPolar(ballRadius, ballAngle, 5, cx, cy);
                Point2D.Double ballPos = projectPolar(ballRadius, ballAngle, ballZ, cx, cy);
                double bScale = 0.85 + 0.25 * ((Math.sin(ballAngle) + 1.0) / 2.0);
                int br = (int) (10 * bScale);

                g2.setColor(new Color(0, 0, 0, 120));
                g2.fillOval((int) ballShadow.x - br, (int) ballShadow.y - br / 2, br * 2, br);

                RadialGradientPaint ballGrad = new RadialGradientPaint(
                        (float) (ballPos.x - br * 0.3), (float) (ballPos.y - br * 0.3), br * 1.4f,
                        new float[]{0f, 0.5f, 1f},
                        new Color[]{Color.WHITE, new Color(235, 235, 245), new Color(130, 135, 155)}
                );
                g2.setPaint(ballGrad);
                g2.fillOval((int) ballPos.x - br, (int) ballPos.y - br, br * 2, br * 2);
            }

            // 7. Torreta central dorada 3D
            drawCenterTurret3D(g2, cx, cy);

            // 8. Puntero superior animado
            drawTopPointer3D(g2, cx, cy);

            // 9. Banner superior
            if (showWinnerBanner) {
                String msg = "★ ¡LE TOCA A: " + Alumnos.NOMBRES[winningAlumnoIdx] + "! ★";
                g2.setFont(new Font("SansSerif", Font.BOLD, 35));
                FontMetrics fm = g2.getFontMetrics();
                int mx = (w - fm.stringWidth(msg)) / 2;
                g2.setColor(new Color(255, 185, 0, 130));
                g2.drawString(msg, mx + 2, 54);
                g2.setColor(new Color(255, 235, 95));
                g2.drawString(msg, mx, 52);
            } else if (spinning) {
                String msg = "🎡 GIRANDO LA RULETA DE 2º DE DAM...";
                g2.setFont(new Font("SansSerif", Font.BOLD, 26));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(new Color(255, 210, 75));
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, 48);
            } else {
                String msg = "Haz CLIC en la ruleta o pulsa GIRAR para elegir alumno";
                g2.setFont(new Font("SansSerif", Font.PLAIN, 19));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(new Color(230, 210, 195));
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, 46);
            }

            confetti.draw(g2);
            g2.dispose();
        }

        private void drawRing3D(Graphics2D g2, double r1, double r2, double z1, double z2,
                                double cx, double cy, Color fill, Color stroke) {
            int segs = 90;
            for (int i = 0; i < segs; i++) {
                double a1 = (2 * Math.PI * i) / segs;
                double a2 = (2 * Math.PI * (i + 1)) / segs;
                Point2D.Double p1 = projectPolar(r1, a1, z1, cx, cy);
                Point2D.Double p2 = projectPolar(r1, a2, z1, cx, cy);
                Point2D.Double p3 = projectPolar(r2, a2, z2, cx, cy);
                Point2D.Double p4 = projectPolar(r2, a1, z2, cx, cy);
                double shade = 0.72 + 0.28 * Math.sin(a1);
                g2.setColor(new Color(
                        (int) Math.min(255, fill.getRed() * shade),
                        (int) Math.min(255, fill.getGreen() * shade),
                        (int) Math.min(255, fill.getBlue() * shade)
                ));
                g2.fillPolygon(
                        new int[]{(int) p1.x, (int) p2.x, (int) p3.x, (int) p4.x},
                        new int[]{(int) p1.y, (int) p2.y, (int) p3.y, (int) p4.y}, 4);
            }
            drawCircleOutline3D(g2, r1, z1, cx, cy, stroke, 2.5f);
        }

        private void drawCircleOutline3D(Graphics2D g2, double r, double z, double cx, double cy, Color color, float width) {
            int segs = 90;
            int[] xs = new int[segs];
            int[] ys = new int[segs];
            for (int i = 0; i < segs; i++) {
                double a = (2 * Math.PI * i) / segs;
                Point2D.Double p = projectPolar(r, a, z, cx, cy);
                xs[i] = (int) p.x;
                ys[i] = (int) p.y;
            }
            g2.setColor(color);
            g2.setStroke(new BasicStroke(width));
            g2.drawPolygon(xs, ys, segs);
        }

        private void drawCenterTurret3D(Graphics2D g2, double cx, double cy) {
            int segs = 48;
            Point2D.Double apex = project(0, 0, 52, cx, cy);
            for (int i = 0; i < segs; i++) {
                double a1 = (2 * Math.PI * i) / segs;
                double a2 = (2 * Math.PI * (i + 1)) / segs;
                Point2D.Double p1 = projectPolar(R_INNER, a1, 5, cx, cy);
                Point2D.Double p2 = projectPolar(R_INNER, a2, 5, cx, cy);
                double shade = 0.55 + 0.45 * Math.cos(a1 + 0.8);
                g2.setColor(new Color((int) (240 * shade), (int) (190 * shade), (int) (55 * shade)));
                g2.fillPolygon(
                        new int[]{(int) apex.x, (int) p1.x, (int) p2.x},
                        new int[]{(int) apex.y, (int) p1.y, (int) p2.y}, 3);
            }

            g2.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 4; i++) {
                double a = wheelAngle + i * (Math.PI / 2.0);
                Point2D.Double armTip = projectPolar(46, a, 58, cx, cy);
                g2.setColor(new Color(255, 225, 110));
                g2.drawLine((int) apex.x, (int) apex.y, (int) armTip.x, (int) armTip.y);
                g2.setColor(new Color(255, 245, 180));
                g2.fillOval((int) armTip.x - 6, (int) armTip.y - 6, 12, 12);
            }

            RadialGradientPaint cap = new RadialGradientPaint(
                    (float) apex.x - 5, (float) apex.y - 5, 18f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 250, 195), new Color(190, 130, 20)}
            );
            g2.setPaint(cap);
            g2.fillOval((int) apex.x - 14, (int) apex.y - 14, 28, 28);
        }

        private void drawTopPointer3D(Graphics2D g2, double cx, double cy) {
            Point2D.Double anchor = projectPolar(R_OUTER - 8, -Math.PI / 2.0, 34, cx, cy);
            Graphics2D pg = (Graphics2D) g2.create();
            pg.translate(anchor.x, anchor.y);
            pg.rotate(flapperKick);

            int[] px = {-14, 14, 0};
            int[] py = {-18, -18, 36};
            pg.setColor(new Color(255, 45, 70));
            pg.fillPolygon(px, py, 3);
            pg.setColor(new Color(255, 225, 95));
            pg.setStroke(new BasicStroke(2.5f));
            pg.drawPolygon(px, py, 3);
            pg.fillOval(-7, -14, 14, 14);
            pg.dispose();
        }

        private Color blendColor(Color c1, Color c2, float ratio) {
            int r = (int) (c1.getRed() * (1 - ratio) + c2.getRed() * ratio);
            int g = (int) (c1.getGreen() * (1 - ratio) + c2.getGreen() * ratio);
            int b = (int) (c1.getBlue() * (1 - ratio) + c2.getBlue() * ratio);
            return new Color(Math.min(255, r), Math.min(255, g), Math.min(255, b));
        }
    }
}