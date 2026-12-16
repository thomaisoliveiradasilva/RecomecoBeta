package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import main.Game;

final class MenuMissoes {
    static final int LARGURA = 560;
    static final int ALTURA = 336;
    static final Color TINTA = new Color(60, 40, 25);
    static final Color OURO = new Color(250, 217, 142);
    private static final long PERIODO_EXCLAMACAO = 800_000_000L;
    private static final BufferedImage EXCLAMACAO = new Spritsheet("/res/items/TODOS OS ITENS-.png")
            .getSprite(144, 96, 16, 16);
    static final BufferedImage FUNDO = new Spritsheet("/res/menus/inventario.png")
            .getSprite(2304, 352, LARGURA, ALTURA);
    private static final Missao[] MISSOES = Missao.values();
    private final BufferedImage[] imagens = new BufferedImage[MISSOES.length];

    private final Inventory inventory;
    private int selecionada;
    private boolean confirmandoResgate;
    private boolean botaoVerde;

    void cancelarResgate() {
        confirmandoResgate = false;
    }

    boolean estaConfirmandoResgate() {
        return confirmandoResgate;
    }

    private void abrirResgate() {
        if (!inventory.getEconomia().podeResgatar(MISSOES[selecionada])) return;
        confirmandoResgate = true;
        botaoVerde = false;
        Audio.tocarConfirmar();
    }

    private void confirmarResgate(boolean resgatar) {
        if (resgatar && inventory.getEconomia().resgatar(MISSOES[selecionada])) {
            inventory.getExperiencia().acumular(10);
            Audio.tocarSim();
        } else if (!resgatar) {
            Audio.tocarCancelar();
        }
        cancelarResgate();
    }

    private Rectangle botaoResgate(boolean verde) {
        return new Rectangle(x() + (verde ? 196 : 124), y() + 160, 56, 23);
    }

    MenuMissoes(Inventory inventory) {
        this.inventory = inventory;
    }

    void receberTecla(int tecla) {
        if (confirmandoResgate) {
            switch (tecla) {
                case KeyEvent.VK_A, KeyEvent.VK_LEFT -> botaoVerde = false;
                case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> botaoVerde = true;
                case KeyEvent.VK_J -> confirmarResgate(botaoVerde);
            }
            return;
        }
        if (tecla == KeyEvent.VK_J) {
            abrirResgate();
            return;
        }
        int linha = selecionada % 5;
        int coluna = selecionada / 5;
        switch (tecla) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> linha = Math.max(0, linha - 1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> linha = Math.min(4, linha + 1);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> coluna = 0;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> coluna = 1;
        }
        selecionar(coluna * 5 + linha);
    }

    double centroDaSelecao() { return slot(selecionada).getCenterX(); }

    boolean estaNaPrimeiraLinha() {
        return selecionada % 5 == 0;
    }

    boolean clicar(int x, int y) {
        if (confirmandoResgate) {
            if (botaoResgate(false).contains(x, y)) confirmarResgate(false);
            else if (botaoResgate(true).contains(x, y)) confirmarResgate(true);
            return true;
        }
        for (int i = 0; i < MISSOES.length; i++) {
            if (!slot(i).contains(x, y)) continue;
            selecionar(i);
            abrirResgate();
            return true;
        }
        return false;
    }

    private void selecionar(int indice) {
        if (indice == selecionada) return;
        selecionada = indice;
        Audio.tocarDirecional();
    }

