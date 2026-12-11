package graficos;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

public final class ArteInteriorBarco {
    public static final Color FUNDO = new Color(0x131a26);
    private static final int CONTORNO = 0x142132;
    private static final int FERRO = 0x334759;
    private static final int ACO = 0x8da4af;
    private static final int LATAO = 0x56a6a7;
    private static final int OURO = 0xb5eadb;

    public static final BufferedImage CABINE = new Spritsheet("/res/veiculos/cabine-barco.png").spritsheet;
    public static final BufferedImage PORAO = new Spritsheet("/res/veiculos/porao-barco.png").spritsheet;
    public static final BufferedImage PORAO_MOBILIADO = imagem(PORAO.getWidth(), PORAO.getHeight(), g -> {
        g.drawImage(PORAO, 0, 0, null);
        g.drawImage(PORAO, 10, 67, 36, 98, 234, 67, 260, 98, null);
        quarto(g);
    });
    public static final BufferedImage MAQUINAS = new Spritsheet("/res/veiculos/sala-maquinas-barco.png").spritsheet;
    public static final BufferedImage MOTOR = imagem(62, 34, ArteInteriorBarco::motor);
    public static final BufferedImage ENGRENAGEM = imagem(16, 16, g -> {
        ret(g, CONTORNO, 3, 3, 10, 10);
        ret(g, ACO, 4, 4, 8, 8);
        ret(g, ACO, 6, 1, 4, 14);
        ret(g, ACO, 1, 6, 14, 4);
        ret(g, OURO, 5, 4, 5, 2);
        ret(g, CONTORNO, 6, 6, 4, 4);
    });
    public static final BufferedImage CORREIA = imagem(16, 16, g -> {
        oitavado(g, FERRO, 1, 3, 14, 10, 3);
        oitavado(g, ACO, 2, 4, 12, 8, 3);
        g.setComposite(java.awt.AlphaComposite.Clear);
        oitavado(g, 0, 4, 6, 8, 4, 1);
    });
    public static final BufferedImage FILTRO = imagem(16, 16, g -> {
        oitavado(g, CONTORNO, 3, 1, 10, 14, 2);
        ret(g, LATAO, 4, 4, 8, 8);
        ret(g, ACO, 4, 2, 8, 2);
        ret(g, OURO, 5, 5, 2, 6);
        ret(g, FERRO, 4, 12, 8, 2);
    });

    private ArteInteriorBarco() {}

    private static BufferedImage imagem(int largura, int altura, Consumer<Graphics2D> pintar) {
        var imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        try { pintar.accept(g); } finally { g.dispose(); }
        return imagem;
    }

    private static void ret(Graphics2D g, int cor, int x, int y, int w, int h) {
        g.setColor(new Color(cor));
        g.fillRect(x, y, w, h);
    }

    private static void oitavado(Graphics2D g, int cor, int x, int y, int w, int h, int canto) {
        g.setColor(new Color(cor));
        g.fillPolygon(new int[] {x + canto, x + w - canto, x + w, x + w, x + w - canto, x + canto, x, x},
                new int[] {y, y, y + canto, y + h - canto, y + h, y + h, y + h - canto, y + canto}, 8);
    }

    private static void quarto(Graphics2D g) {
        ret(g, CONTORNO, 94, 33, 136, 65);
        ret(g, 0x604e46, 96, 36, 132, 61);
        ret(g, 0x766252, 97, 38, 130, 49);
        for (int y = 42; y < 88; y += 10) ret(g, 0x89705a, 97, y, 130, 1);
        ret(g, 0x52433d, 97, 87, 130, 3);
        ret(g, 0x435861, 118, 88, 64, 8);
        ret(g, 0x61818a, 122, 90, 56, 4);
        ret(g, CONTORNO, 143, 42, 28, 22);
        ret(g, ACO, 145, 44, 24, 18);
        ret(g, 0x224758, 147, 46, 20, 14);
        ret(g, 0x75a2b0, 148, 54, 18, 5);
        ret(g, 0xa2c4ca, 149, 53, 5, 1);

        ret(g, CONTORNO, 103, 65, 6, 31);
        ret(g, 0x7e533e, 104, 66, 4, 25);
        oitavado(g, CONTORNO, 107, 76, 67, 15, 2);
        ret(g, 0xe3d8bc, 109, 77, 20, 6);
        ret(g, 0xab9f8a, 109, 83, 17, 3);
        ret(g, 0x3d7b7d, 130, 77, 42, 10);
        ret(g, 0x6ba3a0, 130, 77, 41, 2);
        ret(g, 0x97b9aa, 159, 79, 4, 7);
        ret(g, 0x754d3c, 109, 87, 63, 3);
        ret(g, CONTORNO, 166, 90, 5, 6);

        oitavado(g, CONTORNO, 191, 53, 33, 44, 2);
        ret(g, 0x99684b, 193, 56, 29, 37);
        ret(g, 0xbf8860, 194, 56, 27, 2);
        ret(g, 0x794f3f, 195, 60, 11, 23);
        ret(g, 0x794f3f, 209, 60, 11, 23);
        ret(g, 0x533a35, 194, 85, 27, 1);
        ret(g, 0xd9b16b, 203, 72, 2, 3);
        ret(g, 0xd9b16b, 210, 72, 2, 3);
        ret(g, 0xd9b16b, 205, 88, 5, 2);
    }

    private static void motor(Graphics2D g) {
        oitavado(g, CONTORNO, 4, 7, 54, 26, 4);
        oitavado(g, FERRO, 6, 9, 50, 22, 3);
        ret(g, ACO, 8, 11, 44, 4);
        for (int x = 17; x < 36; x += 4) ret(g, CONTORNO, x, 15, 2, 12);
        for (int x : new int[] {17, 28}) {
            ret(g, CONTORNO, x, 1, 8, 10);
            ret(g, LATAO, x + 2, 3, 4, 7);
            ret(g, OURO, x + 2, 3, 2, 2);
        }
        oitavado(g, CONTORNO, 39, 10, 20, 20, 5);
        oitavado(g, LATAO, 40, 11, 18, 18, 5);
        oitavado(g, FERRO, 43, 14, 12, 12, 4);
        ret(g, OURO, 48, 18, 3, 4);
        ret(g, CONTORNO, 8, 28, 9, 6);
        ret(g, CONTORNO, 45, 28, 9, 6);
        ret(g, ACO, 7, 32, 11, 1);
        ret(g, ACO, 44, 32, 11, 1);
    }
}
