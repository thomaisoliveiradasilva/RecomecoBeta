package plataformaTiles;

import java.awt.image.BufferedImage;
import graficos.Spritsheet;
import items.TipoItem;

public final class BlocoMadeira extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 10;
    public static final int MATERIAL_NECESSARIO = 1;
    private static final BufferedImage IMAGEM = new Spritsheet(
            "/res/construções/interior das casas/tilesDePiso.png").getSprite(0, 0, 16, 16);
    public BlocoMadeira(int x, int y, world.Scene cena) {
        super(x, y, IMAGEM, TipoItem.BARROTE_GRANDE, MATERIAL_NECESSARIO, cena);
    }
    @Override public TipoItem getFerramentaDesmontagem() { return TipoItem.MACHADO; }
    @Override public int getTotalGolpesDesmontagem() { return 1; }
    public static BufferedImage getPrevia() { return IMAGEM; }
}
