package objetos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.concurrent.ThreadLocalRandom;

// Particulas independentes do objeto, inclusive depois do golpe que o destroi.
public final class EfeitoImpacto {
    private static final Color[] PEDRA = {
        new Color(110, 115, 122), new Color(167, 173, 180), new Color(211, 214, 218)
    };
    private static final Color[] MADEIRA = {
        new Color(117, 75, 40), new Color(177, 122, 65), new Color(222, 177, 108)
    };
    private static final Color[] BAMBU = {
        new Color(77, 112, 44), new Color(136, 163, 71), new Color(205, 193, 113)
    };
    private final double[] x = new double[9], y = new double[9];
    private final double[] vx = new double[9], vy = new double[9];
    private final int[] tamanho = new int[9];
    private final Color[] cores;
    private final int chao;
    private int idade;

    public EfeitoImpacto(Objeto alvo, int centroJogador) {
        this(alvo, centroJogador, null);
    }

    public EfeitoImpacto(
            Objeto alvo,
            int centroJogador,
            java.awt.Point contato) {

        Rectangle corpo = alvo.getHitbox();
        // TOCOS TAMBEM SOLTAM LASCAS MARRONS NOS IMPACTOS.
        cores = alvo instanceof Bambu ? BAMBU : alvo instanceof Caixa || alvo instanceof objetos.arvores.ArvoreQuadrada
                || alvo instanceof objetos.arvores.Toco ? MADEIRA : PEDRA;
        chao = corpo.y + corpo.height;
        int lado = centroJogador < corpo.getCenterX() ? -1 : 1;
        double origemX = lado < 0 ? corpo.x + 3 : corpo.x + corpo.width - 3;
        double origemY = chao - Math.min(22, corpo.height / 2);
        
        if (contato != null) {
            origemX = contato.x;
            origemY = contato.y;
        }
        
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < x.length; i++) {
            x[i] = origemX + random.nextDouble(-3, 3);
            y[i] = origemY + random.nextDouble(-4, 4);
            vx[i] = random.nextDouble(-1.8, 1.8) + lado * 0.7;
            vy[i] = random.nextDouble(-3.8, -1.7);
            tamanho[i] = random.nextInt(2, 5);
        }
    }

    public void tick() {
        idade++;
        for (int i = 0; i < x.length; i++) {
            x[i] += vx[i];
            y[i] += vy[i];
            vy[i] += 0.19;
            if (y[i] + tamanho[i] >= chao) {
                y[i] = chao - tamanho[i];
                vy[i] = -Math.abs(vy[i]) * 0.25;
                vx[i] *= 0.7;
            }
        }
    }

    public boolean terminou() { return idade >= 28; }

    public void render(Graphics g) {
        if (terminou()) return;
        for (int i = 0; i < x.length; i++) {
            int lado = idade > 20 ? Math.max(1, tamanho[i] - (idade - 20) / 3) : tamanho[i];
            g.setColor(cores[i % cores.length]);
            g.fillRect((int) Math.round(x[i]), (int) Math.round(y[i]), lado, lado);
        }
    }
}
