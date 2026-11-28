package engine;

/** Acompanha um alvo com precisão fracionária e apresenta somente pixels inteiros. */
public final class PixelCamera {
    private double posicao;
    private boolean iniciada;

    public int seguirJogador(int jogadorX, int ancoraNaTela, int limite) {
        // Mesma posição inteira usada pelo sprite: sem atraso, deriva após parar
        // ou arredondamentos diferentes quando o jogador inverte a direção.
        return atualizar(jogadorX - ancoraNaTela, limite, 0, true);
    }

    public int atualizar(double alvo, int limite, double segundos, boolean reposicionar) {
        limite = Math.max(0, limite);
        alvo = Math.max(0, Math.min(alvo, limite));
        if (!iniciada || reposicionar) {
            posicao = alvo;
            iniciada = true;
        } else {
            // Resposta independente da frequência de renderização, sem ultrapassar o alvo.
            double fator = -Math.expm1(-12.0 * Math.max(0, Math.min(segundos, 0.1)));
            posicao += (alvo - posicao) * fator;
            if (Math.abs(alvo - posicao) < 0.01) posicao = alvo;
        }
        posicao = Math.max(0, Math.min(posicao, limite));
        return (int) Math.round(posicao);
    }
}
