package world;

import java.awt.Graphics;
import java.awt.Graphics2D;

import entidades.Player;
import graficos.ArteInteriorBarco;
import graficos.SpritePixel;
import inventario.Hotbar;
import objetos.Barco;

public final class SalaDeMaquinas extends CenarioDoAbrigo {
    private static final int LARGURA = 360;
    private static final int PISO = 266;
    private static final int TETO = 118;
    private static final int PORTA_X = 54;
    private static final int MOTOR_X = 252;
    private static final int ALCANCE = 32;
    private static final int TOPO_ARTE = 102;

    private final PoraoDoBarco porao;
    private final Barco barco;
    private final PainelMotor painel;

    SalaDeMaquinas(Player jogador, Hotbar hotbar, PoraoDoBarco porao, Barco barco) {
        super(jogador, hotbar, LARGURA, PISO);
        configurarLarguraCenario(LARGURA, false);
        this.porao = porao;
        this.barco = barco;
        this.painel = new PainelMotor(barco);
    }

    boolean entrar(Player jogador) {
        return viajar(jogador, this, PORTA_X + ALCANCE + 8, PISO, true);
    }

    @Override public double getZoom() { return 1.35; }
    @Override public int getLimiteSuperiorVisivel() { return TETO - 62; }
    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public boolean permiteConstrucao() { return false; }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PORTA_X, PISO, ALCANCE) || perto(jogador, MOTOR_X, PISO, ALCANCE);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, PORTA_X, PISO, ALCANCE)) return porao.voltarDaSalaDeMaquinas(jogador);
        if (!perto(jogador, MOTOR_X, PISO, ALCANCE)) return false;
        painel.abrir();
        return true;
    }

    public boolean painelMotorAberto() { return painel.aberto(); }

    public void receberTeclaMotor(int tecla, boolean novoJ) { painel.tecla(tecla, novoJ); }

    public void clicarPainelMotor(int x, int y) { painel.clicar(x, y); }

    @Override
    public void tick() {
        barco.atualizarFlutuacao();
        if (painel.aberto()) return;
        super.tick();
        int topo = player.getCorpoParaParede().y;
        if (topo < TETO) {
            player.setY(player.getY() + TETO - topo);
            player.vy = 0;
        }
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        SpritePixel.desenhar(g, ArteInteriorBarco.MAQUINAS, 0, TOPO_ARTE, LARGURA,
                Barco.escala(ArteInteriorBarco.MAQUINAS.getHeight()), null);
        int largura = Barco.escala(ArteInteriorBarco.MOTOR.getWidth());
        int altura = Barco.escala(ArteInteriorBarco.MOTOR.getHeight());
        SpritePixel.desenhar(g, ArteInteriorBarco.MOTOR, MOTOR_X - largura / 2,
                PISO - 20 - altura, largura, altura, null);

        if (perto(player, PORTA_X, PISO, ALCANCE)) placa(g, "J  Voltar ao porão", PORTA_X + 14, PISO - 68);
        if (!painel.aberto() && perto(player, MOTOR_X, PISO, ALCANCE))
            placa(g, "J  Painel do motor", MOTOR_X, PISO - 113);
    }

    public void renderPainelMotor(Graphics g) {
        if (painel.aberto()) painel.render(g);
    }

    @Override
    protected void desenharCamadaDoCenario(Graphics g) {
        preencherFundoDaCamera(g, ArteInteriorBarco.FUNDO);
        var sala = (Graphics2D) g.create();
        try {
            sala.transform(barco.transformacaoBalanco(LARGURA / 2.0, PISO, 1));
            super.desenharCamadaDoCenario(sala);
        } finally {
            sala.dispose();
        }
    }
}
