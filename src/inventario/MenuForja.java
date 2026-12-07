package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.SeletorAnimado;
import graficos.Spritsheet;
import items.TipoItem;
import main.Game;
import plataformaTiles.ForjaRustica;

final class MenuForja {
    private enum Liga {
        ACO("Aço", TipoItem.ACO, 2, 0xc2d1d7, new ItemStack(TipoItem.BARRA_FERRO, 1),
                new ItemStack(TipoItem.PO_DE_CARVAO, 1)),
        REFORCADO("Reforçado", TipoItem.ACO_MELHORADO, 3, 0xf4c288, new ItemStack(TipoItem.ACO, 1),
                new ItemStack(TipoItem.PO_DE_COBRE, 1), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        MAGICO("Mágico", TipoItem.ACO_MAGICO, 4, 0xaab2ff, new ItemStack(TipoItem.ACO_MELHORADO, 1),
                new ItemStack(TipoItem.PO_DE_RUBI, 1)),
        MALIGNO("Maligno", TipoItem.ACO_MALIGNO, 5, 0xf17990, new ItemStack(TipoItem.ACO_MAGICO, 1),
                new ItemStack(TipoItem.PO_DE_RUBI, 1), new ItemStack(TipoItem.PO_DE_CARVAO, 2));

        final String nome;
        final TipoItem metal;
        final int nivel;
        final Color cor;
        final ItemStack[] materiais;

        Liga(String nome, TipoItem metal, int nivel, int cor, ItemStack... materiais) {
            this.nome = nome;
            this.metal = metal;
            this.nivel = nivel;
            this.cor = new Color(cor);
            this.materiais = materiais;
        }
    }

    private static final Liga[] LIGAS = Liga.values();
    private static final TipoItem[] EQUIPAMENTOS = {TipoItem.MACHADO, TipoItem.PICARRETA,
            TipoItem.MARRETA, TipoItem.ESPADA, TipoItem.MACA_DE_GUERRA};
    private static final String[] COLUNAS = {"Fundir", "Machado", "Picareta", "Marreta", "Espada", "Maça"};
    private static final int PAINEL_RECEITAS = 344;
    private static final int PAINEL_DETALHES = 190;
    private static final int ESPACO_PAINEL = 8;
    private static final int LARGURA = PAINEL_RECEITAS + ESPACO_PAINEL + PAINEL_DETALHES;
    private static final int ALTURA = 282;
    private static final Color TEXTO = InventoryMenu.TINTA_DETALHES_ITEM;
    private static final Color SEPARADOR = new Color(0x81664c);
    private static final Color FALTANDO = new Color(0x8b2d20);
    private static final Font TITULO = InventoryMenu.FONTE_TITULO;
    private static final Font FONTE = InventoryMenu.FONTE_DETALHES_ITEM;
    private static final Spritsheet INVENTARIO = new Spritsheet("/res/menus/inventario.png");
    private static final BufferedImage PERGAMINHO = INVENTARIO.getSprite(384, 0, 165, ALTURA);
    private static final BufferedImage FAIXA = INVENTARIO.getSprite(48, 711, 282, 26);
    private static final BufferedImage CONFIRMAR = INVENTARIO.getSprite(861, 889, 32, 20);
    private static final BufferedImage SLOT = new Spritsheet("/res/menus/hotbar.png").getSprite(32, 273, 32, 31);
    private final InventoryMenu dono;
    private ForjaRustica forja;
    private int linha;
    private int coluna;
    private String aviso = "";

    MenuForja(InventoryMenu dono) { this.dono = dono; }

    boolean estaAberto() { return forja != null; }

    void abrir(ForjaRustica selecionada) {
        forja = selecionada;
        linha = coluna = 0;
        aviso = "";
    }

    void fechar() { forja = null; }

    void receberTecla(int tecla) {
        switch (tecla) {
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE, KeyEvent.VK_TAB -> dono.alternar();
            case KeyEvent.VK_J, KeyEvent.VK_ENTER -> confirmar();
            case KeyEvent.VK_W, KeyEvent.VK_UP -> selecionar(linha - 1, coluna);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> selecionar(linha + 1, coluna);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> selecionar(linha, coluna - 1);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> selecionar(linha, coluna + 1);
            default -> { }
        }
    }

    private void selecionar(int novaLinha, int novaColuna) {
        linha = Math.floorMod(novaLinha, LIGAS.length);
        coluna = Math.floorMod(novaColuna, COLUNAS.length);
        aviso = "";
        Audio.tocarDirecional();
    }

    void clicar(int x, int y) {
        if (botao().contains(x, y)) {
            confirmar();
            return;
        }
        for (int l = 0; l < LIGAS.length; l++) {
            for (int c = 0; c < COLUNAS.length; c++) {
                if (celula(l, c).contains(x, y)) selecionar(l, c);
            }
        }
    }

    private ItemStack[] materiais(Liga liga) {
        return coluna == 0 ? liga.materiais : new ItemStack[] {
                new ItemStack(liga.metal, coluna >= 4 ? 3 : 2), new ItemStack(TipoItem.MADEIRA, 1)};
    }

    private void confirmar() {
        if (forja == null || !forja.estaPronta() || forja.estaDestruido() || forja.estaQuebrando()
                || forja.estaMarcadoParaDesmontar()) {
            dono.alternar();
            return;
        }
        Liga liga = LIGAS[linha];
        var inventario = dono.getInventory();
        ItemStack[] custo = materiais(liga);
        boolean feito = coluna == 0 ? inventario.fabricar(liga.metal, custo) != null
                : inventario.forjarEquipamento(EQUIPAMENTOS[coluna - 1], liga.nivel, custo);
        if (feito) {
            aviso = coluna == 0 ? "Lingote guardado no inventário." : "Equipamento forjado e guardado.";
            Audio.tocarConfirmar();
        } else {
            aviso = inventario.temMateriais(custo) ? "Libere espaço para receber o item." : "Materiais insuficientes.";
        }
    }

