package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import entidades.Player;
import graficos.SpritePixel;
import inventario.Hotbar;
import items.TipoItem;
import plataformas.PlataformaAtravessavel;

final class SubidaFarol extends CenarioDoAbrigo {
    @Override public boolean usaSomDePassoNaMadeira(){return true;}
    private static final int LARGURA = 356;
    private static final int BASE = 648;
    private static final int TOPO = 142;
    private static final int ESCADA = 176;
    private static final int PORTA_CASA = 70;
    private static final int PORTA_FAROL = 282;
    private static final int ALTURA = BASE + 42;
    private static final Color[] PEDRA = {new Color(0x465267), new Color(0x535d72), new Color(0x5c6679), new Color(0x495569)};
    private static final Color ARGAMASSA = new Color(0x2b3243);
    private static final List<Point> LUZES = List.of(new Point(107, 206), new Point(239, 367), new Point(103, 531),
            new Point(311, 100), new Point(257, 601));
    private static final BufferedImage ARTE = desenharTorre();
    private final CasaFarol casa;
    private final TopoFarol topo;

    SubidaFarol(Player jogador, Hotbar hotbar, CasaFarol casa) {
        super(jogador, hotbar, LARGURA, BASE);
        configurarLarguraCenario(LARGURA, false);
        this.casa = casa;
        this.topo = new TopoFarol(jogador, hotbar, this);
        plataformas.add(new PlataformaAtravessavel(ESCADA - 18, TOPO, LARGURA - ESCADA - 3));
        plataformas.add(new PlataformaAtravessavel(22, 408, ESCADA - 37));
    }

