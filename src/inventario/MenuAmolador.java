package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.concurrent.ThreadLocalRandom;

import audios.Audio;
import graficos.SeletorAnimado;
import graficos.SpritePixel;
import main.Game;
import objetos.Amolador;

final class MenuAmolador {
    private static final Rectangle ENCAIXE = new Rectangle(438, 121, 48, 45);
    private static final int NOTA_TICKS = 57;
    private static final int INICIO_JANELA = 30;
    private static final int FIM_JANELA = 55;
    private static final Color TINTA = MenuMissoes.TINTA;
    private static final Color OURO = MenuMissoes.OURO;
    private static final Color VERDE = new Color(0x88dc9a);
    private static final Color VERMELHO = new Color(0xf28376);
    private static final Font TEXTO = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    private static final Font TITULO = TEXTO.deriveFont(Font.BOLD);
    private static final Font SETAS = TITULO.deriveFont(20f);
    private static final String[] DIRECOES = {"↑", "↓", "←", "→"};

    private final InventoryMenu menu;
    private Amolador maquina;
    private InventoryArea foco;
    private int indice;
    private boolean segurandoU;
    private int nota = -1;
    private int tempoNota;
    private int intervalo;
    private int quadro;
    private int tempoResposta;
    private boolean acertou;
    private String aviso;

    MenuAmolador(InventoryMenu menu) { this.menu = menu; }

    synchronized void abrir(Amolador amolador) {
        maquina = amolador;
        foco = InventoryArea.MOCHILA;
        indice = 0;
        nota = -1;
        intervalo = tempoResposta = quadro = 0;
        segurandoU = false;
        aviso = "";
    }

    synchronized boolean estaAberto() { return maquina != null; }

    synchronized void fechar() {
        if (maquina != null) maquina.definirGiro(0);
        maquina = null;
        segurandoU = false;
    }

    synchronized ItemStack ferramenta() { return maquina == null ? null : maquina.getFerramenta(); }

    synchronized void definirFerramenta(ItemStack ferramenta) {
        maquina.definirFerramenta(ferramenta);
        nota = -1;
        intervalo = tempoResposta = 0;
        aviso = "";
    }

    synchronized void soltarU() { segurandoU = false; }

    synchronized void tick() {
        if (maquina == null || !girando()) return;
        maquina.definirGiro(++quadro);
        if (tempoResposta > 0) tempoResposta--;
        if (intervalo > 0) {
            intervalo--;
            return;
        }
        if (nota < 0) {
            nota = ThreadLocalRandom.current().nextInt(DIRECOES.length);
            tempoNota = 0;
        } else if (++tempoNota >= NOTA_TICKS) {
            responder(false);
        }
    }

    private boolean girando() {
        return segurandoU && ferramenta() != null && maquina.getAcertos() < Amolador.META;
    }

