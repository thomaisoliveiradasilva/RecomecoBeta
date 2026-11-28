package engine;

public final class EscalaPixel {
    private EscalaPixel() {}

    public static double zoomCompativel(double desejado, double escalaMundo, int escalaTela) {
        if (!Double.isFinite(desejado) || desejado <= 0
                || !Double.isFinite(escalaMundo) || escalaMundo <= 0 || escalaTela < 1) {
            throw new IllegalArgumentException("Escalas devem ser positivas e finitas");
        }
        int pixelsOriginais = Math.max(1,
                (int) Math.round(desejado * escalaMundo * escalaTela));
        return pixelsOriginais / (escalaMundo * escalaTela);
    }

    public static double alinhar(double coordenada, double pixelsPorUnidade) {
        return Math.round(coordenada * pixelsPorUnidade) / pixelsPorUnidade;
    }
}

