package plataformaTiles;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import items.TipoItem;
import main.Game;
import tiles.ArteEscavacao;
import world.Scene;

public final class Canteiro extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 19;
    public static final int TERRAS = 4;
    private static final BufferedImage ARTE = criarArte();

    public Canteiro(int x, int y, Scene cena) {
        super(x, y, ARTE, TipoItem.TERRA, TERRAS, cena,
                (int) (ARTE.getWidth() * Game.WORLD_SCALE),
                (int) (ARTE.getHeight() * Game.WORLD_SCALE), 0, 1);
    }

    public static BufferedImage getPrevia() {
        return ARTE;
    }

    private static BufferedImage criarArte() {
        BufferedImage terra = ArteEscavacao.tile(ArteEscavacao.TERRA, 0);
        int largura = terra.getWidth();
        BufferedImage canteiro = new BufferedImage(largura * 2, 6, BufferedImage.TYPE_INT_ARGB);
        Graphics2D desenho = canteiro.createGraphics();
        try {
            desenho.drawImage(terra, 0, 0, null);
            desenho.drawImage(terra, largura, 0, null);
        } finally {
            desenho.dispose();
        }
        return canteiro;
    }
}
