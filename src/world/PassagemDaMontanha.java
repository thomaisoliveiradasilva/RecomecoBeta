package world;

import java.awt.Polygon;
import java.awt.Rectangle;

final class PassagemDaMontanha {
    static final int SAIDA_VALE_X = 302;
    static final int SAIDA_VALE_Y = 174;
    static final int SAIDA_MONTANHAS_X = 305;
    static final int SAIDA_MONTANHAS_Y = 134;

    // Coordenadas da arte original, antes do recorte usado pelo mapa a pé.
    private static final Polygon MONTANHAS = new Polygon(
            new int[]{246, 272, 316, 335, 356, 375, 405, 413, 405, 396, 387, 380, 370, 357, 348,
                    342, 330, 324, 313, 304, 292, 280, 267, 256, 246},
            new int[]{109, 99, 81, 72, 85, 83, 104, 126, 142, 143, 140, 139, 144, 145, 135,
                    133, 141, 146, 141, 139, 140, 137, 132, 134, 131}, 25);
    private static final Polygon CONIFERAS_OESTE = new Polygon(
            new int[]{241, 252, 276, 292, 335, 334, 326, 318, 301, 294, 276, 259, 242},
            new int[]{124, 105, 101, 108, 132, 151, 151, 156, 158, 159, 152, 147, 140}, 13);
    private static final Polygon CONIFERAS_LESTE = new Polygon(
            new int[]{344, 353, 369, 390, 397, 406, 406, 397, 386, 379, 365, 360, 351, 345},
            new int[]{139, 128, 133, 133, 114, 118, 151, 158, 160, 165, 167, 158, 153, 146}, 14);

    static boolean nasMontanhas(Rectangle pes, int margem) {
        return MONTANHAS.contains(pes.getCenterX() + margem, pes.getCenterY() + margem);
    }

    static boolean tocouConiferas(Rectangle pes, int margem) {
        int x = pes.x + margem;
        int y = pes.y + margem;
        return CONIFERAS_OESTE.intersects(x, y, pes.width, pes.height)
                || CONIFERAS_LESTE.intersects(x, y, pes.width, pes.height);
    }

    private PassagemDaMontanha() {}
}
