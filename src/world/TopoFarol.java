package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;

final class TopoFarol extends CenarioDoAbrigo {
    private static final int LARGURA = 420;
    private static final int PISO = 254;
    private static final int ESCADA = 61;
    private static final int LUZ_X = 234;
    private static final int LUZ_Y = 144;
    private static final Color FUNDO = new Color(0x1e2431);
    private static final Color VIGA = new Color(0x644438);
    private static final Color LUZ_MADEIRA = new Color(0xa57954);
    private static final BufferedImage HORIZONTE = new Spritsheet("/res/backgroundPier.png").spritsheet;
    private static final BufferedImage LANTERNA = new Spritsheet("/res/COSTRUÇAO/CASAS/casa-farol.png")
            .getSprite(58, 43, 28, 30);
    private final SubidaFarol subida;

    TopoFarol(Player jogador, Hotbar hotbar, SubidaFarol subida) {
        super(jogador, hotbar, LARGURA, PISO);
        configurarLarguraCenario(LARGURA, false);
        this.subida = subida;
    }

    boolean entrar(Player jogador) { return viajar(jogador, this, ESCADA + 38, PISO, true); }

    @Override public boolean temPortaEmContato(Player jogador) { return perto(jogador, ESCADA, PISO, 27); }
    @Override public boolean interagirPorta(Player jogador) {
        return temPortaEmContato(jogador) && podeInteragir(jogador) && subida.voltarDoTopo(jogador);
    }

    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public double getZoom() { return 1.0; }
    @Override public int getParedeEsquerdaVeiculos() { return 20; }
    @Override public int getParedeDireitaVeiculos() { return LARGURA - 20; }

    Point centroDaLanterna() { return new Point(LUZ_X, LUZ_Y); }

    static void desenharAcesso(Graphics g, int x, int piso) {
        g.setColor(new Color(0x30222b));
        g.fillRect(x - 24, piso - 92, 48, 92);
        g.setColor(VIGA);
        g.fillRect(x - 24, piso - 92, 5, 92);
        g.fillRect(x + 19, piso - 92, 5, 92);
        g.fillRect(x - 24, piso - 92, 48, 6);
        g.setColor(LUZ_MADEIRA);
        g.fillRect(x - 24, piso - 92, 48, 2);
        SpritePixel.desenhar(g, construcao.Escada.getPrevia(), x - 16, piso - 82, 32, 82, null);
    }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, FUNDO);
        SpritePixel.desenhar(g, HORIZONTE, 12, 68, LARGURA - 24, 170, null);
        g.setColor(new Color(0x6b778b));
        g.fillRect(12, 208, LARGURA - 24, 53);
        g.setColor(new Color(0x4b5362));
        for (int y = 218; y < PISO; y += 12) {
            g.fillRect(12, y, LARGURA - 24, 2);
            for (int x = 34 + y % 24; x < LARGURA - 16; x += 42) g.fillRect(x, y - 10, 2, 10);
        }
        g.setColor(VIGA);
        g.fillRect(10, 55, LARGURA - 20, 15);
        g.fillRect(10, 201, LARGURA - 20, 9);
        g.fillRect(10, PISO, LARGURA - 20, 17);
        for (int x : new int[] {10, 113, 304, LARGURA - 22}) g.fillRect(x, 67, 12, PISO - 67);
        g.setColor(LUZ_MADEIRA);
        g.fillRect(10, 55, LARGURA - 20, 3);
        g.fillRect(10, PISO, LARGURA - 20, 3);
        g.setColor(VIGA);
        g.fillRect(LUZ_X - 13, LUZ_Y + 26, 26, PISO - LUZ_Y - 26);
        g.setColor(LUZ_MADEIRA);
        g.fillRect(LUZ_X - 18, LUZ_Y + 26, 36, 5);
        SpritePixel.desenhar(g, LANTERNA, LUZ_X - 28, LUZ_Y - 30, 56, 60, null);
        desenharAcesso(g, ESCADA, PISO);
        if (temPortaEmContato(player)) placa(g, "J  Descer à loja", ESCADA, PISO - 104);
    }
}
