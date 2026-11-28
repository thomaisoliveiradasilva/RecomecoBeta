import java.awt.BufferCapabilities;
import java.awt.Graphics;
import java.awt.ImageCapabilities;
import java.awt.image.BufferedImage;
import java.awt.image.BufferStrategy;
import engine.ApresentadorQuadro;

public class ApresentadorQuadroCheck {
    private static final class BufferTeste extends BufferStrategy {
        final BufferedImage imagem = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        boolean perdido;
        boolean restaurado;
        boolean indisponivel;
        int desenhos;
        int exibicoes;
        public BufferCapabilities getCapabilities() {
            return new BufferCapabilities(new ImageCapabilities(false), new ImageCapabilities(false), null);
        }
        public Graphics getDrawGraphics() {
            if (indisponivel) throw new IllegalStateException("Janela recriada");
            desenhos++;
            return imagem.createGraphics();
        }
        public boolean contentsLost() { return perdido; }
        public boolean contentsRestored() { return restaurado; }
        public void show() { exibicoes++; }
    }

    public static void main(String[] args) {
        ApresentadorQuadro apresentador = new ApresentadorQuadro(3);
        BufferTeste normal = new BufferTeste();
        exigir(apresentador.apresentar(normal, () -> true, g -> g.fillRect(0, 0, 4, 4)), "Não apresentou");
        exigir(normal.desenhos == 1 && normal.exibicoes == 1, "Repetiu quadro válido");
        BufferTeste perdido = new BufferTeste();
        perdido.perdido = true;
        exigir(!apresentador.apresentar(perdido, () -> true, g -> {}), "Perda ignorada");
        exigir(perdido.desenhos == 3, "Recuperação não limitada");
        BufferTeste restaurado = new BufferTeste();
        restaurado.restaurado = true;
        apresentador.apresentar(restaurado, () -> true, g -> {});
        exigir(restaurado.desenhos == 3 && restaurado.exibicoes == 0, "Restauração sem limite");
        BufferTeste fechado = new BufferTeste();
        apresentador.apresentar(fechado, () -> false, g -> {});
        exigir(fechado.desenhos == 0, "Desenhou janela fechada");
        fechado.indisponivel = true;
        exigir(!apresentador.apresentar(fechado, () -> true, g -> {}), "Falhou ao recriar janela");
        System.out.println("OK: buffers normais, perdidos, restaurados e janela recriada sem laço infinito.");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
