package graficos;

import java.awt.Graphics;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** Entrada lateral curta, independente do tick do mundo pausado e sem esticar pixels. */
public final class EntradaMenu {
    private static final long DURACAO_NANOS = 220_000_000L;
    private static final int DISTANCIA = 24;
    private final LongSupplier relogio;
    private Object chaveAtual;
    private long inicio;
    private volatile int deslocamentoDesenhado;

    public EntradaMenu() { this(System::nanoTime); }
    public EntradaMenu(LongSupplier relogio) { this.relogio = Objects.requireNonNull(relogio); }

    public synchronized void reiniciar() {
        chaveAtual = null;
        deslocamentoDesenhado = 0;
    }

    public synchronized int atualizar(Object chave) {
        Objects.requireNonNull(chave);
        long agora = relogio.getAsLong();
        if (!chave.equals(chaveAtual)) {
            chaveAtual = chave;
            inicio = agora;
        }
        double progresso = Math.max(0, Math.min(1, (agora - inicio) / (double) DURACAO_NANOS));
        double restante = 1 - progresso;
        deslocamentoDesenhado = (int) Math.round(DISTANCIA * restante * restante * restante);
        return deslocamentoDesenhado;
    }

    // Usa a posição do último quadro exibido, mantendo os cliques sobre os botões visíveis.
    public int getDeslocamentoDesenhado() { return deslocamentoDesenhado; }

    public void desenhar(Graphics g, Object chave, Consumer<Graphics> conteudo) {
        Graphics desenho = g.create();
        try {
            desenho.translate(atualizar(chave), 0);
            conteudo.accept(desenho);
        } finally { desenho.dispose(); }
    }
}
