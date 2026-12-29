package world;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import entidades.Player;
import inventario.Hotbar;

public final class GalpaoInterior extends CasaInterior {
    private static final BufferedImage ARTE = ArteCasas.decorar(new graficos.Spritsheet(
            "/res/construções/interior das casas/interirogalpao.png").spritsheet,161,true);

    public GalpaoInterior(Player jogador, Hotbar barra, Scene exterior) {
        super(jogador, barra, exterior, null, exterior.getLarguraCenario() + 2 * ESPESSURA_COLUNA);
    }

    // Mostra o piso e a viga superior com a arte na escala original do mundo.
    @Override public double getZoom() { return 1.0; }
    @Override protected double getTelaY() { return main.Game.CANVASHEIGHT - PISO_Y - escala(15); }
    @Override public int getLimiteSuperiorVisivel() { return getCameraY(); }
    @Override public int getLimiteSuperiorConstrucao() { return PISO_Y - escala(145); }

    @Override protected void desenharFundo(Graphics g) {
        int direita = getParedeDireitaVeiculos();
        int base = PISO_Y + escala(15);
        // Repete apenas as tábuas sem porta, mantendo as colunas nas extremidades.
        faixa(g, 0, ESPESSURA_COLUNA, 0, base);
        for (int x = ESPESSURA_COLUNA; x < direita; x += escala(224))
            faixa(g, x, Math.min(escala(224), direita - x), 128, base);
        faixa(g, direita, ESPESSURA_COLUNA, 368, base);

        var porta = getPortaSaida().getHitbox();
        int x = (int) porta.getCenterX() - escala(26);
        g.drawImage(ARTE, x, PISO_Y - escala(56), x + escala(52), PISO_Y,
                52, 105, 104, 161, null);
    }

    private static void faixa(Graphics g, int x, int largura, int origem, int base) {
        int fim = origem + (largura + 1) / 2;
        int topo = base - escala(ARTE.getHeight());
        g.drawImage(ARTE, x, topo, x + largura, base, origem, 0, fim, ARTE.getHeight(), null);
        g.drawImage(ARTE, x, 0, x + largura, topo, origem, 0, fim, 1, null);
    }
}