    static int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    static int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }

    private Rectangle slot(int indice) {
        return new Rectangle(x() + 32 + 160 * (indice / 5), y() + 67 + 33 * (indice % 5), 152, 31);
    }

    static void desenharFundo(Graphics g, String titulo) {
        desenharFundo(g, titulo, true);
    }

    private static void desenharFundo(Graphics g, String titulo, boolean escurecer) {
        if (escurecer) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        }
        g.drawImage(FUNDO, x(), y(), null);
        g.setColor(TINTA);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString(titulo, x() + 189 - g.getFontMetrics().stringWidth(titulo) / 2, y() + 49);
    }

    static void desenharSeta(Graphics g, int x, int y) {
        g.setColor(TINTA);
        g.fillPolygon(new int[] {x - 1, x + 8, x - 1}, new int[] {y - 6, y, y + 6}, 3);
        g.setColor(OURO);
        g.fillPolygon(new int[] {x, x + 6, x}, new int[] {y - 4, y, y + 4}, 3);
    }

    static void desenharExclamacao(Graphics g, int x, int y) {
        double fase = Math.floorMod(System.nanoTime(), PERIODO_EXCLAMACAO) / (double) PERIODO_EXCLAMACAO;
        int salto = (int) Math.round(2 * (1 - Math.cos(fase * 2 * Math.PI)));
        g.drawImage(EXCLAMACAO, x, y - salto, null);
    }

    static void desenharImagem(Graphics g, BufferedImage imagem, int x, int y, int largura, int altura) {
        double escala = Math.min(largura / (double) imagem.getWidth(), altura / (double) imagem.getHeight());
        int w = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
        g.drawImage(imagem, x + (largura - w) / 2, y + (altura - h) / 2, w, h, null);
    }

    private void renderResgate(Graphics g, Missao missao) {
        g.setColor(new Color(0, 0, 0, 115));
        g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        int px = x() + 64;
        int py = y() + 108;
        g.setColor(new Color(225, 203, 163));
        g.fillRect(px, py, 248, 89);
        g.setColor(TINTA);
        g.drawRect(px, py, 247, 88);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.drawString("Resgatar recompensa?", px + 14, py + 22);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.drawString(missao.titulo + "  •  " + Economia.formatarMoedas(missao.recompensa), px + 14, py + 40);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        for (boolean verde : new boolean[] {false, true}) {
            Rectangle botao = botaoResgate(verde);
            g.setColor(verde ? new Color(0x326342) : new Color(0x794838));
            g.fillRect(botao.x, botao.y, botao.width, botao.height);
            g.setColor(TINTA);
            g.drawRect(botao.x, botao.y, botao.width - 1, botao.height - 1);
            String rotulo = verde ? "Sim" : "Não";
            g.setColor(Color.WHITE);
            g.drawString(rotulo, botao.x + (botao.width - g.getFontMetrics().stringWidth(rotulo)) / 2, botao.y + 16);
        }
        graficos.SeletorAnimado.desenhar(g, botaoResgate(botaoVerde));
    }

    void render(Graphics g, boolean janelaSeparada, boolean foco) {
        Graphics desenho = g.create();
        try {
            desenharFundo(desenho, "Missões", janelaSeparada);
            Economia economia = inventory.getEconomia();
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            var medidasTitulo = desenho.getFontMetrics();
            for (int i = 0; i < MISSOES.length; i++) {
                Rectangle slot = slot(i);
                Missao missao = MISSOES[i];
                boolean concluida = economia.progresso(missao) >= missao.meta;
                int centroY = slot.y + slot.height / 2;
                if (foco && i == selecionada) desenharSeta(desenho, slot.x + 6, centroY);
                desenho.setColor(concluida ? new Color(168, 235, 166) : OURO);
                desenho.drawString(missao.titulo, slot.x + 18,
                        centroY + (medidasTitulo.getAscent() - medidasTitulo.getDescent()) / 2);
                if (economia.podeResgatar(missao)) {
                    desenharExclamacao(desenho, slot.x + slot.width - 19, slot.y + 7);
                }
            }

            Missao missao = MISSOES[selecionada];
            int progresso = economia.progresso(missao);
            int px = x() + 399;
            int larguraConteudo = 128;
            desenho.setColor(TINTA);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            desenho.drawString("Como fazer", px, y() + 31);
            if (imagens[selecionada] == null) imagens[selecionada] = missao.imagem.get();
            desenharImagem(desenho, imagens[selecionada], px, y() + 42, larguraConteudo, 56);
            var materiais = missao.materiais();
            for (int i = 0; i < materiais.length; i++)
                desenharImagem(desenho, materiais[i].getSprite(), px + i * 23, y() + 103, 18, 16);

            desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            String recompensa = "Recompensa  " + missao.recompensa + " moedas";
            String maiorLinha = recompensa;
            var medidasDetalhes = desenho.getFontMetrics();
            for (String detalhe : missao.detalhes) {
                if (medidasDetalhes.stringWidth(detalhe) > medidasDetalhes.stringWidth(maiorLinha)) maiorLinha = detalhe;
            }
            while (desenho.getFontMetrics().stringWidth(maiorLinha) > larguraConteudo) {
                desenho.setFont(desenho.getFont().deriveFont(desenho.getFont().getSize2D() - 1));
            }
            for (int i = 0; i < missao.detalhes.length; i++)
                desenho.drawString(missao.detalhes[i], px, y() + 130 + i * 15);
            desenho.drawString("Progresso  " + progresso + " / " + missao.meta, px, y() + 219);
            desenho.drawString(recompensa, px, y() + 237);
            boolean pendente = economia.podeResgatar(missao);
            if (pendente) {
                Hotbar.desenharFundoPainel(desenho, px, y() + 242, 114, 20);
                desenharExclamacao(desenho, px + 5, y() + 246);
                desenho.drawString("Missão cumprida", px + 24, y() + 255);
            } else {
                desenho.drawString(progresso == missao.meta ? "Resgatada" : "Em andamento", px, y() + 255);
            }

            if (foco) {
                desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                desenho.drawString(missao.descricao, x() + 12, y() + 307);
                String ajuda = pendente ? "J / A ou clique para resgatar" : "K / B para voltar";
                desenho.drawString(ajuda, x() + 12, y() + 322);
            }
            if (confirmandoResgate) renderResgate(desenho, missao);
        } finally {
            desenho.dispose();
        }
    }
}

