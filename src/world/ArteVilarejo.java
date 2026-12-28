package world;

import graficos.Spritsheet;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.SplittableRandom;

/** A praça é composta uma única vez na resolução dos sprites. */
final class ArteVilarejo {
    // Coordenadas na escala da arte. A oficina continua alinhada ao cepo e ao lenhador.
    private static final int FIM_OFICINA = 295;
    private static final int LOJA_X = FIM_OFICINA + 270;

    private ArteVilarejo() {}

    static BufferedImage criar(int largura, int altura, int piso) {
        var ponte = new Spritsheet("/res/cenarios/sob-a-ponte.png").spritsheet;
        var mata = new Spritsheet("/res/cenarios/floresta.png").spritsheet;
        var comercio = new Spritsheet("/res/cenarios/vilarejo-comercio.png").spritsheet;
        var arte = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        var g = arte.createGraphics();
        var sorteio = new SplittableRandom(495);
        try {
            for (int x = 0; x < largura; x += 94) {
                int y = sorteio.nextInt(9, 48);
                g.setColor(new Color(0x99e5ff));
                g.fillRoundRect(x, y+7, 63, 8, 8, 8);
                g.setColor(new Color(0xdafaff));
                g.fillRoundRect(x+8, y+4, 43, 9, 8, 8);
                g.fillRoundRect(x+20, y, 18, 10, 8, 8);
            }
            for (int camada = 0; camada < 2; camada++) {
                for (int x = -60; x < largura; x += 72) {
                    int y = piso - sorteio.nextInt(66, 108) + camada * 26;
                    g.setColor(new Color(camada == 0 ? 0x63c4cd : 0x409fa0));
                    g.fillPolygon(new int[]{x-32,x+33,x+42,x+116}, new int[]{piso,y,y,piso},4);
                    g.setColor(new Color(camada == 0 ? 0x82d8de : 0x57b3ad));
                    g.fillPolygon(new int[]{x-32,x+33,x+42,x+23,x+27,x-4},
                            new int[]{piso,y,y,y+28,y+25,piso},6);
                }
            }
            // Copas arredondadas do fundo e a árvore da direita da floresta.
            var arvore = arvoreDaFloresta(mata);
            for (int x = -24; x < largura; x += 12) {
                int y = piso - sorteio.nextInt(29, 52);
                g.setColor(new Color(0x236d29));
                g.fillRoundRect(x, y, 40, piso-y+16, 32, 32);
            }
            for (int x : new int[]{6, 94, 144, 283, 345, 436, 493, 656, 743, 785, 912, 1007, 1088, 1142})
                g.drawImage(arvore, x, piso-64, null);
            for (int x = 0; x < largura; x += 24) {
                madeira(g, x, piso-17, 26, 5);
                madeira(g, x, piso-9, 26, 5);
                madeira(g, x, piso-22, 6, 23);
            }
            for (int x = 0; x < largura; x += 8) {
                int h = sorteio.nextInt(4, 11);
                g.setColor(new Color(0x38771e));
                g.fillRoundRect(x, piso-h, 16, h+4, 7, 7);
                g.setColor(new Color(0x71c71e));
                g.fillRoundRect(x+1, piso-h, 9, 4, 4, 4);
                if (sorteio.nextBoolean()) {
                    g.setColor(new Color(sorteio.nextBoolean() ? 0xffdf55 : 0xff9583));
                    g.fillRect(x+4, piso-h-2, 3, 3);
                }
            }
            // A porta e o balcão assentam na mesma linha dos pés do jogador.
            g.drawImage(comercio, FIM_OFICINA-134, piso-130, FIM_OFICINA, piso, 32,56,856,855,null);
            g.drawImage(comercio, LOJA_X, piso-89, LOJA_X+138, piso, 926,328,1750,855,null);
            for (int x = 0; x < largura; x += 64) {
                g.drawImage(ponte,x,piso+8,x+64,piso+48,0,132,64,172,null);
                g.drawImage(ponte,x,piso,x+64,piso+14,200,172,264,186,null);
            }
        } finally {
            g.dispose();
        }
        return arte;
    }

    private static void madeira(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0x331e2c));
        g.fillRect(x,y,w,h);
        g.setColor(new Color(0x925338));
        g.fillRect(x+1,y+1,w-2,h-2);
        g.setColor(new Color(0xca8954));
        g.fillRect(x+1,y+1,w-2,1);
    }

    private static BufferedImage arvoreDaFloresta(BufferedImage mata) {
        var arvore = new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        // A arte é achatada. Só as cores do fundo ficam transparentes.
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            int cor = mata.getRGB(294+x,64+y);
            switch (cor & 0xffffff) {
                case 0x236d29, 0x2c3e1c, 0x041b05, 0x302c15, 0x1e2322, 0x5a9f18 -> {}
                default -> arvore.setRGB(x,y,cor);
            }
        }
        return arvore;
    }
}
