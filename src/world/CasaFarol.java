package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.InventoryMenu;
import items.TipoItem;

final class CasaFarol extends CenarioDoAbrigo {
    private static final int PISO = 250;
    private static final int SAIDA = 188;
    private static final int ENTRADA = 230;
    private static final int BALCAO = 414;
    private static final BufferedImage PAREDE = new Spritsheet(
            "/res/construções/interior das casas/InteriroCasaRusticaDeMadeira.png").spritsheet;
    private static final BufferedImage VOVO = new Spritsheet("/res/Npcs/vovo.png").spritsheet;
    private final Pier pier;

    CasaFarol(Player jogador, Hotbar hotbar, Pier pier) {
        super(jogador, hotbar, 640, PISO);
        this.pier = pier;
    }

    boolean entrar(Player jogador) {
        return viajar(jogador, this, ENTRADA, PISO, true);
    }

    boolean interagirVovo(Player jogador, InventoryMenu menu) {
        return perto(jogador, BALCAO, PISO, 48) && jogador.podeSentarParaEstudar() && menu.abrirLojaVovo();
    }

    @Override public boolean temPortaEmContato(Player jogador) { return perto(jogador, SAIDA, PISO, 24); }

    @Override public boolean interagirPorta(Player jogador) {
        return podeInteragir(jogador) && temPortaEmContato(jogador) && pier.voltarDoFarol(jogador);
    }

    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public double getZoom() { return 1; }
    @Override public int getLimiteSuperiorVisivel() { return 0; }
    @Override public int getParedeEsquerdaVeiculos() { return 151; }
    @Override public int getParedeDireitaVeiculos() { return 488; }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(0x211c23));
        SpritePixel.desenhar(g, PAREDE, 136, 57, null);
        SpritePixel.desenhar(g, construcao.ArmarioLivros.getPrevia(), 300, 132, 60, 102, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_I.getSprite(), 314, 144, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_II.getSprite(), 329, 144, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.TOCHA.getSprite(), 316, 166, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BALDE_MADEIRA.getSprite(), 332, 188, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BARRA_FERRO.getSprite(), 315, 208, 14, 14, null);
        SpritePixel.desenhar(g, VOVO, BALCAO + 8, PISO - 70, 30, 70, null);
        SpritePixel.desenhar(g, construcao.MesaMarceneiro.getPrevia(), BALCAO - 20, PISO - 43, 85, 43, null);
        if (perto(player, BALCAO, PISO, 48)) placa(g, "Vovó · J", BALCAO + 25, PISO - 78);
    }
}