    synchronized void tecla(int tecla) {
        if (maquina == null) return;
        if (tecla == KeyEvent.VK_U) {
            if (ferramenta() == null || menu.itemNoCursor() != null) {
                aviso = "Coloque uma ferramenta no encaixe.";
            } else {
                aviso = "";
                segurandoU = true;
            }
            return;
        }
        int direcao = switch (tecla) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> 0;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> 1;
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> 2;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> 3;
            default -> -1;
        };
        if (girando()) {
            if (direcao >= 0 && nota >= 0)
                responder(direcao == nota && tempoNota >= INICIO_JANELA && tempoNota <= FIM_JANELA);
            return;
        }
        if (direcao >= 0) mover(direcao);
        else if (tecla == KeyEvent.VK_TAB) selecionar(foco == InventoryArea.AMOLADOR ? InventoryArea.MOCHILA : InventoryArea.AMOLADOR, 0);
        else if (tecla == KeyEvent.VK_J || tecla == KeyEvent.VK_ENTER) confirmar();
        else if (tecla == KeyEvent.VK_I && foco != InventoryArea.AMOLADOR) menu.pegarUmItem(foco, indice);
    }

    private void responder(boolean sucesso) {
        tempoResposta = 20;
        acertou = sucesso;
        nota = -1;
        intervalo = 12;
        if (sucesso) {
            maquina.registrarAcerto();
            Audio.tocarSim();
            if (maquina.getAcertos() == Amolador.META) segurandoU = false;
        } else {
            Audio.tocarCancelar();
        }
    }

    private void mover(int direcao) {
        int dx = direcao == 2 ? -1 : direcao == 3 ? 1 : 0;
        int dy = direcao == 0 ? -1 : direcao == 1 ? 1 : 0;
        if (foco == InventoryArea.AMOLADOR) {
            if (dx < 0) selecionar(InventoryArea.MOCHILA, BackpackGrid.COLUNAS - 1);
        } else if (foco == InventoryArea.MOCHILA) {
            int linha = indice / BackpackGrid.COLUNAS;
            int coluna = indice % BackpackGrid.COLUNAS;
            if (dx > 0 && coluna == BackpackGrid.COLUNAS - 1) selecionar(InventoryArea.AMOLADOR, 0);
            else if (dy > 0 && linha == BackpackGrid.LINHAS - 1) selecionar(InventoryArea.HOTBAR, Math.min(coluna,menu.getHotbar().capacidade()-1));
            else selecionar(foco, Math.clamp(linha + dy, 0, BackpackGrid.LINHAS - 1) * BackpackGrid.COLUNAS
                    + Math.clamp(coluna + dx, 0, BackpackGrid.COLUNAS - 1));
        } else {
            if (dy < 0) selecionar(InventoryArea.MOCHILA, (BackpackGrid.LINHAS - 1) * BackpackGrid.COLUNAS
                    + Math.min(indice, BackpackGrid.COLUNAS - 1));
            else if (dx > 0 && indice == menu.getHotbar().capacidade() - 1) selecionar(InventoryArea.AMOLADOR, 0);
            else selecionar(foco, Math.clamp(indice + dx, 0, menu.getHotbar().capacidade() - 1));
        }
    }

    private void selecionar(InventoryArea area, int slot) {
        if (foco != area || indice != slot) Audio.tocarDirecional();
        foco = area;
        indice = slot;
        aviso = "";
    }

    private void confirmar() {
        if (foco == InventoryArea.AMOLADOR && !Amolador.aceita(menu.itemNoCursor())) {
            aviso = "Use uma ferramenta por vez. Separe a pilha com I.";
            return;
        }
        menu.confirmarSlot(foco, indice);
    }

    synchronized void clicar(int x, int y, boolean dividir) {
        if (girando()) return;
        x -= (Game.CANVASWIDTH - MenuLojaVovo.FUNDO.getWidth()) / 2;
        y -= (Game.CANVASHEIGHT - MenuLojaVovo.FUNDO.getHeight()) / 2;
        if (ENCAIXE.contains(x, y)) {
            selecionar(InventoryArea.AMOLADOR, 0);
            if (!dividir) confirmar();
            return;
        }
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            if (!MenuLojaVovo.slotMochilaAmolador(i).contains(x, y)) continue;
            selecionar(InventoryArea.MOCHILA, i);
            tocarSlot(dividir);
            return;
        }
        for (int i = 0; i < menu.getHotbar().capacidade(); i++) {
            if (!MenuLojaVovo.slotHotbarAmolador(i).contains(x, y)) continue;
            selecionar(InventoryArea.HOTBAR, i);
            tocarSlot(dividir);
            return;
        }
    }

    private void tocarSlot(boolean dividir) {
        if (dividir) menu.pegarUmItem(foco, indice);
        else confirmar();
    }

    synchronized void render(Graphics g) {
        if (maquina == null) return;
        Graphics p = g.create();
        try {
            p.setColor(new Color(0, 0, 0, 150));
            p.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            p.translate((Game.CANVASWIDTH - MenuLojaVovo.FUNDO.getWidth()) / 2,
                    (Game.CANVASHEIGHT - MenuLojaVovo.FUNDO.getHeight()) / 2);
            SpritePixel.desenhar(p, MenuLojaVovo.FUNDO, 0, 0, null);
            p.setFont(TITULO);
            p.setColor(TINTA);
            centralizar(p, "Amolador", 186, 17);
            p.setColor(OURO);
            p.drawString("Mochila", 40, 43);
            p.setColor(TINTA);
            p.drawString("Hotbar", 29, 219);
            menu.getHotbar().mascarar(p,29,223);
            desenharInventario(p);
            desenharPista(p);
            desenharFerramenta(p);
            p.setColor(TINTA);
            p.setFont(TEXTO);
            TeclasMenu.linha(p,aviso.isEmpty() ? input.Dicas.texto("J move  ·  I divide  ·  Tab troca de lado  ·  K volta") : aviso, 12, 302);
            TeclasMenu.linha(p,input.Dicas.texto("Segure U / Y e acerte a direção quando a seta chegar à faixa."), 12, 322);
            if (!girando()) {
                Rectangle selecao = foco == InventoryArea.AMOLADOR ? ENCAIXE
                        : foco == InventoryArea.MOCHILA ? MenuLojaVovo.slotMochilaAmolador(indice) : MenuLojaVovo.slotHotbarAmolador(indice);
                SeletorAnimado.desenhar(p, selecao, OURO);
                menu.desenharItemEmMovimento(p, selecao);
            }
        } finally {
            p.dispose();
        }
    }

    private void desenharInventario(Graphics g) {
        var mochila = menu.getInventory().getCursor().getMochila();
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            Rectangle slot = MenuLojaVovo.slotMochilaAmolador(i);
            menu.desenharItemMochila(g, mochila.getItem(i), slot.x, slot.y);
        }
        for (int i = 0; i < menu.getHotbar().capacidade(); i++) {
            Rectangle slot = MenuLojaVovo.slotHotbarAmolador(i);
            menu.desenharItemHotbar(g, menu.getHotbar().getItem(i), slot.x, slot.y);
        }
    }

    private void desenharPista(Graphics g) {
        g.setColor(new Color(0x3b2932));
        g.fillRect(188, 33, 154, 178);
        g.setColor(TINTA);
        g.drawRect(188, 33, 153, 177);
        g.setColor(new Color(0x5c4247));
        for (int i = 1; i < DIRECOES.length; i++) g.drawLine(191 + i * 37, 38, 191 + i * 37, 204);
        int faixaY = yNota(INICIO_JANELA) - 15;
        g.setColor(new Color(0x506355));
        g.fillRect(191, faixaY, 148, yNota(FIM_JANELA) - faixaY + 4);
        g.setColor(VERDE);
        g.drawLine(191, faixaY, 338, faixaY);
        g.setFont(SETAS);
        for (int i = 0; i < DIRECOES.length; i++) {
            g.setColor(new Color(0xbdafa0));
            centralizar(g, DIRECOES[i], 210 + i * 37, 198);
        }
        if (nota >= 0) {
            g.setColor(OURO);
            centralizar(g, DIRECOES[nota], 210 + nota * 37, yNota(tempoNota));
        }
        if (tempoResposta > 0) {
            g.setFont(TITULO);
            g.setColor(acertou ? VERDE : VERMELHO);
            centralizar(g, acertou ? "Acerto" : "Tente de novo", 265, 52);
        }
    }

    private static int yNota(int tempo) { return 60 + tempo * 134 / NOTA_TICKS; }

    private void desenharFerramenta(Graphics g) {
        g.setFont(TITULO);
        g.setColor(TINTA);
        centralizar(g, "Ferramenta", 462, 32);
        Amolador.desenhar(g, 434, 49, quadro);
        g.setColor(new Color(0x4d3436));
        g.fillRect(ENCAIXE.x, ENCAIXE.y, ENCAIXE.width, ENCAIXE.height);
        g.setColor(OURO);
        g.drawRect(ENCAIXE.x, ENCAIXE.y, ENCAIXE.width - 1, ENCAIXE.height - 1);
        ItemStack item = ferramenta();
        if (item != null) MenuMissoes.desenharImagem(g, item.getIcone(), ENCAIXE.x + 8, ENCAIXE.y + 5, 32, 30);
        int acertos = maquina.getAcertos();
        g.setColor(TINTA);
        centralizar(g, acertos + " / " + Amolador.META + " acertos", 462, 185);
        for (int i = 0; i < Amolador.META; i++) {
            g.setColor(i < acertos ? new Color(0x449a64) : new Color(0x806d57));
            g.fillRect(405 + i * 12, 195, 10, 6);
        }
        g.setColor(TINTA);
        g.setFont(TEXTO);
        if (item == null) centralizar(g, "Encaixe uma ferramenta", 462, 225);
        else if (acertos == Amolador.META) {
            centralizar(g, "Ferramenta afiada", 462, 225);
            centralizar(g, input.Dicas.texto("Retire com J ou clique"), 462, 243);
        } else centralizar(g, girando() ? "Acerte as setas na faixa" : input.Dicas.texto("Segure U / Y para girar"), 462, 225);
    }

    private static void centralizar(Graphics g, String texto, int x, int y) {
        g.drawString(texto, x - g.getFontMetrics().stringWidth(texto) / 2, y);
    }
}
