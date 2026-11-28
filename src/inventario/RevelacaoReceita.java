package inventario;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

final class RevelacaoReceita {
    static final int VIBRACAO_MS = 640;
    static final int QUEBRA_MS = 300;
    private static final int BRILHO_MS = 260;
    static final int TOTAL_REVELACAO_MS = VIBRACAO_MS + QUEBRA_MS + 3 * BRILHO_MS;

    private RevelacaoReceita() {}

    static boolean vibrando(long fase) {
        return fase >= 0 && fase < VIBRACAO_MS;
    }

    static boolean brilhando(long fase) {
        long brilho = fase - VIBRACAO_MS - QUEBRA_MS;
        return brilho >= 0 && fase < TOTAL_REVELACAO_MS && brilho % BRILHO_MS < BRILHO_MS / 2;
    }

    static void desenhar(Graphics g, Rectangle area, int indice, BufferedImage icone,
            BufferedImage silhueta, boolean aprendida, long fase) {
        boolean receitaEstudo = silhueta != null;
        boolean vibrando = receitaEstudo && vibrando(fase);
        boolean bloqueada = receitaEstudo && (!aprendida || vibrando);
        int dx = vibrando ? (fase / 45 % 2 == 0 ? -1 : 1) : 0;
        g.drawImage(bloqueada ? silhueta : icone, area.x + 5 + dx, area.y + 5, 16, 16, null);
        int cadeadoX = area.x + area.width - 12;
        int cadeadoY = area.y + area.height - 12;
        if (bloqueada) {
            int salto = vibrando ? saltoCadeado(fase, indice) : 0;
            g.drawImage(ConstructionGrid.CADEADO, cadeadoX - dx, cadeadoY - salto, 12, 12, null);
        } else if (receitaEstudo && fase >= VIBRACAO_MS) {
            long tempo = fase - VIBRACAO_MS;
            if (tempo < QUEBRA_MS) {
                int distancia = 1 + (int) (tempo / 40);
                int centroX = cadeadoX + 6, centroY = cadeadoY + 6 - saltoCadeado(VIBRACAO_MS, indice);
                g.setColor(new Color(255, 213, 96, (int) (255 * (QUEBRA_MS - tempo) / QUEBRA_MS)));
                for (int i = 0; i < 6; i++) {
                    double angulo = i * Math.PI / 3;
                    int x = centroX + (int) Math.round(Math.cos(angulo) * distancia);
                    int y = centroY + (int) Math.round(Math.sin(angulo) * distancia);
                    g.fillRect(x, y, 2, 2);
                }
            } else if (brilhando(fase)) {
                g.setColor(new Color(255, 232, 123, 125));
                g.fillRect(area.x + 2, area.y + 2, area.width - 4, area.height - 4);
                graficos.SeletorAnimado.desenhar(g, area, new Color(0xffee9b));
            }
        }
    }

    static int saltoCadeado(long fase, int indice) {
        return (int) Math.round(6 * Math.abs(Math.sin((fase + indice * 44) * Math.PI / 220)));
    }
}
