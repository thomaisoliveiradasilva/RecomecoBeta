package graficos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

public final class ArteJangada {
    private static final BufferedImage IMAGEM = criar();

    public static BufferedImage icone() { return IMAGEM; }

    private static class IconeMenu {
        static final BufferedImage IMAGEM = new Spritsheet("/res/icones/todos os icones do menu .png")
                .getSprite(64, 32, 16, 16);
    }

    public static BufferedImage iconeMenu() { return IconeMenu.IMAGEM; }

    private static BufferedImage criar() {
        var imagem = new BufferedImage(36, 14, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.getGraphics();
        try {
            g.setColor(new Color(0x41312b));
            g.fillRoundRect(0, 2, 36, 12, 5, 5);
            g.setColor(new Color(0xab764c));
            g.fillRect(3, 3, 30, 8);
            g.setColor(new Color(0xe3ac6b));
            g.fillRect(4, 3, 27, 2);
            g.setColor(new Color(0x724b37));
            g.fillRect(2, 7, 32, 2);
            g.setColor(new Color(0xd1c298));
            g.fillRect(8, 2, 3, 11);
            g.fillRect(25, 2, 3, 11);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private ArteJangada() {}
}
