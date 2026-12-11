package objetos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;
import inventario.ItemStack;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class Amolador extends Objeto {
    public static final int LARGURA = 56;
    public static final int ALTURA = 46;
    public static final int META = 10;
    private ItemStack ferramenta;
    private int acertos;
    private volatile int giro;

    public Amolador(int x, int y) { super(x, y, LARGURA, ALTURA, null); }

    public boolean aoAlcance(Player jogador) {
        Rectangle corpo = jogador.getHitbox();
        return Math.abs(corpo.getCenterX() - (getX() + LARGURA / 2)) <= 55
                && Math.abs(corpo.getMaxY() - (getY() + ALTURA)) <= 8;
    }

    public ItemStack getFerramenta() { return ferramenta; }
    public int getAcertos() { return acertos; }
    public void definirGiro(int quadro) { giro = quadro; }

    public static boolean aceita(ItemStack item) {
        return item == null || item.getQuantidade() == 1 && item.getTipo().temDurabilidade();
    }

    public void definirFerramenta(ItemStack item) {
        if (!aceita(item)) throw new IllegalArgumentException("O amolador aceita uma ferramenta por vez.");
        ferramenta = item;
        acertos = 0;
    }

    public void registrarAcerto() {
        if (ferramenta != null && acertos < META && ++acertos == META) ferramenta.amolar();
    }

    @Override public void render(Graphics g) { desenhar(g, getX(), getY(), giro); }

    public static void desenhar(Graphics g, int x, int y, int giro) {
        g.setColor(new Color(0x29212b));
        g.fillRect(x + 2, y + 28, 52, 8);
        g.fillRect(x + 7, y + 33, 8, 13);
        g.fillRect(x + 41, y + 33, 8, 13);
        g.setColor(new Color(0xa06a43));
        g.fillRect(x + 5, y + 29, 46, 4);
        g.fillRect(x + 9, y + 36, 4, 10);
        g.fillRect(x + 43, y + 36, 4, 10);
        g.setColor(new Color(0x303747));
        g.fillOval(x + 13, y, 31, 31);
        g.setColor(new Color(0x818a95));
        g.fillOval(x + 16, y + 3, 25, 25);
        int cx = x + 28, cy = y + 15;
        g.setColor(new Color(0xc4d3cc));
        for (int i = 0; i < 3; i++) {
            double angulo = (giro % 36) * Math.PI / 18 + i * Math.PI * 2 / 3;
            g.drawLine(cx, cy, cx + (int) Math.round(10 * Math.cos(angulo)), cy + (int) Math.round(10 * Math.sin(angulo)));
        }
        g.setColor(new Color(0x6b4e3b));
        g.fillRect(cx - 3, cy - 3, 7, 7);
    }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.item(chave + ".ferramenta", ferramenta);
        dados.inteiro(chave + ".acertos", acertos);
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        definirFerramenta(dados.item(chave + ".ferramenta"));
        acertos = dados.intervalo(chave + ".acertos", 0, ferramenta == null ? 0 : META);
    }
}
