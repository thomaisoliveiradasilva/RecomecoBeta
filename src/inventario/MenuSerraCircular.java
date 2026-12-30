package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import audios.Audio;
import construcao.Longarina;
import construcao.SerraCircular;
import graficos.NumerosPixel;
import graficos.SeletorAnimado;
import graficos.Spritsheet;
import items.TipoItem;
import main.Game;
import world.Scene;

public final class MenuSerraCircular {
    private static final int LARGURA = 560, ALTURA = 336;
    private static final Color TINTA = new Color(60, 40, 25);
    private static final Rectangle ENTRADA = new Rectangle(199, 41, 46, 44);
    private static final Rectangle ENTRADA_PEQUENA = new Rectangle(247, 41, 46, 44);
    private static final Rectangle MOTOR = new Rectangle(300, 46, 32, 32);
    private static final Rectangle CANCELAR = new Rectangle(267, 185, 32, 20);
    private static final Rectangle CONFIRMAR = new Rectangle(301, 185, 32, 20);
    private static final TipoItem[] PRODUTOS = { TipoItem.MADEIRA, TipoItem.BARROTE_PEQUENO,
        TipoItem.BARROTE, TipoItem.TABUA, TipoItem.LINHA, TipoItem.COLUNA, TipoItem.BARROTE_GRANDE, TipoItem.LENHA };
    private static final int[] RENDIMENTOS = { 10, 6, 4, 4, 4, 2, 2, 2 };
    private static final int[][] CORTES = {{3, 4, 5}, {1, 2, 6}};

    private enum Area { MOCHILA, HOTBAR, ENTRADA, MOTOR, ENTRADA_PEQUENA, CORTES, BOTOES }

    private final InventoryMenu dono;
    private final int[] quantidades = new int[PRODUTOS.length];
    private final BufferedImage fundo = Spritsheet.inventario().getSprite(560, 704, LARGURA, ALTURA);
    static final BufferedImage TRONCO_GRANDE = new Spritsheet("/res/arvores/arvores_anin.png")
            .getSprite(32 + 20 * 160 + 66, 96, 43, 16);
    private Scene cena;
    private volatile SerraCircular serra;
    private Longarina longarina;
    private Area area;
    private int mochilaSelecionada, tipoSelecionado, corteSelecionado, botaoSelecionado;
    private Rectangle origemArrasto;
    private volatile Point ponteiro;
    private String aviso = "";

    public MenuSerraCircular(InventoryMenu dono) { this.dono = dono; }

    public void abrir(Scene cena, SerraCircular serra, Longarina longarina) {
        this.cena = cena;
        this.longarina = longarina;
        area = serra.motorOperacional() && !dono.temItemNoCursor() ? Area.ENTRADA : Area.MOTOR;
        tipoSelecionado = 0;
        mochilaSelecionada = corteSelecionado = botaoSelecionado = 0;
        origemArrasto = null;
        ponteiro = null;
        aviso = "";
        Arrays.fill(quantidades, 0);
        this.serra = serra;
    }

    public void fechar() { serra = null; }
    public boolean estaAberto() { return serra != null; }

