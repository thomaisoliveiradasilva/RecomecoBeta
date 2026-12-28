package graficos;

import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.imageio.ImageIO;

public class Spritsheet {

    public BufferedImage spritsheet;

    public Spritsheet(String path){
        try {
            spritsheet = ImageIO.read(getClass().getResource(path));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // As coordenadas dos painéis começam abaixo da margem superior das abas.
    public static final int ORIGEM_INVENTARIO = 16;

    public static BufferedImage conteudoInventario(BufferedImage folha) {
        return folha.getSubimage(0, ORIGEM_INVENTARIO, folha.getWidth(), folha.getHeight() - ORIGEM_INVENTARIO);
    }

    public static Spritsheet inventario() {
        Spritsheet folha = new Spritsheet("/res/menus/inventario.png");
        folha.spritsheet = conteudoInventario(folha.spritsheet);
        return folha;
    }

    public BufferedImage getSprite(int x, int y, int width, int height) {
        return spritsheet.getSubimage(x, y, width, height);
    }

}
