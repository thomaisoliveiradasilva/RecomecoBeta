package graficos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

public final class ArteMergulho {
    public static BufferedImage roupa() {
        BufferedImage imagem = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.getGraphics();
        try {
            g.setColor(new Color(0x192831));
            g.fillRect(5, 2, 10, 17);
            g.fillRect(2, 6, 16, 7);
            g.setColor(new Color(0x879e75));
            g.fillRect(6, 3, 8, 5);
            g.fillRect(7, 9, 6, 8);
            g.fillRect(3, 7, 3, 4);
            g.fillRect(14, 7, 3, 4);
            g.setColor(new Color(0xb3e3e3));
            g.fillRect(7, 4, 6, 2);
            g.setColor(new Color(0xd2a853));
            g.fillRect(7, 10, 6, 2);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private static final BufferedImage SUBMARINO_FECHADO = criarSubmarino(false);
    private static final BufferedImage SUBMARINO_ABERTO = criarSubmarino(true);

    public static BufferedImage submarino() { return SUBMARINO_FECHADO; }

    public static void desenharSubmarino(Graphics g, int x, int y, int largura, int altura, boolean escotilhaAberta) {
        SpritePixel.desenhar(g, escotilhaAberta ? SUBMARINO_ABERTO : SUBMARINO_FECHADO,
                x, y, largura, altura, null);
    }

    private static BufferedImage criarSubmarino(boolean escotilhaAberta) {
        BufferedImage imagem = new BufferedImage(32, 20, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.getGraphics();
        try {
            g.setColor(new Color(0x242d34));
            g.fillPolygon(new int[]{2, 6, 25, 30, 30, 24, 7, 2}, new int[]{8, 5, 5, 9, 14, 18, 18, 14}, 8);
            g.fillRect(11, 2, 9, 5);
            g.fillRect(0, 8, 2, 8);
            g.setColor(new Color(0xd6a649));
            g.fillPolygon(new int[]{4, 7, 24, 28, 28, 23, 8, 4}, new int[]{9, 7, 7, 10, 13, 16, 16, 13}, 8);
            g.fillRect(13, 3, 5, 4);
            if (escotilhaAberta) {
                g.setColor(new Color(0x172730));
                g.fillRect(13, 2, 6, 3);
                g.fillRect(9, 0, 4, 4);
                g.setColor(new Color(0xd6a649));
                g.fillRect(9, 0, 2, 3);
            }
            g.setColor(new Color(0x995c35));
            g.fillRect(7, 14, 18, 2);
            g.setColor(new Color(0x345769));
            g.fillRect(17, 8, 8, 6);
            g.setColor(new Color(0x96dbe0));
            g.fillRect(18, 9, 6, 3);
            g.setColor(new Color(0xe9d599));
            g.fillRect(26, 11, 2, 2);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private ArteMergulho() {}
}
