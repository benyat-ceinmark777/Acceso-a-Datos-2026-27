package sorteo3d;

import java.awt.Color;

public class Alumnos {
    public static final String[] NOMBRES = {
        "JOACO",
        "MONICA",
        "ALEX",
        "DIOVAR"
    };

    private static final Color[] PALETA = {
        new Color(0, 175, 255),   // JOACO  - Azul eléctrico
        new Color(235, 50, 130),  // MONICA - Magenta neón
        new Color(28, 188, 102),  // ALEX   - Verde esmeralda
        new Color(255, 132, 24),  // DIOVAR - Naranja vibrante
        new Color(165, 95, 255),  // Extra 1
        new Color(255, 70, 70)    // Extra 2
    };

    public static Color getColor(int index) {
        return PALETA[Math.floorMod(index, PALETA.length)];
    }
}