    private int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    private int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }
    private int xDetalhes() { return x() + PAINEL_RECEITAS + ESPACO_PAINEL; }
    private Rectangle celula(int l, int c) { return new Rectangle(x() + 84 + c * 43, y() + 80 + l * 38, 32, 31); }
    private Rectangle botao() { return new Rectangle(xDetalhes() + 132, y() + 232, 32, 20); }

    void render(Graphics g) {
        if (!estaAberto()) return;
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 165));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenharPergaminho(desenho, x(), PAINEL_RECEITAS);
            desenharPergaminho(desenho, xDetalhes(), PAINEL_DETALHES);
            desenho.drawImage(FAIXA, x() + 31, y() + 20, null);
            desenho.setFont(TITULO);
            desenho.setColor(TEXTO);
            centro(desenho, "FORJA RÚSTICA", new Rectangle(x(), y(), PAINEL_RECEITAS, ALTURA), y() + 37);
            desenho.setFont(FONTE);
            for (int c = 0; c < COLUNAS.length; c++) {
                centro(desenho, COLUNAS[c], celula(0, c), y() + 73);
            }
            for (int l = 0; l < LIGAS.length; l++) {
                Liga liga = LIGAS[l];
                desenho.setColor(TEXTO);
                desenho.drawString(liga.nome, x() + 16, celula(l, 0).y + 20);
                for (int c = 0; c < COLUNAS.length; c++) {
                    Rectangle area = celula(l, c);
                    desenho.drawImage(SLOT, area.x, area.y, null);
                    TipoItem tipo = c == 0 ? liga.metal : EQUIPAMENTOS[c - 1];
                    desenho.drawImage(graficos.ArteForja.equipamento(tipo, liga.nivel), area.x + 8, area.y + 7, 16, 16, null);
                    if (c > 0) {
                        desenho.setColor(liga.cor);
                        desenho.fillRect(area.x + 24, area.y + 24, 4, 2);
                    }
                }
            }
            SeletorAnimado.desenhar(desenho, celula(linha, coluna), Color.YELLOW);
            desenho.setColor(TEXTO);
            desenho.drawString("Setas / WASD  •  J confirmar  •  K sair", x() + 17, y() + 253);
            if (!aviso.isEmpty()) {
                desenho.drawString(aviso, x() + 17, y() + 269);
            }
            desenharDetalhes(desenho);
        } finally {
            desenho.dispose();
        }
    }

    private void desenharPergaminho(Graphics g, int inicioX, int largura) {
        int fimX = inicioX + largura;
        int fimY = y() + ALTURA;
        int borda = 12;
        int origemFim = PERGAMINHO.getWidth();
        g.drawImage(PERGAMINHO, inicioX, y(), inicioX + borda, fimY, 0, 0, borda, ALTURA, null);
        g.drawImage(PERGAMINHO, inicioX + borda, y(), fimX - borda, fimY,
                borda, 0, origemFim - borda, ALTURA, null);
        g.drawImage(PERGAMINHO, fimX - borda, y(), fimX, fimY,
                origemFim - borda, 0, origemFim, ALTURA, null);
    }

    private void desenharDetalhes(Graphics g) {
        Liga liga = LIGAS[linha];
        int x = xDetalhes();
        Rectangle painel = new Rectangle(x, y(), PAINEL_DETALHES, ALTURA);
        TipoItem produto = coluna == 0 ? liga.metal : EQUIPAMENTOS[coluna - 1];
        g.drawImage(ForjaRustica.getPrevia(), x + 39, y() + 11, 112, 56, null);
        g.drawImage(SLOT, x + 79, y() + 72, null);
        g.drawImage(graficos.ArteForja.equipamento(produto, liga.nivel), x + 87, y() + 79, 16, 16, null);
        g.setFont(TITULO);
        g.setColor(TEXTO);
        centro(g, produto.getNome(), painel, y() + 121);
        g.setFont(FONTE);
        if (coluna > 0) centro(g, liga.metal.getNome() + "  •  Nível " + liga.nivel, painel, y() + 138);
        g.setColor(SEPARADOR);
        g.drawLine(x + 14, y() + 148, x + PAINEL_DETALHES - 15, y() + 148);
        int py = y() + 158;
        for (var material : materiais(liga)) {
            TipoItem tipo = material.getTipo();
            int disponivel = dono.getInventory().contarMaterial(tipo);
            int necessario = material.getQuantidade();
            g.drawImage(tipo.getSprite(), x + 15, py, 16, 16, null);
            g.setColor(TEXTO);
            g.drawString(tipo.getNome(), x + 36, py + 12);
            String quantidade = disponivel + "/" + necessario;
            g.setColor(disponivel < necessario ? FALTANDO : TEXTO);
            g.drawString(quantidade, x + 173 - g.getFontMetrics().stringWidth(quantidade), py + 12);
            py += 21;
        }
        g.setColor(TEXTO);
        g.drawString(coluna == 0 ? "Fundir" : "Forjar", x + 86, y() + 246);
        Rectangle acao = botao();
        g.drawImage(CONFIRMAR, acao.x, acao.y, null);
    }

    private void centro(Graphics g, String texto, Rectangle area, int y) {
        g.drawString(texto, area.x + (area.width - g.getFontMetrics().stringWidth(texto)) / 2, y);
    }
}
