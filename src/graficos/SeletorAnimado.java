package graficos;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Contorno fechado e fixo. O nome é mantido para compatibilidade com os menus. */
public final class SeletorAnimado {
    private SeletorAnimado() {}

    public static void desenhar(Graphics g, Rectangle area) {
        desenhar(g, area, Color.YELLOW);
    }

    public static void desenhar(Graphics g, Rectangle area, Color cor) {
        if (area == null || area.width <= 0 || area.height <= 0) return;

        Graphics desenho = g.create();
        try {
            if (desenho instanceof Graphics2D pixels) {
                pixels.setStroke(new BasicStroke(1));
                pixels.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_OFF);
            }
            desenho.setColor(cor);
            desenho.drawRect(area.x, area.y, area.width - 1, area.height - 1);
        } finally {
            desenho.dispose();
        }
    }
}
