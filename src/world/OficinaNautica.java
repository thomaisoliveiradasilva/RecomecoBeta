package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import audios.Audio;
import graficos.SeletorAnimado;
import graficos.SpritePixel;
import main.Game;
import objetos.Barco;
import objetos.Barco.Melhoria;

final class OficinaNautica {
    static final int BANCADA_X = 312;
    static final int RECUO_RIO = 146;
    private static final int LARGURA = 394;
    private static final int ALTURA = 204;
    private static final int X = (Game.CANVASWIDTH - LARGURA) / 2;
    private static final int Y = (Game.CANVASHEIGHT - ALTURA) / 2;
    private static final Rectangle SAIR = new Rectangle(354, 12, 24, 24);
    private static final Color MADEIRA = new Color(0xa16b4b);
    private static final Color VIGA = new Color(0x63463f);
    private static final Color FUNDO = new Color(0x1a2933);
    private static final Color TEXTO = new Color(0xf0e2bf);
    private static final Color INSTALADA = new Color(0x97c9ad);
    private static final Melhoria[] MELHORIAS = Melhoria.values();

    private volatile boolean aberto;
    private volatile int selecao;
    private volatile String aviso = "";
    private Barco barco;

    boolean aberto() { return aberto; }

    void abrir(Barco atracado) {
        barco = atracado;
        selecao = 0;
        aviso = "";
        aberto = true;
    }

