package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import audios.Audio;
import graficos.ArteForja;
import graficos.SeletorAnimado;
import graficos.Spritsheet;
import graficos.SpritePixel;
import items.TipoItem;
import main.Game;
import plataformaTiles.ForjaRustica;

final class MenuForja {


    private static final LigaForja[] LIGAS = java.util.Arrays.stream(LigaForja.values())
            .sorted(java.util.Comparator.comparing(liga -> !liga.naFornalhaComum()))
            .toArray(LigaForja[]::new);
    private static final int LINHAS_VISIVEIS = 4;
    private static final int RECEITAS_POR_LINHA = 3;
    private static final TipoItem[] EQUIPAMENTOS = {TipoItem.MACHADO, TipoItem.PICARRETA,
            TipoItem.MACA_DE_GUERRA, TipoItem.ENXADA, TipoItem.MARRETA, TipoItem.SERROTE, TipoItem.ESPADA};
    private static final int ABAS_NO_SPRITE = 6;
    private record Receita(int liga, int coluna) {}
    private int categoria;
    private List<Receita> receitas = receitasDaCategoria(0, false);
    private static final int PAINEL_DETALHES = 158;
    private static final int LARGURA = 560;
    private static final int ALTURA = 336;
    private static final Color TEXTO = InventoryMenu.TINTA_DETALHES_ITEM;
    private static final Color SEPARADOR = new Color(0x81664c);
    private static final Color FALTANDO = new Color(0x8b2d20);
    private static final Font TITULO = InventoryMenu.FONTE_TITULO;
    private static final Font FONTE = InventoryMenu.FONTE_DETALHES_ITEM;
    private static final Spritsheet INVENTARIO = Spritsheet.inventario();
    private static final BufferedImage FUNDO = INVENTARIO.getSprite(1120, 704, LARGURA, ALTURA);
    private static final BufferedImage CONFIRMAR = INVENTARIO.getSprite(861, 889, 32, 20);
    private static final BufferedImage SLOT = new Spritsheet("/res/menus/hotbar.png").getSprite(32, 273, 32, 31);
    private final InventoryMenu dono;
    private ForjaRustica forja;
    private boolean consultaFornalha;
    private boolean focoAbas;
    private boolean focoConfirmar;
    private ForjaRustica ultimaForja;
    private Receita ultimaReceita;
    private int linha;
    private int coluna;
    private int primeiraLinha;
    private int receitaSelecionada;
    private int quantidadeLote;
    private String aviso = "";
    private static final Color BRILHO_METAL = new Color(0xffbc51);
    private static final long PREPARO_MS = 140;
    private static final long INTERVALO_METAL_MS = 85;
    private static final int VELOCIDADE_VOO = 3;
    private record MetalVoando(Rectangle origem, BufferedImage imagem) {}
    private record Entrega(long inicio, ForjaRustica forja, LigaForja liga, TipoItem equipamento, int quantidade,
            Rectangle destino, List<MetalVoando> metais, Receita receita) {}
    private volatile Entrega entrega;

    MenuForja(InventoryMenu dono) { this.dono = dono; }

    private static List<Receita> receitasDaCategoria(int categoria, boolean consultaFornalha) {
        List<Receita> grade = new ArrayList<>();
        for (int i = 0; i < LIGAS.length; i++) {
            LigaForja liga = LIGAS[i];
            if (categoria == 0 ? liga.naFornalhaComum() == consultaFornalha : liga.nivel > 0) {
                grade.add(new Receita(i, categoria));
            }
        }
        return List.copyOf(grade);
    }

    boolean estaAberto() { return forja != null || consultaFornalha; }

    void abrir(ForjaRustica selecionada) {
        forja = selecionada;
        consultaFornalha = false;
        reiniciarSelecao();
        if (ultimaForja == forja && ultimaReceita != null) {
            categoria = ultimaReceita.coluna();
            receitas = receitasDaCategoria(categoria, false);
            posicionarReceita(receitas.indexOf(ultimaReceita));
        }
    }

    void abrirConsultaFornalha() {
        forja = null;
        consultaFornalha = true;
        reiniciarSelecao();
    }

    private void reiniciarSelecao() {
        linha = coluna = primeiraLinha = receitaSelecionada = 0;
        categoria = 0;
        receitas = receitasDaCategoria(categoria, consultaFornalha);
        posicionarReceita(0);
        focoAbas = false;
        aviso = "";
    }

    void fechar() {
        forja = null;
        consultaFornalha = false;
        entrega = null;
    }

