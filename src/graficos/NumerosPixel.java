package graficos;

import java.awt.Color;
import java.awt.Graphics;

/** Dígitos de 5 x 7 pixels, sem fontes do sistema nem suavização. */
public final class NumerosPixel {
    public static final int ESCALA_QUANTIDADE = 1;
    public static final int ALTURA = 7;
    private static final int LARGURA = 5;
    private static final String[] DIGITOS = {
        "01110100011001110101110011000101110",
        "00100011000010000100001000010001110",
        "01110100010000100010001000100011111",
        "11110000010000101110000010000111110",
        "00010001100101010010111110001000010",
        "11111100001000011110000010000111110",
        "01110100001000011110100011000101110",
        "11111000010001000100010000100001000",
        "01110100011000101110100011000101110",
        "01110100011000101111000010000101110"
    };

    private NumerosPixel() {}

    public static int largura(String numero, int escala) {
        if (escala < 1) throw new IllegalArgumentException("Escala deve ser positiva");
        return numero.isEmpty() ? 0 : (numero.length() * (LARGURA + 1) - 1) * escala;
    }

    public static void desenharQuantidade(Graphics g, int quantidade, int direita, int base) {
        desenharDireita(g, Integer.toString(quantidade), direita,
                base - ALTURA + 1, ESCALA_QUANTIDADE);
    }

    // Mantém as palavras na fonte atual e padroniza somente os números/símbolos.
    public static void desenharTexto(Graphics g, String texto, int x, int base) {
        percorrerTexto(g, texto, x, base, true);
    }

    public static int larguraTexto(Graphics g, String texto) {
        return percorrerTexto(g, texto, 0, 0, false);
    }

    private static int percorrerTexto(Graphics g, String texto, int x, int base, boolean pintar) {
        int inicio = x;
        for (int i = 0; i < texto.length();) {
            boolean pixel = glifo(texto.charAt(i)) != null;
            int fim = i + 1;
            while (fim < texto.length() && (glifo(texto.charAt(fim)) != null) == pixel) fim++;
            String trecho = texto.substring(i, fim);
            if (pixel) {
                if (pintar) desenhar(g, trecho, x, base - ALTURA + 1, 1);
                x += largura(trecho, 1);
            } else {
                if (pintar) g.drawString(trecho, x, base);
                x += g.getFontMetrics().stringWidth(trecho);
            }
            i = fim;
        }
        return x - inicio;
    }

    private static String glifo(char caractere) {
        if (caractere >= '0' && caractere <= '9') return DIGITOS[caractere - '0'];
        return switch (caractere) {
            case '/' -> "00001000010001000100010001000010000";
            case '+' -> "00000001000010011111001000010000000";
            default -> null;
        };
    }

    public static void desenharDireita(Graphics g, String numero, int direita, int y, int escala) {
        desenharDireita(g, numero, direita, y, escala, Color.WHITE);
    }

    public static void desenharDireita(Graphics g, String numero, int direita, int y, int escala, Color cor) {
        int x = direita - largura(numero, escala);
        Graphics desenho = g.create();
        try {
            // Sombra em um passe separado para não cobrir os dígitos vizinhos.
            desenho.setColor(Color.BLACK);
            desenhar(desenho, numero, x + 1, y + 1, escala);
            desenho.setColor(cor);
            desenhar(desenho, numero, x, y, escala);
        } finally {
            desenho.dispose();
        }
    }

    private static void desenhar(Graphics g, String numero, int x, int y, int escala) {
        for (int i = 0; i < numero.length(); i++) {
            String desenho = glifo(numero.charAt(i));
            if (desenho == null) throw new IllegalArgumentException("Caractere numérico inválido");
            for (int pixel = 0; pixel < LARGURA * ALTURA; pixel++) {
                if (desenho.charAt(pixel) == '1') {
                    g.fillRect(x + (i * (LARGURA + 1) + pixel % LARGURA) * escala,
                            y + (pixel / LARGURA) * escala, escala, escala);
                }
            }
        }
    }
}
