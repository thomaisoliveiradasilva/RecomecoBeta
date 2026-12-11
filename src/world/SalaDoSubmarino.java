package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;

import entidades.Player;
import graficos.ArteInteriorBarco;
import graficos.ArteMergulho;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;

public final class SalaDoSubmarino extends CenarioDoAbrigo {
    private static final int LARGURA = 360;
    private static final int PISO = 266;
    private static final int TETO = 118;
    private static final int PORTA_X = 54;
    private static final int SUBMARINO_X = 247;
    private static final int ALCANCE = 61;
    private static final Rectangle CASCO = new Rectangle(SUBMARINO_X - 78, PISO - 104, 152, 95);
    private static final int MENU_X = (Game.CANVASWIDTH - 372) / 2;
    private static final int MENU_Y = Game.CANVASHEIGHT - 99;
    private static final Rectangle SUBMERGIR = new Rectangle(24, 29, 152, 32);
    private static final Rectangle VOLTAR = new Rectangle(196, 29, 152, 32);

    private enum Painel { FECHADO, SUBMERGIR, VOLTAR, LANCAR }

    private final PoraoDoBarco porao;
    private final BarcoInterior cabine;
    private final Barco barco;
    private volatile Painel painel = Painel.FECHADO;

    SalaDoSubmarino(Player jogador, Hotbar hotbar, PoraoDoBarco porao, BarcoInterior cabine, Barco barco) {
        super(jogador, hotbar, LARGURA, PISO);
        configurarLarguraCenario(LARGURA, false);
        this.porao = porao;
        this.cabine = cabine;
        this.barco = barco;
    }

    boolean entrar(Player jogador) {
        return viajar(jogador, this, PORTA_X + 41, PISO, true);
    }

    @Override public double getZoom() { return 1.35; }
    @Override public int getLimiteSuperiorVisivel() { return TETO - 62; }
    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean usaSomDePassoNaMadeira() { return true; }
    @Override public boolean permiteConstrucao() { return false; }

    private boolean podeEmbarcar(Player jogador) {
        return perto(jogador, SUBMARINO_X, PISO, ALCANCE) && podeInteragir(jogador)
                && !jogador.segurando && !jogador.temTransporteTroncos() && !jogador.estaCarregandoEscada();
    }

    @Override public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PORTA_X, PISO, 31) || podeEmbarcar(jogador);
    }

    @Override public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, PORTA_X, PISO, 31)) return porao.voltarDaSalaDoSubmarino(jogador);
        if (!podeEmbarcar(jogador)) return false;
        painel = Painel.SUBMERGIR;
        return true;
    }

    public boolean painelAberto() { return painel != Painel.FECHADO; }

    public void receberTecla(int tecla, boolean novoJ) {
        Painel selecao = painel;
        if (selecao == Painel.LANCAR || selecao == Painel.FECHADO) return;
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> painel = Painel.SUBMERGIR;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> painel = Painel.VOLTAR;
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE -> painel = Painel.FECHADO;
            case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
                if (novoJ || tecla == KeyEvent.VK_ENTER)
                    painel = selecao == Painel.SUBMERGIR ? Painel.LANCAR : Painel.FECHADO;
            }
            default -> { }
        }
    }

    public boolean clicar(int x, int y) {
        if (painelAberto()) {
            if (painel == Painel.LANCAR) return true;
            if (SUBMERGIR.contains(x - MENU_X, y - MENU_Y)) painel = Painel.LANCAR;
            else if (VOLTAR.contains(x - MENU_X, y - MENU_Y)) painel = Painel.FECHADO;
            return true;
        }
        if (!podeEmbarcar(player)) return false;
        var ponto = new Point2D.Double(getCameraRenderX() + x / getZoom(), getCameraRenderY() + y / getZoom());
        try {
            barco.transformacaoBalanco(LARGURA / 2.0, PISO, 1).inverseTransform(ponto, ponto);
        } catch (NoninvertibleTransformException erro) {
            return false;
        }
        if (!CASCO.contains(ponto)) return false;
        painel = Painel.SUBMERGIR;
        return true;
    }

    @Override public void tick() {
        barco.atualizarFlutuacao();
        if (painel == Painel.LANCAR) {
            if (cabine.lancarSubmarino()) painel = Painel.FECHADO;
            else painel = Painel.SUBMERGIR;
            return;
        }
        if (painelAberto()) return;
        super.tick();
        int topo = player.getCorpoParaParede().y;
        if (topo < TETO) {
            player.setY(player.getY() + TETO - topo);
            player.vy = 0;
        }
    }

    @Override protected void renderizarCenario(Graphics g) {
        SpritePixel.desenhar(g, ArteInteriorBarco.MAQUINAS, 0, 102, LARGURA,
                Barco.escala(ArteInteriorBarco.MAQUINAS.getHeight()), null);
        g.setColor(new Color(0x14252e));
        g.fillRect(152, PISO - 12, 181, 13);
        g.setColor(new Color(0x397584));
        g.fillRect(156, PISO - 9, 173, 8);
        g.setColor(new Color(0x74a2a6));
        g.fillRect(166, PISO - 7, 58, 2);
        g.fillRect(253, PISO - 5, 62, 2);
        ArteMergulho.desenharSubmarino(g, CASCO.x, CASCO.y, CASCO.width, CASCO.height, true);
        if (perto(player, PORTA_X, PISO, 31)) placa(g, "J  Voltar ao porão", PORTA_X + 14, PISO - 72);
        if (!painelAberto() && podeEmbarcar(player)) placa(g, "J  Submarino", SUBMARINO_X, PISO - 111);
    }

    @Override protected void desenharCamadaDoCenario(Graphics g) {
        preencherFundoDaCamera(g, ArteInteriorBarco.FUNDO);
        Graphics2D sala = (Graphics2D) g.create();
        try {
            sala.transform(barco.transformacaoBalanco(LARGURA / 2.0, PISO, 1));
            super.desenharCamadaDoCenario(sala);
        } finally {
            sala.dispose();
        }
    }

    public void renderPainel(Graphics g) {
        Graphics menu = g.create(MENU_X, MENU_Y, 372, 86);
        try {
            BarcoInterior.desenharFundoMenu(menu);
            menu.setColor(new Color(0x412b21));
            menu.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            BarcoInterior.escreverCentralizado(menu, "Minissubmarino", 186, 20);
            BarcoInterior.desenharBotaoVolante(menu, SUBMERGIR, "Submergir", painel != Painel.VOLTAR, true);
            BarcoInterior.desenharBotaoVolante(menu, VOLTAR, "Voltar", painel == Painel.VOLTAR, true);
            menu.setColor(new Color(0x412b21));
            menu.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            BarcoInterior.escreverCentralizado(menu, "S desce  ·  W sobe  ·  K salta pela escotilha na superfície", 186, 76);
        } finally {
            menu.dispose();
        }
    }
}
