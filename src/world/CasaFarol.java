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
import main.Game;

final class CasaFarol extends CenarioDoAbrigo {
    private static final BufferedImage INTERIOR = ArteCasas.decorar(new Spritsheet(
            "/res/construções/interior das casas/Interirofaroldavovo.png").spritsheet,161,false);
    private static final int LARGURA = CasaInterior.escala(INTERIOR.getWidth());
    private static final int ALTURA = CasaInterior.escala(INTERIOR.getHeight());
    private static final int PISO = CasaInterior.escala(161);
    private static final int SAIDA = CasaInterior.escala(70);
    private static final int ENTRADA = SAIDA + 42;
    private static final int ARMARIO = 358;
    private static final int BALCAO = 546;
    private static final int ACESSO_FAROL = CasaInterior.escala(336);
    private static final int TOPO_PORTA_FAROL = CasaInterior.escala(101);
    private static final BufferedImage VOVO = new Spritsheet("/res/Npcs/vovo.png").spritsheet;
    private static final BufferedImage BALCAO_BAIXO = construcao.MesaMarceneiro.getPrevia()
            .getSubimage(0, 17, 48, 15);
    private final Pier pier;
    private final SubidaFarol subida;

    CasaFarol(Player jogador, Hotbar hotbar, Pier pier) {
        super(jogador, hotbar, LARGURA, PISO);
        lareira=new Lareira(2,266,PISO);
        this.pier = pier;
        subida = new SubidaFarol(jogador, hotbar, this);
    }

    boolean entrar(Player jogador) {
        return viajar(jogador, this, ENTRADA, PISO, true);
    }

    boolean interagirVovo(Player jogador, InventoryMenu menu) {
        return perto(jogador, BALCAO, PISO, 48) && jogador.podeSentarParaEstudar() && menu.abrirLojaVovo();
    }

    SubidaFarol getSubida() { return subida; }

    boolean voltarDaSubida(Player jogador) {
        return viajar(jogador, this, ACESSO_FAROL - 35, PISO, true);
    }

    @Override public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, SAIDA, PISO, 24) || perto(jogador, ACESSO_FAROL, PISO, 26);
    }

    @Override public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, ACESSO_FAROL, PISO, 26)) return subida.entrar(jogador);
        return perto(jogador, SAIDA, PISO, 24) && pier.voltarDoFarol(jogador);
    }

    @Override public double getZoom() { return 1.0; }
    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public int getLimiteSuperiorVisivel() {
        return Math.min(0, (int) Math.floor((ALTURA - Game.CANVASHEIGHT / getZoom()) / 2));
    }
    @Override protected int getLimiteInferiorVisivel() { return ALTURA; }
    @Override public int getParedeEsquerdaVeiculos() { return CasaInterior.ESPESSURA_COLUNA; }
    @Override public int getParedeDireitaVeiculos() { return LARGURA - CasaInterior.ESPESSURA_COLUNA; }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(0x211c23));
        SpritePixel.desenhar(g, INTERIOR, 0, 0, LARGURA, ALTURA, null);
        lareira.desenhar(g);
        int topoArmario = PISO - 102;
        SpritePixel.desenhar(g, construcao.ArmarioLivros.getPrevia(), ARMARIO, topoArmario, 60, 102, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_I.getSprite(), ARMARIO + 14, topoArmario + 12, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.LIVRO_MARCENEIRO_II.getSprite(), ARMARIO + 29, topoArmario + 12, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.TOCHA.getSprite(), ARMARIO + 16, topoArmario + 34, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BALDE_MADEIRA.getSprite(), ARMARIO + 32, topoArmario + 56, 12, 12, null);
        SpritePixel.desenhar(g, TipoItem.BARRA_FERRO.getSprite(), ARMARIO + 15, topoArmario + 76, 14, 14, null);
        int alturaVovo = CasaInterior.escala(VOVO.getHeight());
        SpritePixel.desenhar(g, VOVO, BALCAO + 8, PISO - alturaVovo,
                CasaInterior.escala(VOVO.getWidth()), alturaVovo, null);
        int alturaBalcao = CasaInterior.escala(BALCAO_BAIXO.getHeight());
        SpritePixel.desenhar(g, BALCAO_BAIXO, BALCAO - 20, PISO - alturaBalcao,
                CasaInterior.escala(BALCAO_BAIXO.getWidth()), alturaBalcao, null);
        if (perto(player, BALCAO, PISO, 48)) inventario.DialogoLenhador.conversa(g, BALCAO + 25, PISO - 86);
        if (perto(player, ACESSO_FAROL, PISO, 26)) inventario.DialogoLenhador.desenharInterrogacao(g, ACESSO_FAROL, TOPO_PORTA_FAROL - 16);
    }
}