    private int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    private int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }
    private BackpackGrid mochila() { return dono.getInventory().getCursor().getMochila(); }

    private Rectangle slotMochila(int indice) {
        return new Rectangle(35 + indice % 5 * 27, 45 + indice / 5 * 27, 27, 27);
    }

    private Rectangle slotHotbar(int indice) {
        return new Rectangle(33 + indice * 31, 223, 31, 31);
    }

    private Rectangle slotCorte(int indice) { return new Rectangle(199, 102 + indice * 35, 67, 32); }

    private int disponivel() {
        if (tipoSelecionado == 0) return Game.player.getQuantidadeTroncos() + cena.getTroncosDisponiveisLongarinas();
        int total = 0;
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            ItemStack pilha = mochila().getItem(i);
            if (pilha != null && pilha.getTipo() == TipoItem.MADEIRA) total += pilha.getQuantidade();
        }
        return total;
    }

    private int totalCortes() { return Arrays.stream(quantidades).sum(); }

    public void mover(int dx, int dy) {
        if (!estaAberto()) return;
        ponteiro = null;
        aviso = "";
        int indiceBarra = dono.getHotbar().getIndice();
        switch (area) {
            case MOCHILA -> {
                int coluna = mochilaSelecionada % 5, linha = mochilaSelecionada / 5;
                if (dx > 0 && coluna == 4) {
                    if (linha == 0) area = Area.ENTRADA;
                    else {
                        area = Area.CORTES;
                        corteSelecionado = Math.min(2, (linha - 1) / 2);
                    }
                } else if (dy > 0 && linha == 5) {
                    focarHotbar(coluna);
                } else {
                    mochilaSelecionada = Math.clamp(linha + dy, 0, 5) * 5 + Math.clamp(coluna + dx, 0, 4);
                }
            }
            case HOTBAR -> {
                if (dy < 0) {
                    if (indiceBarra < 5) focarMochila(25 + indiceBarra);
                    else if (dono.temItemNoCursor()) area = Area.MOTOR;
                    else area = totalCortes() > 0 ? Area.BOTOES : Area.CORTES;
                } else if (dx != 0) {
                    focarHotbar(Math.floorMod(indiceBarra + dx, dono.getHotbar().capacidade()));
                }
            }
            case ENTRADA -> {
                if (dx < 0) focarMochila(4);
                else if (dx > 0) area = Area.ENTRADA_PEQUENA;
                else if (dy > 0) area = Area.CORTES;
            }
            case MOTOR -> {
                if (dx < 0) area = Area.ENTRADA_PEQUENA;
                else if (dy > 0) {
                    if (dono.temItemNoCursor() || !serra.motorOperacional() || totalCortes() == 0) focarHotbar(7);
                    else area = Area.BOTOES;
                }
            }
            case ENTRADA_PEQUENA -> {
                if (dx < 0) area = Area.ENTRADA;
                else if (dx > 0) area = Area.MOTOR;
                else if (dy > 0) area = Area.CORTES;
            }
            case CORTES -> {
                if (dx < 0) focarMochila(14 + corteSelecionado * 5);
                else if (dx > 0 || dy > 0 && corteSelecionado == 2) {
                    if (totalCortes() > 0) area = Area.BOTOES;
                    else if (dy > 0) focarHotbar(7);
                }
                else if (dy < 0 && corteSelecionado == 0) area = tipoSelecionado == 0 ? Area.ENTRADA : Area.ENTRADA_PEQUENA;
                else corteSelecionado = Math.clamp(corteSelecionado + dy, 0, 2);
            }
            case BOTOES -> {
                if (dy < 0) area = Area.MOTOR;
                else if (dy > 0) focarHotbar(botaoSelecionado == 0 ? 8 : 9);
                else if (dx < 0 && botaoSelecionado == 0) area = Area.CORTES;
                else botaoSelecionado = Math.clamp(botaoSelecionado + dx, 0, 1);
            }
        }
        Audio.tocarDirecional();
    }

    private void focarHotbar(int indice) {
        area = Area.HOTBAR;
        dono.getHotbar().selecionar(indice);
    }

    private void focarMochila(int indice) {
        area = Area.MOCHILA;
        mochilaSelecionada = indice;
    }

    public boolean voltar() {
        aviso = "";
        origemArrasto = null;
        if (dono.temItemNoCursor()) {
            dono.devolverItemNaMao();
            return false;
        }
        if (area == Area.CORTES && totalCortes() > 0) {
            quantidades[CORTES[tipoSelecionado][corteSelecionado]] = 0;
            Audio.tocarConfirmar();
            return false;
        }
        Audio.tocarConfirmar();
        return true;
    }

    public boolean confirmar() {
        if (!estaAberto()) return false;
        aviso = "";
        switch (area) {
            case MOCHILA -> dono.confirmarSlot(InventoryArea.MOCHILA, mochilaSelecionada);
            case HOTBAR -> dono.confirmarSlot(InventoryArea.HOTBAR, dono.getHotbar().getIndice());
            case MOTOR -> acionarMotor();
            case ENTRADA, ENTRADA_PEQUENA -> {
                if (!dono.temItemNoCursor()) {
                    int tipo = area == Area.ENTRADA ? 0 : 1;
                    if (tipoSelecionado != tipo) {
                        tipoSelecionado = tipo;
                        corteSelecionado = 0;
                        Arrays.fill(quantidades, 0);
                    }
                    area = Area.CORTES;
                    Audio.tocarConfirmar();
                }
            }
            case CORTES -> {
                if (dono.temItemNoCursor()) aviso = "Use o encaixe do motor para instalar.";
                else if (serra.motorQueimado()) aviso = "Substitua o motor queimado.";
                else if (!serra.motorOperacional()) aviso = "Instale um motor para cortar.";
                else if (totalCortes() >= disponivel()) aviso = "Sem troncos suficientes.";
                else {
                    quantidades[CORTES[tipoSelecionado][corteSelecionado]]++;
                    Audio.tocarConfirmar();
                }
            }
            case BOTOES -> {
                if (dono.temItemNoCursor()) aviso = "Guarde o item antes de confirmar.";
                else if (botaoSelecionado == 0) {
                    Arrays.fill(quantidades, 0);
                    area = Area.CORTES;
                    Audio.tocarConfirmar();
                } else if (serra.motorQueimado()) aviso = "Substitua o motor queimado.";
                else if (!serra.motorOperacional()) aviso = "Instale um motor para cortar.";
                else if (totalCortes() == 0) aviso = "Selecione pelo menos um corte.";
                else if (totalCortes() > disponivel()) aviso = "Confira os troncos disponíveis.";
                else {
                    cena.solicitarCortesSerra(serra, longarina, mochila(), tipoSelecionado, quantidades.clone());
                    Audio.tocarConfirmar();
                    return true;
                }
            }
        }
        return false;
    }

    private void acionarMotor() {
        ItemStack pilha = dono.itemNoCursor();
        if (pilha == null) {
            boolean queimado = serra.motorQueimado();
            if (serra.getMotorInstalado() == null) aviso = "Pegue um motor da mochila ou da hotbar.";
            else if (serra.retirarMotor(dono.getHotbar())) {
                aviso = queimado ? "Motor queimado descartado." : "Motor guardado na hotbar ou na mochila.";
            } else aviso = "Libere espaço para guardar o motor.";
            return;
        }
        if (!pilha.getTipo().ehMotorDaSerra()) aviso = "Pegue um motor da mochila ou da hotbar.";
        else if (cena.estaNaChuva(serra.getHitbox())) aviso = "Não dá para instalar o motor com a serra na chuva.";
        else if (dono.instalarMotorComCursor(serra, false)) {
            aviso = "Motor instalado.";
        } else aviso = "Motor igual ou sem espaço para guardar o anterior.";
    }

    void moverMouse(int x, int y) {
        ponteiro = x >= 0 && y >= 0 ? new Point(x - x(), y - y()) : null;
    }

    boolean clicar(int mouseX, int mouseY) {
        moverMouse(mouseX, mouseY);
        origemArrasto = null;
        Point ponto = new Point(mouseX - x(), mouseY - y());
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            Rectangle slot = slotMochila(i);
            if (slot.contains(ponto)) {
                focarMochila(i);
                return acionarInventario(slot);
            }
        }
        for (int i = 0; i < dono.getHotbar().capacidade(); i++) {
            Rectangle slot = slotHotbar(i);
            if (slot.contains(ponto)) {
                focarHotbar(i);
                return acionarInventario(slot);
            }
        }
        if (MOTOR.contains(ponto)) area = Area.MOTOR;
        else if (ENTRADA_PEQUENA.contains(ponto)) area = Area.ENTRADA_PEQUENA;
        else if (ENTRADA.contains(ponto)) area = Area.ENTRADA;
        else if (CANCELAR.contains(ponto) || CONFIRMAR.contains(ponto)) {
            if (totalCortes() == 0) return false;
            area = Area.BOTOES;
            botaoSelecionado = CONFIRMAR.contains(ponto) ? 1 : 0;
        } else {
            for (int i = 0; i < 3; i++) {
                if (slotCorte(i).contains(ponto)) {
                    area = Area.CORTES;
                    corteSelecionado = i;
                    return confirmar();
                }
            }
            return false;
        }
        return confirmar();
    }

    private boolean acionarInventario(Rectangle slot) {
        boolean vazio = !dono.temItemNoCursor();
        confirmar();
        if (vazio && dono.temItemNoCursor()) origemArrasto = slot;
        return false;
    }

    void soltarItem(int mouseX, int mouseY) {
        Rectangle origem = origemArrasto;
        origemArrasto = null;
        if (origem != null && estaAberto() && dono.temItemNoCursor()
                && !origem.contains(mouseX - x(), mouseY - y())) clicar(mouseX, mouseY);
    }

    static void desenharBotaoConfirmacao(Graphics g, Rectangle destino, boolean confirmar) {
        int x = confirmar ? 684 : 650;
        g.drawImage(ArteConfirmacao.FOLHA, destino.x, destino.y, destino.x + destino.width,
                destino.y + destino.height, x, 401, x + 30, 419, null);
    }

    private static final class ArteConfirmacao {
        private static final BufferedImage FOLHA = Spritsheet.inventario().spritsheet;
    }

    private void desenharIcone(Graphics g, BufferedImage imagem, Rectangle slot) {
        double escala = Math.min(1, Math.min((slot.width - 4.0) / imagem.getWidth(),
                (slot.height - 4.0) / imagem.getHeight()));
        int largura = (int) (imagem.getWidth() * escala);
        int altura = (int) (imagem.getHeight() * escala);
        g.drawImage(imagem, slot.x + (slot.width - largura) / 2, slot.y + (slot.height - altura) / 2,
                largura, altura, null);
    }

    private void centralizar(Graphics g, String texto, int centro, int altura) {
        g.drawString(texto, centro - g.getFontMetrics().stringWidth(texto) / 2, altura);
    }

    private String nomeCorte(int corte) {
        return switch (PRODUTOS[corte]) {
            case BARROTE_PEQUENO -> "Barrote pequeno";
            case BARROTE_GRANDE -> "Barrote grande";
            case BARROTE -> "Barrote";
            case TABUA -> "Tábua";
            case LINHA -> "Linha";
            case COLUNA -> "Coluna";
            default -> PRODUTOS[corte].getNome();
        };
    }

    public void render(Graphics g) {
        SerraCircular serra = this.serra;
        if (serra == null) return;
        Graphics desenho = g.create();
        try {
            desenho.translate(x(), y());
            desenho.drawImage(fundo, 0, 0, null);
            if (totalCortes() == 0) {
                desenho.setColor(new Color(fundo.getRGB(270, 179), true));
                desenho.fillRect(CANCELAR.x, CANCELAR.y,
                        CONFIRMAR.x + CONFIRMAR.width - CANCELAR.x, CANCELAR.height);
            }
            for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
                Rectangle slot = slotMochila(i);
                dono.desenharItemMochila(desenho, mochila().getItem(i), slot.x - 1, slot.y);
            }
            for (int i = 0; i < dono.getHotbar().capacidade(); i++) {
                Rectangle slot = slotHotbar(i);
                dono.desenharItemHotbar(desenho, dono.getHotbar().getItem(i), slot.x, slot.y);
            }

            desenho.setColor(TINTA);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            centralizar(desenho, "Serra circular", 188, 24);
            desenharIcone(desenho, TRONCO_GRANDE, ENTRADA);
            TipoItem motor = serra.getMotorInstalado();
            if (motor != null) desenharIcone(desenho, motor.getSprite(), MOTOR);
            desenharIcone(desenho, TipoItem.MADEIRA.getSprite(), ENTRADA_PEQUENA);
            if (serra.motorQueimado()) {
                desenho.setColor(new Color(180, 44, 31));
                int cx = (int) MOTOR.getCenterX(), cy = (int) MOTOR.getCenterY();
                desenho.drawLine(cx - 8, cy - 8, cx + 8, cy + 8);
                desenho.drawLine(cx + 8, cy - 8, cx - 8, cy + 8);
            }

            desenho.setColor(TINTA);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            desenho.drawString("Cortes disponíveis", 403, 34);
            desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            desenho.drawString(tipoSelecionado == 0 ? "Tronco grande" : "Tronco pequeno", 403, 56);
            desenho.drawString("Disponíveis: " + disponivel(), 403, 73);
            String estadoMotor = motor == null ? "Sem motor" : serra.motorQueimado() ? "Motor queimado"
                    : "Potência: " + serra.getPotenciaMotor() + "%";
            desenho.drawString(estadoMotor, 403, 94);
            for (int i = 0; i < 3; i++) {
                int corte = CORTES[tipoSelecionado][i];
                Rectangle slot = slotCorte(i);
                desenharIcone(desenho, PRODUTOS[corte].getSprite(),
                        new Rectangle(slot.x + 3, slot.y + 2, slot.width - 9, slot.height - 10));
                if (quantidades[corte] > 0) NumerosPixel.desenharQuantidade(desenho,
                        quantidades[corte] * RENDIMENTOS[corte], slot.x + slot.width - 4, slot.y + slot.height - 3);
                desenho.setColor(TINTA);
                desenho.drawString(nomeCorte(corte), 403, slot.y + 13);
                desenho.drawString(RENDIMENTOS[corte] + " por tronco", 403, slot.y + 27);
            }
            desenho.drawString("Troncos no pedido: " + totalCortes(), 403, 238);

            Rectangle cursor = switch (area) {
                case MOCHILA -> slotMochila(mochilaSelecionada);
                case HOTBAR -> slotHotbar(dono.getHotbar().getIndice());
                case ENTRADA -> ENTRADA;
                case MOTOR -> MOTOR;
                case ENTRADA_PEQUENA -> ENTRADA_PEQUENA;
                case CORTES -> slotCorte(corteSelecionado);
                case BOTOES -> botaoSelecionado == 0 ? CANCELAR : CONFIRMAR;
            };
            SeletorAnimado.desenhar(desenho, cursor);
            ItemStack carregada = dono.itemNoCursor();
            desenho.setColor(TINTA);
            String instrucao = !aviso.isEmpty() ? aviso
                    : carregada != null ? "J / A ou clique para colocar. K / B devolve o item."
                    : area == Area.ENTRADA || area == Area.ENTRADA_PEQUENA ? "J / A ou clique para escolher o tronco."
                    : area == Area.CORTES ? totalCortes() == 0
                            ? "J / A adiciona. K / B fecha o menu."
                            : "J / A adiciona. K / B zera o corte selecionado."
                    : area == Area.MOTOR && motor != null ? "J / A ou clique para retirar o motor."
                    : "Pegue ou arraste um motor da mochila ou da hotbar.";
            ItemStack destacado = switch (area) {
                case MOCHILA -> mochila().getItem(mochilaSelecionada);
                case HOTBAR -> dono.getHotbar().getItem(dono.getHotbar().getIndice());
                default -> null;
            };
            if (!aviso.isEmpty()) {
                desenho.drawString(aviso, 16, 313);
            } else if (destacado != null) {
                InventoryMenu.desenharDescricaoItem(desenho, destacado.getTipo(), InventoryMenu.descricaoConhecida(destacado.getTipo()), 16, 292);
            } else if (area == Area.MOTOR && motor != null) {
                InventoryMenu.desenharDescricaoItem(desenho, motor, InventoryMenu.descricaoConhecida(motor), 16, 292);
            } else if (area == Area.CORTES) {
                desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                desenho.drawString(nomeCorte(CORTES[tipoSelecionado][corteSelecionado]), 16, 305);
                desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
                TeclasMenu.linha(desenho,instrucao, 16, 320);
            } else {
                TeclasMenu.linha(desenho,instrucao, 16, 313);
            }
            if (carregada != null) {
                Point mouse = ponteiro;
                int px = mouse == null ? cursor.x + cursor.width - 8 : mouse.x + 8;
                int py = mouse == null ? cursor.y - 8 : mouse.y + 8;
                BufferedImage sprite = carregada.getIcone();
                desenho.drawImage(sprite, px, py, null);
                NumerosPixel.desenharQuantidade(desenho, carregada.getQuantidade(), px + sprite.getWidth(), py + sprite.getHeight());
            }
        } finally {
            desenho.dispose();
        }
    }
}
