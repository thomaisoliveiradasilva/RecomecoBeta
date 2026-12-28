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
    static final BufferedImage FUNDO = Spritsheet.inventario()
            .getSprite(2308, 352, 560, 336);
    private static final int LINHAS = 6;
    private static final Rectangle TRILHO = new Rectangle(344, 34, 9, 188);
    private static final int PASSO_MOCHILA = 27;
    private static final int PASSO_HOTBAR = 31;
    private static final Rectangle ABA_COMPRA = new Rectangle(394, 37, 66, 23);
    private static final Rectangle ABA_VENDA = new Rectangle(466, 37, 66, 23);
    private static final Rectangle BOTAO_NEGOCIAR = new Rectangle(397, 221, 132, 28);
    private static final Color BRILHO_COMPRA = new Color(0x48f589);
    private static final Color SELECAO = new Color(0xffdc89);
    private static final Font TEXTO = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    private static final Font ROTULO = TEXTO.deriveFont(Font.BOLD, 11f);

    private enum Foco { CATALOGO, MOCHILA, HOTBAR }
    private record Entrega(TipoItem item, Inventory.DestinoFabricacao destino, Rectangle origem, long inicio) {
        long tempo(long agora) { return (agora - inicio) / 2_000_000; }
    }

    private final InventoryMenu menu;
    private final Inventory inventario;
    private boolean vendendo;
    private Foco foco = Foco.CATALOGO;
    private int selecao;
    private int inicio;
    private int pontoArraste = -1;
    private int itemMochila;
    private int itemHotbar;
    private int quantidade = 1;
    private String aviso = "";
    private volatile Entrega entrega;
    private Entrega ultimaEntregaComSom;

    private final boolean ferroVelho;
    private boolean alugada;
    private static final int ALUGUEL = 30;
    private int precoVenda(TipoItem item) {
        return ferroVelho ? Inventory.valorReciclagem(item) : item.getValorVenda();
    }
    MenuLojaVovo(InventoryMenu menu) {this(menu,false);}
    MenuLojaVovo(InventoryMenu menu, boolean ferroVelho) {
        this.ferroVelho=ferroVelho;
        vendendo=ferroVelho;
        alugada=ferroVelho && Game.sceneManager.temAluguel();
        this.menu = menu;
        this.inventario = menu.getInventory();
        itemHotbar = inventario.getHotbar().getIndice();
    }

    private List<TipoItem> itens() {
        if(ferroVelho) return vendendo ? JornadaLenhador.LIXO.stream()
                .filter(tipo->inventario.contarItensParaVenda(tipo)>0).toList() : List.of();
        if (!vendendo) return PRODUTOS.stream()
                .filter(tipo -> tipo.getNivelLivroMarceneiro() == 0 || inventario.getExperiencia().podeLerLivro(tipo))
                .toList();
        return Arrays.stream(TipoItem.values()).filter(tipo -> tipo.getValorVenda()>0 && inventario.contarItensParaVenda(tipo) > 0).toList();
    }

    private void mudarModo(boolean venda) {
        if (menu.itemNoCursor() != null) return;
        foco = Foco.CATALOGO;
        if (vendendo == venda) return;
        vendendo = venda;
        quantidade = 1;
        selecao = inicio = 0;
        aviso = "";
        Audio.tocarDirecional();
    }

    private void selecionar(int alvo, int tamanho) {
        int anterior = selecao;
        selecao = Math.clamp(alvo, 0, Math.max(0, tamanho - 1));
        if (selecao < inicio) inicio = selecao;
        if (selecao >= inicio + LINHAS) inicio = selecao - LINHAS + 1;
        inicio = Math.min(inicio, Math.max(0, tamanho - LINHAS));
        if (selecao != anterior) {
            quantidade = 1;
            aviso = "";
            Audio.tocarDirecional();
        }
    }

    synchronized void receberTecla(int tecla) {
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> mover(-1, 0);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> mover(1, 0);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> mover(0, -1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> mover(0, 1);
            case KeyEvent.VK_TAB -> {
                if (menu.itemNoCursor() == null) mudarFoco(foco == Foco.CATALOGO ? Foco.MOCHILA : Foco.CATALOGO);
            }
            case KeyEvent.VK_U, KeyEvent.VK_I -> {
                if (foco == Foco.CATALOGO) alternarQuantidade();
                else menu.pegarUmItem(areaInventario(), indiceInventario());
            }
            case KeyEvent.VK_J -> {
                if (foco == Foco.CATALOGO) negociar();
                else menu.confirmarSlot(areaInventario(), indiceInventario());
            }
        }
    }

    private void mover(int dx, int dy) {
        switch (foco) {
            case CATALOGO -> {
                if (dx < 0) mudarFoco(Foco.MOCHILA);
                else if (dx > 0 && menu.itemNoCursor() == null) mudarModo(!vendendo);
                else if (dy != 0) selecionar(selecao + dy, itens().size());
            }
            case MOCHILA -> {
                int coluna = itemMochila % BackpackGrid.COLUNAS;
                int linha = itemMochila / BackpackGrid.COLUNAS;
                if (dx > 0 && coluna == BackpackGrid.COLUNAS - 1) {
                    if (menu.itemNoCursor() == null) mudarFoco(Foco.CATALOGO);
                } else if (dy > 0 && linha == BackpackGrid.LINHAS - 1) {
                    itemHotbar = (int) (slotMochila(itemMochila).getCenterX() - 29) / PASSO_HOTBAR;
                    mudarFoco(Foco.HOTBAR);
                } else {
                    int destino = Math.clamp(coluna + dx, 0, BackpackGrid.COLUNAS - 1)
                            + Math.clamp(linha + dy, 0, BackpackGrid.LINHAS - 1) * BackpackGrid.COLUNAS;
                    if (destino != itemMochila) Audio.tocarDirecional();
                    itemMochila = destino;
                }
            }
            case HOTBAR -> {
                if (dy < 0) {
                    int coluna = Math.clamp(((int) slotHotbar(itemHotbar).getCenterX() - 35) / PASSO_MOCHILA,
                            0, BackpackGrid.COLUNAS - 1);
                    itemMochila = coluna + (BackpackGrid.LINHAS - 1) * BackpackGrid.COLUNAS;
                    mudarFoco(Foco.MOCHILA);
                } else if (dx > 0 && itemHotbar == Hotbar.TOTAL_SLOTS - 1 && menu.itemNoCursor() == null) {
                    mudarFoco(Foco.CATALOGO);
                } else {
                    int destino = Math.clamp(itemHotbar + dx, 0, Hotbar.TOTAL_SLOTS - 1);
                    if (destino != itemHotbar) Audio.tocarDirecional();
                    itemHotbar = destino;
                }
            }
        }
    }

    private void mudarFoco(Foco novo) {
        if (foco == novo) return;
        foco = novo;
        aviso = "";
        Audio.tocarDirecional();
    }

    private InventoryArea areaInventario() { return foco == Foco.HOTBAR ? InventoryArea.HOTBAR : InventoryArea.MOCHILA; }

    private int indiceInventario() { return foco == Foco.HOTBAR ? itemHotbar : itemMochila; }

    private void alternarQuantidade() {
        List<TipoItem> lista = itens();
        if (!vendendo || lista.isEmpty()) return;
        int max = inventario.contarItensParaVenda(lista.get(selecao));
        quantidade = quantidade == 1 ? Math.min(10, max) : quantidade < max ? max : 1;
    }

    private void negociar() {
        if(ferroVelho && !vendendo && menu.itemNoCursor()==null) {
            var economia=inventario.getEconomia();
            synchronized(economia){
                aviso=Game.sceneManager.negociarCarroca(economia.saldo()>=ALUGUEL);
                boolean agora=Game.sceneManager.temAluguel();
                if(!alugada && agora) economia.debitar(ALUGUEL);
                if(agora!=alugada) Audio.tocarConfirmar();
                alugada=agora;
            }
            return;
        }
        List<TipoItem> lista = itens();
        if (menu.itemNoCursor() != null || lista.isEmpty()) return;
        TipoItem tipo = lista.get(selecao);
        if (!vendendo) {
            var compra = inventario.comprarNaLoja(tipo);
            aviso = compra.aviso();
            if (compra.destino() != null) {
                if (entrega != null) tocarEntrega(entrega);
                Rectangle linha = slotProduto(selecao - inicio);
                entrega = new Entrega(tipo, compra.destino(),
                        new Rectangle(linha.x + 6, linha.y + 5, 20, 20), System.nanoTime());
                Audio.tocarSim();
            }
        } else {
            String resultado = inventario.vender(tipo, quantidade, ferroVelho);
            selecionar(selecao, itens().size());
            quantidade = 1;
            aviso = resultado;
            if (aviso.startsWith("Venda concluída")) Audio.tocarConfirmar();
        }
    }

    private void tocarEntrega(Entrega atual) {
        if (ultimaEntregaComSom == atual) return;
        ultimaEntregaComSom = atual;
        Audio.tocarConcluirFabricacao();
    }

    synchronized void atualizarEntrega(long agora) {
        Entrega atual = entrega;
        if (atual != null && atual.tempo(agora) >= MenuConstrucao.VOO_COMETA_MS) tocarEntrega(atual);
    }

    private static int x() { return (Game.CANVASWIDTH - FUNDO.getWidth()) / 2; }
    private static int y() { return (Game.CANVASHEIGHT - FUNDO.getHeight()) / 2; }

    static Rectangle slotMochila(int i) {
        return new Rectangle(35 + i % BackpackGrid.COLUNAS * PASSO_MOCHILA,
                46 + i / BackpackGrid.COLUNAS * PASSO_MOCHILA, PASSO_MOCHILA, PASSO_MOCHILA);
    }

    static Rectangle slotHotbar(int i) {
        return new Rectangle(29 + i * PASSO_HOTBAR, 223, PASSO_HOTBAR, 31);
    }

    private Rectangle slotProduto(int linha) {
        if(ferroVelho)return new Rectangle(201,34+linha*33,139,31);
        return new Rectangle(189, 34 + linha * 33, 152, linha == LINHAS - 1 ? 23 : 32);
    }

    private Rectangle indicadorRolagem(int tamanho) {
        int maximo = Math.max(0, tamanho - LINHAS);
        int altura = maximo == 0 ? TRILHO.height : Math.max(18, TRILHO.height * LINHAS / tamanho);
        int y = TRILHO.y + (maximo == 0 ? 0 : Math.round((TRILHO.height - altura) * inicio / (float) maximo));
        return new Rectangle(TRILHO.x, y, TRILHO.width, altura);
    }

    private boolean selecionarInventario(int x, int y) {
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            if (!slotMochila(i).contains(x, y)) continue;
            itemMochila = i;
            mudarFoco(Foco.MOCHILA);
            return true;
        }
        for (int i = 0; i < Hotbar.TOTAL_SLOTS; i++) {
            if (!slotHotbar(i).contains(x, y)) continue;
            itemHotbar = i;
            mudarFoco(Foco.HOTBAR);
            return true;
        }
        return false;
    }

    synchronized void clicar(int x, int y) {
        x -= x();
        y -= y();
        if (selecionarInventario(x, y)) {
            menu.confirmarSlot(areaInventario(), indiceInventario());
            return;
        }
        if (menu.itemNoCursor() != null) return;
        if (TRILHO.contains(x, y)) {
            int tamanho = itens().size();
            if (tamanho <= LINHAS) return;
            mudarFoco(Foco.CATALOGO);
            Rectangle indicador = indicadorRolagem(tamanho);
            pontoArraste = indicador.contains(x, y) ? y - indicador.y : indicador.height / 2;
            arrastarIndicador(y, tamanho);
        } else if (ABA_COMPRA.contains(x, y)) mudarModo(false);
        else if (ABA_VENDA.contains(x, y)) mudarModo(true);
        else if (BOTAO_NEGOCIAR.contains(x, y)) {
            mudarFoco(Foco.CATALOGO);
            negociar();
        } else {
            int tamanho = itens().size();
            for (int i = 0; i < LINHAS && inicio + i < tamanho; i++) {
                if (!slotProduto(i).contains(x, y)) continue;
                mudarFoco(Foco.CATALOGO);
                selecionar(inicio + i, tamanho);
                return;
            }
        }
    }

    synchronized void dividirPilha(int x, int y) {
        if (selecionarInventario(x - x(), y - y())) menu.pegarUmItem(areaInventario(), indiceInventario());
    }

    synchronized void rolar(int x, int y, int passos) {
        if (menu.itemNoCursor() != null || x - x() < 189 || x - x() >= 536 || y - y() < 32 || y - y() > 250) return;
        mudarFoco(Foco.CATALOGO);
        moverJanela(inicio + passos, itens().size());
    }

    synchronized void arrastarRolagem(int y) {
        if (pontoArraste >= 0) arrastarIndicador(y - y(), itens().size());
    }

    synchronized void soltarRolagem() { pontoArraste = -1; }

    private void arrastarIndicador(int y, int tamanho) {
        int curso = TRILHO.height - indicadorRolagem(tamanho).height;
        if (curso > 0) moverJanela(Math.round((y - TRILHO.y - pontoArraste) * (tamanho - LINHAS) / (float) curso), tamanho);
    }

    private void moverJanela(int primeiro, int tamanho) {
        if (tamanho <= LINHAS) return;
        inicio = Math.clamp(primeiro, 0, tamanho - LINHAS);
        selecionar(Math.clamp(selecao, inicio, inicio + LINHAS - 1), tamanho);
    }

    synchronized void render(Graphics g) {
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 150));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenho.translate(x(), y());
            SpritePixel.desenhar(desenho, FUNDO, 0, 0, null);
            desenho.setColor(MenuMissoes.TINTA);
            desenho.setFont(ROTULO);
            if(ferroVelho){
                desenho.setColor(new Color(0x432129));
                desenho.fillRoundRect(143,1,100,19,6,6);
                desenho.setColor(MenuMissoes.OURO);
                centralizar(desenho,"Ferro-velho",193,15);
            }else centralizar(desenho,"Loja da Vovó",186,17);
            desenho.setColor(MenuMissoes.OURO);
            desenho.drawString("Mochila", 40, 43);
            desenho.setColor(MenuMissoes.TINTA);
            desenho.drawString("Hotbar", 29, 219);

            Entrega atual = entrega;
            long ms = atual == null ? Long.MAX_VALUE : atual.tempo(System.nanoTime());
            desenharInventario(desenho, atual, ms);
            List<TipoItem> lista = itens();
            TipoItem tipo = lista.isEmpty() ? null : lista.get(Math.min(selecao, lista.size() - 1));
            desenharCatalogo(desenho, lista);
            desenharDetalhes(desenho, tipo);
            desenharRodape(desenho, tipo);

            if (atual != null && ms >= 0 && ms < MenuConstrucao.VOO_COMETA_MS + MenuConstrucao.BRILHO_CHEGADA_MS) {
                var destino = atual.destino();
                Rectangle encaixe = destino.area() == InventoryArea.HOTBAR
                        ? slotHotbar(destino.indice()) : slotMochila(destino.indice());
                MenuConstrucao.desenharCometa(desenho, atual.origem(), encaixe, ms, atual.item().getSprite(), BRILHO_COMPRA);
            }
            if (foco != Foco.CATALOGO) {
                Rectangle selecionado = foco == Foco.MOCHILA ? slotMochila(itemMochila) : slotHotbar(itemHotbar);
                graficos.SeletorAnimado.desenhar(desenho, selecionado, SELECAO);
                menu.desenharItemEmMovimento(desenho, selecionado);
            }
        } finally {
            desenho.dispose();
        }
    }

    private void desenharInventario(Graphics g, Entrega atual, long ms) {
        var mochila = inventario.getCursor().getMochila();
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            ItemStack pilha = mochila.getItem(i);
            if (pilha == null) continue;
            Rectangle slot = slotMochila(i);
            InventoryMenu.desenharItemMochila(g, pilha, slot.x, slot.y,
                    pilha.getQuantidade() - quantidadeEmVoo(atual, ms, InventoryArea.MOCHILA, i, pilha), 0);
        }
        for (int i = 0; i < Hotbar.TOTAL_SLOTS; i++) {
            ItemStack pilha = inventario.getHotbar().getItem(i);
            if (pilha == null) continue;
            Rectangle slot = slotHotbar(i);
            menu.desenharItemHotbar(g, pilha, slot.x, slot.y,
                    pilha.getQuantidade() - quantidadeEmVoo(atual, ms, InventoryArea.HOTBAR, i, pilha), 0);
        }
    }

    private static int quantidadeEmVoo(Entrega atual, long ms, InventoryArea area, int indice, ItemStack pilha) {
        return atual != null && ms < MenuConstrucao.VOO_COMETA_MS
                && atual.item() == pilha.getTipo()
                && atual.destino().area() == area && atual.destino().indice() == indice ? 1 : 0;
    }

    private void desenharCatalogo(Graphics g, List<TipoItem> lista) {
        if(ferroVelho && !vendendo){
            var linha=slotProduto(0);
            if(foco==Foco.CATALOGO) graficos.SeletorAnimado.desenhar(g,linha,SELECAO);
            MenuMissoes.desenharImagem(g,veiculos.Carroca.icone(),206,37,45,24);
            g.setColor(MenuMissoes.OURO);
            g.setFont(ROTULO);
            g.drawString("Carroça",258,48);
            g.setFont(TEXTO);
            g.drawString(alugada?"Em uso":Economia.formatarMoedas(ALUGUEL),258,60);
        }
        for (int i = 0; i < LINHAS && i + inicio < lista.size(); i++) {
            Rectangle linha = slotProduto(i);
            TipoItem tipo = lista.get(i + inicio);
            if (foco == Foco.CATALOGO && i + inicio == selecao)
                graficos.SeletorAnimado.desenhar(g, linha, SELECAO);
            int ajuste = linha.height < 30 ? -3 : 0;
            MenuMissoes.desenharImagem(g, tipo.getSprite(), linha.x + 6, linha.y + 5 + ajuste, 20, 19);
            g.setColor(MenuMissoes.OURO);
            desenharNome(g, tipo.getNome(), linha.x + 31, linha.y + 13 + ajuste, ferroVelho?104:113);
            g.setFont(TEXTO);
            int preco = vendendo ? precoVenda(tipo) : Inventory.precoDeCompraNaLoja(tipo);
            g.drawString(Economia.formatarMoedas(preco), linha.x + 31, linha.y + 25 + ajuste * 2);
        }
        g.setColor(new Color(0x59423b));
        g.fillRoundRect(TRILHO.x, TRILHO.y, TRILHO.width, TRILHO.height, 5, 5);
        if (lista.size() > LINHAS) {
            Rectangle indicador = indicadorRolagem(lista.size());
            g.setColor(new Color(0xd6a76d));
            g.fillRoundRect(indicador.x + 1, indicador.y, indicador.width - 2, indicador.height, 5, 5);
            g.setColor(new Color(0xffd79e));
            g.drawLine(indicador.x + 3, indicador.y + 3, indicador.x + 3, indicador.y + indicador.height - 4);
        }
    }

    private void desenharDetalhes(Graphics g, TipoItem tipo) {
        g.setColor(MenuMissoes.TINTA);
        g.setFont(ROTULO);
        g.drawString("Saldo  " + inventario.getEconomia().saldo(), 396, 27);
        desenharBotao(g, ABA_COMPRA, ferroVelho?"Aluguel":"Comprar", !vendendo);
        desenharBotao(g, ABA_VENDA, "Vender", vendendo);
        if(ferroVelho && !vendendo){
            g.setColor(MenuMissoes.TINTA);
            MenuMissoes.desenharImagem(g,veiculos.Carroca.icone(),398,78,128,55);
            g.drawString("Carroça de madeira",396,147);
            g.setFont(TEXTO);
            g.drawString(alugada?"Aluguel ativo":Economia.formatarMoedas(ALUGUEL)+" por aluguel",396,166);
            g.drawString("Devolva vazia junto",396,184);
            g.drawString("ao ferro-velho.",396,198);
            desenharBotao(g,BOTAO_NEGOCIAR,alugada?"J / A  Devolver":"J / A  Alugar",true);
            return;
        }
        if (tipo == null) {
            g.setColor(MenuMissoes.TINTA);
            g.drawString("Sem itens para vender.", 396, 88);
            return;
        }
        MenuMissoes.desenharImagem(g, tipo.getSprite(), 410, 72, 104, 57);
        g.setColor(MenuMissoes.TINTA);
        desenharNome(g, tipo.getNome(), 396, 143, 134);
        g.setFont(TEXTO);
        if (vendendo) {
            g.drawString("No inventário  " + inventario.contarItensParaVenda(tipo), 396, 164);
            g.drawString("Quantidade  " + quantidade + input.Dicas.texto("  ·  U/Y altera"), 396, 181);
            g.drawString("Total  " + Economia.formatarMoedas(quantidade * precoVenda(tipo)), 396, 198);
        } else {
            g.drawString("Preço  " + Economia.formatarMoedas(Inventory.precoDeCompraNaLoja(tipo)), 396, 164);
            if (tipo.getNivelLivroMarceneiro() > 0 && inventario.temExemplar(tipo)) {
                g.drawString("Você já tem este volume.", 396, 181);
                return;
            }
            g.drawString("No inventário  " + inventario.contarMaterial(tipo), 396, 181);
        }
        desenharBotao(g, BOTAO_NEGOCIAR, vendendo ? "J / A  Vender" : "J / A  Comprar", true);
    }

    private void desenharRodape(Graphics g, TipoItem tipo) {
        g.setColor(MenuMissoes.TINTA);
        g.setFont(TEXTO);
        if (foco != Foco.CATALOGO) {
            ItemStack pilha = foco == Foco.MOCHILA ? inventario.getCursor().getMochila().getItem(itemMochila)
                    : inventario.getHotbar().getItem(itemHotbar);
            if (pilha != null) InventoryMenu.desenharDescricaoItem(g, pilha.getTipo(), InventoryMenu.descricaoConhecida(pilha.getTipo()), 12, 290);
            else TeclasMenu.linha(g,"J pega ou move  ·  I/U ou clique direito pega uma unidade", 12, 302);
        } else if (!aviso.isEmpty()) {
            g.drawString(aviso, 12, 303);
        } else if(ferroVelho) {
            g.drawString(vendendo?"Venda vidro, latas, plástico e papelão. Conta para Maré limpa."
                    :"O aluguel vale até a devolução. Retire a carroça do lado de fora.",12,303);
        } else if (tipo != null) {
            InventoryMenu.desenharDescricaoItem(g, tipo, InventoryMenu.descricaoConhecida(tipo), 12, 290);
        }
        g.setFont(TEXTO);
        g.setColor(MenuMissoes.TINTA);
        TeclasMenu.linha(g,ferroVelho && foco==Foco.CATALOGO ? "↑ ↓ item  ·  → aba  ·  U quantidade  ·  J confirmar" : foco == Foco.CATALOGO ? "↑ ↓ ou roda: percorrer  ·  ← mochila  ·  → comprar/vender"
                : "J move  ·  I/U divide  ·  Tab troca de lado  ·  K volta", 29, 263);
    }

    private static void desenharBotao(Graphics g, Rectangle area, String rotulo, boolean ativo) {
        rotulo=input.Dicas.texto(rotulo);
        g.setColor(ativo ? new Color(0x49634d) : new Color(0x775849));
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(MenuMissoes.TINTA);
        g.drawRect(area.x, area.y, area.width - 1, area.height - 1);
        g.setColor(Color.WHITE);
        g.setFont(ROTULO);
        centralizar(g, rotulo, (int) area.getCenterX(), (int) area.getCenterY() + 4);
    }

    private static void centralizar(Graphics g, String texto, int centro, int base) {
        g.drawString(texto, centro - g.getFontMetrics().stringWidth(texto) / 2, base);
    }

    private static void desenharNome(Graphics g, String nome, int x, int base, int largura) {
        g.setFont(ROTULO);
        int medida = g.getFontMetrics().stringWidth(nome);
        if (medida > largura) g.setFont(ROTULO.deriveFont(
                java.awt.geom.AffineTransform.getScaleInstance(largura / (double) medida, 1)));
        g.drawString(nome, x, base);
    }
}