    void receberTecla(int tecla) {
        if (entrega != null) return;
        if (focoConfirmar) {
            switch (tecla) {
                case KeyEvent.VK_J, KeyEvent.VK_ENTER, KeyEvent.VK_U -> confirmar();
                case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_K -> {
                    focoConfirmar = false;
                    Audio.tocarDirecional();
                }
                case KeyEvent.VK_ESCAPE, KeyEvent.VK_TAB -> sair();
                default -> { }
            }
            return;
        }
        switch (tecla) {
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_TAB -> sair();
            case KeyEvent.VK_K -> sair();
            case KeyEvent.VK_ENTER, KeyEvent.VK_U -> {
                if (!consultaFornalha && !focoAbas && coluna == 0 && quantidadeLote > 0) confirmar();
                else if (tecla == KeyEvent.VK_ENTER) receberTecla(KeyEvent.VK_J);
            }
            case KeyEvent.VK_BACK_SPACE, KeyEvent.VK_MINUS, KeyEvent.VK_SUBTRACT -> reduzirLote();
            case KeyEvent.VK_J -> {
                if (focoAbas) {
                    focoAbas = false;
                    Audio.tocarDirecional();
                } else if (!consultaFornalha) escolherReceita();
            }
            case KeyEvent.VK_W, KeyEvent.VK_UP -> moverVertical(-1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> moverVertical(1);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> {
                if (focoAbas) trocarCategoria(categoria - 1);
                else selecionar(receitaSelecionada - 1);
            }
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> {
                if (focoAbas) trocarCategoria(categoria + 1);
                else if (quantidadeLote > 0) {
                    focoConfirmar = true;
                    Audio.tocarDirecional();
                }
                else selecionar(receitaSelecionada + 1);
            }
            case KeyEvent.VK_PAGE_UP -> selecionar(receitaSelecionada - LINHAS_VISIVEIS * RECEITAS_POR_LINHA);
            case KeyEvent.VK_PAGE_DOWN -> selecionar(receitaSelecionada + LINHAS_VISIVEIS * RECEITAS_POR_LINHA);
            default -> { }
        }
    }

    private void sair() {
        if (consultaFornalha) fechar();
        else dono.alternar();
    }

    private void moverVertical(int direcao) {
        if (focoAbas) {
            if (direcao > 0) {
                focoAbas = false;
                Audio.tocarDirecional();
            }
        }
        else if (!consultaFornalha && direcao < 0 && receitaSelecionada < RECEITAS_POR_LINHA) {
            focoAbas = true;
            aviso = "";
            Audio.tocarDirecional();
        }
        else selecionar(receitaSelecionada + direcao * RECEITAS_POR_LINHA);
    }

    private void selecionar(int indice) {
        selecionar(indice, true);
    }

    private void selecionar(int indice, boolean tocarSom) {
        indice = Math.clamp(indice, 0, receitas.size() - 1);
        if (indice == receitaSelecionada && !focoAbas) return;
        focoAbas = false;
        posicionarReceita(indice);
        aviso = "";
        if (tocarSom) Audio.tocarDirecional();
    }

    private void trocarCategoria(int destino) {
        destino = Math.floorMod(destino, EQUIPAMENTOS.length + 1);
        if (categoria == destino) return;
        categoria = destino;
        receitas = receitasDaCategoria(categoria, consultaFornalha);
        aviso = "";
        primeiraLinha = 0;
        posicionarReceita(0);
        Audio.tocarDirecional();
    }

    private int linhasRolaveis() {
        return Math.max(0, Math.ceilDiv(receitas.size(), RECEITAS_POR_LINHA) - LINHAS_VISIVEIS);
    }

    private void posicionarReceita(int indice) {
        focoConfirmar = false;
        quantidadeLote = 0;
        receitaSelecionada = indice;
        Receita receita = receitas.get(indice);
        linha = receita.liga();
        coluna = receita.coluna();
        int linhaGrade = indice / RECEITAS_POR_LINHA;
        primeiraLinha = Math.clamp(primeiraLinha, Math.max(0, linhaGrade - LINHAS_VISIVEIS + 1),
                Math.min(linhaGrade, linhasRolaveis()));
    }

    void clicar(int x, int y) {
        if (entrega != null) return;
        focoConfirmar = false;
        if (!consultaFornalha && coluna == 0) {
            if (quantidadeLote > 0 && botaoLote(0).contains(x, y)) {
                confirmar();
                return;
            }
            if (quantidadeLote > 0 && botaoLote(-1).contains(x, y)) {
                reduzirLote();
                return;
            }
            if (slotLingote().contains(x, y) || quantidadeLote > 0 && botaoLote(1).contains(x, y)) {
                escolherReceita();
                return;
            }
            ItemStack pilha = materialClicado(x, y);
            if (pilha != null) {
                for (int i = 0; i < receitas.size(); i++) {
                    int indice = (receitaSelecionada + i) % receitas.size();
                    if (LIGAS[receitas.get(indice).liga()].base() != pilha.getTipo()) continue;
                    selecionar(indice, false);
                    escolherReceita();
                    return;
                }
            }
        }
        for (int i = primeiraAbaVisivel(); !consultaFornalha && i < fimAbasVisiveis(); i++) {
            if (abaCategoria(i).contains(x, y)) {
                focoAbas = true;
                trocarCategoria(i);
                return;
            }
        }
        if (!consultaFornalha && coluna > 0 && (botao().contains(x, y)
                || linhaEquipamento().contains(x, y) || slotLingote().contains(x, y))) {
            confirmar();
            return;
        }
        if (linhasRolaveis() > 0 && (setaRolagem(false).contains(x, y) || setaRolagem(true).contains(x, y))) {
            selecionar(receitaSelecionada + (setaRolagem(true).contains(x, y) ? 1 : -1) * RECEITAS_POR_LINHA);
            return;
        }
        if (linhasRolaveis() > 0 && trilhoRolagem().contains(x, y)) {
            Rectangle trilho = trilhoRolagem();
            Rectangle cursor = cursorRolagem();
            if (!cursor.contains(x, y)) {
                int alcance = trilho.height - cursor.height;
                int posicao = Math.clamp(y - trilho.y - cursor.height / 2, 0, alcance);
                int novaPrimeira = Math.round((float) posicao * linhasRolaveis() / alcance);
                selecionar(novaPrimeira * RECEITAS_POR_LINHA);
                primeiraLinha = novaPrimeira;
            }
            return;
        }
        for (int i = primeiraLinha * RECEITAS_POR_LINHA; i < fimReceitasVisiveis(); i++) {
            if (!celula(i).contains(x, y)) continue;
            selecionar(i, consultaFornalha);
            if (!consultaFornalha) escolherReceita();
            return;
        }
    }

    private ItemStack materialClicado(int x, int y) {
        var mochila = dono.getInventory().getCursor().getMochila();
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++)
            if (slotMaterial(i, false).contains(x, y)) return mochila.getItem(i);
        for (int i = 1; i < dono.getHotbar().capacidade(); i++)
            if (slotMaterial(i, true).contains(x, y)) return dono.getHotbar().getItem(i);
        return null;
    }

