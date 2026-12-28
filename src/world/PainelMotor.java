package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import audios.Audio;
import graficos.ArteInteriorBarco;
import graficos.SpritePixel;
import items.TipoItem;
import main.Game;
import objetos.Barco;

final class PainelMotor {
    private static final int LARGURA = 420;
    private static final int ALTURA = 254;
    private static final int X = (Game.CANVASWIDTH - LARGURA) / 2;
    private static final int Y = (Game.CANVASHEIGHT - ALTURA) / 2;
    private static final int ABASTECER = Barco.PECAS_MOTOR.size();
    private static final Rectangle TANQUE = new Rectangle(16, 158, 388, 46);
    private static final Rectangle FECHAR = new Rectangle(380, 12, 24, 24);
    private static final Color ACO = new Color(0x597381);
    private static final Color CLARO = new Color(0xe2f1ee);
    private static final Color VERDE = new Color(0x8cd8bd);
    private static final Color AMBAR = new Color(0xffc47b);
    private static final Color FUNDO = new Color(0x131e2b);
    private static final Color PLACA = new Color(0x223443);
    private static final Font TITULO = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    private static final Font TEXTO = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    private static final Font ROTULO = TEXTO.deriveFont(Font.BOLD);
    private static final Font NOME_PECA = TEXTO.deriveFont(11f);
    private static final String[] NOMES = {"Engrenagem principal", "Correia de comando", "Filtro de óleo"};

    private final Barco barco;
    private volatile boolean aberto;
    private volatile int selecao;
    private volatile String aviso;

    PainelMotor(Barco barco) { this.barco = barco; }

    boolean aberto() { return aberto; }

    void abrir() {
        selecao = 0;
        while (selecao < ABASTECER && barco.temPecaMotor(selecao)) selecao++;
        aviso = "";
        aberto = true;
    }

    void tecla(int tecla, boolean novoJ) {
        switch (tecla) {
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_K -> aberto = false;
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> selecionar(Math.floorMod(selecao - 1, ABASTECER + 1));
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> selecionar((selecao + 1) % (ABASTECER + 1));
            case KeyEvent.VK_UP, KeyEvent.VK_W -> selecionar(0);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> selecionar(ABASTECER);
            case KeyEvent.VK_J -> { if (novoJ) confirmar(); }
            default -> { }
        }
    }

    void clicar(int x, int y) {
        int localX = x - X;
        int localY = y - Y;
        if (FECHAR.contains(localX, localY)) {
            aberto = false;
            return;
        }
        for (int slot = 0; slot < ABASTECER; slot++) {
            if (encaixe(slot).contains(localX, localY)) {
                selecionar(slot);
                confirmar();
                return;
            }
        }
        if (TANQUE.contains(localX, localY)) {
            selecionar(ABASTECER);
            confirmar();
        }
    }

    private void selecionar(int slot) {
        selecao = slot;
        aviso = "";
    }

    private void confirmar() {
        var inventario = Game.inventoryMenuAtivo.getInventory();
        if (selecao == ABASTECER) {
            if (barco.abastecerMotor(inventario)) {
                Audio.tocarConfirmar();
                aviso = "Carvão adicionado ao tanque.";
            } else {
                aviso = barco.getCombustivel() == barco.capacidadeTanque() ? "Tanque cheio." : "Você precisa de 1 carvão.";
            }
        } else if (barco.instalarPecaMotor(inventario, selecao)) {
            Audio.tocarConfirmar();
            aviso = barco.motorReparado() ? "Motor reparado." : "Peça instalada.";
        } else {
            aviso = barco.temPecaMotor(selecao) ? "Esta peça já está instalada."
                    : "Fabrique " + NOMES[selecao].toLowerCase(java.util.Locale.ROOT) + " na aba Construir.";
        }
    }

    private static Rectangle encaixe(int slot) {
        return new Rectangle(16 + 132 * slot, 70, 124, 79);
    }

