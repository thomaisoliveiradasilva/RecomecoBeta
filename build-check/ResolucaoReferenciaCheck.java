import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;

/** Prancha dos assets reais; não inicializa o jogo, o áudio ou o save. */
public class ResolucaoReferenciaCheck {
    public static void main(String[] args) throws Exception {
        BufferedImage base = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = base.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(new Color(24, 28, 34));
        g.fillRect(0, 0, 640, 360);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        g.setColor(Color.WHITE);
        g.drawString("REFERENCIA 640 x 360 | ASSETS SEM INTERPOLACAO", 16, 22);
        Spritsheet folha = new Spritsheet("/res/Spritesheetudo1.0.png");
        BufferedImage heroi = folha.getSprite(0, 0, 16, 32);
        for (int escala = 1; escala <= 4; escala++) {
            int x = 40 + (escala - 1) * 150;
            g.drawImage(heroi, x, 170 - 32 * escala, 16 * escala, 32 * escala, null);
            g.drawString(escala + "x" + (escala == 2 ? " (jogo)" : ""), x, 191);
        }
        Hotbar barra = new Hotbar();
        TipoItem[] itens = {TipoItem.PICARRETA, TipoItem.MADEIRA, TipoItem.MADEIRA_FINA,
                TipoItem.PEDRA, TipoItem.BARROTE_GRANDE, TipoItem.TABUA};
        for (int i = 0; i < itens.length; i++) {
            barra.setItem(i, new ItemStack(itens[i], i == 0 ? 1 : 999));
        }
        barra.renderNaTela(g, 0, 210, 640, 56, 1);
        g.drawString("HOTBAR: recortes originais + numeros em pixels", 16, 292);
        BufferedImage areia = folha.getSprite(32, 192, 16, 32);
        for (int x = 0; x < 640; x += 32) g.drawImage(areia, x, 304, 32, 64, null);
        g.dispose();

        BufferedImage ampliada = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D a = ampliada.createGraphics();
        a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        a.drawImage(base, 0, 0, 1280, 720, null);
        a.dispose();
        for (int y = 0; y < 360; y++) {
            for (int x = 0; x < 640; x++) {
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        if (base.getRGB(x, y) != ampliada.getRGB(2 * x + dx, 2 * y + dy)) {
                            throw new AssertionError("Pixel deformado na ampliação 2x");
                        }
                    }
                }
            }
        }
        if (args.length > 0) {
            ImageIO.write(base, "png", new File(args[0], "resolucao-referencia-640x360.png"));
            ImageIO.write(ampliada, "png", new File(args[0], "resolucao-referencia-1280x720.png"));
        }
        System.out.println("OK: assets reais, 230400 pixels ampliados exatamente em blocos 2x2.");
    }
}
