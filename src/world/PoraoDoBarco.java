package world;

import graficos.ArteInteriorBarco;
import graficos.SpritePixel;
import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;

final class PoraoDoBarco extends CenarioDoAbrigo {
    private static final int LARGURA = 640;
    private static final int PISO = 292;
    private static final int TETO = 108;
    private static final int ESCADA_X = 128;
    private static final int CENTRO_ESCADA = ESCADA_X - 8;
    private static final int PES_ENTRADA = TETO + 16;
    private static final int PORTA_MAQUINAS_X = 46;
    private static final int PORTA_SUBMARINO_X = 492;
    private static final int ALCANCE_PORTA = 24;
    private static final int TOPO_ARTE = 96;

    private final BarcoInterior cabine;
    private final Barco barco;
    private final SalaDeMaquinas salaDeMaquinas;
    private final SalaDoSubmarino salaDoSubmarino;

    Scene maquinasParaSave() { return salaDeMaquinas; }
    Scene salaSubmarinoParaSave() { return salaDoSubmarino; }

    PoraoDoBarco(Player jogador, Hotbar hotbar, BarcoInterior cabine, Barco barco) {
        super(jogador, hotbar, LARGURA, PISO);
        this.cabine = cabine;
        this.barco = barco;
        this.salaDeMaquinas = new SalaDeMaquinas(jogador, hotbar, this, barco);
        this.salaDoSubmarino = new SalaDoSubmarino(jogador, hotbar, this, cabine, barco);
    }

    boolean descer(Player jogador, int centroAlcapao) {
        var corpo = jogador.getHitbox();
        int x = jogador.getX() + CENTRO_ESCADA - (int) corpo.getCenterX();
        int y = jogador.getY() + PES_ENTRADA - (int) corpo.getMaxY();
        if (!Game.sceneManager.entrarPeloChao(this, x, y, centroAlcapao)) return false;
        jogador.direcaoAtual = jogador.direita;
        return true;
    }

    void iniciarEscaladaNaEntrada(Player jogador) {
        posicionarNaEntrada(jogador, CENTRO_ESCADA, PES_ENTRADA);
        jogador.iniciarNaEscada();
    }

    boolean voltarDaSalaDeMaquinas(Player jogador) {
        return viajar(jogador, this, PORTA_MAQUINAS_X + 32, PISO, true);
    }

    boolean voltarDaSalaDoSubmarino(Player jogador) {
        return viajar(jogador, this, PORTA_SUBMARINO_X - 32, PISO, true);
    }

    @Override public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PORTA_MAQUINAS_X, PISO, ALCANCE_PORTA)
                || perto(jogador, PORTA_SUBMARINO_X, PISO, ALCANCE_PORTA);
    }

    @Override public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, PORTA_MAQUINAS_X, PISO, ALCANCE_PORTA)) return salaDeMaquinas.entrar(jogador);
        return perto(jogador, PORTA_SUBMARINO_X, PISO, ALCANCE_PORTA) && salaDoSubmarino.entrar(jogador);
    }

    @Override public double getZoom() { return 0.93; }
    @Override public int getLimiteSuperiorVisivel() { return TETO - 75; }
    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public int getCentroEscalada(Rectangle faixa) { return CENTRO_ESCADA; }
    @Override
    public Rectangle encontrarFaixaEscada(Player jogador) {
        Rectangle corpo = jogador.getHitbox();
        if ((!jogador.up && !jogador.estaNaEscada()) || Math.abs(corpo.getCenterX() - ESCADA_X) > 28
                || corpo.getMaxY() < TETO - 1 || corpo.getMaxY() > PISO + 1) return null;
        return new Rectangle(ESCADA_X - 16, TETO, 48, PISO - TETO);
    }

    @Override
    public void tick() {
        barco.atualizarFlutuacao();
        boolean subindo = player.estaNaEscada() && player.up;
        super.tick();
        if (subindo && player.getHitbox().getMaxY() <= TETO + 1 && cabine.voltarDoPorao(player)) return;
        if (player.estaNaEscada()) return;
        int topo = player.getCorpoParaParede().y;
        if (topo < TETO) {
            player.setY(player.getY() + TETO - topo);
            player.vy = 0;
        }
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        SpritePixel.desenhar(g, ArteInteriorBarco.PORAO_MOBILIADO, 0, TOPO_ARTE, LARGURA,
                Barco.escala(ArteInteriorBarco.PORAO.getHeight()), null);
        if (perto(player, PORTA_MAQUINAS_X, PISO, ALCANCE_PORTA))
            placa(g, "J  Sala de máquinas", PORTA_MAQUINAS_X + 20, PISO - 70);
        if (perto(player, PORTA_SUBMARINO_X, PISO, ALCANCE_PORTA))
            placa(g, "J  Sala do submarino", PORTA_SUBMARINO_X, PISO - 70);
    }

    @Override
    protected void desenharCamadaDoCenario(Graphics g) {
        var porao = (java.awt.Graphics2D) g.create();
        try {
            preencherFundoDaCamera(porao, ArteInteriorBarco.FUNDO);
            porao.transform(barco.transformacaoBalanco(LARGURA / 2.0, PISO, 1));
            super.desenharCamadaDoCenario(porao);
        } finally {
            porao.dispose();
        }
    }
}
