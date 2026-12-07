package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import audios.Audio;
import graficos.SpritePixel;
import graficos.Spritsheet;
import items.TipoItem;
import main.Game;

final class MenuLojaVovo {
    private static final List<TipoItem> PRODUTOS = Arrays.stream(TipoItem.values())
            .filter(tipo -> Inventory.precoDeCompraNaLoja(tipo) > 0).toList();
    private static final BufferedImage FUNDO = new Spritsheet("/res/menus/inventario.png")
            .getSprite(2308, 352, 560, 336);
    private static final int COLUNAS = 2;
    private static final int LINHAS = 5;
    private static final int TOTAL_SLOTS = COLUNAS * LINHAS;
    private static final Rectangle ABA_COMPRA = new Rectangle(40, 235, 148, 28);
    private static final Rectangle ABA_VENDA = new Rectangle(200, 235, 148, 28);
    private static final Rectangle BOTAO_NEGOCIAR = new Rectangle(410, 231, 126, 32);
    private static final Font FONTE_ITEM = new Font(Font.SANS_SERIF, Font.BOLD, 9);
    private final Inventory inventario;
    private boolean vendendo;
    private boolean focoAbas;
    private boolean abaVendaApontada;
    private int selecao;
    private int inicio;
    private int quantidade = 1;
    private String aviso = "";

    MenuLojaVovo(Inventory inventario) {
        this.inventario = inventario;
    }

    private List<TipoItem> itens() {
        if (!vendendo) return PRODUTOS.stream().filter(tipo -> tipo.getNivelLivroMarceneiro() == 0
                || inventario.getExperiencia().podeLerLivro(tipo)).toList();
        return Arrays.stream(TipoItem.values()).filter(tipo -> inventario.contarItensParaVenda(tipo) > 0).toList();
    }

    private void modo(boolean venda) {
        if (vendendo != venda) {
            vendendo = venda;
            quantidade = 1;
            selecao = inicio = 0;
            aviso = "";
            Audio.tocarDirecional();
        }
        focoAbas = itens().isEmpty();
        abaVendaApontada = vendendo;
    }

    private void selecionar(int alvo, int tamanho) {
        int anterior = selecao;
        selecao = Math.max(0, Math.min(tamanho - 1, alvo));
        int linha = selecao / COLUNAS;
        int primeiraLinha = inicio / COLUNAS;
        if (linha < primeiraLinha) primeiraLinha = linha;
        if (linha >= primeiraLinha + LINHAS) primeiraLinha = linha - LINHAS + 1;
        int totalLinhas = (tamanho + COLUNAS - 1) / COLUNAS;
        inicio = Math.min(primeiraLinha, Math.max(0, totalLinhas - LINHAS)) * COLUNAS;
        if (selecao != anterior) {
            quantidade = 1;
            aviso = "";
            Audio.tocarDirecional();
        }
    }

