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
        FERRO_REFORCADO("Ferro ref.", TipoItem.BARRA_FERRO_REFORCADO, 1, 0xb7c1ce, new ItemStack(TipoItem.BARRA_FERRO, 1),
                new ItemStack(TipoItem.PO_DE_CARVAO, 1)),
        ACO("Aço", TipoItem.ACO, 2, 0xc2d1d7, new ItemStack(TipoItem.BARRA_FERRO_REFORCADO, 1),
                new ItemStack(TipoItem.PO_DE_CARVAO, 1)),
        OURO("Ouro", TipoItem.OURO, 0, 0xf8cf32, new ItemStack(TipoItem.PEPITA_OURO, 1)),
        REFORCADO("Aço ref.", TipoItem.ACO_MELHORADO, 3, 0x718094, new ItemStack(TipoItem.ACO, 1),
                new ItemStack(TipoItem.PO_DE_COBRE, 1), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        ADAMANTITA("Adamantita", TipoItem.ADAMANTITA, 0, 0xe9ecfb, new ItemStack(TipoItem.ACO_MELHORADO, 1),
                new ItemStack(TipoItem.PO_DE_FERRO_PURO, 1), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        VENENITA("Venenita", TipoItem.ACO_MAGICO, 4, 0xba86ec, new ItemStack(TipoItem.MINERIO_VENENITA, 1)),
        DIAMANTITA("Diamantita", TipoItem.ACO_MALIGNO, 5, 0x3fbeeb, new ItemStack(TipoItem.MINERIO_DIAMANTITA, 1)),
        DRAGONITA("Dragônico", TipoItem.DRAGONITA, 0, 0xd74d64, new ItemStack(TipoItem.MINERIO_DRAGONICO, 1)),
        CURA("Cura lendária", TipoItem.ACO_LENDARIO, 6, 0x6bd94f, new ItemStack(TipoItem.DRAGONITA, 1),
                new ItemStack(TipoItem.PO_DE_FERRO_PURO, 2), new ItemStack(TipoItem.PO_DE_RUBI, 2)),
        SUPREMO("Supremo", TipoItem.SUPREMO, 0, 0xf8dd31, ingredientesSupremo()),
        DEUSES("Dos deuses", TipoItem.LENDARIO_DOS_DEUSES, 0, 0xfff0ab, new ItemStack(TipoItem.SUPREMO, 1),
                new ItemStack(TipoItem.OURO, 1), new ItemStack(TipoItem.DRAGONITA, 1), new ItemStack(TipoItem.ACO_LENDARIO, 1));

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
    private static final int LINHAS_VISIVEIS = 6;
    private static final TipoItem[] EQUIPAMENTOS = {TipoItem.MACHADO, TipoItem.PICARRETA,
            TipoItem.MARRETA, TipoItem.ENXADA, TipoItem.SERROTE, TipoItem.ESPADA, TipoItem.MACA_DE_GUERRA};
    private static final String[] COLUNAS = {"Fundir", "Machado", "Picareta", "Marreta", "Enxada", "Serrote", "Espada", "Maça"};
    private static final int PAINEL_RECEITAS = 389;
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
    private int primeiraLinha;
    private String aviso = "";

    MenuForja(InventoryMenu dono) { this.dono = dono; }

    private static ItemStack[] ingredientesSupremo() {
        return java.util.stream.Stream.of(TipoItem.BARRA_FERRO, TipoItem.BARRA_FERRO_REFORCADO, TipoItem.BARRA_COBRE,
                TipoItem.ACO, TipoItem.BRONZE, TipoItem.OURO, TipoItem.ACO_MELHORADO, TipoItem.ADAMANTITA,
                TipoItem.ACO_MAGICO, TipoItem.ACO_MALIGNO, TipoItem.DRAGONITA, TipoItem.ACO_LENDARIO)
                .map(tipo -> new ItemStack(tipo, 1)).toArray(ItemStack[]::new);
    }

    boolean estaAberto() { return forja != null; }

    void abrir(ForjaRustica selecionada) {
        forja = selecionada;
        linha = coluna = primeiraLinha = 0;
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
            case KeyEvent.VK_PAGE_UP -> selecionar(Math.max(0, linha - LINHAS_VISIVEIS), coluna);
            case KeyEvent.VK_PAGE_DOWN -> selecionar(Math.min(LIGAS.length - 1, linha + LINHAS_VISIVEIS), coluna);
            default -> { }
        }
    }

    private void selecionar(int novaLinha, int novaColuna) {
        linha = Math.floorMod(novaLinha, LIGAS.length);
        coluna = LIGAS[linha].nivel == 0 ? 0 : Math.floorMod(novaColuna, COLUNAS.length);
        primeiraLinha = Math.clamp(primeiraLinha, Math.max(0, linha - LINHAS_VISIVEIS + 1),
                Math.min(linha, LIGAS.length - LINHAS_VISIVEIS));
        aviso = "";
        Audio.tocarDirecional();
    }

    void clicar(int x, int y) {
        if (botao().contains(x, y)) {
            confirmar();
            return;
        }
        if (setaPagina(false).contains(x, y) || setaPagina(true).contains(x, y)) {
            int passo = setaPagina(true).contains(x, y) ? LINHAS_VISIVEIS : -LINHAS_VISIVEIS;
            selecionar(Math.clamp(linha + passo, 0, LIGAS.length - 1), coluna);
            return;
        }
        for (int l = primeiraLinha; l < primeiraLinha + LINHAS_VISIVEIS; l++) {
            int colunas = LIGAS[l].nivel == 0 ? 1 : COLUNAS.length;
            for (int c = 0; c < colunas; c++) {
                if (celula(l, c).contains(x, y)) selecionar(l, c);
            }
        }
    }

    private ItemStack[] materiais(Liga liga) {
        return coluna == 0 ? liga.materiais : new ItemStack[] {
                new ItemStack(liga.metal, coluna >= 6 ? 3 : 2), new ItemStack(TipoItem.MADEIRA, 1)};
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
    private Rectangle celula(int l, int c) { return new Rectangle(x() + 85 + c * 37, y() + 74 + (l - primeiraLinha) * 29, 32, 27); }
    private Rectangle setaPagina(boolean avancar) { return new Rectangle(x() + (avancar ? 365 : 312), y() + 249, 16, 16); }
    private Rectangle botao() { return new Rectangle(xDetalhes() + 132, y() + 232, 32, 20); }

    void render(Graphics g) {
        if (!estaAberto()) return;
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 165));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenharPergaminho(desenho, x(), PAINEL_RECEITAS);
            desenharPergaminho(desenho, xDetalhes(), PAINEL_DETALHES);
            desenho.drawImage(FAIXA, x() + (PAINEL_RECEITAS - FAIXA.getWidth()) / 2, y() + 20, null);
            desenho.setFont(TITULO);
            desenho.setColor(TEXTO);
            centro(desenho, "FORJA RÚSTICA", new Rectangle(x(), y(), PAINEL_RECEITAS, ALTURA), y() + 37);
            desenho.setFont(FONTE.deriveFont(8.0f));
            for (int c = 0; c < COLUNAS.length; c++) {
                centro(desenho, COLUNAS[c], celula(primeiraLinha, c), y() + 68);
            }
            desenho.setFont(FONTE);
            for (int l = primeiraLinha; l < primeiraLinha + LINHAS_VISIVEIS; l++) {
                Liga liga = LIGAS[l];
                desenho.setColor(TEXTO);
                desenho.drawString(liga.nome, x() + 16, celula(l, 0).y + 20);
                for (int c = 0; c < (liga.nivel == 0 ? 1 : COLUNAS.length); c++) {
                    Rectangle area = celula(l, c);
                    desenho.drawImage(SLOT, area.x, area.y, area.width, area.height, null);
                    TipoItem tipo = c == 0 ? liga.metal : EQUIPAMENTOS[c - 1];
                    int tamanho = c == 0 ? 22 : 16;
                    graficos.SpritePixel.desenhar(desenho, graficos.ArteForja.equipamento(tipo, liga.nivel),
                            area.x + (area.width - tamanho) / 2, area.y + (area.height - tamanho) / 2,
                            tamanho, tamanho, null);
                    if (c > 0) {
                        desenho.setColor(liga.cor);
                        desenho.fillRect(area.x + 24, area.y + 21, 4, 2);
                    }
                }
            }
            SeletorAnimado.desenhar(desenho, celula(linha, coluna), Color.YELLOW);
            desenho.setColor(TEXTO);
            desenho.drawString("Setas / WASD  •  J confirmar  •  K sair", x() + 17, y() + 253);
            centro(desenho, "◀", setaPagina(false), y() + 261);
            centro(desenho, "▶", setaPagina(true), y() + 261);
            desenho.drawString((linha + 1) + "/" + LIGAS.length, x() + 333, y() + 261);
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
        int tamanhoProduto = coluna == 0 ? 22 : 16;
        graficos.SpritePixel.desenhar(g, graficos.ArteForja.equipamento(produto, liga.nivel),
                x + 95 - tamanhoProduto / 2, y() + 87 - tamanhoProduto / 2, tamanhoProduto, tamanhoProduto, null);
        g.setFont(TITULO);
        g.setColor(TEXTO);
        centro(g, nomeNaForja(produto), painel, y() + 121);
        g.setFont(FONTE);
        if (coluna > 0) centro(g, nomeNaForja(liga.metal) + "  •  Nível " + liga.nivel, painel, y() + 138);
        g.setColor(SEPARADOR);
        g.drawLine(x + 14, y() + 148, x + PAINEL_DETALHES - 15, y() + 148);
        ItemStack[] custo = materiais(liga);
        boolean compacto = custo.length > 4;
        if (compacto) g.setFont(FONTE.deriveFont(8.0f));
        for (int i = 0; i < custo.length; i++) {
            ItemStack material = custo[i];
            int px = compacto ? x + 12 + (i / 6) * 85 : x + 15;
            int py = y() + 158 + (compacto ? i % 6 * 12 : i * 18);
            TipoItem tipo = material.getTipo();
            int disponivel = dono.getInventory().contarMaterial(tipo);
            int necessario = material.getQuantidade();
            int icone = compacto ? 10 : 18;
            g.drawImage(tipo.getSprite(), px, py, icone, icone, null);
            g.setColor(TEXTO);
            String nome = nomeNaForja(tipo);
            if (compacto) nome = nomeCurtoDoMaterial(tipo, nome);
            g.drawString(nome, px + icone + 3, py + icone - 2);
            String quantidade = disponivel + "/" + necessario;
            g.setColor(disponivel < necessario ? FALTANDO : TEXTO);
            g.drawString(quantidade, (compacto ? px + 79 : x + 173) - g.getFontMetrics().stringWidth(quantidade),
                    py + icone - 2);
        }
        g.setFont(FONTE);
        g.setColor(TEXTO);
        g.drawString(coluna == 0 ? "Fundir" : "Forjar", x + 86, y() + 246);
        Rectangle acao = botao();
        g.drawImage(CONFIRMAR, acao.x, acao.y, null);
    }

    private static String nomeNaForja(TipoItem item) {
        return item.getNome().replaceFirst("^LINGOTE (DE )?", "");
    }

    private static String nomeCurtoDoMaterial(TipoItem tipo, String nome) {
        return switch (tipo) {
            case BARRA_FERRO_REFORCADO -> "FERRO REF.";
            case ACO_MELHORADO -> "AÇO REF.";
            case ACO_LENDARIO -> "CURA LEND.";
            default -> nome;
        };
    }

    private void centro(Graphics g, String texto, Rectangle area, int y) {
        g.drawString(texto, area.x + (area.width - g.getFontMetrics().stringWidth(texto)) / 2, y);
    }
}
