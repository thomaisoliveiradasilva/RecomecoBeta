package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.Spritsheet;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import plataformas.Plataforma;

public class Floresta extends CenarioDoAbrigo {
    private static final BufferedImage ARTE = new Spritsheet("/res/cenarios para o jogo/cenario floresta.png").spritsheet;
    private static final Color COR_DO_FUNDO = new Color(ARTE.getRGB(ARTE.getWidth() / 2, 0));
    private static final int ESCALA = 2;
    private static final int LARGURA_ARTE = ARTE.getWidth() * ESCALA;
    private static final int ALTURA_ARTE = ARTE.getHeight() * ESCALA;
    private static final int PISO = 192 * ESCALA;
    private static final int ENTRADA = 13 * ESCALA;

    public Floresta(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, LARGURA_ARTE, PISO);
        adicionarPlataforma(16, 128, 126);
        adicionarPlataforma(144, 256, 160);
        adicionarPlataforma(432, ARTE.getWidth(), 126);
    }

    private void adicionarPlataforma(int inicio, int fim, int altura) {
        plataformas.add(new Plataforma(inicio * ESCALA, altura * ESCALA, (fim - inicio) * ESCALA, 12));
    }

    void entrarPeloMapa(Player jogador) {
        posicionarNaEntrada(jogador, ENTRADA, PISO);
        jogador.direcaoAtual = jogador.direita;
    }

    boolean entrarPeloPier(Player jogador) {
        if (!viajar(jogador, this, ENTRADA, PISO, false)) return false;
        jogador.direcaoAtual = jogador.direita;
        return true;
    }

    @Override
    public boolean permiteConstrucao() {
        return true;
    }

    @Override
    public int getLimiteInferiorConstrucao() {
        return PISO;
    }

    @Override
    protected boolean permiteSaidaPelasBordas() {
        return true;
    }

    @Override
    protected boolean solicitarSaidaPelaBorda(boolean direita) {
        if (!super.solicitarSaidaPelaBorda(direita)) return false;
        Game.sceneManager.getWorldMap().prepararRetornoDaFloresta(direita);
        return true;
    }

    @Override
    protected int getLimiteInferiorVisivel() {
        return ALTURA_ARTE;
    }

    @Override
    public int getLimiteSuperiorVisivel() {
        return Math.min(0, (int) Math.floor(ALTURA_ARTE - Game.CANVASHEIGHT / getZoom()));
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, COR_DO_FUNDO);
        SpritePixel.desenhar(g, ARTE, 0, 0, LARGURA_ARTE, ALTURA_ARTE, null);
    }
}
