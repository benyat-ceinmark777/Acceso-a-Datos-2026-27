package sorteo3d;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class ConfettiSystem {
    private static class Particle {
        double x, y, vx, vy, angle, vAngle, size, life, maxLife;
        Color color;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random rnd = new Random();
    private final Color[] palette = {
        new Color(255, 215, 0),
        new Color(255, 70, 110),
        new Color(0, 230, 255),
        new Color(110, 255, 130),
        new Color(255, 145, 0),
        new Color(210, 120, 255),
        Color.WHITE
    };

    public void burst(double originX, double originY, int count) {
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            p.x = originX;
            p.y = originY;
            double speed = 4.0 + rnd.nextDouble() * 12.0;
            double dir = rnd.nextDouble() * Math.PI * 2;
            p.vx = Math.cos(dir) * speed;
            p.vy = Math.sin(dir) * speed - 4.5;
            p.angle = rnd.nextDouble() * Math.PI * 2;
            p.vAngle = (rnd.nextDouble() - 0.5) * 0.35;
            p.size = 6 + rnd.nextDouble() * 9;
            p.maxLife = 85 + rnd.nextInt(70);
            p.life = p.maxLife;
            p.color = palette[rnd.nextInt(palette.length)];
            particles.add(p);
        }
    }

    public void update() {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vy += 0.24; // gravedad
            p.vx *= 0.985;
            p.angle += p.vAngle;
            p.life--;
            if (p.life <= 0) {
                it.remove();
            }
        }
    }

    public void draw(Graphics2D g2) {
        for (Particle p : particles) {
            float alpha = (float) Math.max(0.0, Math.min(1.0, p.life / p.maxLife));
            AffineTransform old = g2.getTransform();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.translate(p.x, p.y);
            g2.rotate(p.angle);
            g2.setColor(p.color);
            double flip = Math.cos(p.angle * 2.2);
            int w = (int) p.size;
            int h = Math.max(2, (int) (p.size * 0.55 * Math.abs(flip)));
            g2.fillRoundRect(-w / 2, -h / 2, w, h, 3, 3);
            g2.setTransform(old);
        }
        g2.setComposite(AlphaComposite.SrcOver);
    }

    public void clear() {
        particles.clear();
    }
}