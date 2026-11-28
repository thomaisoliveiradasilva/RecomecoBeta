package engine;

import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.image.BufferStrategy;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Apresenta um quadro sem permitir recuperação infinita de uma superfície perdida. */
public final class ApresentadorQuadro {
    private final int maximoTentativas;

    public ApresentadorQuadro(int maximoTentativas) {
        if (maximoTentativas <= 0) throw new IllegalArgumentException("Limite deve ser positivo");
        this.maximoTentativas = maximoTentativas;
    }

    public boolean apresentar(BufferStrategy buffer, BooleanSupplier disponivel,
            Consumer<Graphics2D> desenhar) {
        try {
            for (int tentativa = 0; tentativa < maximoTentativas; tentativa++) {
                if (!disponivel.getAsBoolean()) return false;
                Graphics2D tela = (Graphics2D) buffer.getDrawGraphics();
                try {
                    desenhar.accept(tela);
                } finally {
                    tela.dispose();
                }
                if (buffer.contentsRestored()) continue;
                if (!disponivel.getAsBoolean()) return false;
                buffer.show();
                Toolkit.getDefaultToolkit().sync();
                if (!buffer.contentsLost()) return true;
            }
        } catch (IllegalStateException janelaRecriada) {
            // F11 ou troca de monitor: o próximo quadro recupera a superfície.
        }
        return false;
    }
}
