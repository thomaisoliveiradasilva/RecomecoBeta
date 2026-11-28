package objetos;

import java.awt.Point;
import java.util.List;
import objetos.arvores.ArvoreQuadrada;

/** Regras compartilhadas da carga física de madeira nos depósitos. */
public final class PilhaMadeira {
    private PilhaMadeira() {}

    public static boolean aceita(Objeto carga) {
        return carga != null && !carga.estaDestruido() && !carga.estaQuebrando()
                && (carga instanceof PecaMadeira
                    || (carga instanceof ArvoreQuadrada arvore && arvore.podeCarregar()));
    }

    public static int contarTroncos(List<? extends Objeto> cargas) {
        int total = 0;
        for (Objeto carga : cargas) if (carga instanceof ArvoreQuadrada) total++;
        return total;
    }

    public static Point posicao(List<? extends Objeto> cargas, int indice,
            int porCamada, int espacamento, int inicioX, int largura, int baseY) {
        return organizar(cargas, porCamada, espacamento, inicioX, largura, baseY)[indice];
    }

    // Cada coluna representa a profundidade da carga. A altura real de cada peça
    // ocupa espaço; peças finas não reservam a altura inteira de um tronco.
    public static Point[] organizar(List<? extends Objeto> cargas, int colunas,
            int espacamento, int inicioX, int largura, int baseY) {
        int[] alturas = new int[colunas];
        Point[] posicoes = new Point[cargas.size()];
        int usadas = Math.min(colunas, cargas.size());
        int comprimento = 0;
        for (Objeto carga : cargas) comprimento = Math.max(comprimento, carga.getWidth());
        espacamento = usadas <= 1 ? 0 : Math.min(espacamento, Math.max(0, (largura - comprimento) / (usadas - 1)));
        int x = inicioX + (largura - comprimento - Math.max(0, usadas - 1) * espacamento) / 2;
        for (int i = 0; i < cargas.size(); i++) {
            int coluna = menorColuna(alturas);
            Objeto carga = cargas.get(i);
            alturas[coluna] += carga.getHeight();
            posicoes[i] = new Point(x + coluna * espacamento + (comprimento - carga.getWidth()) / 2,
                    baseY - alturas[coluna]);
        }
        return posicoes;
    }

    private static int menorColuna(int[] alturas) {
        int menor = 0;
        for (int i = 1; i < alturas.length; i++) if (alturas[i] < alturas[menor]) menor = i;
        return menor;
    }

    public static boolean cabe(List<? extends Objeto> cargas, Objeto nova, int colunas, int alturaMaxima) {
        if (!aceita(nova)) return false;
        int[] alturas = new int[colunas];
        for (Objeto carga : cargas) alturas[menorColuna(alturas)] += carga.getHeight();
        for (int altura : alturas) if (altura > alturaMaxima) return false;
        return alturas[menorColuna(alturas)] + nova.getHeight() <= alturaMaxima;
    }

    public static java.util.List<Integer> ordemDesenho(Point[] posicoes) {
        java.util.List<Integer> indices = new java.util.ArrayList<>();
        for (int i = 0; i < posicoes.length; i++) indices.add(i);
        indices.sort((a, b) -> {
            int ordem = Integer.compare(posicoes[b].y, posicoes[a].y);
            return ordem != 0 ? ordem : Integer.compare(posicoes[b].x, posicoes[a].x);
        });
        return indices;
    }
}
