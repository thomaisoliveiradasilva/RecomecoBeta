package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import construcao.PortaInterior;
import entidades.Player;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;

final class BambuzalProfundo extends CenarioDoAbrigo {
    private static final int LARGURA = 2560;
    private static final int BASE = 514;
    private static final int ENTRADA_X = 76;
    private static final int PISO_ENTRADA = 378;
    private static final int SAIDA_X = 2160;
    private static final int PISO_SAIDA = 248;
    private static final int ALTO = 160;

    private static final Point[] SOLO = {
            new Point(0, PISO_ENTRADA), new Point(360, PISO_ENTRADA), new Point(664, 460),
            new Point(1100, 460), new Point(1392, 412), new Point(LARGURA, 412)
    };
    private static final Rectangle[] PASSAGENS = {
            new Rectangle(242, 338, 156, 12), new Rectangle(370, 298, 154, 12),
            new Rectangle(496, 258, 160, 12), new Rectangle(624, 218, 260, 12),
            new Rectangle(836, 178, 248, 12), new Rectangle(1040, 218, 164, 12),
            new Rectangle(1160, 258, 204, 12), new Rectangle(1320, 298, 190, 12),
            new Rectangle(1450, 338, 240, 12),
            new Rectangle(1580, 372, 158, 12), new Rectangle(1702, 332, 168, 12),
            new Rectangle(1820, 290, 166, 12), new Rectangle(1940, PISO_SAIDA, 300, 12)
    };
    private static final BufferedImage PORTA = PortaInterior.getPrevia();
    private static final Color TERRA = new Color(51, 46, 26);
    private static final Color BORDA_TERRA = new Color(103, 111, 44);
    private static final Color MADEIRA = new Color(106, 82, 38);
    private static final Color CAPIM = new Color(152, 165, 66);
    private static final MinimapaPassagem MAPA = new MinimapaPassagem(LARGURA, ALTO, BASE, SOLO, PASSAGENS,
            new Point(ENTRADA_X, PISO_ENTRADA), new Point(SAIDA_X, PISO_SAIDA));
    private final PassagemSecreta segredo = new PassagemSecreta(this, 2356, 204, 2290, 66, 412);

    BambuzalProfundo(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, LARGURA, new PlataformaInclinada(SOLO));
        for (Rectangle passagem : PASSAGENS) {
            plataformas.add(new PlataformaAtravessavel(passagem.x, passagem.y, passagem.width));
        }
        plataformas.add(segredo.getTeto());
    }

    boolean entrar(Player jogador) {
        if (!viajar(jogador, this, ENTRADA_X, PISO_ENTRADA, true)) return false;
        jogador.direcaoAtual = jogador.direita;
        return true;
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, ENTRADA_X, PISO_ENTRADA, 32) || perto(jogador, SAIDA_X, PISO_SAIDA, 32);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        return podeInteragir(jogador) && temPortaEmContato(jogador)
                && Game.sceneManager.getForestBambu().voltarDoFundo(jogador);
    }

    @Override
    protected int getLimiteInferiorVisivel() {
        return BASE;
    }

    @Override
    public int getLimiteSuperiorVisivel() {
        return Math.min(-38, (int) Math.floor(BASE - Game.CANVASHEIGHT / getZoom()));
    }

    @Override
    protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        return jogador.getHitbox().getMaxY() - alturaVisivel * 0.68;
    }

    static void desenharPorta(Graphics g, int x, int piso) {
        int tamanho = PortaInterior.TAMANHO;
        SpritePixel.desenhar(g, PORTA, x - tamanho / 2, piso - tamanho, tamanho, tamanho, null);
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        BufferedImage fundo = ForestBambu.ARTE;
        int larguraFundo = (int) (fundo.getWidth() * Game.WORLD_SCALE);
        int alturaFundo = (int) (fundo.getHeight() * Game.WORLD_SCALE);
        int topoFundo = PISO_ENTRADA - (int) (160 * Game.WORLD_SCALE);
        int topoVisivel = (int) Math.floor(getCameraRenderY());
        preencherFundoDaCamera(g, new Color(fundo.getRGB(0, 0)));
        for (int x = 0; x < LARGURA; x += larguraFundo) {
            if (topoVisivel < topoFundo) {
                SpritePixel.desenhar(g, fundo, x, topoVisivel, x + larguraFundo, topoFundo,
                        0, 0, fundo.getWidth(), 1, null);
            }
            SpritePixel.desenhar(g, fundo, x, topoFundo, larguraFundo, alturaFundo, null);
        }

        var piso = plataformas.getFirst();
        int primeiroX = Math.max(0, (int) Math.floor(getCameraRenderX() / 2) * 2);
        int ultimoX = Math.min(LARGURA, (int) Math.ceil(getCameraRenderX() + Game.CANVASWIDTH / getZoom()));
        for (int x = primeiroX; x < ultimoX; x += 2) {
            int altura = piso.alturaEm(x);
            g.setColor(TERRA);
            g.fillRect(x, altura, 2, BASE - altura);
            g.setColor(BORDA_TERRA);
            g.fillRect(x, altura, 2, 5);
        }
        for (Rectangle passagem : PASSAGENS) {
            g.setColor(MADEIRA);
            g.fillRect(passagem.x, passagem.y, passagem.width, passagem.height);
            g.setColor(CAPIM);
            g.fillRect(passagem.x, passagem.y, passagem.width, 3);
            g.setColor(TERRA);
            for (int x = passagem.x + 16; x < passagem.getMaxX(); x += 16)
                g.fillRect(x, passagem.y + 5, 2, passagem.height - 5);
        }
        desenharPorta(g, ENTRADA_X, PISO_ENTRADA);
        desenharPorta(g, SAIDA_X, PISO_SAIDA);
        segredo.desenhar(g, player);
    }

    @Override
    public boolean renderizarMapaInventario(Graphics g, Rectangle area) {
        MAPA.desenhar(g, player.getHitbox(), area);
        return true;
    }
}
