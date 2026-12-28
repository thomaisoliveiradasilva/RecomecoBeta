package main;

/** Calcula a apresentação em pixels físicos, inclusive em monitores com DPI alto. */
public record PixelViewport(int x, int y, int largura, int altura) {
    public static PixelViewport calcular(int telaLargura, int telaAltura,
            int baseLargura, int baseAltura) {
        if (telaLargura <= 0 || telaAltura <= 0 || baseLargura <= 0 || baseAltura <= 0) {
            throw new IllegalArgumentException("As dimensões devem ser positivas");
        }

        // O quadro completo ocupa a superfície física, inclusive em escalas fracionárias.
        return new PixelViewport(0, 0, telaLargura, telaAltura);
    }
}