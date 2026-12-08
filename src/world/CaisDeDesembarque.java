package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;
import plataformas.Plataforma;

final class CaisDeDesembarque extends CenarioDoAbrigo {
    private static final int LARGURA = 864;
    private static final int PISO = 280;
    private static final int COSTA = 234;
    private static final int FIM_PIER = 414;
    private static final int INICIO_TABLADO = COSTA - 8;
    private static final int FIM_TABLADO = INICIO_TABLADO + CostaPontaDePedra.LARGURA_TABLADO;
    private static final int SAIDA_X = 50;
    private static final int EMBARQUE_X = 376;
    private static final int BARCO_X = 396;
    private static final Spritsheet FOLHA = new Spritsheet("/res/Spritesheetudo1.0.png");
    private static final java.awt.image.BufferedImage PIER = FOLHA.getSprite(256, 224, 112, 64);

    private final PontoDesembarque ponto;
    private final Pier pierPrincipal;
    private final CostaPontaDePedra costaContinental;
    private int tempoAgua;

    CaisDeDesembarque(Player jogador, Hotbar hotbar, PontoDesembarque ponto, Pier pierPrincipal) {
        super(jogador, hotbar, LARGURA, ponto == PontoDesembarque.CONTINENTE
                ? new Plataforma(LARGURA - FIM_TABLADO, PISO, FIM_TABLADO, 16)
                : new Plataforma(0, PISO, FIM_PIER, 16));
        this.ponto = ponto;
        this.pierPrincipal = pierPrincipal;
        costaContinental = ponto == PontoDesembarque.CONTINENTE
                ? new CostaPontaDePedra(new Point[] {new Point(0, PISO), new Point(COSTA, PISO),
                    new Point(298, 303), new Point(386, 360), new Point(490, 436),
                    new Point(594, 485), new Point(730, 497), new Point(LARGURA, 475)},
                    PISO + 33, INICIO_TABLADO, PISO, CostaPontaDePedra.LARGURA_TABLADO)
                : null;
    }

    boolean entrarDaTerra(Player jogador) { return viajar(jogador, this, xNoCais(92), PISO, false); }

    boolean desembarcar(Player jogador) { return viajar(jogador, this, xNoCais(332), PISO, false); }

    void posicionarParaManobra(Player jogador) { posicionarNaEntrada(jogador, xNoCais(EMBARQUE_X), PISO); }

    @Override protected boolean permiteSaidaPelasBordas() { return true; }

    @Override
    protected boolean solicitarSaidaPelaBorda(boolean direita) {
        return direita == (costaContinental != null) && Game.sceneManager.getWorldMap().sairDoCais(ponto);
    }

    private int xNoCais(int x) {
        return costaContinental == null ? x : LARGURA - x;
    }

    @Override public boolean permiteConstrucao() { return false; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public double getZoom() { return 1; }
    @Override public int getLimiteSuperiorVisivel() { return 0; }
    @Override protected int getLimiteInferiorVisivel() {
        return costaContinental == null ? super.getLimiteInferiorVisivel() : 558;
    }

    @Override
    protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        return costaContinental == null ? super.getTopoCameraDesejado(jogador, alturaVisivel) : 84;
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, xNoCais(EMBARQUE_X), PISO, 29);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador) || jogador.estaNaEscada()) return false;
        if (!temPortaEmContato(jogador)) return false;
        Barco barco = pierPrincipal.barco;
        if (barco == null || barco.getPontoAtracado() != ponto) {
            if (Game.inventoryMenuAtivo != null) Game.inventoryMenuAtivo.mostrarMensagemSave("O barco não está neste píer.");
            return true;
        }
        return barco.embarcarNoCais(jogador, getHotbarSave(), pierPrincipal);
    }

    @Override
    public void tick() {
        super.tick();
        var corpo = player.getCorpoParaParede();
        if (costaContinental != null) {
            tempoAgua++;
            int borda = LARGURA - FIM_TABLADO;
            if (corpo.x < borda) player.setX(player.getX() + borda - corpo.x);
        } else if (corpo.getMaxX() > FIM_PIER) {
            player.setX(player.getX() + FIM_PIER - (int) corpo.getMaxX());
        }
        Barco barco = pierPrincipal.barco;
        if (barco != null && barco.getPontoAtracado() == ponto) barco.atualizarFlutuacao();
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(109, 178, 206));
        renderizarAstros(g, PISO - 118);
        if (costaContinental != null) {
            costaContinental.renderFundo(g, tempoAgua);
            return;
        }
        g.setColor(new Color(51, 139, 133));
        g.fillPolygon(new int[] {0, 54, 136, 206, 282, 0}, new int[] {225, 178, 206, 232, PISO, PISO}, 6);
        g.setColor(new Color(43, 111, 163));
        g.fillRect(0, PISO + 18, LARGURA, 132);
        g.setColor(new Color(105, 169, 196));
        for (int x = 16; x < LARGURA; x += 72) {
            g.fillRect(x, PISO + 36, 32, 2);
            g.fillRect(x + 22, PISO + 65, 25, 2);
        }
        g.setColor(new Color(192, 135, 83));
        g.fillRect(0, PISO, COSTA, 112);
        g.setColor(new Color(231, 186, 119));
        g.fillRect(0, PISO, COSTA, 10);
        SpritePixel.desenhar(g, PIER, COSTA - 8, PISO - 26, FIM_PIER - COSTA + 10, 104, null);
    }

    @Override
    protected void desenharCamadaDoCenario(Graphics g) {
        super.desenharCamadaDoCenario(g);
        Barco barco = pierPrincipal.barco;
        if (barco != null && barco.getPontoAtracado() == ponto) desenharBarco(g, barco, 0);
        if (costaContinental != null) costaContinental.renderSuperficie(g, tempoAgua);
        if (perto(player, xNoCais(SAIDA_X), PISO, 26))
            placa(g, costaContinental == null ? "←  Seguir por terra" : "Seguir por terra  →",
                    xNoCais(SAIDA_X + 18), PISO - 73);
        if (perto(player, xNoCais(EMBARQUE_X), PISO, 29)) {
            boolean atracado = barco != null && barco.getPontoAtracado() == ponto;
            placa(g, atracado ? "J  Embarcar" : "Píer sem barco", xNoCais(EMBARQUE_X), PISO - 77);
        }
    }

    void renderizarManobra(Graphics g, Barco barco, int deslocamento) {
        iniciarCamera2D(g, player);
        renderizarCenario(g);
        desenharBarco(g, barco, deslocamento);
        if (costaContinental != null) costaContinental.renderSuperficie(g, tempoAgua);
        renderizarInterface(g);
    }

    @Override
    protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) {
        Barco barco = pierPrincipal.barco;
        if (barco == null || barco.getPontoAtracado() != ponto) return false;
        var casco = barco.getAreaVisual();
        casco.translate(BARCO_X - barco.getX(), deslocamentoVertical(barco));
        if (costaContinental != null) casco.x = LARGURA - casco.x - casco.width;
        return area.intersects(casco);
    }

    private static int deslocamentoVertical(Barco barco) {
        return PISO - (barco.alturaDaBordaDoConves() - barco.getFlutuacaoY());
    }

    private void desenharBarco(Graphics g, Barco barco, int deslocamento) {
        Graphics2D casco = (Graphics2D) g.create();
        try {
            if (costaContinental != null) {
                casco.translate(LARGURA, 0);
                casco.scale(-1, 1);
            }
            casco.translate(BARCO_X + deslocamento - barco.getX(), deslocamentoVertical(barco));
            barco.render(casco);
        } finally {
            casco.dispose();
        }
    }
}
