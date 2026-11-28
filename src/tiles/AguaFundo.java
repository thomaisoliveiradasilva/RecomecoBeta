package tiles;

import java.awt.image.BufferedImage;

/** Continua somente a cor translúcida da água, sem repetir a espuma da margem. */
public final class AguaFundo extends Mar {
    public AguaFundo(int x, int y, BufferedImage margemAgua) {
        super(x, y, margemAgua.getSubimage(0, margemAgua.getHeight() - 1,
                margemAgua.getWidth(), 1));
    }

}
