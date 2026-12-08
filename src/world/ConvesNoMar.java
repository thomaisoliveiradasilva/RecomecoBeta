package world;

import java.awt.Color;
import java.awt.Graphics;

import entidades.Player;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;

final class ConvesNoMar extends CenarioDoAbrigo {
    private static final int BORDA_CONVES_Y = 272;
    private static final int PISO = BORDA_CONVES_Y + Barco.profundidadeDoConves();
    private static final int BARCO_X = 128;
    private static final int PORTA_X = BARCO_X + Barco.escala(Barco.CENTRO_PORTA);
    private final BarcoInterior cabine;
    private final Barco barco;

    ConvesNoMar(Player jogador, Hotbar hotbar, BarcoInterior cabine, Barco barco) {
        super(jogador, hotbar, 640, Barco.criarPisoConves(BARCO_X, PISO));
        this.cabine = cabine;
        this.barco = barco;
    }

    @Override public boolean permiteConstrucao() { return false; }

    boolean sairDaCabine() { return viajar(player, this, PORTA_X - 36, PISO, true); }

    @Override public boolean temPortaEmContato(Player jogador) { return perto(jogador, PORTA_X, PISO, 24); }

    @Override public boolean interagirPorta(Player jogador) {
        return temPortaEmContato(jogador) && podeInteragir(jogador)
                && Game.sceneManager.atravessarPorta(cabine, cabine.getEntradaX(), cabine.getEntradaY());
    }

    @Override public void tick() {
        barco.atualizarFlutuacao();
        super.tick();
        var corpo = player.getCorpoParaParede();
        int limitePopa = BARCO_X + Barco.escala(8);
        int x = Math.clamp(corpo.x, limitePopa, Barco.limiteProa(BARCO_X) - corpo.width);
        if (x != corpo.x) player.setX(player.getX() + x - corpo.x);
    }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(78, 161, 207));
        int y = BORDA_CONVES_Y - 30;
        g.setColor(new Color(26, 89, 147));
        g.fillRect(-640, y, 1920, 480);
        g.setColor(new Color(87, 157, 194));
        for (int x = -640; x < 1280; x += 65)
            for (int faixa = 0; faixa < 6; faixa++)
                g.fillRect(x + (faixa % 2) * 24, y + 9 + faixa * 17, 31, 2);
    }

    @Override
    protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) {
        var barcoNoConves = barco.getAreaVisual();
        barcoNoConves.translate(BARCO_X - barco.getX(), BORDA_CONVES_Y - barco.alturaDaBordaDoConves());
        return barco.transformacaoBalanco(BARCO_X + Barco.escala(104), BORDA_CONVES_Y, 1)
                .createTransformedShape(barcoNoConves).intersects(area);
    }

    private void desenharBarco(Graphics g, boolean casco) {
        Graphics camada = g.create();
        try {
            camada.translate(BARCO_X - barco.getX(), BORDA_CONVES_Y - barco.alturaDaBordaDoConves());
            barco.renderizarCamada(camada, casco);
        } finally {
            camada.dispose();
        }
    }

    @Override public void render(Graphics g) {
        iniciarCamera2D(g, player);
        renderizarCenario(g);
        var conves = (java.awt.Graphics2D) g.create();
        try {
            conves.transform(barco.transformacaoBalanco(BARCO_X + Barco.escala(104), BORDA_CONVES_Y, 1));
            desenharBarco(conves, false);
            player.render(conves);
            desenharBarco(conves, true);
        } finally {
            conves.dispose();
        }
        renderizarInterface(g);
    }
}
