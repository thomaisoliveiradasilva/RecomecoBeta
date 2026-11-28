import main.PixelViewport;

public class PixelViewportCheck {
    public static void main(String[] args) {
        conferir(1280, 720, 0, 0, 1280, 720);
        conferir(1449, 900, 84, 90, 1280, 720);
        conferir(3840, 2160, 0, 0, 3840, 2160);
        conferir(640, 360, 0, 0, 640, 360);
        conferir(1920, 1080, 0, 0, 1920, 1080);
        conferir(2560, 1440, 0, 0, 2560, 1440);
        // Uma altura menor que 720 não admite 2x sem deformar ou cortar a arte.
        conferir(1280, 719, 320, 179, 640, 360);

        for (int largura = 640; largura <= 8000; largura += 113) {
            for (int altura = 360; altura <= 4500; altura += 97) {
                PixelViewport area = PixelViewport.calcular(largura, altura, 640, 360);
                exigir(area.x() >= 0 && area.y() >= 0, "Origem fora da tela");
                exigir(area.x() + area.largura() <= largura, "Corte horizontal");
                exigir(area.y() + area.altura() <= altura, "Corte vertical");
                exigir(Math.abs(2 * area.x() + area.largura() - largura) <= 1,
                        "Centralização horizontal");
                exigir(Math.abs(2 * area.y() + area.altura() - altura) <= 1,
                        "Centralização vertical");
                int escala = Math.min(largura / 640, altura / 360);
                exigir(area.largura() == 640 * escala && area.altura() == 360 * escala,
                        "Ampliação não inteira");
            }
        }

        // Em 4K a 150% no Windows, 2560 x 1440 unidades equivalem a 3840 x 2160 pixels.
        PixelViewport dpi = PixelViewport.calcular(
                (int) (2560 * 1.5), (int) (1440 * 1.5), 640, 360);
        exigir(dpi.largura() == 3840 && dpi.altura() == 2160, "DPI de 150%");
        System.out.println("OK: referência 640x360, ampliação inteira, proporção, DPI e ausência de cortes.");
    }

    private static void conferir(int largura, int altura, int x, int y, int w, int h) {
        exigir(PixelViewport.calcular(largura, altura, 640, 360)
                .equals(new PixelViewport(x, y, w, h)), "Viewport " + largura + "x" + altura);
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