    void render(Graphics g) {
        var inventario = Game.inventoryMenuAtivo.getInventory();
        g.setColor(new Color(0x92091119, true));
        g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        Graphics p = g.create(X, Y, LARGURA, ALTURA);
        try {
            p.setColor(FUNDO);
            p.fillRect(0, 0, LARGURA, ALTURA);
            p.setColor(ACO);
            p.drawRect(0, 0, LARGURA - 1, ALTURA - 1);
            p.drawLine(16, 61, 403, 61);
            for (int x : new int[] {5, LARGURA - 8}) {
                p.fillRect(x, 5, 3, 3);
                p.fillRect(x, ALTURA - 8, 3, 3);
            }
            SpritePixel.desenhar(p, ArteInteriorBarco.MOTOR, 16, 12, 72, 40, null);
            p.setFont(TITULO);
            texto(p, CLARO, "Motor do barco", 101, 30);
            p.setFont(ROTULO);
            texto(p, barco.motorReparado() ? VERDE : AMBAR,
                    barco.motorReparado() ? "Motor reparado" : "Motor avariado", 101, 49);
            moldura(p, FECHAR, false);
            texto(p, CLARO, "×", 388, 28);

            for (int slot = 0; slot < ABASTECER; slot++) {
                Rectangle area = encaixe(slot);
                TipoItem peca = Barco.PECAS_MOTOR.get(slot);
                boolean instalada = barco.temPecaMotor(slot);
                boolean disponivel = inventario.contarMaterial(peca) > 0;
                moldura(p, area, slot == selecao);
                p.setColor(FUNDO);
                p.fillRect(area.x + 44, area.y + 7, 36, 36);
                SpritePixel.desenhar(p, peca.getSprite(), area.x + 48, area.y + 11, 28, 28, null);
                p.setFont(NOME_PECA);
                centralizar(p, CLARO, NOMES[slot], area, area.y + 57);
                p.setFont(TEXTO);
                centralizar(p, instalada || disponivel ? VERDE : AMBAR,
                        instalada ? "Instalada" : disponivel ? "Instalar" : "Peça faltando", area, area.y + 72);
            }

            int combustivel = barco.getCombustivel();
            moldura(p, TANQUE, selecao == ABASTECER);
            SpritePixel.desenhar(p, TipoItem.CARVAO.getSprite(), 22, 166, 29, 29, null);
            p.setFont(ROTULO);
            texto(p, CLARO, "Abastecer", 55, 178);
            p.setFont(TEXTO);
            texto(p, CLARO, "1 carvão por partida", 55, 194);
            int capacidade = barco.capacidadeTanque();
            int larguraSegmento = 92 / capacidade;
            for (int nivel = 0; nivel < capacidade; nivel++) {
                p.setColor(nivel < combustivel ? VERDE : FUNDO);
                p.fillRect(266 + nivel * larguraSegmento, 177, larguraSegmento - 3, 9);
            }
            texto(p, CLARO, combustivel + "/" + capacidade, 368, 186);
            texto(p, CLARO, aviso, 16, 223);
            texto(p, VERDE, input.Dicas.texto("Setas para selecionar  ·  J para confirmar  ·  K para fechar"), 16, 242);
        } finally {
            p.dispose();
        }
    }

    private static void moldura(Graphics g, Rectangle area, boolean selecionada) {
        g.setColor(PLACA);
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(selecionada ? AMBAR : ACO);
        g.drawRect(area.x, area.y, area.width - 1, area.height - 1);
    }

    private static void centralizar(Graphics g, Color cor, String valor, Rectangle area, int y) {
        texto(g, cor, valor, area.x + (area.width - g.getFontMetrics().stringWidth(valor)) / 2, y);
    }

    private static void texto(Graphics g, Color cor, String valor, int x, int y) {
        g.setColor(cor);
        g.drawString(valor, x, y);
    }
}
