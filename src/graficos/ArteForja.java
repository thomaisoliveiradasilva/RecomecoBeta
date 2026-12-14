package graficos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import items.TipoItem;

public final class ArteForja {
    private static final int CONTORNO = 0x251d25;
    private static final int CABO = 0x865138;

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

    public enum Lingote {
        FERRO, ACO, BRONZE, OURO, ACO_REFORCADO, ADAMANTITA, VENENITA, DIAMANTITA, DRAGONITA,
        CURA_LENDARIA, SUPREMO, LENDARIO_DOS_DEUSES;

        public BufferedImage sprite() { return Lingotes.IMAGENS[ordinal()]; }
    }

    public static BufferedImage iconeMineral(String arquivo) {
        return Lingotes.enquadrarLingote(new Spritsheet("/res/items/" + arquivo + ".png").spritsheet, 20);
    }

    private static final class Lingotes {
        private static final BufferedImage[] IMAGENS = carregar();

        private static BufferedImage[] carregar() {
            var folha = new Spritsheet("/res/items/lingotes-forja.png");
            var supremo = new Spritsheet("/res/items/lingote-supremo.png");
            var imagens = new BufferedImage[Lingote.values().length];
            for (int i = 0; i < 10; i++)
                imagens[i] = enquadrarLingote(folha.getSprite(i % 5 * 32, i / 5 * 32, 32, 32), 20);
            BufferedImage arcoIris = supremo.getSprite(0, 0, 32, 32);
            imagens[Lingote.SUPREMO.ordinal()] = enquadrarLingote(arcoIris, 20);

            var dosDeuses = new BufferedImage(28, 28, BufferedImage.TYPE_INT_ARGB);
            Graphics g = dosDeuses.createGraphics();
            try {
                g.drawImage(enquadrarLingote(arcoIris, 28), 0, 0, null);
                cor(g, 0xffdf73);
                g.drawLine(22, 3, 26, 3);
                g.drawLine(24, 1, 24, 5);
                cor(g, 0xfff7cc);
                g.fillRect(24, 3, 1, 1);
                g.fillRect(3, 9, 1, 1);
            } finally {
                g.dispose();
            }
            imagens[Lingote.LENDARIO_DOS_DEUSES.ordinal()] = enquadrarLingote(dosDeuses, 20);
            imagens[Lingote.BRONZE.ordinal()] = iconeMineral("lingote-bronze");
            imagens[Lingote.OURO.ordinal()] = iconeMineral("lingote-ouro");
            imagens[Lingote.DIAMANTITA.ordinal()] = iconeMineral("lingote-diamantita");
            imagens[Lingote.VENENITA.ordinal()] = iconeMineral("lingote-venenita");
            imagens[Lingote.DRAGONITA.ordinal()] = iconeMineral("lingote-dragonico");
            return imagens;
        }

        private static BufferedImage enquadrarLingote(BufferedImage quadro, int tamanho) {
            var limites = new java.awt.Rectangle();
            for (int y = 0; y < quadro.getHeight(); y++) for (int x = 0; x < quadro.getWidth(); x++) {
                if (quadro.getRGB(x, y) >>> 24 == 0) continue;
                if (limites.isEmpty()) limites.setBounds(x, y, 1, 1);
                else limites.add(new java.awt.Rectangle(x, y, 1, 1));
            }
            double escala = Math.min(1.0, (double) tamanho / Math.max(limites.width, limites.height));
            int largura = (int) Math.round(limites.width * escala);
            int altura = (int) Math.round(limites.height * escala);
            var imagem = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
            Graphics g = imagem.createGraphics();
            try {
                SpritePixel.desenhar(g, quadro.getSubimage(limites.x, limites.y, limites.width, limites.height),
                        (tamanho - largura) / 2, (tamanho - altura) / 2, largura, altura, null);
            } finally {
                g.dispose();
            }
            return imagem;
        }
    }

    private static final class Variantes {
        private static final BufferedImage[][] IMAGENS = carregar();

        private static BufferedImage[][] carregar() {
            var folha = new Spritsheet("/res/items/TODOS OS ITENS-.png");
            var quadros = new BufferedImage[6][7];
            for (int nivel = 0; nivel < quadros.length; nivel++)
                for (int coluna = 0; coluna < quadros[nivel].length; coluna++)
                    quadros[nivel][coluna] = folha.getSprite(464 + coluna * 16, nivel * 16, 16, 16);
            return quadros;
        }
    }

    public static BufferedImage equipamento(TipoItem tipo, int nivel) {
        int coluna = switch (tipo) {
            case ESPADA -> 0;
            case MACA_DE_GUERRA -> 1;
            case PICARRETA -> 2;
            case MARRETA -> 3;
            case MACHADO -> 4;
            case ENXADA -> 5;
            case SERROTE -> 6;
            default -> -1;
        };
        return coluna < 0 || nivel < 1 || nivel > Variantes.IMAGENS.length
                ? tipo.getSprite() : Variantes.IMAGENS[nivel - 1][coluna];
    }

    private static void cor(Graphics g, int rgb) { g.setColor(new Color(rgb)); }
}
