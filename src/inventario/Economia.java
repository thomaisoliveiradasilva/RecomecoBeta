package inventario;

import save.DadosSave;

final class Economia {
    private static final String SALDO = "economia.moedas";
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
    static String formatarMoedas(int valor) {
        return valor + (valor == 1 ? " moeda" : " moedas");
    }

    synchronized int saldo() { return saldo; }
    synchronized void creditar(int valor) {
        saldo = (int) Math.min(LIMITE, (long) saldo + valor);
    }

    synchronized void debitar(int valor) {
        saldo -= valor;
    }

    synchronized void salvar(DadosSave dados) {
        dados.inteiro(SALDO, saldo);
        dados.logico(TERRENO_FLORESTA, terrenoFloresta);
    }

    static Economia carregar(DadosSave dados) {
        Economia economia = new Economia();
        if (dados.contem(SALDO)) economia.saldo = dados.intervalo(SALDO, 0, LIMITE);
        economia.terrenoFloresta = dados.contem(TERRENO_FLORESTA) && dados.logico(TERRENO_FLORESTA);
        return economia;
    }
}
