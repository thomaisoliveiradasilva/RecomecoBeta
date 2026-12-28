import graficos.*;
import items.TipoItem;
import java.awt.image.BufferedImage;

public class SaidaFornalhaCheck {
    public static void main(String[] args) {
        var atlas = new Spritsheet("/res/Maquinas/fornalhaDePedra-anin.png");
        var frame = atlas.getSprite(0, 0, 112, 71);
        var boca = EfeitosFornalha.getAreaBoca(frame);
        if (boca.isEmpty()) throw new AssertionError("Sem boca no sprite");
        var efeitos = new EfeitosFornalha();
        efeitos.produzir(TipoItem.BRONZE, frame);
        for (int i = 0; i < 10; i++) efeitos.tick(false);
        var imagem = new BufferedImage(280, 280, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        efeitos.render(g, 80, 80, false, null);
        g.dispose();
        int min = 280, max = 0;
        for (int y = 0; y < 280; y++) for (int x = 0; x < 280; x++) {
            if (imagem.getRGB(x,y) >>> 24 == 0) continue;
            min = Math.min(min, y);
            max = Math.max(max, y);
        }
        int centroBoca = 80 + 2 * ((int) Math.round(boca.getCenterY()) - 16);
        if (min >= centroBoca || max < centroBoca - 10 || min < centroBoca - 30 || max > centroBoca + 20)
            throw new AssertionError("Aviso fora da altura da boca");
        for (int i = 10; i < 45; i++) efeitos.tick(false);
        var tarde = new BufferedImage(280, 280, BufferedImage.TYPE_INT_ARGB);
        var desenho = tarde.createGraphics();
        efeitos.render(desenho, 80, 80, false, null);
        desenho.dispose();
        int baseTardia = -1;
        for (int y = 0; y < 280; y++) for (int x = 0; x < 280; x++)
            if (tarde.getRGB(x, y) >>> 24 != 0) baseTardia = Math.max(baseTardia, y);
        if (baseTardia < 0 || max - baseTardia < 28)
            throw new AssertionError("Subida ainda curta");
        System.out.println("OK: produto nasce na boca da fornalha, inclusive quando ela apaga após o último lingote.");
    }
}

