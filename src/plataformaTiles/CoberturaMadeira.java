package plataformaTiles;

import items.TipoItem;
import world.Scene;

public final class CoberturaMadeira extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 14;
    public static final int GRAVETOS_NECESSARIOS = 2;

    public CoberturaMadeira(int x, int y, Scene cena) {
        super(x, y, BlocoMadeira.getPrevia(), TipoItem.MADEIRA_FINA, GRAVETOS_NECESSARIOS, cena);
    }

    @Override
    public TipoItem getFerramentaDesmontagem() {
        return TipoItem.MACHADO;
    }

    @Override
    public int getTotalGolpesDesmontagem() {
        return 1;
    }
}
