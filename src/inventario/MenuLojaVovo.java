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
    private static final BufferedImage LOJA=carregarLoja();
    private static BufferedImage carregarLoja(){
        var folha=new Spritsheet("/res/menus/loja-npcs.png").spritsheet;
        var imagem=new BufferedImage(560,336,BufferedImage.TYPE_INT_ARGB);
        var g=imagem.createGraphics();
        try{
            g.drawImage(folha,0,0,378,336,19,4,397,340,null);
            g.drawImage(folha,384,0,550,282,403,4,569,286,null);
            g.drawImage(folha,400,288,416,309,419,292,435,313,null);
        }finally{g.dispose();}
        // A captura do editor inclui o quadriculado nas margens.
        for(int y=0;y<336;y++)for(int x=0;x<560;x++){
            int cor=imagem.getRGB(x,y), r=(cor>>16)&255;
            if(r==(cor>>8&255) && r==(cor&255) && (r>=100 || x>=400 && y>=288))imagem.setRGB(x,y,0);
        }
        return imagem;
    }
    private static final int LINHAS = 5;
    private static final Rectangle TRILHO = new Rectangle(347, 34, 6, 165);
    private static final int PASSO_MOCHILA = 27;
    private static final int PASSO_HOTBAR = 31;
    private static final Rectangle ABA_COMPRA = new Rectangle(394,37,138,23);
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
    private final java.util.ArrayList<Venda> vendas = new java.util.ArrayList<>();
    private record Venda(Rectangle slot, long inicio, boolean ultima) {}
    private record LuzSaldo(Rectangle origem,long inicio,int diferenca) {}
    private final java.util.ArrayList<LuzSaldo> luzes = new java.util.ArrayList<>();
    private static final int MOEDA_X=409, SALDO_Y=299;
    private static final long VOO_MS=380, CONTAGEM_MS=220;
    private ItemStack pilhaEmVenda;
    private long proximaVenda, intervalo;
    private Foco foco = Foco.CATALOGO;
    private boolean soAluguel;
    private int selecao;
    private int inicio;
    private int pontoArraste = -1;
    private int itemMochila;
    private int itemHotbar;
    private String aviso = "";
    private volatile Entrega entrega;
    private Entrega ultimaEntregaComSom;

    private final boolean ferroVelho, lenhador, frutas, ferreiro;
    private boolean alugada;
    private static final int ALUGUEL = 30;
    private int precoCompra(TipoItem tipo){if(tipo==TipoItem.MOCHILA)return Inventory.PRECO_MOCHILA;if(inventario.capitulo.oferta(tipo))return tipo==TipoItem.MACHADO?24:22;return frutas?tipo.cura():lenhador?Inventory.PRECO_MACHADO:Inventory.precoDeCompraNaLoja(tipo);}
    private String nome(TipoItem tipo){return lenhador?"Machado velho":tipo.getNome();}
    private int precoVenda(TipoItem item) {
        if(lenhador && item!=TipoItem.MADEIRA && item!=TipoItem.LENHA && item!=TipoItem.MADEIRA_FINA && item!=TipoItem.TABUA)return 0;
        if(inventario.ferramentaProtegida(item))return 0;
        return ferroVelho ? inventario.reciclagem(item) : item.getValorVenda();
    }
    MenuLojaVovo(InventoryMenu menu) {this(menu,false);}
    MenuLojaVovo(InventoryMenu menu, boolean ferroVelho) {this(menu,ferroVelho,false);}
    MenuLojaVovo(InventoryMenu menu, boolean ferroVelho,boolean lenhador) {
        this(menu,ferroVelho,lenhador,false);
    }
    MenuLojaVovo(InventoryMenu menu,boolean ferroVelho,boolean lenhador,boolean frutas){
        this(menu,ferroVelho,lenhador,frutas,false);
    }
    MenuLojaVovo(InventoryMenu menu,boolean ferroVelho,boolean lenhador,boolean frutas,boolean ferreiro){
        this.ferreiro=ferreiro;
        this.frutas=frutas;
        this.lenhador=lenhador;
        this.ferroVelho=ferroVelho;
        if(ferroVelho || lenhador)foco=Foco.MOCHILA;
        alugada=ferroVelho && Game.sceneManager.temAluguel();
        this.menu = menu;
        this.inventario = menu.getInventory();
        itemHotbar = inventario.getHotbar().getIndice();
    }

    void abrirCatalogoNico(boolean aluguel){
        soAluguel=aluguel;
        foco=Foco.CATALOGO;
    }

    void selecionarMochilaNico(){
        abrirCatalogoNico(false);
        selecao=itens().indexOf(TipoItem.MOCHILA);
    }

    private List<TipoItem> itens() {
        if(soAluguel)return List.of();
        if(ferroVelho && inventario.capitulo.ativo())return inventario.capitulo.oferta(TipoItem.MACHADO) ? List.of(TipoItem.MACHADO,TipoItem.MOCHILA) : List.of(TipoItem.MOCHILA);
        if(ferreiro && inventario.capitulo.oferta(TipoItem.PICARRETA))return List.of(TipoItem.PICARRETA);
        if(ferreiro)return List.of(TipoItem.BARRA_FERRO,TipoItem.BARRA_COBRE,TipoItem.BALDE_METAL,
                TipoItem.ENGRENAGEM_PRINCIPAL,TipoItem.CORREIA_DE_COMANDO);
        if(frutas)return TipoItem.FRUTAS;
        if(lenhador && inventario.capitulo.ativo())return List.of();
        if(lenhador)return inventario.jornada().faltaMachado()?List.of(TipoItem.MACHADO):List.of();
        if(ferroVelho) return List.of();
        return PRODUTOS.stream()
                .filter(tipo -> tipo.getNivelLivroMarceneiro() == 0 || inventario.getExperiencia().podeLerLivro(tipo))
                .toList();
    }

    private void selecionar(int alvo, int tamanho) {
        int anterior = selecao;
        selecao = Math.clamp(alvo, 0, Math.max(0, tamanho - 1));
        if (selecao < inicio) inicio = selecao;
        if (selecao >= inicio + LINHAS) inicio = selecao - LINHAS + 1;
        inicio = Math.min(inicio, Math.max(0, tamanho - LINHAS));
        if (selecao != anterior) {
            soltarVenda();
            aviso = "";
            Audio.tocarDirecional();
        }
    }

    synchronized void receberTecla(int tecla) {
        if(tecla!=KeyEvent.VK_U)soltarVenda();
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> mover(-1, 0);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> mover(1, 0);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> mover(0, -1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> mover(0, 1);
            case KeyEvent.VK_TAB -> {
                if (menu.itemNoCursor() == null) mudarFoco(foco == Foco.CATALOGO ? Foco.MOCHILA : Foco.CATALOGO);
            }
            case KeyEvent.VK_U -> {
                if(!frutas && foco!=Foco.CATALOGO && menu.itemNoCursor()==null && pilhaEmVenda==null){
                    pilhaEmVenda=selecionado();
                    intervalo=ferroVelho?210_000_000L:360_000_000L;
                    if(pilhaEmVenda!=null) venderUnidade(System.nanoTime());
                }
            }
            case KeyEvent.VK_I -> {
                if(foco!=Foco.CATALOGO) menu.pegarUmItem(areaInventario(),indiceInventario());
            }
            case KeyEvent.VK_J -> {
                if (foco == Foco.CATALOGO) negociar();
                else menu.confirmarSlot(areaInventario(),indiceInventario());
            }
        }
    }

    private void mover(int dx, int dy) {
        soltarVenda();aviso="";
        switch (foco) {
            case CATALOGO -> {
                if (dx < 0) mudarFoco(Foco.MOCHILA);
                else if (dy != 0) selecionar(selecao + dy, itens().size());
            }
            case MOCHILA -> {
                int coluna = itemMochila % BackpackGrid.COLUNAS;
                int linha = itemMochila / BackpackGrid.COLUNAS;
                if (dx > 0 && coluna == BackpackGrid.COLUNAS - 1) {
                    if (menu.itemNoCursor() == null) mudarFoco(Foco.CATALOGO);
                } else if (dy > 0 && linha == BackpackGrid.LINHAS - 1) {
                    itemHotbar = Math.clamp((int) (slotMochila(itemMochila).getCenterX() - 34) / PASSO_HOTBAR,0,inventario.getHotbar().capacidade()-1);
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
                } else if (dx > 0 && itemHotbar == inventario.getHotbar().capacidade() - 1 && menu.itemNoCursor() == null) {
                    mudarFoco(Foco.CATALOGO);
                } else {
                    int destino = Math.clamp(itemHotbar + dx, 0, inventario.getHotbar().capacidade() - 1);
                    if (destino != itemHotbar) Audio.tocarDirecional();
                    itemHotbar = destino;
                }
            }
        }
    }

    private void mudarFoco(Foco novo) {
        if(lenhador && inventario.capitulo.ativo() && novo==Foco.CATALOGO)return;
        if (foco == novo) return;
        soltarVenda();
        foco = novo;
        aviso = "";
        Audio.tocarDirecional();
    }

    private InventoryArea areaInventario() { return foco == Foco.HOTBAR ? InventoryArea.HOTBAR : InventoryArea.MOCHILA; }

    private int indiceInventario() { return foco == Foco.HOTBAR ? itemHotbar : itemMochila; }

    private ItemStack selecionado(){
        return foco==Foco.MOCHILA?inventario.getCursor().getMochila().getItem(itemMochila):inventario.getHotbar().getItem(itemHotbar);
    }
    synchronized void soltarVenda(){ pilhaEmVenda=null; }

    private void venderUnidade(long agora){
        if(foco==Foco.CATALOGO || selecionado()!=pilhaEmVenda || menu.itemNoCursor()!=null){
            soltarVenda();
            return;
        }
        int slot=foco==Foco.MOCHILA?itemMochila:30+itemHotbar;
        if(precoVenda(pilhaEmVenda.getTipo())<=0){aviso="Este material não é comprado aqui.";soltarVenda();return;}
        int antes=pilhaEmVenda.getQuantidade();
        int saldoAnterior=inventario.getEconomia().saldo();
        aviso=inventario.venderSlot(slot,1,ferroVelho);
        if(selecionado()!=null && selecionado().getQuantidade()==antes){
            soltarVenda();
            return;
        }
        boolean ultima=selecionado()==null;
        Rectangle origem=foco==Foco.MOCHILA?slotMochila(itemMochila):slotHotbar(itemHotbar);
        vendas.add(new Venda(origem,agora,ultima));
        registrarSaldo(origem,saldoAnterior,agora);
        Audio.tocarMoeda();
        if(ultima) soltarVenda();
        proximaVenda=agora+intervalo;
        intervalo=ferroVelho?Math.max(20_000_000L,intervalo*2/3):Math.max(50_000_000L,intervalo*4/5);
    }

    private void registrarSaldo(Rectangle origem,int antes,long agora){
        int diferenca=inventario.getEconomia().saldo()-antes;
        if(diferenca!=0) luzes.add(new LuzSaldo(origem,agora,diferenca));
    }

    private void negociar() {
        int saldoAnterior=inventario.getEconomia().saldo();
        if(ferroVelho && itens().isEmpty() && menu.itemNoCursor()==null) {
            var economia=inventario.getEconomia();
            synchronized(economia){
                aviso=Game.sceneManager.negociarCarroca(economia.saldo()>=ALUGUEL);
                boolean agora=Game.sceneManager.temAluguel();
                if(!alugada && agora){economia.debitar(ALUGUEL);
                    registrarSaldo(slotProduto(0),saldoAnterior,System.nanoTime());
                    Audio.tocarMoeda();}
                if(agora!=alugada) Audio.tocarConfirmar();
                alugada=agora;
            }
            return;
        }
        List<TipoItem> lista = itens();
        if (menu.itemNoCursor() != null || lista.isEmpty()) return;
        selecionar(selecao, lista.size());
        TipoItem tipo = lista.get(selecao);
        {
            var compra = lenhador?inventario.comprarMachado():inventario.comprarNaLoja(tipo);
            aviso = compra.aviso();
            if (compra.destino() != null) {
                if (entrega != null) tocarEntrega(entrega);
                Rectangle linha = slotProduto(selecao - inicio);
                entrega = new Entrega(tipo, compra.destino(),
                        new Rectangle(linha.x + 6, linha.y + 5, 20, 20), System.nanoTime());
                Audio.tocarMoeda();
                registrarSaldo(entrega.origem(),saldoAnterior,entrega.inicio());
                if(lenhador || inventario.ferramentaProtegida(tipo))menu.avisarPresente();
            }
        }
    }

    private void tocarEntrega(Entrega atual) {
        if (ultimaEntregaComSom == atual) return;
        ultimaEntregaComSom = atual;
        Audio.tocarConcluirFabricacao();
    }

    synchronized void atualizarEntrega(long agora) {
        luzes.removeIf(l -> agora-l.inicio()>=(VOO_MS+CONTAGEM_MS)*1_000_000L);
        vendas.removeIf(v -> agora-v.inicio()>700_000_000L);
        if(pilhaEmVenda!=null && agora>=proximaVenda) venderUnidade(agora);
        Entrega atual = entrega;
        if (atual != null && atual.tempo(agora) >= MenuConstrucao.VOO_COMETA_MS) tocarEntrega(atual);
    }

    private static int x() { return (Game.CANVASWIDTH - FUNDO.getWidth()) / 2; }
    private static int y() { return (Game.CANVASHEIGHT - FUNDO.getHeight()) / 2; }

    static Rectangle slotMochilaAmolador(int i) {
        return new Rectangle(35 + i % BackpackGrid.COLUNAS * PASSO_MOCHILA,
                46 + i / BackpackGrid.COLUNAS * PASSO_MOCHILA, PASSO_MOCHILA, PASSO_MOCHILA);
    }

    static Rectangle slotHotbarAmolador(int i) {
        return new Rectangle(29 + i * PASSO_HOTBAR, 223, PASSO_HOTBAR, 31);
    }

    static Rectangle slotMochila(int i){
        return new Rectangle(36+i%5*27,39+i/5*27,27,27);
    }

    static Rectangle slotHotbar(int i){
        return new Rectangle(34+i*31,223,31,31);
    }

    private Rectangle slotProduto(int linha) {
        return new Rectangle(206,34+linha*33,137,31);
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
            if(itemMochila!=i){soltarVenda();aviso="";}
            itemMochila = i;
            mudarFoco(Foco.MOCHILA);
            return true;
        }
        for (int i = 0; i < inventario.getHotbar().capacidade(); i++) {
            if (!slotHotbar(i).contains(x, y)) continue;
            if(itemHotbar!=i){soltarVenda();aviso="";}
            itemHotbar = i;
            mudarFoco(Foco.HOTBAR);
            return true;
        }
        return false;
    }

    synchronized void apontar(int x,int y){
        if(menu.itemNoCursor()!=null)return;
        x-=x();y-=y();
        if(foco==Foco.MOCHILA && slotMochila(itemMochila).contains(x,y)
                || foco==Foco.HOTBAR && slotHotbar(itemHotbar).contains(x,y))return;
        if(selecionarInventario(x,y))return;
        int total=itens().size();
        for(int i=0;i<LINHAS && inicio+i<total;i++)if(slotProduto(i).contains(x,y)){
            if(foco!=Foco.CATALOGO)mudarFoco(Foco.CATALOGO);
            selecionar(inicio+i,total);
            return;
        }
    }

    synchronized void clicar(int x, int y) {
        x -= x();
        y -= y();
        if (selecionarInventario(x, y)) {
            soltarVenda();
            menu.confirmarSlot(areaInventario(),indiceInventario());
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
        } else if (foco==Foco.CATALOGO && ABA_COMPRA.contains(x, y)) mudarFoco(Foco.CATALOGO);
        else if (foco==Foco.CATALOGO && BOTAO_NEGOCIAR.contains(x, y)) {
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
        if (selecionarInventario(x - x(), y - y())) {
            soltarVenda();
            menu.pegarUmItem(areaInventario(), indiceInventario());
        }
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
            SpritePixel.desenhar(desenho, LOJA, 0, 0, null);
            desenho.setColor(MenuMissoes.TINTA);
            desenho.setFont(ROTULO);
            {
                desenho.setColor(new Color(0x432129));
                desenho.fillRoundRect(143,1,100,19,6,6);
                desenho.setColor(MenuMissoes.OURO);
                centralizar(desenho,ferreiro?"Ferreiro":frutas?"Frutaria":lenhador?"Lenhador":ferroVelho?"Ferro-velho":"Loja da Vovó",193,15);
            }
            desenho.setColor(MenuMissoes.OURO);
            desenho.drawString("Mochila",40,35);
            desenho.setColor(MenuMissoes.TINTA);
            desenho.drawString("Hotbar",34,219);

            Entrega atual = entrega;
            long ms = atual == null ? Long.MAX_VALUE : atual.tempo(System.nanoTime());
            desenharInventario(desenho, atual, ms);
            List<TipoItem> lista = itens();
            TipoItem tipo = lista.isEmpty() ? null : lista.get(Math.min(selecao, lista.size() - 1));
            desenharCatalogo(desenho, lista);
            desenharDetalhes(desenho,tipo);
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
                var p=selecionado();
                if(p!=null && menu.itemNoCursor()==null){
                    int valor=precoVenda(p.getTipo());
                    
                    String preco=valor==0 || (foco==Foco.HOTBAR && itemHotbar==0)?"Sem venda aqui":
                        Economia.formatarMoedas(valor)+" por unidade";
                    BalaoItem.desenhar(desenho,selecionado,p,InventoryMenu.descricaoConhecida(p.getTipo()),
                            frutas?null:preco,x(),y());
                }
            }
            long agora=System.nanoTime();
            desenharMoedas(desenho,agora);
            desenharSaldo(desenho,agora);
        } finally {
            desenho.dispose();
        }
    }

    // Só o contador espera a luz. A transação já foi registrada pela economia.
    private void desenharSaldo(Graphics g,long agora){
        long saldo=inventario.getEconomia().saldo();
        double brilho=0;
        for(var luz:luzes){
            double ms=(agora-luz.inicio())/1_000_000.0;
            if(ms<0)continue;
            double restante=Math.clamp(1-(ms-VOO_MS)/CONTAGEM_MS,0,1);
            saldo-=Math.round(luz.diferenca()*restante);
            if(ms>=VOO_MS)brilho=Math.max(brilho,restante);
        }
        g.setColor(new Color(0x432129));
        g.fillRoundRect(399,SALDO_Y-10,130,21,6,6);
        g.drawImage(LOJA,400,288,416,309,400,288,416,309,null);
        g.setFont(ROTULO);
        g.setColor(brilho>0?Color.WHITE:MenuMissoes.OURO);
        centralizar(g,"Saldo  "+saldo,470,SALDO_Y+4);
        if(brilho>0){
            g.setColor(new Color(255,227,94,(int)(brilho*240)));
            g.drawRoundRect(399,SALDO_Y-10,129,20,6,6);
            g.fillOval(MOEDA_X-7,SALDO_Y-7,15,15);
        }
        for(var luz:luzes){
            double fase=(agora-luz.inicio())/(VOO_MS*1_000_000.0);
            if(fase<0 || fase>=1)continue;
            for(int i=10;i>=0;i--){
                double t=fase-i*.014;
                if(t<0)continue;
                int x=(int)Math.round(luz.origem().getCenterX()*(1-t)+MOEDA_X*t);
                int y=(int)Math.round(luz.origem().getCenterY()*(1-t)+SALDO_Y*t-136*t*(1-t));
                int r=4-i/3;
                g.setColor(new Color(255,180,36,170-15*i));
                g.fillOval(x-r,y-r,r*2+1,r*2+1);
                if(i==0){
                    g.setColor(new Color(0xfffdd1));
                    g.fillRect(x-1,y-5,3,11);
                    g.fillRect(x-5,y-1,11,3);
                }
            }
        }
    }

    private void desenharMoedas(Graphics g,long agora){
        for(var venda:vendas){
            double t=(agora-venda.inicio())/700_000_000.0;
            if(t<0 || t>=1)continue;
            int x=(int)venda.slot().getCenterX(), y=(int)venda.slot().getCenterY();
            if(venda.ultima() && t<.42){
                int raio=5+(int)(t*30);
                g.setColor(new Color(255,224,80,(int)(180*(1-t/.42))));
                g.fillOval(x-raio,y-raio,2*raio,2*raio);
                g.setColor(new Color(0xfffac0));
                g.drawRect(venda.slot().x,venda.slot().y,venda.slot().width-1,venda.slot().height-1);
                for(int i=0;i<8;i++){
                    int a=x+(int)(Math.cos(i*Math.PI/4)*raio);
                    int b=y+(int)(Math.sin(i*Math.PI/4)*raio);
                    g.fillRect(a-2,b,5,1);
                    g.fillRect(a,b-2,1,5);
                }
            }
            int total=venda.ultima()?9:1;
            for(int i=0;i<total;i++){
                double u=(t-(i%3)*.045)/.9;
                if(u<0 || u>=1)continue;
                int dx=total==1?18:(i-4)*12;
                int a=x+(int)Math.round(dx*u);
                int b=y+(int)Math.round(58*u*u-(82+i%4*17)*u*(1-u));
                int r=1+(int)Math.round(3*Math.abs(Math.cos(10*u+i)));
                var moeda=(java.awt.Graphics2D)g.create();
                try{
                    moeda.setComposite(java.awt.AlphaComposite.SrcOver.derive((float)Math.min(1,(1-u)*5)));
                    moeda.setColor(new Color(0x70371b));
                    moeda.fillRoundRect(a-r,b-5,r*2+1,11,5,5);
                    moeda.setColor(new Color(0xffad16));
                    moeda.fillRoundRect(a-r+1,b-4,r*2-1,8,4,4);
                    moeda.setColor(new Color(0xfffa98));
                    moeda.fillRect(a-r+1,b-3,r,2);
                    moeda.fillRect(a,b-1,1,4);
                }finally{moeda.dispose();}
            }
        }
    }

    private void desenharInventario(Graphics g, Entrega atual, long ms) {
        var mochila = inventario.getCursor().getMochila();
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            ItemStack pilha = mochila.getItem(i);
            Rectangle slot = slotMochila(i);

            if (pilha == null) continue;
            InventoryMenu.desenharItemMochila(g, pilha, slot.x, slot.y,
                    pilha.getQuantidade() - quantidadeEmVoo(atual, ms, InventoryArea.MOCHILA, i, pilha), 0);
        }
        inventario.getHotbar().mascarar(g,34,223);
        for (int i = 0; i < inventario.getHotbar().capacidade(); i++) {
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
        if(ferroVelho && itens().isEmpty()){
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
            desenharNome(g, nome(tipo), linha.x + 31, linha.y + 13 + ajuste, 104);
            g.setFont(TEXTO);
            int preco = precoCompra(tipo);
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

        if(foco!=Foco.CATALOGO || tipo==null && !ferroVelho){
            var c=inventario.capitulo;
            if(c.etapa()>0 && c.etapa()<=13)
                MenuMissoes.painelMissao(g,c,401,0,"Missão atual",c.objetivo(),MenuMissoes.iconeAtual(c),0);
            else MenuMissoes.paragrafo(g,c.noPrologo()?"Para trabalhar, aceite a missão com Nicolas no ferro-velho.":"Nenhuma missão ativa",396,38,133);
            return;
        }
        desenharBotao(g, ABA_COMPRA, ferroVelho && itens().isEmpty()?"Aluguel":"Comprar", true);
        if(ferroVelho && itens().isEmpty()){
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
            g.drawString(lenhador?"Machado vendido.":"Sem produtos.",396,88);
            return;
        }
        MenuMissoes.desenharImagem(g, tipo.getSprite(), 410, 72, 104, 57);
        g.setColor(MenuMissoes.TINTA);
        desenharNome(g, nome(tipo), 396, 143, 134);
        g.setFont(TEXTO);
        {
            g.drawString("Preço  " + Economia.formatarMoedas(precoCompra(tipo)), 396, 164);
            if (tipo.getNivelLivroMarceneiro() > 0 && inventario.temExemplar(tipo)) {
                g.drawString("Você já tem este volume.", 396, 181);
                return;
            }
            g.drawString("No inventário  " + inventario.contarMaterial(tipo), 396, 181);
            if(inventario.capitulo.oferta(tipo))g.drawString("Usado • nível 0",396,198);
            if(tipo==TipoItem.MOCHILA)TeclasMenu.linha(g,"U  Usar no inventário",396,202);
            if(frutas)g.drawString("Recupera "+tipo.cura()+" de vida",396,198);
        }
        desenharBotao(g, BOTAO_NEGOCIAR, "J / A  Comprar", true);
    }

    private void desenharRodape(Graphics g, TipoItem tipo) {
        g.setColor(MenuMissoes.TINTA);
        g.setFont(TEXTO);
        if(lenhador && inventario.capitulo.ativo()){
            TeclasMenu.linha(g,"U  Vender madeira    Segure U para vender mais",13,302);
            g.drawString(aviso.isEmpty()?"Troncos cortados, tábuas, gravetos e lenha":aviso,13,319);
        }else if(ferroVelho){
            g.setFont(ROTULO);
            String comando="U  Vender 1    •    Segure U para vender mais rápido";
            if(foco==Foco.CATALOGO)comando=tipo!=null?"J  Comprar":alugada?"J  Devolver carroça vazia":"J  Alugar carroça por "+ALUGUEL+" moedas";
            TeclasMenu.linha(g,comando,13,302);
            g.setFont(TEXTO);
            String ajuda=foco==Foco.CATALOGO?"Tab  Selecionar itens na mochila ou na hotbar":"Tab  Voltar ao catálogo";
            TeclasMenu.linha(g,aviso.isEmpty()?ajuda:aviso,13,319);
        } else if (!aviso.isEmpty()) {
            g.drawString(aviso,12,303);
        } else if(frutas && foco==Foco.CATALOGO){
            TeclasMenu.linha(g,"Selecione a fruta na hotbar e pressione U para comer.",12,303);
        } else if(foco==Foco.CATALOGO && lenhador){
            g.drawString("Machado usado • Nível 1. Equipe para derrubar árvores.",12,303);
        } else if (tipo != null && foco==Foco.CATALOGO) {
            InventoryMenu.desenharDescricaoItem(g, tipo, InventoryMenu.descricaoConhecida(tipo), 12, 290);
        }
    }

    private static void desenharBotao(Graphics g, Rectangle area, String rotulo, boolean ativo) {
        rotulo=rotulo.replace("J / A  ","J  ");
        g.setColor(ativo ? new Color(0x49634d) : new Color(0x775849));
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(MenuMissoes.TINTA);
        g.drawRect(area.x, area.y, area.width - 1, area.height - 1);
        g.setColor(Color.WHITE);
        g.setFont(ROTULO);
        if(rotulo.startsWith("J ")) TeclasMenu.linha(g,rotulo,(int)area.getCenterX()-g.getFontMetrics().stringWidth(rotulo)/2-3,(int)area.getCenterY()+4);
        else centralizar(g, rotulo, (int) area.getCenterX(), (int) area.getCenterY() + 4);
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
