package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;

import entidades.Player;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;
import tiles.ArteEscavacao;

final class PassagemEntreIlhas extends CenarioDoAbrigo {
    private static final int LARGURA = 2784;
    private static final int BASE = 544;
    private static final Point PONTA = new Point(2410, 354);
    private static final Point ILHA = new Point(122, 280);
    private static final Point[] SOLO = {
            new Point(0, 410), new Point(580, 410), new Point(880, 492),
            new Point(1480, 492), new Point(2100, PONTA.y), new Point(LARGURA, PONTA.y)
    };
    private static final int[] TETO = {68, 31, 4, 56, 43, 80};
    private static final Rectangle[] PASSAGENS = {
            new Rectangle(48, ILHA.y, 290, 20),
            new Rectangle(295, 320, 212, 20), new Rectangle(465, 360, 216, 20),
            new Rectangle(640, 400, 207, 20), new Rectangle(796, 362, 177, 20),
            new Rectangle(926, 324, 170, 20), new Rectangle(1056, 286, 164, 20),
            new Rectangle(1170, 248, 225, 20), new Rectangle(1350, 280, 182, 20),
            new Rectangle(1492, 318, 168, 20), new Rectangle(1620, 356, 166, 20),
            new Rectangle(1750, 392, 172, 20)
    };
    private static final Color SOMBRA = new Color(27, 28, 43);
    private static final Color PEDRA = new Color(78, 77, 93);
    private static final Color CRISTA = new Color(126, 129, 140);
    private static final Color AGUA = new Color(41, 91, 111);
    private static final MinimapaPassagem MAPA = new MinimapaPassagem(LARGURA, 210, BASE, SOLO, PASSAGENS, PONTA, ILHA);
    private static final Polygon FORMA_SOLO = formaDoSolo();
    private final PassagemSecreta segredo = new PassagemSecreta(this, 2580, 204, 2514, 66, PONTA.y);

    PassagemEntreIlhas(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, LARGURA, new PlataformaInclinada(SOLO));
        for (Rectangle passagem : PASSAGENS)
            plataformas.add(new PlataformaAtravessavel(passagem.x, passagem.y, passagem.width));
        plataformas.add(segredo.getTeto());
    }

    boolean entrarDaPonta(Player jogador) { return entrar(jogador, PONTA, false); }
    boolean entrarDaIlha(Player jogador) { return entrar(jogador, ILHA, true); }

    private boolean entrar(Player jogador, Point chegada, boolean olhandoParaDireita) {
        if (!viajar(jogador, this, chegada.x, chegada.y, true)) return false;
        jogador.direcaoAtual = olhandoParaDireita ? jogador.direita : jogador.esquerda;
        return true;
    }

    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override protected int getLimiteInferiorVisivel() { return BASE; }

    @Override
    public int getLimiteSuperiorVisivel() {
        return Math.min(-35, (int) Math.floor(BASE - Game.CANVASHEIGHT / getZoom()));
    }

    @Override
    protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        return jogador.getHitbox().getMaxY() - alturaVisivel * 0.7;
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PONTA.x, PONTA.y, 32) || perto(jogador, ILHA.x, ILHA.y, 32);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, PONTA.x, PONTA.y, 32)) return Game.sceneManager.getPontaDePedra().voltarDaPassagem(jogador);
        return perto(jogador, ILHA.x, ILHA.y, 32) && Game.sceneManager.getIlhaDaTravessia().chegarDaPassagem(jogador);
    }

    private static Polygon formaDoSolo() {
        Polygon forma = new Polygon();
        for (Point ponto : SOLO) forma.addPoint(ponto.x, ponto.y);
        forma.addPoint(LARGURA, BASE);
        forma.addPoint(0, BASE);
        return forma;
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, SOMBRA);
        int esquerda = Math.max(0, (int) Math.floor(getCameraRenderX() / 32) * 32);
        int direita = Math.min(LARGURA, (int) Math.ceil(getCameraRenderX() + Game.CANVASWIDTH / getZoom()));
        int topoVisivel = (int) Math.floor(getCameraRenderY());
        Polygon teto = new Polygon();
        teto.addPoint(0, topoVisivel);
        teto.addPoint(LARGURA, topoVisivel);
        for (int i = SOLO.length - 1; i >= 0; i--) teto.addPoint(SOLO[i].x, TETO[i]);

        g.setColor(new Color(45, 47, 67));
        for (int x = esquerda; x < direita; x += 32) {
            int altura = 15 + Math.floorMod(x * 37, 66);
            g.fillRect(x + 8, 112, 4, altura);
            g.fillRect(x + 14, BASE - 3 * altura, 8, altura);
        }
        desenharRocha(g, teto, esquerda, direita, topoVisivel, 112);
        desenharRocha(g, FORMA_SOLO, esquerda, direita, 352, BASE);

        for (Rectangle passagem : PASSAGENS) {
            g.setColor(PEDRA);
            g.fillRect(passagem.x, passagem.y, passagem.width, passagem.height);
            g.setColor(CRISTA);
            g.fillRect(passagem.x, passagem.y, passagem.width, 4);
            g.setColor(SOMBRA);
            for (int x = passagem.x + 22; x < passagem.getMaxX() - 4; x += 25)
                g.fillRect(x, passagem.y + 7, 4, passagem.height - 7);
        }
        g.setColor(AGUA);
        g.fillRect(880, 496, 600, 4);
        tiles.Mar.renderizarSuperficie(g, 880, 496, 600, 4);
        EntradaNaRocha.desenhar(g, PONTA.x, PONTA.y);
        EntradaNaRocha.desenhar(g, ILHA.x, ILHA.y);
        segredo.desenhar(g, player, PEDRA);
    }

    private void desenharRocha(Graphics g, Polygon forma, int esquerda, int direita, int topo, int base) {
        Graphics2D textura = (Graphics2D) g.create();
        try {
            textura.clip(forma);
            textura.setColor(PEDRA);
            textura.fillRect(esquerda, topo, direita - esquerda + 32, base - topo);
            var tile = ArteEscavacao.indestrutivel();
            for (int x = esquerda; x < direita; x += 32) {
                for (int y = Math.floorDiv(topo, 32) * 32; y < base; y += 32)
                    SpritePixel.desenhar(textura, tile, x, y, 32, 32, null);
            }
        } finally {
            textura.dispose();
        }
    }

    @Override
    public boolean renderizarMapaInventario(Graphics g, Rectangle area) {
        MAPA.desenhar(g, player.getHitbox(), area);
        return true;
    }
}
