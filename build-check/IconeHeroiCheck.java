package main;
import graficos.Spritsheet;

public class IconeHeroiCheck {
    public static void main(String[] args) {
        var icones = Game.iconesDaJanela();
        var atlas = new Spritsheet("/res/Spritesheetudo1.0.png").spritsheet;
        for (int i = 0; i < icones.size(); i++) {
            var imagem = icones.get(i);
            int escala = i + 1;
            if (imagem.getWidth() != 16 * escala || imagem.getHeight() != 16 * escala)
                throw new AssertionError("Tamanho do ícone");
            for (int y = 0; y < imagem.getHeight(); y++) for (int x = 0; x < imagem.getWidth(); x++) {
                int u = x / escala - 2;
                int v = y / escala - 1;
                int pixel = u >= 0 && u < 11 && v >= 0 && v < 13 ? atlas.getRGB(u + 3, v + 2) : 0;
                if (pixel >>> 24 == 0) pixel = 0;
                if ((imagem.getRGB(x, y) >>> 24 == 0 ? 0 : imagem.getRGB(x, y)) != pixel) throw new AssertionError(x + "," + y + " escala=" + escala + " real=" + Integer.toHexString(imagem.getRGB(x,y)) + " esperado=" + Integer.toHexString(pixel));
            }
        }
        System.out.println("OK: quatro tamanhos, cabeça original e fundo transparente.");
    }
}


