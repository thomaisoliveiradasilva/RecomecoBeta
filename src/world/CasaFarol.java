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
    private static final int LARGURA_CENARIO = 512;
    private static final int PISO = 250;
    private static final int SAIDA = 84;
    private static final int ENTRADA = 126;
    private static final int BALCAO = 390;
    private static final int PAREDE_X = 32;
    private static final int PAREDE_Y = 57;
    private static final int RECORTE_PAREDE = 214;
    private static final int EXTENSAO_PAREDE = 80;
    private static final BufferedImage PAREDE = new Spritsheet(
            "/res/construções/interior das casas/InteriroCasaRusticaDeMadeira.png").spritsheet;
    private static final BufferedImage VOVO = new Spritsheet("/res/Npcs/vovo.png").spritsheet;
    private static final BufferedImage BALCAO_BAIXO = construcao.MesaMarceneiro.getPrevia()
            .getSubimage(0, 17, 48, 15);
    private final Pier pier;

    CasaFarol(Player jogador, Hotbar hotbar, Pier pier) {
        super(jogador, hotbar, LARGURA_CENARIO, PISO);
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
    @Override public double getZoom() { return 1.25; }
    @Override public int getLimiteSuperiorVisivel() { return 0; }
    @Override public int getParedeEsquerdaVeiculos() { return PAREDE_X + 15; }
    @Override public int getParedeDireitaVeiculos() { return PAREDE_X + PAREDE.getWidth() + EXTENSAO_PAREDE - 16; }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(0x211c23));
        desenharParede(g);
        SpritePixel.desenhar(g, construcao.ArmarioLivros.getPrevia(), 234, 132, 60, 102, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_I.getSprite(), 248, 144, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_II.getSprite(), 263, 144, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.TOCHA.getSprite(), 250, 166, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BALDE_MADEIRA.getSprite(), 266, 188, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BARRA_FERRO.getSprite(), 249, 208, 14, 14, null);
        SpritePixel.desenhar(g, VOVO, BALCAO + 8, PISO - 70, 30, 70, null);
        SpritePixel.desenhar(g, BALCAO_BAIXO, BALCAO - 20, PISO - 20, 85, 20, null);
        if (perto(player, BALCAO, PISO, 48)) placa(g, "Vovó · J", BALCAO + 25, PISO - 78);
    }

    private static void desenharParede(Graphics g) {
        int altura = PAREDE.getHeight();
        int largura = PAREDE.getWidth();
        int emenda = PAREDE_X + RECORTE_PAREDE;
        int base = PAREDE_Y + altura;
        SpritePixel.desenhar(g, PAREDE, PAREDE_X, PAREDE_Y, emenda, base,
                0, 0, RECORTE_PAREDE, altura, null);
        SpritePixel.desenhar(g, PAREDE, emenda, PAREDE_Y, emenda + EXTENSAO_PAREDE, base,
                RECORTE_PAREDE - EXTENSAO_PAREDE, 0, RECORTE_PAREDE, altura, null);
        SpritePixel.desenhar(g, PAREDE, emenda + EXTENSAO_PAREDE, PAREDE_Y,
                PAREDE_X + largura + EXTENSAO_PAREDE, base, RECORTE_PAREDE, 0, largura, altura, null);
    }
}
