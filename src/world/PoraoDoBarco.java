package world;

import java.awt.Color;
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
    private static final Color SOMBRA = new Color(20, 25, 35);
    private static final Color MADEIRA = new Color(91, 57, 47);
    private static final Color TABUA = new Color(116, 73, 55);
    private static final Color VIGA = new Color(59, 39, 36);
    private static final Color LUZ = new Color(232, 169, 89);

    private final BarcoInterior cabine;
    private final Barco barco;

    PoraoDoBarco(Player jogador, Hotbar hotbar, BarcoInterior cabine, Barco barco) {
        super(jogador, hotbar, LARGURA, PISO);
        this.cabine = cabine;
        this.barco = barco;
    }

    boolean descer(Player jogador, int centroAlcapao) {
        var corpo = jogador.getHitbox();
        int x = jogador.getX() + ESCADA_X + 46 - (int) corpo.getCenterX();
        int y = jogador.getY() + PISO - (int) corpo.getMaxY();
        if (!Game.sceneManager.entrarPeloChao(this, x, y, centroAlcapao)) return false;
        jogador.direcaoAtual = jogador.direita;
        return true;
    }

    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public int getCentroEscalada(Rectangle faixa) { return ESCADA_X - 8; }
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
        preencherFundoDaCamera(g, SOMBRA);
        g.setColor(MADEIRA);
        g.fillRect(0, TETO, LARGURA, PISO - TETO);
        for (int y = TETO + 4; y < PISO; y += 22) {
            g.setColor(TABUA);
            g.fillRect(0, y, LARGURA, 15);
            g.setColor(VIGA);
            g.fillRect(0, y + 16, LARGURA, 3);
        }
        g.setColor(VIGA);
        for (int x = 0; x < LARGURA; x += 156) g.fillRect(x, TETO, 14, PISO - TETO);
        g.fillRect(0, TETO - 10, LARGURA, 13);
        g.fillRect(0, PISO, LARGURA, 27);
        g.setColor(TABUA);
        g.fillRect(0, PISO, LARGURA, 5);

        g.setColor(SOMBRA);
        g.fillRect(ESCADA_X - 24, TETO - 13, 48, 13);
        g.setColor(VIGA);
        g.fillRect(ESCADA_X - 20, TETO, 8, PISO - TETO);
        g.fillRect(ESCADA_X + 12, TETO, 8, PISO - TETO);
        g.setColor(LUZ);
        for (int y = TETO + 9; y < PISO; y += 16) g.fillRect(ESCADA_X - 13, y, 26, 4);

        desenharBarril(g, 348, PISO - 44, 42, 44);
        desenharBarril(g, 396, PISO - 56, 48, 56);
        desenharBarril(g, 530, PISO - 39, 38, 39);
        if (perto(player, ESCADA_X, PISO, 30)) placa(g, "↑  Subir", ESCADA_X, PISO - 89);
    }

    private static void desenharBarril(Graphics g, int x, int y, int largura, int altura) {
        g.setColor(VIGA);
        g.fillRect(x + 3, y, largura - 6, altura);
        g.setColor(TABUA);
        g.fillRect(x, y + 6, largura, altura - 12);
        g.setColor(MADEIRA);
        for (int coluna = x + 7; coluna < x + largura - 4; coluna += 8)
            g.fillRect(coluna, y + 5, 2, altura - 10);
        g.setColor(SOMBRA);
        g.fillRect(x, y + 9, largura, 4);
        g.fillRect(x, y + altura - 13, largura, 4);
    }
}
