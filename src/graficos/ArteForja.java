package graficos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import items.TipoItem;

public final class ArteForja {
    private static final int CONTORNO = 0x251d25;
    private static final int CABO = 0x865138;
    private static final int LARGURA_ICONE_PO = 26;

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
        FERRO(0, 0), FERRO_REFORCADO(1, 0), COBRE(2, 0), OURO(3, 0),
        ACO(4, 0), ADAMANTITA(5, 0), BRONZE(6, 0),
        LENDARIO_DOS_DEUSES(0, 1), VENENITA(1, 1), ACO_REFORCADO(2, 1), DIAMANTITA(3, 1),
        DRAGONITA(4, 1), CURA_LENDARIA(5, 1), SUPREMO(6, 1);

        private final int coluna;
        private final int linha;

        Lingote(int coluna, int linha) {
            this.coluna = coluna;
            this.linha = linha;
        }

        public BufferedImage sprite() { return Lingotes.IMAGENS[ordinal()]; }
    }

    public static BufferedImage iconeMaterialInventario(TipoItem tipo) {
        BufferedImage lingote = iconeLingoteInventario(tipo);
        return lingote != null ? lingote : IconesInventario.POS.get(tipo);
    }

    public static int larguraItemNoCenario(TipoItem tipo, BufferedImage sprite) {
        if (tipo.ehPecaForjada()) return (int) (sprite.getWidth() * escalaPecaNoCenario(sprite));
        return iconeLingoteInventario(tipo) != null
                ? (int) (13 * main.Game.WORLD_SCALE)
                : (int) (sprite.getWidth() * main.Game.WORLD_SCALE);
    }

    public static int alturaItemNoCenario(TipoItem tipo, BufferedImage sprite) {
        if (tipo.ehPecaForjada()) return (int) (sprite.getHeight() * escalaPecaNoCenario(sprite));
        if (iconeLingoteInventario(tipo) == null) return (int) (sprite.getHeight() * main.Game.WORLD_SCALE);
        return Math.round((float) sprite.getHeight() * larguraItemNoCenario(tipo, sprite) / sprite.getWidth());
    }

    private static double escalaPecaNoCenario(BufferedImage sprite) {
        return Math.min(main.Game.WORLD_SCALE, 28.0 / Math.max(sprite.getWidth(), sprite.getHeight()));
    }

    public static BufferedImage iconeLingoteInventario(TipoItem tipo) {
        return IconesInventario.LINGOTES.get(tipo);
    }

    public static BufferedImage lingoteBruto(Lingote lingote) {
        BufferedImage sprite = lingote.sprite();
        BufferedImage bruto = new BufferedImage(sprite.getWidth(), sprite.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                int pixel = sprite.getRGB(x, y);
                int cinza = ((pixel >> 16 & 255) + (pixel >> 8 & 255) + (pixel & 255)) / 3;
                int r = ((pixel >> 16 & 255) + cinza * 2) / 4;
                int g = ((pixel >> 8 & 255) + cinza * 2) / 4;
                int b = ((pixel & 255) + cinza * 2) / 4;
                bruto.setRGB(x, y, (pixel & 0xff000000) | (r << 16) | (g << 8) | b);
            }
        }
        return bruto;
    }

    private static final class IconesInventario {
        private static final java.util.EnumMap<TipoItem, BufferedImage> LINGOTES = carregar();
        private static final java.util.EnumMap<TipoItem, BufferedImage> POS = carregarPos();

        private static java.util.EnumMap<TipoItem, BufferedImage> carregarPos() {
            var icones = new java.util.EnumMap<TipoItem, BufferedImage>(TipoItem.class);
            for (TipoItem tipo : TipoItem.values()) {
                if (tipo.name().startsWith("PO_DE_") || tipo == TipoItem.PO_DOS_DEUSES
                        || tipo == TipoItem.SERRAGEM || tipo == TipoItem.SAL) {
                    icones.put(tipo, dimensionarIconePo(tipo.getSprite()));
                }
            }
            return icones;
        }


        private static BufferedImage dimensionarIconePo(BufferedImage sprite) {
            BufferedImage arte = recortarTransparencia(sprite);
            if (arte.getWidth() == LARGURA_ICONE_PO) return arte;
            int altura = Math.max(1, Math.round((float) arte.getHeight() * LARGURA_ICONE_PO / arte.getWidth()));
            var icone = new BufferedImage(LARGURA_ICONE_PO, altura, BufferedImage.TYPE_INT_ARGB);
            Graphics g = icone.createGraphics();
            try {
                SpritePixel.desenhar(g, arte, 0, 0, LARGURA_ICONE_PO, altura, null);
            } finally {
                g.dispose();
            }
            return icone;
        }

        private static java.util.EnumMap<TipoItem, BufferedImage> carregar() {
            var icones = new java.util.EnumMap<TipoItem, BufferedImage>(TipoItem.class);
            for (TipoItem tipo : new TipoItem[] {
                    TipoItem.BARRA_FERRO, TipoItem.BARRA_FERRO_REFORCADO, TipoItem.BARRA_COBRE, TipoItem.ACO,
                    TipoItem.BRONZE, TipoItem.OURO, TipoItem.ACO_MELHORADO, TipoItem.ADAMANTITA, TipoItem.ACO_MAGICO,
                    TipoItem.ACO_MALIGNO, TipoItem.DRAGONITA, TipoItem.ACO_LENDARIO, TipoItem.SUPREMO, TipoItem.LENDARIO_DOS_DEUSES,
                    TipoItem.VENENITA_BRUTA, TipoItem.DIAMANTITA_BRUTA, TipoItem.DRAGONITA_BRUTA
            }) {
                icones.put(tipo, tipo.getSprite());
            }
            return icones;
        }
    }

    public static BufferedImage iconeMineral(String arquivo) {
        return enquadrarSprite(new Spritsheet("/res/items/" + arquivo + ".png").spritsheet, 20, 1.0);
    }

    private static final class Lingotes {
        private static final BufferedImage[] IMAGENS = carregar();

        private static BufferedImage[] carregar() {
            var folha = new Spritsheet("/res/items/lingotes-forja.png");
            var imagens = new BufferedImage[Lingote.values().length];
            for (Lingote lingote : Lingote.values()) {
                BufferedImage quadro = folha.getSprite(lingote.coluna * 32, lingote.linha * 32, 32, 32);
                imagens[lingote.ordinal()] = recortarTransparencia(quadro);
            }
            return imagens;
        }
    }

    private static BufferedImage enquadrarSprite(BufferedImage quadro, int tamanho, double escalaMaxima) {
        var limites = limitesVisiveis(quadro);
        if (limites.isEmpty()) return new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        double escala = Math.min(escalaMaxima, (double) tamanho / Math.max(limites.width, limites.height));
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

    private static BufferedImage recortarTransparencia(BufferedImage quadro) {
        var limites = limitesVisiveis(quadro);
        if (limites.isEmpty()) return quadro;
        return quadro.getSubimage(limites.x, limites.y, limites.width, limites.height);
    }

    private static java.awt.Rectangle limitesVisiveis(BufferedImage quadro) {
        var limites = new java.awt.Rectangle();
        for (int y = 0; y < quadro.getHeight(); y++) for (int x = 0; x < quadro.getWidth(); x++) {
            if (quadro.getRGB(x, y) >>> 24 == 0) continue;
            if (limites.isEmpty()) limites.setBounds(x, y, 1, 1);
            else limites.add(new java.awt.Rectangle(x, y, 1, 1));
        }
        return limites;
    }

    private static final class Variantes {
        private static final int[] COLUNAS = {384, 384, 384, 144, 144, 272, 272};
        private static final int[] LINHAS = {192, 96, 0, 96, 0, 96, 0};
        private static final BufferedImage[][] IMAGENS = new BufferedImage[6][7];
        private static final BufferedImage[][] PONTAS = new BufferedImage[6][7];
        private static final BufferedImage[] CABOS = new BufferedImage[6];

        static {
            var folha = new Spritsheet("/res/items/receitas.png");
            var cabo = new Spritsheet("/res/items/cabo-forja.png").spritsheet;
            for (int nivel = 0; nivel < IMAGENS.length; nivel++) {
                Color metal = inventario.LigaForja.paraNivel(nivel + 1).corMetal();
                CABOS[nivel] = recortarTransparencia(colorirCabo(cabo, metal, true, false));
                for (int coluna = 0; coluna < IMAGENS[nivel].length; coluna++) {
                    var original = coluna == 0 ? espada()
                            : folha.getSprite(COLUNAS[coluna], LINHAS[coluna] + nivel * 16, 16, 16);
                    IMAGENS[nivel][coluna] = colorirCabo(original, metal, false, false);
                    PONTAS[nivel][coluna] = recortarTransparencia(colorirCabo(original, metal, false, true));
                }
            }
        }

        private static BufferedImage espada() {
            var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics g = imagem.createGraphics();
            try {
                cor(g, 0x141318);
                g.fillPolygon(new int[]{5, 12, 15, 15, 8}, new int[]{8, 1, 0, 3, 11}, 5);
                g.drawLine(2, 14, 6, 10);
                g.drawLine(1, 13, 5, 9);
                g.drawLine(3, 8, 8, 13);
                g.drawLine(4, 7, 9, 12);
                g.fillRect(0, 13, 2, 3);
                cor(g, 0xb4bbc8);
                g.drawLine(7, 9, 14, 2);
                cor(g, 0xffffff);
                g.drawLine(6, 8, 13, 1);
                cor(g, 0x646c7e);
                g.drawLine(4, 8, 8, 12);
                cor(g, 0xbb7547);
                g.drawLine(2, 13, 5, 10);
            } finally {
                g.dispose();
            }
            return imagem;
        }

        private static BufferedImage colorirCabo(BufferedImage original, Color metal, boolean caboIsolado, boolean soPonta) {
            var imagem = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < original.getHeight(); y++) {
                for (int x = 0; x < original.getWidth(); x++) {
                    int pixel = original.getRGB(x, y);
                    if (soPonta && x < 9 && y >= 8) continue;
                    double tom = caboIsolado ? switch (pixel & 0xffffff) {
                        case 0x976d3c -> 0.47;
                        case 0xdba463 -> 0.88;
                        default -> 0;
                    } : switch (pixel & 0xffffff) {
                        case 0x322b28 -> 0.36;
                        case 0x71413b -> 0.57;
                        case 0xbb7547 -> 0.88;
                        default -> 0;
                    };
                    if (!caboIsolado && !(x < 10 && y >= 7 && tom > 0)) {
                        int brilho = Math.max(pixel >> 16 & 255, Math.max(pixel >> 8 & 255, pixel & 255));
                        tom = brilho <= 32 ? 0 : 0.30 + brilho * 0.70 / 255.0;
                    }
                    if (tom > 0) {
                        pixel = (pixel & 0xff000000) | (int) (metal.getRed() * tom) << 16
                                | (int) (metal.getGreen() * tom) << 8 | (int) (metal.getBlue() * tom);
                    }
                    imagem.setRGB(x, y, pixel);
                }
            }
            return imagem;
        }
    }

    public static BufferedImage caboForjado(int nivel) { return Variantes.CABOS[nivel - 1]; }

    public static BufferedImage pontaForjada(TipoItem tipo, int nivel) {
        return Variantes.PONTAS[nivel - 1][colunaEquipamento(tipo)];
    }

    public static BufferedImage equipamento(TipoItem tipo, int nivel) {
        int coluna = colunaEquipamento(tipo);
        return coluna < 0 || nivel < 1 || nivel > Variantes.IMAGENS.length
                ? tipo.getSprite() : Variantes.IMAGENS[nivel - 1][coluna];
    }

    private static int colunaEquipamento(TipoItem tipo) {
        return switch (tipo) {
            case ESPADA -> 0;
            case MACA_DE_GUERRA -> 1;
            case PICARRETA -> 2;
            case MARRETA -> 3;
            case MACHADO -> 4;
            case ENXADA -> 5;
            case SERROTE -> 6;
            default -> -1;
        };
    }

    private static void cor(Graphics g, int rgb) { g.setColor(new Color(rgb)); }
}
