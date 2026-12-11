package world;

import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

final class RespingosAgua {
    private static final Color AGUA = new Color(0x68c1df);
    private static final Color ESPUMA = new Color(0xcff6f3);
    private final List<Gota> gotas = new ArrayList<>();

    private static final class Gota {
        double x, y, vy;
        final double vx;
        final int superficie;
        final int tamanho;
        final Color cor;

        Gota(double x, int superficie, double vx, double vy, int tamanho, Color cor) {
            this.x = x;
            this.y = superficie - 1;
            this.superficie = superficie;
            this.vx = vx;
            this.vy = vy;
            this.tamanho = tamanho;
            this.cor = cor;
        }

        boolean evaporou() {
            x += vx;
            y += vy;
            vy += 0.28;
            return y >= superficie;
        }
    }

    void criar(double centro, int superficie, boolean entrada) {
        var sorteio = ThreadLocalRandom.current();
        int total = entrada ? 16 : 6;
        for (int i = 0; i < total; i++) {
            int lado = i % 2 == 0 ? 1 : -1;
            double vx = sorteio.nextDouble(0.4, entrada ? 3.0 : 1.6) * lado;
            double vy = -sorteio.nextDouble(1.2, entrada ? 5.0 : 2.8);
            int tamanho = entrada && i % 3 == 0 ? 3 : 2;
            gotas.add(new Gota(centro + lado * sorteio.nextInt(2, 11), superficie, vx, vy,
                    tamanho, i % 3 == 0 ? ESPUMA : AGUA));
        }
    }

    void tick() { gotas.removeIf(Gota::evaporou); }

    void render(Graphics g) {
        for (Gota gota : gotas) {
            g.setColor(gota.cor);
            g.fillRect((int) Math.round(gota.x), (int) Math.round(gota.y), gota.tamanho, gota.tamanho);
        }
    }
}
