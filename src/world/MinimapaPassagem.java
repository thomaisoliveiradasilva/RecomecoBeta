package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;

import java.awt.Graphics2D;

final class MinimapaPassagem {
    private final int largura;
    private final int topo;
    private final int base;
    private final Point[] solo;
    private final Rectangle[] passagens;
    private final Point[] acessos;

    MinimapaPassagem(int largura, int topo, int base, Point[] solo, Rectangle[] passagens, Point... acessos) {
        this.largura = largura;
        this.topo = topo;
        this.base = base;
        this.solo = solo;
        this.passagens = passagens;
        this.acessos = acessos;
    }

    void desenhar(Graphics g, Rectangle jogador, Rectangle area) {
        Graphics2D mapa = (Graphics2D) g.create(area.x, area.y, area.width, area.height);
        try {
            mapa.scale(area.width / 174.0, area.height / 59.0);
            mapa.setColor(new Color(112, 83, 55));
            mapa.drawRect(0, 0, 173, 58);
            for (int i = 1; i < solo.length; i++) {
                Point a = solo[i - 1], b = solo[i];
                mapa.drawLine(x(a.x), y(a.y), x(b.x), y(b.y));
            }
            for (Rectangle passagem : passagens) {
                mapa.drawLine(x(passagem.x), y(passagem.y), x(passagem.getMaxX()), y(passagem.y));
            }
            mapa.setColor(new Color(41, 99, 152));
            for (Point acesso : acessos) mapa.fillRect(x(acesso.x) - 2, y(acesso.y) - 5, 4, 5);
            mapa.setColor(new Color(255, 225, 87));
            mapa.fillRect(x(jogador.getCenterX()) - 2, y(jogador.getCenterY()) - 2, 5, 5);
            mapa.setColor(new Color(104, 73, 37));
            mapa.drawRect(x(jogador.getCenterX()) - 3, y(jogador.getCenterY()) - 3, 6, 6);
        } finally {
            mapa.dispose();
        }
    }

    private int x(double x) {
        return 6 + (int) Math.round(161 * Math.clamp(x / largura, 0, 1));
    }

    private int y(double y) {
        return 7 + (int) Math.round(44 * Math.clamp((y - topo) / (base - topo), 0, 1));
    }
}
