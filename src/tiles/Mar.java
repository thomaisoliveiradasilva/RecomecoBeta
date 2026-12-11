package tiles;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.image.BufferedImage;

import graficos.SpritePixel;
import graficos.Spritsheet;
import main.Game;

public class Mar extends Rio {
    private static final int TICKS_POR_PIXEL = 3;
    private static final BufferedImage SUPERFICIE = new Spritsheet("/res/Spritesheetudo1.0.png")
            .getSprite(0, 208, 16, 16);

    public Mar(int x, int y, BufferedImage sprite) {
        super(x, y, sprite);
    }

    @Override
    public void render(Graphics g) {
        int altura = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);
        desenharTile(g, sprite, x, y, altura);
    }

    public static void renderizarSuperficie(Graphics g, int x, int y, int largura, int altura) {
        int tamanhoTile = (int) (SUPERFICIE.getWidth() * Game.WORLD_SCALE);
        Graphics faixa = g.create(x, y, largura, altura);
        try {
            for (int inicio = 0; inicio < largura; inicio += tamanhoTile)
                desenharTile(faixa, SUPERFICIE, inicio, 0, altura);
        } finally {
            faixa.dispose();
        }
    }

    public static int quadrosReflexosNoMapa() { return SUPERFICIE.getWidth(); }

    public static int quadroReflexosNoMapa() {
        return (int) (Game.getPassosMundo() / TICKS_POR_PIXEL % quadrosReflexosNoMapa());
    }

    public static void renderizarReflexosNoMapa(Graphics g, Shape agua, int deslocamento) {
        Graphics2D reflexos = (Graphics2D) g.create();
        try {
            int largura = SUPERFICIE.getWidth();
            reflexos.setComposite(AlphaComposite.SrcOver.derive(0.18f));
            reflexos.setPaint(new TexturePaint(SUPERFICIE,
                    new Rectangle(deslocamento, 0, largura, SUPERFICIE.getHeight())));
            reflexos.fill(agua);
        } finally {
            reflexos.dispose();
        }
    }

    private static void desenharTile(Graphics g, BufferedImage sprite, int x, int y, int altura) {
        int largura = (int) (sprite.getWidth() * Game.WORLD_SCALE);
        if (!g.hitClip(x, y, largura, altura)) return;
        int deslocamento = (int) (Game.getPassosMundo() / TICKS_POR_PIXEL % largura);

        // A textura se repete enquanto o tile permanece no lugar.
        Graphics faixa = g.create(x, y, largura, altura);
        try {
            SpritePixel.desenhar(faixa, sprite, deslocamento, 0, largura, altura, null);
            if (deslocamento != 0)
                SpritePixel.desenhar(faixa, sprite, deslocamento - largura, 0, largura, altura, null);
        } finally {
            faixa.dispose();
        }
    }
}
