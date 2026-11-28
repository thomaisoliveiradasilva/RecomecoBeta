import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import graficos.NumerosPixel;

public class NumerosPixelCheck {
    public static void main(String[] args) {
        for (int quantidade = 0; quantidade <= 999; quantidade++) {
            String texto = Integer.toString(quantidade);
            int escala = NumerosPixel.ESCALA_QUANTIDADE;
            exigir(escala == 1 && NumerosPixel.ALTURA == 7, "Padrão 5x7 alterado");
            exigir(NumerosPixel.largura(texto, escala) <= 17, "Número não cabe no slot");
            BufferedImage slot = new BufferedImage(32, 34, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = slot.createGraphics();
            g.setColor(Color.RED);
            NumerosPixel.desenharQuantidade(g, quantidade, 29, 30);
            exigir(g.getColor().equals(Color.RED), "Alterou o estado do desenho seguinte");
            g.dispose();
            boolean branco = false;
            boolean sombra = false;
            for (int y = 0; y < 34; y++) {
                for (int x = 0; x < 32; x++) {
                    int cor = slot.getRGB(x, y);
                    exigir(cor == 0 || cor == 0xffffffff || cor == 0xff000000,
                            "Fonte borrada ou cor interpolada");
                    if (cor != 0) exigir(x >= 0 && x <= 29 && y >= 24 && y <= 31,
                            "Número ultrapassou a área interna do slot");
                    branco |= cor == 0xffffffff;
                    sombra |= cor == 0xff000000;
                }
            }
            exigir(branco && sombra, "Dígito ou sombra ausente");
        }
        BufferedImage texto = new BufferedImage(180, 30, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = texto.createGraphics();
        g.setColor(Color.RED);
        NumerosPixel.desenharTexto(g, "Qtd: 999/500 +10", 0, 15);
        exigir(NumerosPixel.larguraTexto(g, "999/500") == NumerosPixel.largura("999/500", 1),
                "Medição e desenho dos números diferem");
        exigir(g.getColor().equals(Color.RED), "Texto misto alterou a cor das descrições");
        g.dispose();
        System.out.println("OK: padrão 5x7, quantidades 0 a 999 e números em descrições, sem cortes nem interpolação.");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
