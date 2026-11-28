package main;

/** Calcula a apresentação em pixels físicos, inclusive em monitores com DPI alto. */
public record PixelViewport(int x, int y, int largura, int altura) {
    public static PixelViewport calcular(int telaLargura, int telaAltura,
            int baseLargura, int baseAltura) {
        if (telaLargura <= 0 || telaAltura <= 0 || baseLargura <= 0 || baseAltura <= 0) {
            throw new IllegalArgumentException("As dimensões devem ser positivas");
        }

        // Referência pixel-perfect: todos os pixels lógicos têm a mesma área física.
        // Superfícies menores que a base recortam o quadro, sem reduzir a arte.
        int escala = Math.max(1, Math.min(telaLargura / baseLargura, telaAltura / baseAltura));
        int largura = baseLargura * escala;
        int altura = baseAltura * escala;

        return new PixelViewport((telaLargura - largura) / 2,
                (telaAltura - altura) / 2, largura, altura);
    }
}
