import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import main.Game;
import world.Scene;

public class SpritePixelCheck {
    public static void main(String[] args) throws Exception {
        Field campo = Scene.class.getDeclaredField("ZOOM_CENARIO");
        campo.setAccessible(true);
        double zoom = campo.getDouble(null);
        double pixel = zoom * Game.WORLD_SCALE;
        exigir(pixel >= 1 && pixel == Math.rint(pixel), "Zoom deforma os pixels do sprite");

        BufferedImage sprite = new BufferedImage(16, 32, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 16; x++) {
                sprite.setRGB(x, y, 0xff000000 | (y * 16 + x + 1));
            }
        }

        // Verifica as diferentes fases da câmera, inclusive ao espelhar o herói.
        for (int camera = 0; camera < 4; camera++) {
            for (boolean espelhado : new boolean[] {false, true}) {
                BufferedImage quadro = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = quadro.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.scale(zoom, zoom);
                g.translate(-camera, 0);
                int largura = (int) (16 * Game.WORLD_SCALE);
                int altura = (int) (32 * Game.WORLD_SCALE);
                g.drawImage(sprite, espelhado ? 60 + largura : 60, 20,
                        espelhado ? -largura : largura, altura, null);
                g.dispose();

                Map<Integer, Integer> contagem = new HashMap<>();
                for (int y = 0; y < 100; y++) {
                    for (int x = 0; x < 100; x++) {
                        int cor = quadro.getRGB(x, y);
                        if (cor != 0xff000000) contagem.merge(cor, 1, Integer::sum);
                    }
                }
                exigir(contagem.size() == 16 * 32, "Pixel perdido ou cor interpolada");
                for (int quantidade : contagem.values()) {
                    exigir(quantidade == (int) (pixel * pixel), "Espessura irregular");
                }
            }
        }
        System.out.println("OK: todos os pixels preservados, sem interpolação, inclusive em movimento e espelhados.");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