    void tecla(int tecla, boolean novoJ) {
        switch (tecla) {
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE -> aberto = false;
            case KeyEvent.VK_W, KeyEvent.VK_UP -> selecao = 0;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> selecao = MELHORIAS.length - 1;
            case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
                if (novoJ || tecla == KeyEvent.VK_ENTER) confirmar();
            }
            default -> { }
        }
    }

    void clicar(int x, int y) {
        x -= X;
        y -= Y;
        if (SAIR.contains(x, y)) aberto = false;
        else for (int i = 0; i < MELHORIAS.length; i++) {
            if (!linha(i).contains(x, y)) continue;
            selecao = i;
            confirmar();
            break;
        }
    }

    private synchronized void confirmar() {
        Melhoria melhoria = MELHORIAS[selecao];
        if (barco.temMelhoria(melhoria)) {
            aviso = "Esta melhoria já foi instalada.";
        } else if (barco.instalarMelhoria(Game.inventoryMenuAtivo.getInventory(), melhoria)) {
            aviso = "Melhoria instalada no barco.";
            Audio.tocarConfirmar();
        } else {
            aviso = "Você ainda precisa dos materiais indicados.";
        }
    }

    private static Rectangle linha(int i) {
        return new Rectangle(16, 56 + 54 * i, LARGURA - 32, 47);
    }

    void renderPainel(Graphics g) {
        g.setColor(new Color(0x99101a20, true));
        g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        Graphics p = g.create(X, Y, LARGURA, ALTURA);
        try {
            p.setColor(FUNDO);
            p.fillRect(0, 0, LARGURA, ALTURA);
            p.setColor(new Color(0x8e7658));
            p.drawRect(0, 0, LARGURA - 1, ALTURA - 1);
            p.setColor(TEXTO);
            p.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            p.drawString("Oficina náutica", 16, 30);
            p.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            p.drawString("×", SAIR.x + 8, SAIR.y + 17);
            for (int i = 0; i < MELHORIAS.length; i++) {
                Melhoria melhoria = MELHORIAS[i];
                Rectangle area = linha(i);
                p.setColor(new Color(0x2c414b));
                p.fillRect(area.x, area.y, area.width, area.height);
                if (selecao == i) SeletorAnimado.desenhar(p, area, TEXTO);
                SpritePixel.desenhar(p, melhoria.icone().getSprite(), area.x + 10, area.y + 9, 24, 24, null);
                p.setColor(TEXTO);
                p.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                p.drawString(melhoria.nome() + "  ·  " + melhoria.efeito(), area.x + 43, area.y + 18);
                p.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
                if (barco.temMelhoria(melhoria)) p.setColor(INSTALADA);
                p.drawString(barco.temMelhoria(melhoria) ? "Instalada" : melhoria.materiais(), area.x + 43, area.y + 35);
            }
            p.setColor(TEXTO);
            p.drawString(aviso.isEmpty() ? input.Dicas.texto("Setas selecionam  ·  J instala  ·  K volta") : aviso, 17, 183);
        } finally {
            p.dispose();
        }
    }

    static void desenharFundo(Graphics g, int piso, int agua) {
        g.setColor(new Color(0x487f84));
        g.fillPolygon(new int[]{0, 159, 398, 465, 226, 0}, new int[]{216, 217, agua, agua, 250, 239}, 6);
        g.setColor(new Color(0x83b4ac));
        g.drawLine(20, 230, 102, 232);
        g.drawLine(135, 235, 203, 245);
        g.drawLine(244, 257, 289, 270);
        for (int x = 22; x < 196; x += 61) {
            int y = 220 - (x % 16);
            g.setColor(new Color(0xa67e59));
            g.fillRect(x, y - 28, 41, 28);
            g.setColor(new Color(0x664a45));
            g.fillPolygon(new int[]{x - 5, x + 20, x + 47}, new int[]{y - 27, y - 53, y - 27}, 3);
            g.fillRect(x + 25, y - 16, 9, 16);
            g.setColor(new Color(0xe0c380));
            g.fillRect(x + 8, y - 20, 8, 7);
        }
        g.setColor(new Color(0x695b52));
        g.fillRect(325, piso - 156, 494, 142);
        for (int y = piso - 147; y < piso - 14; y += 18) {
            g.setColor(new Color(0x51494a));
            g.fillRect(325, y, 494, 2);
            g.setColor(new Color(0x7a6a5f));
            g.fillRect(325, y + 2, 494, 2);
        }
        for (int x = 389; x < 810; x += 98) {
            g.setColor(VIGA);
            g.fillRect(x, piso - 149, 7, 128);
            g.setColor(new Color(0x2b464e));
            g.fillRect(x + 24, piso - 116, 37, 35);
            g.setColor(new Color(0x82a4a0));
            g.fillRect(x + 28, piso - 111, 28, 21);
            g.setColor(VIGA);
            g.fillRect(x + 41, piso - 111, 3, 21);
        }
        g.setColor(new Color(0x56463c));
        g.fillRect(294, piso - 23, 575, 15);
        g.setColor(MADEIRA);
        g.fillRect(294, piso - 23, 575, 5);
        for (int x = 300; x < 869; x += 48) {
            g.setColor(VIGA);
            g.fillRect(x, piso - 8, 10, agua - piso + 32);
        }
    }

    static void desenharBancada(Graphics g, int piso) {
        int x = BANCADA_X;
        g.setColor(VIGA);
        g.fillRect(x - 26, piso - 29, 54, 9);
        g.fillRect(x - 22, piso - 21, 6, 21);
        g.fillRect(x + 17, piso - 21, 6, 21);
        g.setColor(new Color(0xcca077));
        g.fillRect(x - 25, piso - 30, 52, 4);
        g.setColor(new Color(0x344a52));
        g.fillRect(x - 6, piso - 36, 13, 5);
        g.fillRect(x - 9, piso - 42, 19, 6);
        g.setColor(new Color(0x8ba5a3));
        g.fillRect(x - 9, piso - 42, 19, 2);
    }

    static void desenharTelhado(Graphics g, int piso) {
        int topo = piso - 199;
        g.setColor(new Color(0x362d35));
        g.fillPolygon(new int[]{285, 347, 784, 886, 886, 285},
                new int[]{topo + 44, topo, topo, topo + 44, topo + 55, topo + 55}, 6);
        g.setColor(new Color(0x765343));
        g.fillPolygon(new int[]{293, 350, 783, 873},
                new int[]{topo + 43, topo + 5, topo + 5, topo + 43}, 4);
        g.setColor(new Color(0x956a4f));
        for (int y = 10; y < 41; y += 6) {
            int borda = y * 3 / 2;
            g.fillRect(349 - borda, topo + y, 435 + borda * 2, 2);
        }
        g.setColor(MADEIRA);
        g.fillRect(285, topo + 45, 601, 7);
        g.setColor(VIGA);
        g.fillRect(329, topo + 53, 11, 100);
        g.fillRect(841, topo + 53, 11, 100);
        CenarioDoAbrigo.placa(g, "Oficina náutica do Vilarejo", 577, topo + 52);
    }
}
