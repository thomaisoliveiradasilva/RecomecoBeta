package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

final class EntradaNaRocha {
    private EntradaNaRocha() {}

    static void desenhar(Graphics g, int centro, int piso) {
        desenhar(g, centro, piso, 1);
    }

    static void desenhar(Graphics g, int centro, int piso, double escala) {
        var rocha = (Graphics2D) g.create();
        try {
            rocha.translate(centro, piso);
            rocha.scale(escala, escala);
            rocha.setColor(new Color(36, 34, 47));
            rocha.fillPolygon(new int[]{-98, -86, -60, -23, 32, 73, 92, 104},
                    new int[]{0, -48, -104, -132, -124, -96, -52, 0}, 8);
            rocha.setColor(new Color(101, 99, 116));
            rocha.fillPolygon(new int[]{-92, -80, -55, -22, 30, 58, 14, -36, -58},
                    new int[]{-4, -47, -99, -124, -117, -98, -89, -61, -4}, 9);
            rocha.setColor(new Color(70, 69, 89));
            rocha.fillPolygon(new int[]{-55, -22, 28, 68, 88, 97, 48, 36, -38, -59},
                    new int[]{-99, -113, -112, -92, -50, -4, -12, -73, -68, -4}, 10);
            rocha.setColor(new Color(129, 125, 134));
            rocha.fillPolygon(new int[]{-70, -54, -29, -12, -33},
                    new int[]{-67, -95, -108, -103, -99}, 5);
            rocha.setColor(new Color(46, 43, 58));
            rocha.fillPolygon(new int[]{-45, -39, -24, 19, 38, 46},
                    new int[]{0, -63, -88, -88, -64, 0}, 6);
            rocha.setColor(new Color(15, 17, 27));
            rocha.fillPolygon(new int[]{-32, -28, -16, 15, 28, 35},
                    new int[]{0, -57, -76, -76, -55, 0}, 6);
            rocha.setColor(new Color(229, 183, 105));
            rocha.fillRect(-51, -53, 5, 9);
            rocha.fillRect(47, -53, 5, 9);
            rocha.setColor(new Color(62, 60, 74));
            rocha.fillRect(-33, -3, 68, 3);
        } finally {
            rocha.dispose();
        }
    }
}