    void receberTecla(int tecla) {
        List<TipoItem> lista = itens();
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> mover(-1, 0, lista.size());
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> mover(1, 0, lista.size());
            case KeyEvent.VK_W, KeyEvent.VK_UP -> mover(0, -1, lista.size());
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> mover(0, 1, lista.size());
            case KeyEvent.VK_U -> {
                if (!focoAbas) alternarQuantidade(lista);
            }
            case KeyEvent.VK_J -> {
                if (focoAbas) modo(abaVendaApontada);
                else negociar(lista);
            }
        }
    }

    private void mover(int dx, int dy, int tamanho) {
        if (focoAbas) {
            if (dx != 0 && abaVendaApontada != (dx > 0)) {
                abaVendaApontada = dx > 0;
                Audio.tocarDirecional();
            } else if (dy < 0 && tamanho > 0) {
                focoAbas = false;
                Audio.tocarDirecional();
            }
            return;
        }
        int coluna = selecao % COLUNAS + dx;
        int destino = selecao + dx + dy * COLUNAS;
        if (coluna >= 0 && coluna < COLUNAS && destino >= 0 && destino < tamanho) {
            selecionar(destino, tamanho);
        } else if (dy > 0) {
            focoAbas = true;
            abaVendaApontada = vendendo;
            Audio.tocarDirecional();
        }
    }

    private void alternarQuantidade(List<TipoItem> lista) {
        if (!vendendo || lista.isEmpty()) return;
        int max = inventario.contarItensParaVenda(lista.get(selecao));
        quantidade = quantidade == 1 ? Math.min(10, max) : quantidade < max ? max : 1;
    }

    private void negociar(List<TipoItem> lista) {
        if (lista.isEmpty()) return;
        TipoItem tipo = lista.get(selecao);
        if (!vendendo) {
            aviso = inventario.comprarNaLoja(tipo);
        } else {
            String resultado = inventario.vender(tipo, quantidade);
            int restantes = itens().size();
            selecionar(selecao, restantes);
            if (restantes == 0) {
                focoAbas = true;
                abaVendaApontada = true;
            }
            quantidade = 1;
            aviso = resultado;
        }
        if (aviso.startsWith("Compra concluída") || aviso.startsWith("Venda concluída")) Audio.tocarConfirmar();
    }

    private static int x() {
        return (Game.CANVASWIDTH - FUNDO.getWidth()) / 2;
    }

    private static int y() {
        return (Game.CANVASHEIGHT - FUNDO.getHeight()) / 2;
    }

    private static Rectangle slot(int i) {
        return new Rectangle(40 + i % COLUNAS * 160, 67 + i / COLUNAS * 33, 148, 31);
    }

    void clicar(int x, int y) {
        x -= x();
        y -= y();
        if (ABA_COMPRA.contains(x, y)) modo(false);
        else if (ABA_VENDA.contains(x, y)) modo(true);
        else if (BOTAO_NEGOCIAR.contains(x, y)) negociar(itens());
        else {
            List<TipoItem> lista = itens();
            for (int i = 0; i < TOTAL_SLOTS && i + inicio < lista.size(); i++) {
                if (slot(i).contains(x, y)) {
                    focoAbas = false;
                    selecionar(i + inicio, lista.size());
                    return;
                }
            }
        }
    }

    void render(Graphics g) {
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 150));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenho.translate(x(), y());
            SpritePixel.desenhar(desenho, FUNDO, 0, 0, null);
            desenho.setColor(MenuMissoes.TINTA);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            centralizar(desenho, "Loja da vovó", 195, 49);
            List<TipoItem> lista = itens();
            boolean exemplarSelecionado = false;
            for (int i = 0; i < TOTAL_SLOTS && i + inicio < lista.size(); i++) {
                Rectangle linha = slot(i);
                TipoItem tipo = lista.get(i + inicio);
                boolean exemplar = !vendendo && tipo.getNivelLivroMarceneiro() > 0 && inventario.temExemplar(tipo);
                int centroY = linha.y + linha.height / 2;
                if (i + inicio == selecao) {
                    exemplarSelecionado = exemplar;
                    if (!focoAbas) MenuMissoes.desenharSeta(desenho, linha.x + 5, centroY);
                }
                MenuMissoes.desenharImagem(desenho, tipo.getSprite(), linha.x + 17, centroY - 10, 21, 20);
                desenho.setColor(MenuMissoes.OURO);
                desenharNome(desenho, tipo.getNome(), linha.x + 42, linha.y + 13, 101);
                desenho.setFont(FONTE_ITEM);
                int preco = vendendo ? tipo.getValorVenda() : Inventory.precoDeCompraNaLoja(tipo);
                desenho.drawString(exemplar ? "Já adquirido" : Economia.formatarMoedas(preco), linha.x + 42, linha.y + 24);
            }
            desenho.setColor(MenuMissoes.TINTA);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            centralizar(desenho, vendendo ? "Comprar" : "▶ Comprar", (int) ABA_COMPRA.getCenterX(), 252);
            centralizar(desenho, vendendo ? "▶ Vender" : "Vender", (int) ABA_VENDA.getCenterX(), 252);
            if (focoAbas) graficos.SeletorAnimado.desenhar(desenho, abaVendaApontada ? ABA_VENDA : ABA_COMPRA,
                    MenuMissoes.TINTA);
            desenho.drawString("Saldo  " + inventario.getEconomia().saldo(), 410, 29);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            if (!lista.isEmpty()) {
                TipoItem tipo = lista.get(selecao);
                if (tipo.getNivelLivroMarceneiro() > 0) {
                    SpritePixel.desenhar(desenho, tipo.getSprite(), 457, 71, null);
                } else {
                    MenuMissoes.desenharImagem(desenho, tipo.getSprite(), 410, 51, 126, 72);
                }
                desenharNome(desenho, tipo.getNome(), 410, 129, 126);
                desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                if (vendendo) {
                    desenho.drawString("No inventário  " + inventario.contarItensParaVenda(tipo), 410, 148);
                    desenho.drawString("Quantidade  " + quantidade, 410, 168);
                    desenho.drawString("Total  " + Economia.formatarMoedas(quantidade * tipo.getValorVenda()), 410, 187);
                    desenho.drawString("U ou Y muda a quantidade", 410, 209);
                } else {
                    if (tipo.getNivelLivroMarceneiro() > 0) {
                        desenho.drawString(tipo.ehLivroSecretoMarceneiro() ? "Edição secreta"
                                : "Volume " + tipo.getNivelLivroMarceneiro(), 410, 148);
                    } else {
                        desenho.drawString("No inventário  " + inventario.contarMaterial(tipo), 410, 148);
                    }
                    desenho.drawString(exemplarSelecionado ? "Você já tem este volume."
                            : "Preço  " + Inventory.precoDeCompraNaLoja(tipo) + " moedas", 410, 170);
                }
                if (!exemplarSelecionado) {
                    desenho.drawRect(BOTAO_NEGOCIAR.x, BOTAO_NEGOCIAR.y, BOTAO_NEGOCIAR.width - 1, BOTAO_NEGOCIAR.height - 1);
                    centralizar(desenho, vendendo ? "J / A  Vender" : "J / A  Comprar",
                            (int) BOTAO_NEGOCIAR.getCenterX(), 250);
                }
            } else {
                desenho.drawString("Sem itens para vender.", 410, 148);
            }
            String ajuda = focoAbas ? "← → escolher aba   J / A abrir   ↑ voltar aos itens"
                    : "Setas: mover   ↓ na última linha: abas   K / B sair";
            if (!focoAbas && !lista.isEmpty() && aviso.isEmpty()) {
                TipoItem destacado = lista.get(selecao);
                InventoryMenu.desenharDescricaoItem(desenho, destacado, destacado.getDescricao(), 18, 292);
            } else desenho.drawString(aviso.isEmpty() ? ajuda : aviso, 18, 313);
        } finally {
            desenho.dispose();
        }
    }

    private static void centralizar(Graphics g, String texto, int centro, int base) {
        g.drawString(texto, centro - g.getFontMetrics().stringWidth(texto) / 2, base);
    }

    private static void desenharNome(Graphics g, String nome, int x, int base, int largura) {
        g.setFont(FONTE_ITEM);
        int medida = g.getFontMetrics().stringWidth(nome);
        if (medida > largura) g.setFont(FONTE_ITEM.deriveFont(
                java.awt.geom.AffineTransform.getScaleInstance(largura / (double) medida, 1)));
        g.drawString(nome, x, base);
    }
}
