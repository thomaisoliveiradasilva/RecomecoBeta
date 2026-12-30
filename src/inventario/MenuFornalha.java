package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import audios.Audio;
import construcao.Fornalha;
import graficos.SeletorAnimado;
import graficos.Spritsheet;
import items.TipoItem;
import main.Game;
import world.Scene;

/** Controle dos estoques de entrada e saída da fornalha. */
public final class MenuFornalha {
    private static final int LARGURA = 560, ALTURA = 336;
    private static final Color TINTA = new Color(60, 40, 25);
    private static final Color VERDE = new Color(90, 230, 110);
    private static final int INICIO_MINERIOS = Fornalha.SLOTS_COMBUSTIVEL;
    private static final int INICIO_PRODUTOS = Fornalha.SLOTS_ENTRADA;
    private static final int TOTAL_SLOTS = INICIO_PRODUTOS + Fornalha.SLOTS_PRODUTO;
    private static final Spritsheet ARTE = Spritsheet.inventario();
    private static final BufferedImage PAINEL_RECEITAS = ARTE.getSprite(1120 + 386, 704, LARGURA - 386, ALTURA);
    private final InventoryMenu dono;
    private final BufferedImage fundo = ARTE.getSprite(0, 704, 386, ALTURA);
    private final BufferedImage moldura = fundo.getSubimage(224, 47, 32, 32);
    private record Sessao(Scene cena, Fornalha fornalha) {
        boolean estaNaChuva() { return cena != null && cena.estaNaChuva(fornalha.getHitbox()); }
    }
    private volatile Sessao sessao;
    private volatile int foco;
    private final TipoItem[] tiposVisiveis = new TipoItem[TOTAL_SLOTS];
    private final int[] quantidadesVisiveis = new int[TOTAL_SLOTS];
    private enum Area { MOCHILA, FORNALHA, HOTBAR, RECEITAS }
    private volatile Area areaAtiva;
    private int indiceMochila;
    private Rectangle origemArrasto;
    private volatile Point ponteiro;
    private String aviso = "";
    public MenuFornalha(InventoryMenu dono) { this.dono = dono; }
    public boolean estaAberto() { return sessao != null; }
    public void abrir(Scene cena, Fornalha fornalha) {
        foco = 0;
        for (int i = 0; i < Fornalha.SLOTS_PRODUTO; i++) {
            if (fornalha.produtoNoSlot(i) < 0) continue;
            foco = INICIO_PRODUTOS + i;
            break;
        }
        areaAtiva = Area.FORNALHA;
        indiceMochila = 0;
        origemArrasto = null;
        ponteiro = null;
        aviso = "";
        sessao = new Sessao(cena, fornalha);
    }
    public void fechar() { sessao = null; }

