package inventario;

import save.DadosSave;

final class Economia {
    private static final String SALDO = "economia.moedas";
    private static final String PROGRESSO = "missoes.";
    private static final int LIMITE = Integer.MAX_VALUE;

    private static final String TERRENO_FLORESTA = "economia.terrenoFloresta";

    private int saldo;
    private boolean terrenoFloresta;

    synchronized boolean possuiTerrenoFloresta() { return terrenoFloresta; }

    synchronized boolean comprarTerrenoFloresta(int preco) {
        if (terrenoFloresta || saldo < preco) return false;
        debitar(preco);
        terrenoFloresta = true;
        return true;
    }
    private final int[] progresso = new int[Missao.values().length];
    private final boolean[] resgatadas = new boolean[Missao.values().length];
    private long recompensaAte;
    private int ultimaRecompensa;

    static String formatarMoedas(int valor) {
        return valor + (valor == 1 ? " moeda" : " moedas");
    }

    synchronized int saldo() { return saldo; }
    synchronized int progresso(Missao missao) { return progresso[missao.ordinal()]; }

    synchronized void avancar(Missao missao) {
        int indice = missao.ordinal();
        if (progresso[indice] >= missao.meta) return;
        if (++progresso[indice] == missao.meta) audios.Audio.tocarSim();
    }

    synchronized boolean podeResgatar(Missao missao) {
        return progresso(missao) == missao.meta && !resgatadas[missao.ordinal()];
    }

    synchronized boolean temRecompensaPendente() {
        for (Missao missao : Missao.values()) {
            if (podeResgatar(missao)) return true;
        }
        return false;
    }

    synchronized boolean resgatar(Missao missao) {
        if (!podeResgatar(missao)) return false;
        resgatadas[missao.ordinal()] = true;
        creditar(missao.recompensa);
        ultimaRecompensa = missao.recompensa;
        recompensaAte = System.nanoTime() + 2_500_000_000L;
        return true;
    }

    synchronized int recompensaRecente() {
        return System.nanoTime() < recompensaAte ? ultimaRecompensa : 0;
    }

    synchronized void creditar(int valor) {
        saldo = (int) Math.min(LIMITE, (long) saldo + valor);
    }

    synchronized void debitar(int valor) {
        saldo -= valor;
    }

    synchronized void salvar(DadosSave dados) {
        dados.inteiro(SALDO, saldo);
        dados.logico(TERRENO_FLORESTA, terrenoFloresta);
        for (Missao missao : Missao.values()) {
            String chave = PROGRESSO + missao.name();
            dados.inteiro(chave, progresso(missao));
            dados.logico(chave + ".resgatada", resgatadas[missao.ordinal()]);
        }
    }

    static Economia carregar(DadosSave dados) {
        Economia economia = new Economia();
        if (dados.contem(SALDO)) economia.saldo = dados.intervalo(SALDO, 0, LIMITE);
        economia.terrenoFloresta = dados.contem(TERRENO_FLORESTA) && dados.logico(TERRENO_FLORESTA);
        for (Missao missao : Missao.values()) {
            String chave = PROGRESSO + missao.name();
            if (!dados.contem(chave)) continue;
            int indice = missao.ordinal();
            economia.progresso[indice] = dados.intervalo(chave, 0, missao.meta);
            String resgatada = chave + ".resgatada";
            // Nas versões com pagamento automático, uma missão concluída já foi paga.
            economia.resgatadas[indice] = dados.contem(resgatada)
                    ? dados.logico(resgatada) : economia.progresso[indice] == missao.meta;
        }
        return economia;
    }
}