    private Rectangle slotLingote() {
        return new Rectangle(xDetalhes() + (PAINEL_DETALHES - SLOT.getWidth()) / 2,
                y() + 21, SLOT.getWidth(), SLOT.getHeight());
    }



    private void escolherReceita() {
        if (coluna != 0) {
            confirmar();
            return;
        }
        if (forja.lingoteNaForja()) aviso = "A bigorna está ocupada.";
        else if (!LIGAS[linha].podeRefinar(dono.getInventory(), quantidadeLote + 1))
            aviso = "Sem materiais ou espaço na pilha para mais um lingote.";
        else {
            quantidadeLote++;
            aviso = "";
            Audio.tocarLingoteNaBigorna();
        }
    }

    private void reduzirLote() {
        if (quantidadeLote == 0) return;
        quantidadeLote--;
        aviso = "";
        Audio.tocarDirecional();
    }

    private Rectangle botaoLote(int acao) {
        int topo = y() + 245;
        return acao == 0 ? new Rectangle(xDetalhes() + 84, topo, 64, 20)
                : new Rectangle(xDetalhes() + (acao < 0 ? 10 : 60), topo, 20, 20);
    }

    private void confirmar() {
        synchronized (dono) {
            prepararEntrega();
        }
    }

    private void prepararEntrega() {
        if (consultaFornalha) return;
        if (entrega != null) return;
        if (forja == null || !forja.estaPronta() || forja.estaDestruido() || forja.estaQuebrando()
                || forja.estaMarcadoParaDesmontar()) {
            dono.alternar();
            return;
        }
        LigaForja liga = LIGAS[linha];
        if (forja.lingoteNaForja()) {
            aviso = "Conclua o trabalho atual antes de iniciar outro.";
            return;
        }
        if (coluna == 0) {
            if (!liga.podeRefinar(dono.getInventory(), quantidadeLote)) {
                aviso = "Faltam materiais para refinar este lingote.";
                return;
            }
            // A prévia tem duração limitada. O lote inteiro é animado no cenário.
            int visiveis = Math.min(quantidadeLote, 4);
            var metais = buscarMetais(liga.base(), visiveis);
            if (metais.size() != visiveis) return;
            entrega = new Entrega(System.nanoTime(), forja, liga, null, quantidadeLote,
                    slotLingote(), List.copyOf(metais), receitas.get(receitaSelecionada));
            aviso = "";
            Audio.tocarLingoteNaBigorna();
            return;
        }
        if (!dono.getInventory().jornada().podeForjar()) {
            aviso = "Conclua Veios de ferro com o lenhador.";
            return;
        }
        TipoItem equipamento = EQUIPAMENTOS[coluna - 1];
        int custo = liga.custoEquipamento(equipamento);
        if (dono.getInventory().contarMaterial(liga.metal) < custo) {
            aviso = "Faltam lingotes para o trabalho selecionado.";
            return;
        }
        List<MetalVoando> metais = buscarMetais(liga.metal, custo);
        if (metais.size() != custo) return;
        Rectangle etapa = linhaEquipamento();
        Rectangle destino = new Rectangle(etapa.x + 3, etapa.y + 5, 26, 26);
        entrega = new Entrega(System.nanoTime(), forja, liga, equipamento, 1, destino, List.copyOf(metais),
                receitas.get(receitaSelecionada));
        aviso = "";
        Audio.tocarConfirmarMaterial();
    }

