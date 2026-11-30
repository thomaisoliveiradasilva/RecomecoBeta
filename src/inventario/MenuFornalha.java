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
    private final BufferedImage[] silhuetas = criarSilhuetas();
    private static final Color VERDE = new Color(90, 230, 110);
    private static final TipoItem[] ITENS = { TipoItem.LENHA, TipoItem.CARVAO,
        TipoItem.MINERIO_FERRO, TipoItem.MINERIO_COBRE, TipoItem.BARRA_FERRO, TipoItem.BARRA_COBRE };
    private final InventoryMenu dono;
    private final BufferedImage fundo = new Spritsheet("/res/menus/inventario.png").getSprite(0,704,LARGURA,ALTURA);
    private record Sessao(Scene cena, Fornalha fornalha) {
        boolean estaNaChuva() { return cena != null && cena.estaNaChuva(fornalha.getHitbox()); }
    }
    private volatile Sessao sessao;
    private int foco;
    private enum Area { MOCHILA, FORNALHA, HOTBAR }
    private Area areaAtiva;
    private int indiceMochila;
    private Rectangle origemArrasto;
    private volatile Point ponteiro;
    private String aviso = "";
    public MenuFornalha(InventoryMenu dono) { this.dono = dono; }
    public boolean estaAberto() { return sessao != null; }
    public void abrir(Scene cena, Fornalha fornalha) {
        foco = fornalha.getSaida(0) > 0 ? 4 : fornalha.getSaida(1) > 0 ? 5 : 0;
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
    private Rectangle slot(int i) {
        if (i < 2) return new Rectangle(x() + 209 + i * 45, y() + 161, 32, 32);
        return new Rectangle(x() + 235 + i % 2 * 34, y() + (i < 4 ? 85 : 50), 32, 32);
    }
    private Rectangle slotMochila(int i) {
        return new Rectangle(x() + 35 + i % 5 * 27, y() + 45 + i / 5 * 27, 27, 27);
    }
    private Rectangle slotHotbar(int i) {
        return new Rectangle(x() + 33 + i * 31, y() + 223, 31, 31);
    }
    private BackpackGrid mochila() {
        return dono.getInventory().getCursor().getMochila();
    }
    public void receberTecla(int tecla) {
        if (!estaAberto()) return;
        ponteiro = null;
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
                    foco = 4 - (linha / 2) * 2;
                } else if (dy > 0 && linha == 5) {
                    areaAtiva = Area.HOTBAR;
                    dono.getHotbar().selecionar(coluna);
                } else indiceMochila = Math.clamp(linha + dy, 0, 5) * 5 + Math.clamp(coluna + dx, 0, 4);
            }
            case FORNALHA -> {
                if (dx < 0 && foco % 2 == 0) {
                    areaAtiva = Area.MOCHILA;
                    indiceMochila = foco >= 4 ? 4 : foco >= 2 ? 14 : 24;
                } else if (dy > 0 && foco < 2) {
                    areaAtiva = Area.HOTBAR;
                    dono.getHotbar().selecionar(foco == 0 ? 6 : 8);
                } else if (dy != 0) {
                    foco = Math.clamp(foco / 2 - dy, 0, 2) * 2 + foco % 2;
                } else {
                    foco = foco / 2 * 2 + Math.clamp(foco % 2 + dx, 0, 1);
                }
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
                        foco = indice <= 7 ? 0 : 1;
                    }
                } else {
                    barra.selecionar(Math.floorMod(indice + dx, Hotbar.TOTAL_SLOTS));
                }
            }
        }
        Audio.tocarDirecional();
    }
    public void clicar(int mouseX,int mouseY) {
        if (!estaAberto()) return;
        moverMouse(mouseX, mouseY);
        origemArrasto = null;
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            Rectangle slot = slotMochila(i);
            if (slot.contains(mouseX, mouseY)) {
                clicarInventario(Area.MOCHILA, i, slot);
                return;
            }
        }
        for (int i = 0; i < Hotbar.TOTAL_SLOTS; i++) {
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
        for(int i=0;i<ITENS.length;i++) if(slot(i).contains(mouseX,mouseY)) {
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
        if (aberta.cena() != Game.sceneManager.getCurrentScene() || !fornalha.estaPronta()
                || fornalha.estaDestruido() || fornalha.estaQuebrando() || fornalha.estaMarcadoParaDesmontar()) {
            dono.alternar(); return;
        }
        aviso = "";
        if (dono.temItemNoCursor()) {
            abastecer(aberta);
            return;
        }
        int recebidos=foco<4 ? fornalha.recolherEntrada(foco,dono.getHotbar())
                : fornalha.recolherProduto(foco-4,dono.getHotbar());
        if(recebidos>0) Audio.tocarConfirmar();
    }

    private void abastecer(Sessao aberta) {
        Fornalha fornalha = aberta.fornalha();
        ItemStack pilha = dono.itemNoCursor();
        if (pilha == null || foco >= 4 || pilha.getTipo() != ITENS[foco]) {
            aviso = "Coloque o item na entrada correspondente.";
        } else if (aberta.estaNaChuva()) {
            aviso = "Cubra a fornalha antes de abastecer.";
        } else if (fornalha.molhada()) {
            aviso = "Espere a fornalha secar.";
        } else if (dono.abastecerFornalhaComCursor(fornalha, foco, false) > 0) {
            Audio.tocarConfirmar();
        } else aviso = "Entrada cheia.";
    }
    private static BufferedImage[] criarSilhuetas() {
        BufferedImage[] imagens = new BufferedImage[ITENS.length];
        for (int i = 0; i < imagens.length; i++) {
            BufferedImage original = ITENS[i].getSprite();
            var imagem = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < original.getHeight(); y++)
                for (int x = 0; x < original.getWidth(); x++)
                    if ((original.getRGB(x, y) >>> 24) != 0) imagem.setRGB(x, y, 0x60543c29);
            imagens[i] = imagem;
        }
        return imagens;
    }

    private void renderReceitas(Graphics g, Fornalha fornalha, boolean molhada) {
        int px = x() + 405;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.setColor(TINTA);
        g.drawString("Receitas descobertas", px, y() + 29);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        int linha = 0;
        for (int produto = 0; produto < 2; produto++) {
            if (!fornalha.receitaDescoberta(produto)) continue;
            int py = y() + 43 + linha * 43;
            g.drawString(produto == 0 ? "Ferro" : "Cobre", px, py);
            g.drawString("3", px + 1, py + 21);
            g.drawImage(ITENS[produto + 2].getSprite(), px + 14, py + 8, 18, 18, null);
            g.drawString("=", px + 42, py + 21);
            g.drawString("1", px + 62, py + 21);
            g.drawImage(ITENS[produto + 4].getSprite(), px + 77, py + 8, 22, 18, null);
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
        Graphics desenho=g.create();
        try {
            boolean molhada = aberta.estaNaChuva() || fornalha.molhada();
            desenho.drawImage(fundo,x(),y(),null);
            renderReceitas(desenho, fornalha, molhada);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            desenho.setColor(TINTA);
            String titulo = "Fornalha";
            desenho.drawString(titulo, x() + 190 - desenho.getFontMetrics().stringWidth(titulo) / 2, y() + 24);
            for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
                Rectangle area = slotMochila(i);
                dono.desenharItemMochila(desenho, mochila().getItem(i), area.x - 1, area.y);
            }
            for (int i = 0; i < Hotbar.TOTAL_SLOTS; i++) {
                Rectangle area = slotHotbar(i);
                dono.desenharItemHotbar(desenho, dono.getHotbar().getItem(i), area.x, area.y);
            }
            for(int i=0;i<ITENS.length;i++) {
                int quantidade=i<4 ? fornalha.getEntrada(i) : fornalha.getSaida(i-4);
                Rectangle area=slot(i);
                BufferedImage imagem=quantidade==0 ? silhuetas[i] : ITENS[i].getSprite();
                int imagemX=area.x+(area.width-imagem.getWidth())/2;
                int imagemY=area.y+(area.height-(quantidade == 0 ? 0 : 8)-imagem.getHeight())/2;
                desenho.drawImage(imagem,imagemX,imagemY,null);
                if(quantidade==0) continue;
                graficos.NumerosPixel.desenharDireita(desenho,Integer.toString(quantidade),
                        area.x+area.width-3,area.y+area.height-8,1,VERDE);
            }
            Rectangle cursor = switch (areaAtiva) {
                case FORNALHA -> slot(foco);
                case MOCHILA -> slotMochila(indiceMochila);
                case HOTBAR -> slotHotbar(dono.getHotbar().getIndice());
            };
            SeletorAnimado.desenhar(desenho, cursor);
            ItemStack carregada = dono.itemNoCursor();
            if (carregada != null) {
                Point mouse = ponteiro;
                int xItem = mouse == null ? cursor.x + cursor.width - 8 : mouse.x + 8;
                int yItem = mouse == null ? cursor.y - 8 : mouse.y + 8;
                BufferedImage imagem = carregada.getTipo().getSprite();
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
            ItemStack destacado = switch (areaAtiva) {
                case MOCHILA -> dono.getInventory().getCursor().getMochila().getItem(indiceMochila);
                case HOTBAR -> dono.getHotbar().getItem(dono.getHotbar().getIndice());
                case FORNALHA -> null;
            };
            if (destacado != null) {
                InventoryMenu.desenharDescricaoItem(desenho, destacado.getTipo(), destacado.getTipo().getDescricao(), x() + 16, y() + 292);
            } else if (areaAtiva == Area.FORNALHA) {
                TipoItem tipo = ITENS[foco];
                InventoryMenu.desenharDescricaoItem(desenho, tipo,
                        aviso.isEmpty() ? tipo.getDescricao() : aviso, x() + 16, y() + 292);
            } else desenho.drawString(instrucao, x() + 16, y() + 313);
        } finally { desenho.dispose(); }
    }
}
