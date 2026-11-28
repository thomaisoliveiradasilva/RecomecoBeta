import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;

public class HotbarPixelCheck {
    public static void main(String[] args) throws Exception {
        Hotbar barra = new Hotbar();
        barra.setItem(0, new ItemStack(TipoItem.PICARRETA, 1));
        barra.setItem(1, new ItemStack(TipoItem.BARROTE_GRANDE, 999));
        barra.setItem(2, new ItemStack(TipoItem.TABUA, 999));
        barra.setItem(3, new ItemStack(TipoItem.PEDRA, 999));
        for (int escala : new int[] {1, 2, 3, 6}) {
            int largura = 322 * escala;
            int altura = 42 * escala;
            BufferedImage tela = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = tela.createGraphics();
            barra.renderNaTela(g, 0, 0, largura, altura, escala - 0.2);
            g.dispose();
            for (int slot = 0; slot < 4; slot++) {
                BufferedImage icone = barra.getItem(slot).getTipo().getSprite();
                int origemX = slot * 32 + (32 - icone.getWidth()) / 2;
                int origemY = 2 + (24 - icone.getHeight()) / 2;
                // Abaixo desta região, o contador intencionalmente sobrepõe o ícone.
                int linhasLivres = Math.min(Math.min(16, icone.getHeight()), 21 - origemY);
                for (int y = 0; y < linhasLivres; y++) {
                    for (int x = 0; x < icone.getWidth(); x++) {
                        int original = icone.getRGB(x, y);
                        if ((original >>> 24) != 255) continue;
                        for (int dy = 0; dy < escala; dy++) {
                            for (int dx = 0; dx < escala; dx++) {
                                int atual = tela.getRGB((origemX + x) * escala + dx,
                                        (origemY + y) * escala + dy);
                                if (original != atual) throw new AssertionError(
                                        "Pixel do ícone deformado: slot " + slot + ", escala " + escala);
                            }
                        }
                    }
                }
            }
            if (args.length > 0 && escala == 2) ImageIO.write(tela, "png", new File(args[0]));
        }
        System.out.println("OK: ícones originais preservados em 1x, 2x, 3x e 6x, inclusive barrotes e tábuas.");
    }
}
