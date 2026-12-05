package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;

final class IlhaDaTravessia extends CenarioDoAbrigo {
    private static final int LARGURA = 1536;
    private static final int PISO = 295;
    private static final int ACESSO_X = LARGURA - 132;
    private static final Spritsheet FOLHA = new Spritsheet("/res/Spritesheetudo1.0.png");
    private static final BufferedImage FUNDO = new Spritsheet("/res/praia_pequena.png").getSprite(0, 0, 416, 160);
    private static final BufferedImage AREIA = FOLHA.getSprite(32, 192, 16, 32);
    private static final BufferedImage AGUA = FOLHA.getSprite(0, 208, 16, 16);
    private final PassagemSecreta segredo = new PassagemSecreta(this, 0, 196, 196, 66, PISO);

    IlhaDaTravessia(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, LARGURA, PISO);
        plataformas.add(segredo.getTeto());
    }

    boolean chegarDaPassagem(Player jogador) {
        if (!viajar(jogador, this, ACESSO_X - 48, PISO, true)) return false;
        jogador.direcaoAtual = jogador.esquerda;
        return true;
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, ACESSO_X, PISO, 34) || super.temPortaEmContato(jogador);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        if (perto(jogador, ACESSO_X, PISO, 34) && podeInteragir(jogador))
            return Game.sceneManager.getPassagemEntreIlhas().entrarDaIlha(jogador);
        return super.interagirPorta(jogador);
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        renderizarFundo(g, FUNDO);
        renderizarAstros(g, 130);
        g.setColor(new Color(82, 159, 143));
        g.fillPolygon(new int[]{0, 144, 338, 491, 645, 832, 1030, LARGURA, LARGURA, 0},
                new int[]{236, 216, 153, 197, 180, 227, 259, 274, PISO, PISO}, 10);
        g.setColor(new Color(99, 174, 140));
        g.fillPolygon(new int[]{0, 182, 285, 403, 538, 702, 868, LARGURA, LARGURA, 0},
                new int[]{261, 243, 231, 252, 209, 251, 272, 283, PISO, PISO}, 10);

        int tamanho = (int) (16 * Game.WORLD_SCALE);
        for (int x = 0; x < LARGURA; x += tamanho) {
            SpritePixel.desenhar(g, AREIA, x, PISO - 9, tamanho, tamanho * 2, null);
            SpritePixel.desenhar(g, AGUA, x, PISO + 40, tamanho, tamanho, null);
        }
        EntradaNaRocha.desenhar(g, ACESSO_X, PISO);
        segredo.desenhar(g, player);
    }
}
