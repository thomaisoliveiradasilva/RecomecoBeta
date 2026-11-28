package objetos;

import java.awt.*;

/** Fagulha com trajetória curta e colisão varrida para não atravessar o forno. */
public final class Fagulha {
    private double x, y, anteriorX, anteriorY, velocidadeY = -0.7;
    private final double velocidadeX;
    private int idade;
    public Fagulha(int x, int y, int direcao) {
        this.x = anteriorX = x; this.y = anteriorY = y;
        velocidadeX = direcao * 3.5;
    }
    public void tick() {
        anteriorX = x; anteriorY = y;
        x += velocidadeX; y += velocidadeY; velocidadeY += 0.09; idade++;
    }
    public Rectangle getAreaContato() {
        return new Rectangle((int)Math.floor(Math.min(x, anteriorX)) - 4,
                (int)Math.floor(Math.min(y, anteriorY)) - 4,
                (int)Math.ceil(Math.abs(x - anteriorX)) + 9,
                (int)Math.ceil(Math.abs(y - anteriorY)) + 9);
    }
    public boolean terminou() { return idade >= 22; }
    public void extinguir() { idade = 22; }
    public void render(Graphics g) {
        if (terminou()) return;
        g.setColor(new Color(255, 154, 35));
        g.drawLine((int)anteriorX, (int)anteriorY, (int)x, (int)y);
        g.fillRect((int)x - 4, (int)y - 4, 9, 9);
        g.setColor(new Color(255, 246, 145));
        g.fillRect((int)x - 2, (int)y - 2, 5, 5);
        g.fillRect((int)x - 8, (int)y + 6, 3, 3);
        g.fillRect((int)x - 3, (int)y - 8, 3, 3);
    }
}