    void atualizarEntrega(long agora) {
        Entrega atual = entrega;
        if (atual == null || milissegundos(atual, agora) < PREPARO_MS
                + (atual.metais().size() - 1) * INTERVALO_METAL_MS
                + (MenuConstrucao.VOO_COMETA_MS + MenuConstrucao.BRILHO_CHEGADA_MS) * VELOCIDADE_VOO) return;
        synchronized (dono) {
            if (entrega != atual) return;
            entrega = null;
            boolean iniciou = atual.equipamento() == null
                    ? atual.forja().iniciarRefino(atual.liga(), dono.getInventory(), atual.quantidade())
                    : atual.forja().iniciarEquipamento(atual.liga(), atual.equipamento(), dono.getInventory());
            if (!iniciou) {
                aviso = "Não foi possível iniciar o trabalho.";
                return;
            }
            ultimaForja = atual.forja();
            ultimaReceita = atual.receita();
            Audio.tocarConcluirFabricacao();
            dono.alternar();
        }
    }

    private static long milissegundos(Entrega animacao, long agora) {
        return (agora - animacao.inicio()) / 1_000_000L;
    }

    private List<MetalVoando> buscarMetais(TipoItem tipo, int quantidade) {
        List<MetalVoando> metais = new ArrayList<>(quantidade);
        BackpackGrid mochila = dono.getInventory().getCursor().getMochila();
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS && metais.size() < quantidade; i++)
            adicionarMetais(metais, tipo, quantidade, mochila.getItem(i), slotMaterial(i, false));
        for (int i = 1; i < dono.getHotbar().capacidade() && metais.size() < quantidade; i++)
            adicionarMetais(metais, tipo, quantidade, dono.getHotbar().getItem(i), slotMaterial(i, true));
        return metais;
    }

    private void adicionarMetais(List<MetalVoando> metais, TipoItem tipo, int quantidade, ItemStack pilha, Rectangle origem) {
        if (pilha == null || pilha.getTipo() != tipo) return;
        int unidades = Math.min(quantidade - metais.size(), pilha.getQuantidade());
        for (int i = 0; i < unidades; i++) metais.add(new MetalVoando(origem, pilha.getIcone()));
    }

    private int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    private int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }
    private int xDetalhes() { return x() + 390; }
    private Rectangle celula(int indice) {
        int l = indice / RECEITAS_POR_LINHA - primeiraLinha, c = indice % RECEITAS_POR_LINHA;
        return new Rectangle(x() + 199 + c * 43, y() + 65 + l * 35, 39, 32);
    }
    private int primeiraAbaVisivel() { return categoria < ABAS_NO_SPRITE ? 0 : ABAS_NO_SPRITE; }
    private int fimAbasVisiveis() { return categoria < ABAS_NO_SPRITE ? ABAS_NO_SPRITE : EQUIPAMENTOS.length + 1; }
    private Rectangle abaCategoria(int indice) {
        return new Rectangle(x() + 201 + (indice - primeiraAbaVisivel()) * 22, y() + 43, 22, 22);
    }
    private int fimReceitasVisiveis() {
        return Math.min(receitas.size(), (primeiraLinha + LINHAS_VISIVEIS) * RECEITAS_POR_LINHA);
    }
    private Rectangle setaRolagem(boolean avancar) { return new Rectangle(x() + 331, y() + (avancar ? 192 : 65), 10, 12); }
    private Rectangle trilhoRolagem() { return new Rectangle(x() + 331, y() + 78, 10, 113); }
    private Rectangle cursorRolagem() {
        Rectangle trilho = trilhoRolagem();
        int altura = Math.max(12, trilho.height * LINHAS_VISIVEIS / (LINHAS_VISIVEIS + linhasRolaveis()));
        int deslocamento = (trilho.height - altura) * primeiraLinha / linhasRolaveis();
        return new Rectangle(trilho.x + 1, trilho.y + deslocamento, trilho.width - 2, altura);
    }
    private Rectangle slotMaterial(int i, boolean hotbar) {
        if (hotbar) return new Rectangle(x() + 33 + i * 31, y() + 223, 31, 31);
        return new Rectangle(x() + 35 + i % 5 * 27, y() + 46 + i / 5 * 27, 27, 27);
    }
    private Rectangle botao() { return new Rectangle(xDetalhes() + 115, y() + 232, 32, 20); }
    private Rectangle linhaEquipamento() { return new Rectangle(xDetalhes() + 5, y() + 107, 147, 38); }

    void render(Graphics g) {
        if (!estaAberto()) return;
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 165));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenho.drawImage(FUNDO, x(), y(), null);
            desenharMochila(desenho);
            desenho.setFont(TITULO);
            desenho.setColor(TEXTO);
            centro(desenho, consultaFornalha ? "RECEITAS DA FORNALHA" : "FORJA RÚSTICA",
                    new Rectangle(x() + 48, y(), 281, ALTURA), y() + 25);
            desenharAbas(desenho);
            desenho.setFont(FONTE.deriveFont(9.0f));
            for (int i = primeiraLinha * RECEITAS_POR_LINHA; i < fimReceitasVisiveis(); i++) {
                Receita receita = receitas.get(i);
                LigaForja liga = LIGAS[receita.liga()];
                Rectangle area = celula(i);
                desenho.drawImage(SLOT, area.x, area.y, area.width, area.height, null);
                TipoItem tipo = receita.coluna() == 0 ? liga.metal : EQUIPAMENTOS[receita.coluna() - 1];
                if (receita.coluna() == 0) desenharMetal(desenho, liga, area);
                else if (!dono.getInventory().jornada().podeForjar())
                    desenho.drawImage(ConstructionGrid.CADEADO,area.x+5,area.y+3,area.width-10,area.height-6,null);
                else desenharIcone(desenho, ArteForja.equipamento(tipo, liga.nivel),
                            area.x + 5, area.y + 3, area.width - 10, area.height - 6);
                if (receita.coluna() > 0) {
                    desenho.setColor(liga.cor);
                    desenho.fillRect(area.x + area.width - 8, area.y + area.height - 7, 4, 3);
                }
            }
            if (linhasRolaveis() > 0) desenharRolagem(desenho);
            if (!focoAbas && !focoConfirmar) SeletorAnimado.desenhar(desenho, celula(receitaSelecionada), Color.YELLOW);
            desenho.setColor(TEXTO);
            String controles = focoAbas ? input.Dicas.texto("← → trocar aba  •  ↓ receitas  •  K sair")
                    : consultaFornalha ? input.Dicas.texto("Setas  •  K voltar à fornalha")
                    : focoConfirmar ? input.Dicas.texto("← voltar   •   J / A iniciar")
                    : quantidadeLote > 0 ? input.Dicas.texto("J +1   •   − retirar   •   → Confirmar")
                    : coluna == 0 ? input.Dicas.texto("Setas  •  J criar lote  •  K sair") : input.Dicas.texto("↑ abas  •  Setas  •  J forjar");
            TeclasMenu.linha(desenho,controles, x() + 14, y() + 304);
            String nomeCategoria = categoria == 0 ? "Lingotes" : EQUIPAMENTOS[categoria - 1].getNome();
            String posicao = nomeCategoria + "  " + (receitaSelecionada + 1) + "/" + receitas.size();
            desenho.drawString(posicao, x() + 359 - desenho.getFontMetrics().stringWidth(posicao), y() + 304);
            if (!aviso.isEmpty()) {
                desenho.drawString(aviso, x() + 14, y() + 320);
            }
            desenharDetalhes(desenho);
            desenharEntrega(desenho);
        } finally {
            desenho.dispose();
        }
    }

    private void desenharAbas(Graphics g) {
        if (consultaFornalha) {
            g.setColor(new Color(FUNDO.getRGB(335, 54), true));
            g.fillRect(x() + 200, y() + 44, 133, 21);
            return;
        }
        if (primeiraAbaVisivel() > 0) {
            g.setColor(new Color(FUNDO.getRGB(335, 54), true));
            g.fillRect(x() + 200, y() + 44, 133, 21);
            for (int i = primeiraAbaVisivel(); i < fimAbasVisiveis(); i++) {
                Rectangle area = abaCategoria(i);
                desenharIcone(g, ArteForja.equipamento(EQUIPAMENTOS[i - 1], 1),
                        area.x + 1, area.y + 1, area.width - 2, area.height - 2);
            }
        }
        SeletorAnimado.desenhar(g, abaCategoria(categoria), focoAbas ? Color.YELLOW : new Color(0xffd85c));
    }

    private void desenharRolagem(Graphics g) {
        Rectangle trilho = trilhoRolagem();
        Rectangle cursor = cursorRolagem();
        g.setColor(new Color(0x2d3939));
        g.fillRect(trilho.x, trilho.y, trilho.width, trilho.height);
        g.setColor(new Color(0xdfb176));
        g.fillRect(cursor.x, cursor.y, cursor.width, cursor.height);
        g.setColor(new Color(0xf7dca1));
        g.drawLine(cursor.x, cursor.y, cursor.x + cursor.width - 1, cursor.y);
        boolean inicio = receitaSelecionada == 0;
        boolean fim = receitaSelecionada == receitas.size() - 1;
        desenharSetaRolagem(g, setaRolagem(false), false, !inicio);
        desenharSetaRolagem(g, setaRolagem(true), true, !fim);
    }

    private static void desenharSetaRolagem(Graphics g, Rectangle area, boolean baixo, boolean disponivel) {
        g.setColor(new Color(0x2d3939));
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(disponivel ? new Color(0xf7dca1) : new Color(0x77716a));
        int x = area.x + area.width / 2, y = area.y + area.height / 2;
        int direcao = baixo ? 1 : -1;
        for (int i = 0; i < 3; i++)
            g.drawLine(x - (2 - i), y + (i - 1) * direcao, x + (2 - i), y + (i - 1) * direcao);
    }

    private void desenharMochila(Graphics g) {
        BackpackGrid mochila = dono.getInventory().getCursor().getMochila();
        EnumSet<TipoItem> ingredientesSemDestaque = ingredientesDaSelecao();
        double pulso = 0.5 + 0.5 * Math.sin(System.nanoTime() / 150_000_000.0);
        for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++)
            desenharMaterial(g, mochila.getItem(i), slotMaterial(i, false), ingredientesSemDestaque, pulso, false);
        for (int i = 0; i < dono.getHotbar().capacidade(); i++)
            desenharMaterial(g, dono.getHotbar().getItem(i), slotMaterial(i, true), ingredientesSemDestaque, pulso, true);
    }

    private EnumSet<TipoItem> ingredientesDaSelecao() {
        if (focoAbas) return EnumSet.noneOf(TipoItem.class);
        LigaForja liga = LIGAS[linha];
        if (coluna > 0) return EnumSet.of(liga.metal);

        EnumSet<TipoItem> ingredientes = liga.naFornalhaComum()
                ? EnumSet.of(TipoItem.CARVAO, TipoItem.LENHA, TipoItem.PEDERNEIRA)
                : EnumSet.noneOf(TipoItem.class);
        for (ItemStack material : liga.materiais) ingredientes.add(material.getTipo());
        return ingredientes;
    }

    private void desenharMaterial(Graphics g, ItemStack pilha, Rectangle area, EnumSet<TipoItem> ingredientesSemDestaque,
            double pulso, boolean hotbar) {
        if (pilha == null) return;
        boolean ativo = ingredientesSemDestaque.remove(pilha.getTipo());
        int alpha = 145 + (int) (pulso * 100);
        if (ativo) {
            g.setColor(new Color(255, 188, 81, alpha / 3));
            g.fillRect(area.x + 1, area.y + 1, area.width - 2, area.height - 2);
        }
        if (hotbar) dono.desenharItemHotbar(g, pilha, area.x, area.y);
        else dono.desenharItemMochila(g, pilha, area.x, area.y);
        if (ativo) {
            g.setColor(new Color(255, 211, 117, alpha));
            g.drawRect(area.x + 1, area.y + 1, area.width - 3, area.height - 3);
            int fase = (int) (pulso * 7);
            g.fillRect(area.x + 3 + fase, area.y + 3, 2, 2);
            g.fillRect(area.x + area.width - 5, area.y + 5 + fase, 1, 2);
        }
    }

    private void desenharEntrega(Graphics g) {
        Entrega atual = entrega;
        if (atual == null) return;
        long tempo = milissegundos(atual, System.nanoTime());
        for (int i = 0; i < atual.metais().size(); i++) {
            MetalVoando metal = atual.metais().get(i);
            long voo = tempo - PREPARO_MS - i * INTERVALO_METAL_MS;
            if (voo >= 0) {
                MenuConstrucao.desenharCometa(g, metal.origem(), atual.destino(), voo / VELOCIDADE_VOO,
                        metal.imagem(), BRILHO_METAL);
            } else {
                Rectangle area = metal.origem();
                g.setColor(new Color(255, 228, 133, 120));
                g.drawRect(area.x, area.y, area.width - 1, area.height - 1);
            }
        }
    }

    private void desenharDetalhes(Graphics g) {
        LigaForja liga = LIGAS[linha];
        int x = xDetalhes();
        Rectangle painel = new Rectangle(x, y(), PAINEL_DETALHES, ALTURA);
        TipoItem produto = coluna == 0 ? liga.metal : EQUIPAMENTOS[coluna - 1];
        g.drawImage(SLOT, x + (PAINEL_DETALHES - SLOT.getWidth()) / 2, y() + 21, null);
        if (coluna == 0) desenharMetal(g, liga, slotLingote());
        else desenharIcone(g, ArteForja.equipamento(produto, liga.nivel),
                x + (PAINEL_DETALHES - 16) / 2, y() + 28, 16, 16);
        g.setFont(TITULO);
        g.setColor(TEXTO);
        centro(g, nomeNaForja(produto), painel, y() + 69);
        g.setFont(FONTE);
        if (coluna == 0) {
            desenharReceitaLingote(g, liga, x);
            return;
        }
        centro(g, nomeCurtoDoMaterial(liga.metal, nomeNaForja(liga.metal)) + "  •  Nível " + liga.nivel, painel, y() + 87);
        g.setColor(SEPARADOR);
        g.drawLine(x + 14, y() + 96, x + PAINEL_DETALHES - 15, y() + 96);
        int disponivel = dono.getInventory().contarMaterial(liga.metal);
        desenharEtapa(g, ArteForja.equipamento(produto, liga.nivel), "Forjar equipamento",
                liga.custoEquipamento(produto), disponivel, x + 8, y() + 112);
        g.setColor(TEXTO);
        g.setFont(FONTE.deriveFont(10.0f));
        g.drawString(input.Dicas.texto("1. Aqueça o metal com J."), x + 12, y() + 161);
        g.drawString("2. Dê " + ForjaRustica.GOLPES_POR_PECA + input.Dicas.texto(" golpes (U)."), x + 12, y() + 178);
        g.drawString("3. Recolha o equipamento.", x + 12, y() + 195);
        if (produto != TipoItem.ENXADA) g.drawString("Potência: " + liga.nivel + "×", x + 12, y() + 251);
        Rectangle acao = botao();
        g.drawImage(CONFIRMAR, acao.x, acao.y, null);
    }

    private void desenharEtapa(Graphics g, BufferedImage icone, String titulo, int custo, int disponivel,
            int x, int y) {
        desenharIcone(g, icone, x, y, 26, 26);
        g.setFont(FONTE.deriveFont(10.0f));
        g.setColor(TEXTO);
        g.drawString(titulo, x + 34, y + 10);
        g.setColor(disponivel >= custo ? TEXTO : FALTANDO);
        g.drawString(custo + (custo == 1 ? " lingote" : " lingotes") + " · " + disponivel + " disp.",
                x + 34, y + 23);
    }

    private static void desenharIcone(Graphics g, BufferedImage icone, int x, int y, int largura, int altura) {
        double escala = Math.min(1.0, Math.min((double) largura / icone.getWidth(), (double) altura / icone.getHeight()));
        int w = Math.max(1, (int) Math.round(icone.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(icone.getHeight() * escala));
        SpritePixel.desenhar(g, icone, x + (largura - w) / 2, y + (altura - h) / 2, w, h, null);
    }

    private static void desenharLingote(Graphics g, TipoItem tipo, int x, int y, int largura, int altura) {
        BufferedImage imagem = ArteForja.iconeLingoteInventario(tipo);
        SpritePixel.desenhar(g, imagem, x + (largura - imagem.getWidth()) / 2,
                y + (altura - imagem.getHeight()) / 2, null);
    }

    private void desenharMetal(Graphics g, LigaForja liga, Rectangle area) {
        var icone = (java.awt.Graphics2D) g.create();
        try {
            if (!consultaFornalha && (forja.lingoteNaForja() || !liga.podeRefinar(dono.getInventory())))
                icone.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.28f));
            desenharLingote(icone, liga.metal, area.x, area.y, area.width, area.height);
        } finally {
            icone.dispose();
        }
    }

    private void desenharReceitaLingote(Graphics g, LigaForja liga, int x) {
        int margem = x + 10;
        int topo = y();
        boolean compacto = liga.materiais.length > 4;
        g.setFont(FONTE.deriveFont(compacto ? 9.0f : 10.0f));
        g.setColor(TEXTO);
        if (liga.naFornalhaComum()) {
            g.drawString("1. Coloque o minério.", margem, topo + 84);
            g.drawString("2. Adicione lenha ou carvão.", margem, topo + 97);
            g.drawString("3. Acenda com a pederneira.", margem, topo + 110);
        } else {
            g.drawString("1. Escolha o lote e confirme.", margem, topo + 84);
            desenharInstrucaoGolpes(g, "2. Dê ", input.Dicas.texto(" golpes (U)."), margem, topo + (compacto ? 94 : 97));
            if (liga.quantidadeDeAditivos() > 0) {
                g.drawString("3. Siga a ordem dos itens.", margem, topo + (compacto ? 104 : 110));
                desenharInstrucaoGolpes(g, "4. Dê mais ", " golpes.", margem, topo + (compacto ? 114 : 123));
            }
        }
        g.setColor(SEPARADOR);
        int separador = topo + (compacto ? 120 : 132);
        g.drawLine(margem, separador, x + PAINEL_DETALHES - 15, separador);
        g.setColor(TEXTO);
        if (!compacto) {
            String titulo = quantidadeLote > 0 ? "Lote de " + quantidadeLote + (quantidadeLote == 1 ? " lingote" : " lingotes")
                    : "Materiais (1 = base)";
            g.drawString(liga.naFornalhaComum() ? "Material por lingote" : titulo, margem, topo + 146);
        }

        int linhas = compacto ? Math.ceilDiv(liga.materiais.length, 2) : liga.materiais.length;
        int tamanho = compacto ? 19 : linhas == 4 ? 22 : 26;
        float tamanhoFonte = compacto ? 8.0f : 10.0f;
        Font fonteMaterial = FONTE.deriveFont(tamanhoFonte);
        for (int i = 0; i < liga.materiais.length; i++) {
            ItemStack material = liga.materiais[i];
            int px = margem + (i / linhas) * 69;
            int py = topo + (compacto ? 123 : 151) + (i % linhas) * (tamanho + 1);
            String nome = nomeCurtoDoMaterial(material.getTipo(), nomeNaForja(material.getTipo()));
            String rotulo = (i + 1) + ". " + (material.getQuantidade() * Math.max(1, quantidadeLote)) + "×";
            desenharIcone(g, material.getIcone(), px, py, tamanho, tamanho);
            g.setFont(fonteMaterial);
            if (compacto) {
                g.drawString(rotulo, px + tamanho + 2, py + 7);
            }
            String texto = compacto ? nome : rotulo + " " + nome;
            int larguraTexto = g.getFontMetrics().stringWidth(texto);
            int espaco = compacto ? 47 : 109;
            if (larguraTexto > espaco) {
                double escala = (double) espaco / larguraTexto;
                g.setFont(fonteMaterial.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(escala, 1)));
            }
            g.drawString(texto, px + tamanho + 2, py + 17);
        }
        if (!consultaFornalha && quantidadeLote > 0) {
            g.setFont(FONTE.deriveFont(Font.BOLD, 10f));
            Rectangle menos = botaoLote(-1);
            g.setColor(TEXTO);
            centro(g, Integer.toString(quantidadeLote), new Rectangle(menos.x + 20, menos.y, 30, 20), menos.y + 13);
            for (int acao = -1; acao <= 1; acao++) {
                Rectangle r = botaoLote(acao);
                g.setColor(acao == 0 ? new Color(0x286141) : TEXTO);
                g.fillRect(r.x, r.y, r.width, r.height);
                g.setColor(Color.WHITE);
                centro(g, acao == 0 ? "Confirmar" : acao < 0 ? "−" : "+", r, r.y + 13);
            }
            if (focoConfirmar) SeletorAnimado.desenhar(g, botaoLote(0));
        }
    }

    private void desenharInstrucaoGolpes(Graphics g, String antes, String depois, int x, int y) {
        g.drawString(antes, x, y);
        x += g.getFontMetrics().stringWidth(antes);
        Font fonte = g.getFont();
        g.setFont(fonte.deriveFont(Font.BOLD, fonte.getSize2D() + 2));
        String numero = Integer.toString(ForjaRustica.GOLPES_POR_ETAPA * Math.max(1, quantidadeLote));
        g.drawString(numero, x + 1, y + 1);
        g.setColor(Color.WHITE);
        g.drawString(numero, x, y);
        x += g.getFontMetrics().stringWidth(numero);
        g.setFont(fonte);
        g.setColor(TEXTO);
        g.drawString(depois, x, y);
    }

    private static String nomeNaForja(TipoItem item) {
        return item.getNome().replaceFirst("^LINGOTE (DE )?", "");
    }

    private static String nomeCurtoDoMaterial(TipoItem tipo, String nome) {
        return switch (tipo) {
            case BARRA_FERRO_REFORCADO -> "FERRO REF.";
            case ACO_MELHORADO -> "AÇO REF.";
            case ACO_LENDARIO -> "CURA LEND.";
            case PO_DE_COBRE -> "PÓ DE MIN. DE COBRE";
            case PO_DE_ACO_MELHORADO -> "PÓ DE AÇO REF.";
            case MINERIO_DIAMANTITA -> "MIN. DE DIAMANTITA";
            default -> nome;
        };
    }

    private void centro(Graphics g, String texto, Rectangle area, int y) {
        g.drawString(texto, area.x + (area.width - g.getFontMetrics().stringWidth(texto)) / 2, y);
    }
}
