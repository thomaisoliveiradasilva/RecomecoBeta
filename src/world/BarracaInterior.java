package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;
import inventario.Hotbar;
import main.Game;

public class BarracaInterior extends CenarioDoAbrigo {
    @Override public boolean usaSomDePassoNaMadeira(){return true;}
    private static final int ESQUERDA = 160;
    private static final int DIREITA = 480;
    private static final int TETO = 105;
    private static final int SAIDA = 205;
    static final int ENTRADA = 251;
    static final int PISO = 270;

    public BarracaInterior(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, Game.CANVASWIDTH, PISO);
    }

    @Override
    public double getZoom() {
        return 1;
    }

    @Override
    public int getLimiteSuperiorVisivel() {
        return 0;
    }

    @Override
    public boolean ambienteFechado() {
        return true;
    }

    @Override
    public int getParedeEsquerdaVeiculos() {
        return ESQUERDA + 16;
    }

    @Override
    public int getParedeDireitaVeiculos() {
        return DIREITA - 16;
    }

    @Override
    public void tick() {
        super.tick();
        Rectangle corpo = player.getCorpoParaParede();
        if (corpo.y < TETO) {
            player.setY(player.getY() + TETO - corpo.y);
            player.vy = 0;
        }
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, SAIDA, PISO, 25);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        return podeInteragir(jogador) && temPortaEmContato(jogador)
                && Game.sceneManager.getSobAPonte().voltarDaBarraca(jogador);
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        g.setColor(new Color(21, 17, 22));
        g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        g.setColor(new Color(71, 39, 40));
        g.fillPolygon(new int[] {160, 184, 456, 480, 480, 160},
                new int[] {105, 72, 72, 105, 288, 288}, 6);
        g.setColor(new Color(135, 77, 71));
        g.fillRect(176, TETO, 288, PISO - TETO);
        g.setColor(new Color(113, 59, 58));
        g.fillPolygon(new int[] {176, 267, 237, 176}, new int[] {105, 105, 270, 270}, 4);
        g.fillPolygon(new int[] {464, 373, 403, 464}, new int[] {105, 105, 270, 270}, 4);
        g.setColor(new Color(169, 103, 87));
        g.fillRect(176, TETO, 288, 5);
        g.fillRect(317, TETO, 6, PISO - TETO);
        g.setColor(new Color(41, 27, 32));
        g.fillRect(SAIDA - 16, 193, 39, PISO - 193);
        g.setColor(new Color(92, 57, 48));
        g.fillRect(ESQUERDA, PISO, DIREITA - ESQUERDA, 18);
        g.setColor(new Color(137, 87, 61));
        g.fillRect(ESQUERDA, PISO, DIREITA - ESQUERDA, 4);

        // Colchão baixo, cobertor e caixa de madeira.
        g.setColor(new Color(62, 43, 39));
        g.fillRect(338, 252, 108, 18);
        g.setColor(new Color(204, 170, 116));
        g.fillRect(342, 244, 100, 16);
        g.setColor(new Color(85, 119, 110));
        g.fillRect(363, 244, 79, 20);
        g.setColor(new Color(119, 150, 133));
        g.fillRect(363, 246, 79, 4);
        g.setColor(new Color(98, 64, 42));
        g.fillRect(271, 245, 30, 25);
        g.setColor(new Color(163, 110, 62));
        g.fillRect(269, 244, 34, 5);
    }
}
