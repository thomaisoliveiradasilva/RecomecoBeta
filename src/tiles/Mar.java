package tiles;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import main.Game;

public class Mar extends Rio {
    private static final int TICKS_POR_PIXEL = 3;

    public Mar(int x, int y, BufferedImage sprite) {
        super(x, y, sprite);
    }

    @Override
    public void render(Graphics g) {
        int largura = (int) (sprite.getWidth() * Game.WORLD_SCALE);
        int altura = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);
        if (!g.hitClip(x, y, largura, altura)) return;
        int deslocamento = (int) (Game.getPassosMundo() / TICKS_POR_PIXEL % largura);

        // A textura se repete enquanto o tile permanece no lugar.
        Graphics faixa = g.create(x, y, largura, altura);
        try {
            faixa.drawImage(sprite, deslocamento, 0, largura, altura, null);
            if (deslocamento != 0)
                faixa.drawImage(sprite, deslocamento - largura, 0, largura, altura, null);
        } finally {
            faixa.dispose();
        }
    }
}
