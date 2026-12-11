package graficos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import items.TipoItem;

public final class ArteForja {
    private record Metal(int sombra, int base, int luz, int detalhe) {}

    private static final int CONTORNO = 0x251d25;
    private static final int CABO = 0x865138;
    private static final int CABO_CLARO = 0xc38b57;
    private static final Metal[] LIGAS = {
            new Metal(0x525d6d, 0x8997a5, 0xdde8e3, 0x9dc8ce),
            new Metal(0x704935, 0xb1784b, 0xf7cc8d, 0xf3a34e),
            new Metal(0x434473, 0x7275b3, 0xb7cff4, 0x81f5e4),
            new Metal(0x472337, 0x83374d, 0xde6577, 0xffb08b)
    };

    private ArteForja() {}

    public static BufferedImage amolador() {
        var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.createGraphics();
        try {
            cor(g, CONTORNO);
            g.fillRect(1, 11, 14, 4);
            g.fillOval(3, 1, 11, 12);
            cor(g, CABO);
            g.fillRect(2, 12, 12, 2);
            cor(g, 0x626e7a);
            g.fillOval(4, 2, 9, 10);
            cor(g, 0xb0bab9);
            g.drawLine(6, 4, 9, 3);
            g.fillRect(8, 6, 2, 2);
            cor(g, 0xeab666);
            g.drawLine(10, 7, 14, 9);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    public static BufferedImage lingote(int nivel) {
        var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.createGraphics();
        Metal metal = LIGAS[nivel - 2];
        try {
            forma(g, CONTORNO, new int[] {0, 4, 12, 15, 15, 13, 2, 0}, new int[] {9, 4, 4, 8, 11, 13, 13, 11});
            forma(g, metal.sombra, new int[] {1, 14, 14, 12, 3, 1}, new int[] {9, 9, 11, 12, 12, 11});
            forma(g, metal.base, new int[] {1, 5, 12, 14, 12, 3}, new int[] {9, 5, 5, 8, 10, 10});
            cor(g, metal.luz);
            g.drawLine(3, 8, 5, 6);
            g.drawLine(5, 6, 10, 6);
            cor(g, metal.detalhe);
            switch (nivel) {
                case 2 -> g.fillRect(5, 9, 3, 1);
                case 3 -> {
                    g.fillRect(6, 8, 2, 2);
                    g.fillRect(10, 7, 2, 2);
                }
                case 4 -> {
                    g.drawLine(9, 6, 9, 10);
                    g.drawLine(7, 8, 11, 8);
                }
                case 5 -> {
                    g.drawLine(6, 8, 8, 7);
                    g.drawLine(8, 7, 10, 9);
                    g.fillRect(11, 6, 1, 1);
                }
                default -> { }
            }
        } finally {
            g.dispose();
        }
        return imagem;
    }

    public static BufferedImage espada() { return desenhar(3, LIGAS[0]); }
    public static BufferedImage maca() { return desenhar(4, LIGAS[0]); }

    public static BufferedImage equipamento(TipoItem tipo, int nivel) {
        int modelo = switch (tipo) {
            case MACHADO -> 0;
            case PICARRETA -> 1;
            case MARRETA -> 2;
            case ESPADA -> 3;
            case MACA_DE_GUERRA -> 4;
            default -> -1;
        };
        return modelo < 0 || nivel < 2 || nivel > 5 ? tipo.getSprite() : Variantes.IMAGENS[nivel - 2][modelo];
    }

    private static final class Variantes {
        static final BufferedImage[][] IMAGENS = criar();

        private static BufferedImage[][] criar() {
            var imagens = new BufferedImage[LIGAS.length][5];
            for (int nivel = 0; nivel < LIGAS.length; nivel++)
                for (int modelo = 0; modelo < imagens[nivel].length; modelo++)
                    imagens[nivel][modelo] = desenhar(modelo, LIGAS[nivel]);
            return imagens;
        }
    }

    private static BufferedImage desenhar(int modelo, Metal metal) {
        var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.createGraphics();
        try {
            cor(g, CONTORNO);
            g.drawLine(2, 14, 11, 5);
            g.drawLine(3, 15, 12, 6);
            g.drawLine(1, 13, 10, 4);
            cor(g, CABO);
            g.drawLine(2, 13, 10, 5);
            g.drawLine(3, 14, 11, 6);
            cor(g, CABO_CLARO);
            g.drawLine(3, 12, 6, 9);
            switch (modelo) {
                case 0 -> {
                    forma(g, CONTORNO, new int[] {7, 10, 13, 15, 15, 12, 9, 6}, new int[] {2, 1, 1, 3, 7, 9, 7, 5});
                    forma(g, metal.base, new int[] {7, 10, 13, 14, 14, 12, 9}, new int[] {4, 2, 2, 4, 6, 8, 6});
                    cor(g, metal.luz);
                    g.drawLine(13, 3, 14, 5);
                    g.drawLine(14, 5, 12, 7);
                }
                case 1 -> {
                    forma(g, CONTORNO, new int[] {4, 7, 11, 14, 15, 13, 10, 7, 3}, new int[] {2, 1, 2, 5, 9, 8, 5, 4, 4});
                    forma(g, metal.base, new int[] {4, 8, 11, 13, 14, 10, 7}, new int[] {3, 2, 3, 5, 8, 4, 3});
                    cor(g, metal.luz);
                    g.drawLine(7, 2, 10, 3);
                    g.drawLine(11, 4, 13, 6);
                }
                case 2 -> {
                    forma(g, CONTORNO, new int[] {6, 10, 15, 15, 12, 6, 5}, new int[] {3, 1, 3, 6, 9, 7, 5});
                    forma(g, metal.base, new int[] {6, 10, 14, 14, 12, 6}, new int[] {4, 2, 4, 6, 8, 6});
                    cor(g, metal.luz);
                    g.drawLine(7, 4, 10, 2);
                    g.drawLine(10, 2, 13, 4);
                }
                case 3 -> {
                    forma(g, CONTORNO, new int[] {4, 11, 15, 15, 12, 7}, new int[] {9, 2, 0, 4, 7, 12});
                    forma(g, metal.base, new int[] {5, 12, 14, 14, 11, 7}, new int[] {9, 2, 1, 4, 7, 11});
                    cor(g, metal.luz);
                    g.drawLine(7, 9, 13, 3);
                    cor(g, CONTORNO);
                    g.drawLine(4, 8, 8, 12);
                    cor(g, metal.detalhe);
                    g.drawLine(4, 9, 7, 12);
                }
                case 4 -> {
                    forma(g, CONTORNO, new int[] {7, 8, 10, 12, 15, 14, 15, 12, 9, 8, 6},
                            new int[] {3, 1, 2, 0, 3, 5, 7, 9, 8, 10, 7});
                    forma(g, metal.base, new int[] {8, 12, 14, 13, 12, 8, 7}, new int[] {4, 2, 3, 6, 8, 7, 6});
                    cor(g, metal.luz);
                    g.drawLine(9, 4, 12, 3);
                    g.fillRect(11, 5, 2, 2);
                }
                default -> { }
            }
            cor(g, metal.sombra);
            g.fillRect(7, 8, 2, 1);
            cor(g, metal.detalhe);
            g.fillRect(9, 5, 1, 1);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private static void cor(Graphics g, int rgb) { g.setColor(new Color(rgb)); }

    private static void forma(Graphics g, int rgb, int[] x, int[] y) {
        cor(g, rgb);
        g.fillPolygon(x, y, x.length);
    }
}