    void atualizarFornalha() {
        Sessao aberta = sessao;
        if (aberta == null) return;
        aberta.fornalha().atualizarUmidade(aberta.estaNaChuva());
        aberta.fornalha().tick();
    }
    private int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    private int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }
    private Rectangle botaoReceitas() { return new Rectangle(x() + 401, y() + 7, 133, 19); }
    private Rectangle slot(int i) {
        if (i < INICIO_MINERIOS) return new Rectangle(x() + 210 + i * 45, y() + 161, 32, 32);
        boolean produto = i >= INICIO_PRODUTOS;
        return new Rectangle(x() + 209 + (i - (produto ? INICIO_PRODUTOS : INICIO_MINERIOS)) * 33,
                y() + (produto ? 47 : 82), 32, 32);
    }
    private Rectangle slotMochila(int i) {
        return new Rectangle(x() + 37 + i % 5 * 27, y() + 40 + i / 5 * 27, 26, 26);
    }
    private Rectangle slotHotbar(int i) {
        return new Rectangle(x() + 34 + i * 31, y() + 224, 30, 30);
    }
    private BackpackGrid mochila() {
        return dono.getInventory().getCursor().getMochila();
    }
    public void receberTecla(int tecla) {
        if (!estaAberto()) return;
        ponteiro = null;
        if (tecla == KeyEvent.VK_R) {
            dono.consultarReceitasDaFornalha();
            return;
        }
        if (tecla==KeyEvent.VK_K || tecla==KeyEvent.VK_ESCAPE || tecla==KeyEvent.VK_BACK_SPACE || tecla==KeyEvent.VK_TAB) {
            if (dono.temItemNoCursor() && tecla != KeyEvent.VK_TAB) {
                dono.devolverItemNaMao();
                origemArrasto = null;
                aviso = "";
                return;
            }
            dono.alternar(); return;
        }
        if (tecla == KeyEvent.VK_J) {
            switch (areaAtiva) {
                case FORNALHA -> acionarSlot();
                case MOCHILA -> acionarInventario(Area.MOCHILA, indiceMochila);
                case HOTBAR -> acionarInventario(Area.HOTBAR, dono.getHotbar().getIndice());
                case RECEITAS -> dono.consultarReceitasDaFornalha();
            }
            return;
        }
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> mover(-1, 0);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> mover(1, 0);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> mover(0, -1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> mover(0, 1);
            default -> { }
        }
    }

    private void mover(int dx, int dy) {
        switch (areaAtiva) {
            case MOCHILA -> {
                int coluna = indiceMochila % 5, linha = indiceMochila / 5;
                if (dx > 0 && coluna == 4) {
                    areaAtiva = Area.FORNALHA;
                    foco = linha < 2 ? INICIO_PRODUTOS : linha < 4 ? INICIO_MINERIOS : 0;
                } else if (dy > 0 && linha == 5) {
                    areaAtiva = Area.HOTBAR;
                    dono.getHotbar().selecionar(coluna);
                } else indiceMochila = Math.clamp(linha + dy, 0, 5) * 5 + Math.clamp(coluna + dx, 0, 4);
            }
            case FORNALHA -> {
                int linha = foco >= INICIO_PRODUTOS ? 2 : foco >= INICIO_MINERIOS ? 1 : 0;
                int[] inicios = {0, INICIO_MINERIOS, INICIO_PRODUTOS};
                int coluna = foco - inicios[linha];
                if (dy < 0 && linha == 2 && !dono.temItemNoCursor()) {
                    areaAtiva = Area.RECEITAS;
                } else if (dx < 0 && coluna == 0) {
                    areaAtiva = Area.MOCHILA;
                    indiceMochila = 24 - linha * 10;
                } else if (dy > 0 && linha == 0) {
                    areaAtiva = Area.HOTBAR;
                    dono.getHotbar().selecionar(6 + foco);
                } else {
                    int destino = Math.clamp(linha - dy, 0, 2);
                    int colunas = destino == 0 ? INICIO_MINERIOS : destino == 1 ? Fornalha.SLOTS_MINERIO : Fornalha.SLOTS_PRODUTO;
                    foco = inicios[destino] + Math.clamp(coluna + dx, 0, colunas - 1);
                }
            }
            case RECEITAS -> {
                if (dy > 0) areaAtiva = Area.FORNALHA;
            }
            case HOTBAR -> {
                Hotbar barra = dono.getHotbar();
                int indice = barra.getIndice();
                if (dy < 0) {
                    if (indice < 5) {
                        areaAtiva = Area.MOCHILA;
                        indiceMochila = 25 + indice;
                    } else {
                        areaAtiva = Area.FORNALHA;
                        foco = Math.clamp(indice - 6, 0, INICIO_MINERIOS - 1);
                    }
                } else {
                    barra.selecionar(Math.floorMod(indice + dx, dono.getHotbar().capacidade()));
                }
            }
        }
        Audio.tocarDirecional();
    }
    public void clicar(int mouseX,int mouseY) {
        if (!estaAberto()) return;
        if (botaoReceitas().contains(mouseX, mouseY)) {
            dono.consultarReceitasDaFornalha();
            return;
        }
        moverMouse(mouseX, mouseY);
        origemArrasto = null;
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            Rectangle slot = slotMochila(i);
            if (slot.contains(mouseX, mouseY)) {
                clicarInventario(Area.MOCHILA, i, slot);
                return;
            }
        }
        for (int i = 0; i < dono.getHotbar().capacidade(); i++) {
            Rectangle slot = slotHotbar(i);
            if (slot.contains(mouseX, mouseY)) {
                clicarInventario(Area.HOTBAR, i, slot);
                return;
            }
        }
        clicarSlot(mouseX, mouseY);
    }

    void moverMouse(int x, int y) {
        ponteiro = x >= 0 && y >= 0 ? new Point(x, y) : null;
    }

    private void clicarInventario(Area area, int indice, Rectangle slot) {
        boolean iniciandoArrasto = !dono.temItemNoCursor();
        acionarInventario(area, indice);
        if (iniciandoArrasto && dono.temItemNoCursor()) origemArrasto = slot;
    }

    void soltarItem(int x, int y) {
        boolean soltando = origemArrasto != null && !origemArrasto.contains(x, y)
                && estaAberto() && dono.temItemNoCursor();
        origemArrasto = null;
        if (soltando) clicar(x, y);
    }

    private void clicarSlot(int mouseX, int mouseY) {
        for(int i=0;i<TOTAL_SLOTS;i++) if(slot(i).contains(mouseX,mouseY)) {
            areaAtiva = Area.FORNALHA;
            foco=i; acionarSlot(); return;
        }
    }

    private void acionarInventario(Area area, int indice) {
        areaAtiva = area;
        if (area == Area.HOTBAR) dono.getHotbar().selecionar(indice);
        else indiceMochila = indice;
        aviso = "";
        dono.confirmarSlot(area == Area.HOTBAR ? InventoryArea.HOTBAR : InventoryArea.MOCHILA, indice);
    }

    private void acionarSlot() {
        Sessao aberta = sessao;
        if (aberta == null) return;
        Fornalha fornalha = aberta.fornalha();
        if ((aberta.cena() != null && aberta.cena() != Game.sceneManager.getCurrentScene()) || !fornalha.estaPronta()
                || fornalha.estaDestruido() || fornalha.estaQuebrando() || fornalha.estaMarcadoParaDesmontar()) {
            dono.alternar(); return;
        }
        aviso = "";
        if (dono.temItemNoCursor()) {
            abastecer(aberta);
            return;
        }
        boolean entrada = foco < INICIO_PRODUTOS;
        int indice = entrada ? fornalha.entradaNoSlot(foco) : fornalha.produtoNoSlot(foco - INICIO_PRODUTOS);
        if (indice < 0) return;
        int recebidos = entrada ? fornalha.recolherEntrada(indice, dono.getHotbar())
                : fornalha.recolherProduto(indice, dono.getHotbar());
        if(recebidos>0) Audio.tocarConfirmar();
    }

    private void abastecer(Sessao aberta) {
        Fornalha fornalha = aberta.fornalha();
        ItemStack pilha = dono.itemNoCursor();
        int entrada = foco < INICIO_PRODUTOS ? fornalha.entradaParaSlot(foco, pilha.getTipo()) : -1;
        if (entrada < 0) {
            aviso = "Use um slot livre da fileira de minério ou de combustível.";
        } else if (aberta.estaNaChuva()) {
            aviso = "Cubra a fornalha antes de abastecer.";
        } else if (fornalha.molhada()) {
            aviso = "Espere a fornalha secar.";
        } else if (dono.abastecerFornalhaComCursor(fornalha, entrada, false) > 0) {
            fornalha.posicionarEntrada(foco, entrada);
            Audio.tocarConfirmar();
        } else aviso = "Entrada cheia.";
    }

    private void renderReceitas(Graphics g, Fornalha fornalha, boolean molhada) {
        int px = x() + 405;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.setColor(TINTA);
        g.drawString("Receitas descobertas", px, y() + 40);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        int linha = 0;
        for (int produto = 0; produto < Fornalha.TOTAL_PRODUTOS; produto++) {
            if (!fornalha.receitaDescoberta(produto)) continue;
            int py = y() + 55 + linha * 23;
            g.drawString(Fornalha.tipoProduto(produto).getNome().replaceFirst("^LINGOTE (DE )?", ""), px, py);
            g.drawString(Integer.toString(Fornalha.custoProduto(produto)), px + 1, py + 11);
            g.drawImage(Fornalha.tipoEntrada(produto + Fornalha.TOTAL_COMBUSTIVEIS).getSprite(), px + 14, py + 1, 12, 12, null);
            g.drawString("=", px + 32, py + 11);
            g.drawString("1", px + 46, py + 11);
            g.drawImage(Fornalha.tipoProduto(produto).getSprite(), px + 57, py + 1, 12, 12, null);
            linha++;
        }
        if (linha == 0) {
            g.drawString("Produza uma barra para", px, y() + 66);
            g.drawString("descobrir sua receita.", px, y() + 81);
        }
        g.drawString(molhada ? "Proteja da chuva e espere" : "Acenda a fornalha com", px, y() + 224);
        g.drawString(molhada ? "a fornalha secar." : "pederneira para produzir.", px, y() + 239);
    }

    public void render(Graphics g) {
        Sessao aberta = sessao;
        if (aberta == null) return;
        Fornalha fornalha = aberta.fornalha();
        int slotAtivo = foco;
        Area areaAtual = areaAtiva;
        fornalha.copiarSlots(tiposVisiveis, quantidadesVisiveis);
        Graphics desenho=g.create();
        try {
            boolean molhada = aberta.estaNaChuva() || fornalha.molhada();
            desenho.drawImage(fundo,x(),y(),null);
            // A arte original tem três colunas. Mantém os quatro espaços de cada estoque.
            desenho.setColor(new Color(fundo.getRGB(218, 54)));
            desenho.fillRect(x() + 208, y() + 47, 132, 67);
            for (int i = INICIO_MINERIOS; i < TOTAL_SLOTS; i++) {
                Rectangle area = slot(i);
                desenho.drawImage(moldura, area.x, area.y, null);
            }
            desenho.drawImage(PAINEL_RECEITAS, x() + 386, y(), null);
            renderReceitas(desenho, fornalha, molhada);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            desenho.setColor(TINTA);
            String titulo = "Fornalha";
            desenho.drawString(titulo, x() + 190 - desenho.getFontMetrics().stringWidth(titulo) / 2, y() + 24);
            Rectangle receitas = botaoReceitas();
            desenho.setColor(new Color(0xe5c895));
            desenho.fillRect(receitas.x, receitas.y, receitas.width, receitas.height);
            desenho.setColor(TINTA);
            desenho.drawRect(receitas.x, receitas.y, receitas.width, receitas.height);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            desenho.drawString("Receitas  [R]", receitas.x + 29, receitas.y + 13);
            for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
                Rectangle area = slotMochila(i);
                dono.desenharPilhaNoSlot(desenho, mochila().getItem(i), area);
            }
            for (int i = 0; i < dono.getHotbar().capacidade(); i++) {
                Rectangle area = slotHotbar(i);
                dono.desenharPilhaNoSlot(desenho, dono.getHotbar().getItem(i), area);
            }
            for(int i=0;i<TOTAL_SLOTS;i++) {
                int quantidade = quantidadesVisiveis[i];
                if (quantidade == 0) continue;
                Rectangle area=slot(i);
                TipoItem tipo = tiposVisiveis[i];
                BufferedImage imagem = tipo.getSprite();
                double escala = Math.min(1.0, Math.min(26.0 / imagem.getWidth(), 18.0 / imagem.getHeight()));
                int largura = (int) Math.round(imagem.getWidth() * escala);
                int altura = (int) Math.round(imagem.getHeight() * escala);
                desenho.drawImage(imagem, area.x + (area.width - largura) / 2,
                        area.y + 3 + (18 - altura) / 2, largura, altura, null);
                graficos.NumerosPixel.desenharDireita(desenho,Integer.toString(quantidade),
                        area.x+area.width-4,area.y+area.height-11,1,VERDE);
            }
            Rectangle cursor = switch (areaAtual) {
                case FORNALHA -> slot(slotAtivo);
                case MOCHILA -> slotMochila(indiceMochila);
                case HOTBAR -> slotHotbar(dono.getHotbar().getIndice());
                case RECEITAS -> botaoReceitas();
            };
            SeletorAnimado.desenhar(desenho, cursor);
            ItemStack carregada = dono.itemNoCursor();
            if (carregada != null) {
                Point mouse = ponteiro;
                int xItem = mouse == null ? cursor.x + cursor.width - 8 : mouse.x + 8;
                int yItem = mouse == null ? cursor.y - 8 : mouse.y + 8;
                BufferedImage imagem = carregada.getIcone();
                desenho.drawImage(imagem, xItem, yItem, null);
                graficos.NumerosPixel.desenharQuantidade(desenho, carregada.getQuantidade(),
                        xItem + imagem.getWidth(), yItem + imagem.getHeight());
            }
            String instrucao = !aviso.isEmpty() ? aviso
                    : molhada ? "Fornalha molhada"
                    : carregada != null ? "J / A ou clique para colocar. K / B devolve o item."
                    : "Selecione ou arraste um item da mochila ou da hotbar.";
            desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            desenho.setColor(TINTA);
            ItemStack destacado = switch (areaAtual) {
                case MOCHILA -> dono.getInventory().getCursor().getMochila().getItem(indiceMochila);
                case HOTBAR -> dono.getHotbar().getItem(dono.getHotbar().getIndice());
                case FORNALHA, RECEITAS -> null;
            };
            if (destacado != null) {
                InventoryMenu.desenharDescricaoItem(desenho, destacado.getTipo(), InventoryMenu.descricaoConhecida(destacado.getTipo()), x() + 16, y() + 292);
            } else if (areaAtual == Area.FORNALHA) {
                TipoItem tipo = tiposVisiveis[slotAtivo];
                if (tipo == null) TeclasMenu.linha(desenho,instrucao, x() + 16, y() + 313);
                else {
                    InventoryMenu.desenharDescricaoItem(desenho, tipo,
                            aviso.isEmpty() ? InventoryMenu.descricaoConhecida(tipo) : aviso, x() + 16, y() + 292);
                }
            } else if (areaAtual == Area.RECEITAS) {
                TeclasMenu.linha(desenho,"J para consultar as receitas de lingotes.", x() + 16, y() + 313);
            } else TeclasMenu.linha(desenho,instrucao, x() + 16, y() + 313);
        } finally { desenho.dispose(); }
    }
}