    TopoFarol getTopo() { return topo; }
    List<Point> luzes() { return LUZES; }
    boolean entrar(Player jogador) { return viajar(jogador, this, PORTA_CASA + 34, BASE, true); }
    boolean voltarDoTopo(Player jogador) { return viajar(jogador, this, PORTA_FAROL - 40, TOPO, true); }

    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }
    @Override public double getZoom() { return 1; }
    @Override public int getLimiteSuperiorVisivel() { return 0; }
    @Override protected int getLimiteInferiorVisivel() { return ALTURA; }
    @Override public int getParedeEsquerdaVeiculos() { return 21; }
    @Override public int getParedeDireitaVeiculos() { return LARGURA - 21; }
    @Override protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        return jogador.getYPreciso() + 45 - alturaVisivel * .60;
    }

    @Override public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PORTA_CASA, BASE, 23) || perto(jogador, PORTA_FAROL, TOPO, 24);
    }

    @Override public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (perto(jogador, PORTA_FAROL, TOPO, 24)) return topo.entrar(jogador);
        return perto(jogador, PORTA_CASA, BASE, 23) && casa.voltarDaSubida(jogador);
    }

    static Rectangle faixaDaEscada(Player jogador, int x, int topo, int base) {
        Rectangle corpo = jogador.getHitbox();
        if (Math.abs(corpo.getCenterX() - x) > 19 || corpo.getMaxY() < topo - 2
                || corpo.getMaxY() > base + 2) return null;
        return new Rectangle(x - 20, topo, 40, base - topo);
    }

    @Override public Rectangle encontrarFaixaEscada(Player jogador) { return faixaDaEscada(jogador, ESCADA, TOPO, BASE); }
    @Override public int getCentroEscalada(Rectangle faixa) { return ESCADA; }
    @Override public boolean sairDaEscadaParaPiso(Player jogador) {
        return perto(jogador, ESCADA, TOPO, 18) || perto(jogador, ESCADA, BASE, 18);
    }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(0x1b202c));
        SpritePixel.desenhar(g, ARTE, 0, 0, null);
        if (perto(player, PORTA_FAROL, TOPO, 24)) placa(g, "J  Sala do farol", PORTA_FAROL, TOPO - 111);
        else if (perto(player, PORTA_CASA, BASE, 23)) placa(g, "J  Voltar à casa", PORTA_CASA, BASE - 107);
        else if (perto(player, ESCADA, BASE, 26)) placa(g, "↑  Subir", ESCADA, BASE - 77);
    }

    private static BufferedImage desenharTorre() {
        var imagem = new BufferedImage(LARGURA, ALTURA, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        try {
            g.setColor(ARGAMASSA);
            g.fillRect(0, 0, LARGURA, ALTURA);
            for (int linha = 0; linha * 24 < ALTURA; linha++) {
                for (int x = (linha % 2) * 23 - 46, bloco = 0; x < LARGURA; x += 46, bloco++) {
                    int y = linha * 24;
                    g.setColor(PEDRA[(linha * 3 + bloco) % PEDRA.length]);
                    g.fillRect(x + 2, y + 2, 43, 21);
                    g.setColor(new Color(0x687589));
                    g.fillRect(x + 4, y + 3, 34, 2);
                    g.setColor(new Color(0x394456));
                    g.fillRect(x + 7, y + 21, 37, 2);
                    if ((linha + bloco) % 3 == 0) g.fillRect(x + 18, y + 11, 8, 2);
                }
            }
            g.setColor(new Color(0x323a4a));
            g.fillRect(0, 0, 22, ALTURA);
            g.fillRect(LARGURA - 22, 0, 22, ALTURA);
            desenharPortaDePedra(g, PORTA_CASA, BASE);
            desenharPortaDePedra(g, PORTA_FAROL, TOPO);
            desenharPatamar(g, 18, BASE, LARGURA - 36);
            desenharPatamar(g, ESCADA - 18, TOPO, LARGURA - ESCADA - 3);
            desenharPatamar(g, 22, 408, ESCADA - 37);
            desenharLance(g, ESCADA, TOPO, BASE);
            for (Point luz : LUZES)
                SpritePixel.desenhar(g, TipoItem.LAMPIAO.getSprite(), luz.x - 14, luz.y - 13, 28, 28, null);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    static void desenharLance(Graphics g, int x, int topo, int base) {
        g.setColor(new Color(0x342831));
        g.fillRect(x - 17, topo, 6, base - topo);
        g.fillRect(x + 12, topo, 6, base - topo);
        g.setColor(new Color(0xa97850));
        g.fillRect(x - 16, topo, 3, base - topo);
        g.fillRect(x + 13, topo, 3, base - topo);
        for (int y = topo + 11; y < base - 2; y += 15) {
            g.fillRect(x - 13, y, 26, 3);
            g.setColor(new Color(0xd0a071));
            g.fillRect(x - 12, y, 24, 1);
            g.setColor(new Color(0xa97850));
        }
    }

    static void desenharPatamar(Graphics g, int x, int piso, int largura) {
        g.setColor(ARGAMASSA);
        g.fillRect(x, piso, largura, 13);
        g.setColor(PEDRA[2]);
        g.fillRect(x + 1, piso, largura - 2, 3);
        g.setColor(PEDRA[0]);
        for (int i = x + 4; i < x + largura - 5; i += 27)
            g.fillRect(i, piso + 4, Math.min(23, x + largura - i), 6);
    }

    private static void desenharPortaDePedra(Graphics g, int x, int piso) {
        g.setColor(ARGAMASSA);
        g.fillRoundRect(x - 26, piso - 99, 52, 108, 30, 30);
        g.setColor(PEDRA[2]);
        g.fillRoundRect(x - 23, piso - 96, 46, 100, 27, 27);
        g.setColor(new Color(0x221f2c));
        g.fillRoundRect(x - 16, piso - 86, 32, 96, 22, 22);
        g.setColor(PEDRA[0]);
        for (int y = piso - 66; y < piso - 7; y += 14) {
            g.fillRect(x - 24, y, 7, 2);
            g.fillRect(x + 17, y, 7, 2);
        }
    }
}
