package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import audios.Audio;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;
import objetos.PecaMadeira;
import objetos.Pedra;
import objetos.arvores.ArvoreQuadrada;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class Triturador extends MoverConstrucao {
    public static final int RECEITA_PEQUENO = 15;
    public static final int RECEITA_GRANDE = 16;
    private static final int GOLPES_PEQUENO = 5;
    private static final int TAMANHO_SPRITE = 32;
    private static final int TICKS_POR_QUADRO = 6; // 100 ms por quadro no Aseprite, a 60 Hz.
    private static final graficos.Spritsheet FOLHA =
            new graficos.Spritsheet("/res/construções/interior das casas/triturador-Sheet.png");
    private static final List<BufferedImage> QUADROS_TRITURANDO = java.util.stream.IntStream.range(0, 3)
            .mapToObj(i -> FOLHA.getSprite(i * 48 + 11, 16, TAMANHO_SPRITE, TAMANHO_SPRITE)).toList();
    private static final BufferedImage ARTE = QUADROS_TRITURANDO.getFirst();
    private static final int DURACAO_TRITURACAO = engine.GameLoop.FREQUENCIA;
    private static final int LIMITE_FILA = 256;

    public record Material(TipoItem tipo, int quantidade) {}

    private static final List<Material> PEQUENO = List.of(
            new Material(TipoItem.BARRA_FERRO, 1));
    private static final List<Material> GRANDE = List.of(
            new Material(TipoItem.LINHA, 50), new Material(TipoItem.PEDRA, 50), new Material(TipoItem.BARRA_FERRO_REFORCADO, 20));

    private final boolean grande;
    private final int[] recebidos;
    private int golpes;
    private int ferroComumInvestido;
    private int ferroReforcadoLegado;
    private int ferroComumLegado;
    private int gravetosLegados;

    public int getGravetosLegados() { return gravetosLegados; }

    public int getFerroReforcadoLegado() { return ferroReforcadoLegado; }
    public int getFerroComumLegado() { return ferroComumLegado; }
    private boolean caindo;
    private int ticksTriturando;
    private ItemStack produtoTriturado;
    private final java.util.ArrayDeque<ItemStack> filaTrituracao = new java.util.ArrayDeque<>();

    public boolean temProdutoTriturando() { return produtoTriturado != null; }

    public ItemStack retirarProdutoTriturado() {
        if (ticksTriturando > 0) return null;
        ItemStack pronto = produtoTriturado;
        produtoTriturado = filaTrituracao.pollFirst();
        if (produtoTriturado != null) ticksTriturando = DURACAO_TRITURACAO;
        return pronto;
    }

    public int getFerroComumInvestido() { return ferroComumInvestido; }

    public Triturador(int x, int y, boolean grande) {
        super(x, y, grande ? ArvoreQuadrada.larguraDaArvore() : (int) (32 * Game.WORLD_SCALE),
                grande ? ArvoreQuadrada.alturaDaArvore() : (int) (32 * Game.WORLD_SCALE), ARTE);
        this.grande = grande;
        recebidos = new int[materiais(grande).size()];
        configurarHitbox(0, 0, getWidth(), getHeight());
    }

    public static List<Material> materiais(boolean grande) { return grande ? GRANDE : PEQUENO; }
    public static BufferedImage getArte() { return ARTE; }

    public java.awt.Point bocaDeSaida() {
        return new java.awt.Point(getX() + getWidth() * 29 / TAMANHO_SPRITE,
                getY() + getHeight() * 11 / TAMANHO_SPRITE);
    }
    public boolean ehGrande() { return grande; }

    private boolean temMateriais() {
        var receita = materiais(grande);
        for (int i = 0; i < recebidos.length; i++)
            if (recebidos[i] != receita.get(i).quantidade()) return false;
        return true;
    }

    public boolean estaPronta() { return temMateriais() && (grande || golpes == GOLPES_PEQUENO); }

    public boolean podeCarregar() {
        return estaPronta() && !temProdutoTriturando() && !caindo && !estaDestruido() && !estaQuebrando() && !estaMarcadoParaDesmontar();
    }

    public boolean estaCaindo() { return caindo; }

    @Override public void iniciarQuedaSolto() {
        super.iniciarQuedaSolto();
        caindo = true;
    }

    @Override public void confirmarPouso() {
        super.confirmarPouso();
        caindo = false;
    }

    private boolean emOperacao() {
        return estaPronta() && !caindo && !estaDestruido() && !estaQuebrando() && !estaMarcadoParaDesmontar()
                && filaTrituracao.size() < LIMITE_FILA && (Game.player == null || !Game.player.transportaObjeto(this));
    }

    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        var receita = materiais(grande);
        for (int i = 0; i < recebidos.length; i++)
            if (receita.get(i).tipo() == tipo) return receita.get(i).quantidade() - recebidos[i];
        return -1;
    }

    public void receberMateriais(ColetorItens coletor) {
        if (estaPronta() || estaMarcadoParaDesmontar() || estaDestruido() || estaQuebrando()) return;
        var receita = materiais(grande);
        for (int i = 0; i < recebidos.length; i++) {
            var material = receita.get(i);
            int entregues = coletor.entregarMateriais(getHitbox(), material.tipo(), material.quantidade() - recebidos[i]);
            if (entregues > 0) registrarMaterial(i, entregues);
        }
    }

    public boolean receberPeca(PecaMadeira peca) {
        if (!grande || peca.getTipo() != TipoItem.LINHA || !peca.estaApoiada()
                || estaMarcadoParaDesmontar() || estaDestruido() || estaQuebrando()
                || !getHitbox().intersects(peca.getHitbox()) || getQuantidadeFaltante(TipoItem.LINHA) <= 0) return false;
        registrarMaterial(0, 1);
        return true;
    }

    private void registrarMaterial(int indice, int quantidade) {
        recebidos[indice] += quantidade;
        Audio.tocarConfirmarMaterial();
        if (estaPronta()) Audio.tocarConstrucaoConcluida();
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return !grande && temMateriais() && !estaPronta() && !estaMarcadoParaDesmontar()
                && !estaDestruido() && !estaQuebrando() && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) return false;
        golpes++;
        iniciarTremor();
        Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        if (estaPronta()) Audio.tocarConstrucaoConcluida();
        return true;
    }

    public boolean aceitaObjeto(Objeto objeto) {
        if (!emOperacao()) return false;
        if (objeto instanceof Pedra) return true;
        if (!grande) return false;
        return objeto instanceof PecaMadeira || objeto instanceof objetos.Caixa
                || objeto instanceof objetos.Bambu
                || objeto instanceof ArvoreQuadrada arvore && (arvore.estaInteiraCaida() || arvore.podeCarregar());
    }

    private Rectangle entrada() {
        int margem = getWidth() / 8;
        return new Rectangle(getX() + margem, getY() - 3, getWidth() - margem * 2, 10);
    }

    public boolean naEntrada(Rectangle item) { return emOperacao() && entrada().intersects(item); }

    public boolean alcancaEntrada(Rectangle item, int pes) {
        Rectangle funil = entrada();
        return emOperacao() && item.x < funil.getMaxX() && item.getMaxX() > funil.x
                && pes >= getY() - 32 * Game.WORLD_SCALE && pes <= getHitbox().getMaxY() + 8 * Game.WORLD_SCALE;
    }

    public static boolean aceitaItem(TipoItem tipo) {
        return produtoDe(tipo) != null;
    }

    private static TipoItem produtoDe(TipoItem tipo) {
        return switch (tipo) {
            case MOCHILA, GARRAFA_VIDRO, LATINHA, GARRAFA_PLASTICA, CAIXA_PAPELAO, PROJETO_LENHADOR, BANANA, LARANJA, MACA, UVA -> null;
            case PEDRA -> TipoItem.PO_DE_PEDRA;
            case CARVAO -> TipoItem.PO_DE_CARVAO;
            case MINERIO_COBRE -> TipoItem.PO_DE_COBRE;
            case RUBI -> TipoItem.PO_DE_RUBI;
            case MADEIRA, MADEIRA_FINA, LENHA, BARROTE_PEQUENO, BARROTE, BARROTE_GRANDE,
                    TABUA, LINHA, COLUNA, BAMBU -> TipoItem.SERRAGEM;
            case SAL_GEMA -> TipoItem.SAL;
            case TERRA -> TipoItem.PO_DE_TERRA;
            case MINERIO_FERRO -> TipoItem.PO_DE_FERRO;
            case BARRA_FERRO -> TipoItem.PO_DE_FERRO_PURO;
            case BARRA_FERRO_REFORCADO -> TipoItem.PO_DE_FERRO_REFORCADO;
            case BARRA_COBRE -> TipoItem.PO_DE_COBRE_PURO;
            case ACO -> TipoItem.PO_DE_ACO;
            case ACO_MELHORADO -> TipoItem.PO_DE_ACO_MELHORADO;
            case MINERIO_VENENITA -> TipoItem.PO_DE_MINERIO_VENENITA;
            case ACO_MAGICO -> TipoItem.PO_DE_ACO_MAGICO;
            case MINERIO_DIAMANTITA -> TipoItem.PO_DE_MINERIO_DIAMANTITA;
            case ACO_MALIGNO -> TipoItem.PO_DE_ACO_MALIGNO;
            case ACO_LENDARIO -> TipoItem.PO_DE_ACO_LENDARIO;
            case MINERIO_BRONZE -> TipoItem.PO_DE_MINERIO_BRONZE;
            case BRONZE -> TipoItem.PO_DE_BRONZE;
            case PEPITA_OURO -> TipoItem.PO_DE_MINERIO_OURO;
            case OURO -> TipoItem.PO_DE_OURO;
            case ADAMANTITA -> TipoItem.PO_DE_ADAMANTITA;
            case MINERIO_DRAGONICO -> TipoItem.PO_DE_MINERIO_DRAGONICO;
            case DRAGONITA -> TipoItem.PO_DE_DRAGONITA;
            case VENENITA_BRUTA -> TipoItem.PO_DE_MINERIO_VENENITA;
            case DIAMANTITA_BRUTA -> TipoItem.PO_DE_MINERIO_DIAMANTITA;
            case DRAGONITA_BRUTA -> TipoItem.PO_DE_MINERIO_DRAGONICO;
            case SUPREMO -> TipoItem.PO_DE_SUPREMO;
            case LENDARIO_DOS_DEUSES -> TipoItem.PO_DOS_DEUSES;
            case PO_DE_ACO, PO_DE_ACO_LENDARIO, PO_DE_ACO_MAGICO, PO_DE_ACO_MALIGNO, PO_DE_ACO_MELHORADO,
                    PO_DE_ADAMANTITA, PO_DE_BRONZE, PO_DE_CARVAO, PO_DE_COBRE, PO_DE_COBRE_PURO,
                    PO_DE_DRAGONITA, PO_DE_FERRO, PO_DE_FERRO_PURO, PO_DE_FERRO_REFORCADO, PO_DE_MINERIO_BRONZE,
                    PO_DE_MINERIO_DIAMANTITA, PO_DE_MINERIO_DRAGONICO, PO_DE_MINERIO_OURO, PO_DE_MINERIO_VENENITA, PO_DE_OURO,
                    PO_DE_PEDRA, PO_DE_RUBI, PO_DE_SUPREMO, PO_DE_TERRA, PO_DOS_DEUSES,
                    SAL, SERRAGEM -> null;
            case PICARRETA, MACHADO, MARRETA, ENXADA, SERROTE, PEDERNEIRA,
                    ESPADA, MACA_DE_GUERRA, AMOLADOR, ESCADA, BALDE_MADEIRA, BALDE_METAL, BALDE_DAGUA,
                    JANGADA, TOCHA, LAMPIAO, MOTOR_BARCO, MOTOR_SERRA, MOTOR_SERRA_REFORCADO, MOTOR_SERRA_INDUSTRIAL,
                    ENGRENAGEM_PRINCIPAL, CORREIA_DE_COMANDO, FILTRO_DE_OLEO, ROUPA_MERGULHO, SUBMARINO,
                    LIVRO_MARCENEIRO_I, LIVRO_MARCENEIRO_II, LIVRO_MARCENEIRO_III, LIVRO_MARCENEIRO_IV,
                    LIVRO_MARCENEIRO_V, LIVRO_MARCENEIRO_VI, PERGAMINHO,
                    PONTA_MACHADO, PONTA_PICARRETA, PONTA_MARRETA, PONTA_ENXADA, PONTA_SERROTE,
                    PONTA_ESPADA, PONTA_MACA_DE_GUERRA, CABO_FORJADO -> null;
        };
    }

    public ItemStack triturar(TipoItem tipo, int quantidade) {
        TipoItem produto = produtoDe(tipo);
        if (produto == null || quantidade <= 0) return null;
        int rendimento = inventario.LigaForja.paraProduto(tipo) == null ? 1 : 50;
        long restante = (long) quantidade * rendimento;
        int limitePilha = produto.getLimitePilha();
        int vagas = LIMITE_FILA - filaTrituracao.size() + (produtoTriturado == null ? 1 : 0);
        if (restante > (long) vagas * limitePilha) return null;

        ItemStack primeiro = new ItemStack(produto, (int) Math.min(restante, limitePilha));
        while (restante > 0) {
            int unidades = (int) Math.min(restante, limitePilha);
            ItemStack resultado = new ItemStack(produto, unidades);
            if (produtoTriturado == null) {
                produtoTriturado = resultado;
                ticksTriturando = DURACAO_TRITURACAO;
            } else filaTrituracao.addLast(resultado);
            restante -= unidades;
        }
        return primeiro;
    }

    public ItemStack triturar(Objeto objeto) {
        if (objeto instanceof Pedra pedra)
            return triturar(pedra.getMinerio() == null ? TipoItem.PEDRA : pedra.getMinerio(), 5);
        if (objeto instanceof ArvoreQuadrada arvore)
            return triturar(TipoItem.MADEIRA, arvore.estaInteiraCaida() ? 32 : 4);
        if (objeto instanceof PecaMadeira peca) return triturar(peca.getTipo(), 1);
        if (objeto instanceof objetos.Bambu) return triturar(TipoItem.BAMBU, 3);
        return objeto instanceof objetos.Caixa ? triturar(TipoItem.MADEIRA, 3) : null;
    }

    @Override protected Rectangle getAreaVisualDesmontagem() { return getHitbox(); }

    @Override public void tick() {
        super.tick();
        if (ticksTriturando > 0) ticksTriturando--;
    }

    @Override public void render(Graphics g) {
        Graphics2D desenho = (Graphics2D) g.create();
        try {
            if (!estaPronta()) desenho.setComposite(AlphaComposite.SrcOver.derive(.45f));
            BufferedImage quadro = ticksTriturando == 0 ? ARTE
                    : QUADROS_TRITURANDO.get((DURACAO_TRITURACAO - ticksTriturando) / TICKS_POR_QUADRO
                            % QUADROS_TRITURANDO.size());
            graficos.SpritePixel.desenhar(desenho, quadro, getX() + getDeslocamentoTremor(), getY(),
                    getWidth(), getHeight(), null);
        } finally {
            desenho.dispose();
        }
    }

    public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        var receita = materiais(grande);
        boolean precisaDeGolpes = temMateriais();
        int total = precisaDeGolpes ? 1 : receita.size();
        int x = getX() + (getWidth() - total * 45) / 2;
        int y = getY() - 24;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        for (int i = 0; i < total; i++) {
            TipoItem tipo = precisaDeGolpes ? TipoItem.MARRETA : receita.get(i).tipo();
            int atual = precisaDeGolpes ? golpes : recebidos[i];
            int necessario = precisaDeGolpes ? GOLPES_PEQUENO : receita.get(i).quantidade();
            g.drawImage(tipo.getSprite(), x, y, 14, 14, null);
            String progresso = atual + "/" + necessario;
            g.setColor(Color.BLACK);
            g.drawString(progresso, x + 16, y + 12);
            g.setColor(Color.WHITE);
            g.drawString(progresso, x + 15, y + 11);
            x += 45;
        }
    }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        for (int i = 0; i < recebidos.length; i++) dados.inteiro(chave + ".material." + i, recebidos[i]);
        dados.inteiro(chave + ".golpes", golpes);
        dados.inteiro(chave + ".ferroComumInvestido", ferroComumInvestido);
        if (!grande) {
            dados.inteiro(chave + ".ferroReforcadoLegado", ferroReforcadoLegado);
            dados.inteiro(chave + ".ferroComumLegado", ferroComumLegado);
            dados.inteiro(chave + ".gravetosLegados", gravetosLegados);
        }
        if (caindo) dados.logico(chave + ".caindo", true);
        if (produtoTriturado != null) {
            dados.item(chave + ".produtoTriturado", produtoTriturado);
            dados.inteiro(chave + ".ticksTriturando", ticksTriturando);
            dados.inteiro(chave + ".filaTrituracao", filaTrituracao.size());
            int indice = 0;
            for (ItemStack produto : filaTrituracao) dados.item(chave + ".filaTrituracao." + indice++, produto);
        }
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        int largura = getWidth(), altura = getHeight();
        super.carregarEstado(dados, chave, cena, contexto);
        if (getWidth() != largura || getHeight() != altura || getHitbox().width != largura || getHitbox().height != altura)
            throw new IllegalArgumentException("Dimensões do triturador inválidas.");
        boolean receitaAntiga = !grande && !dados.contem(chave + ".ferroReforcadoLegado");
        for (int i = 0; i < recebidos.length; i++) {
            int limite = receitaAntiga && i == 0 ? 5 : materiais(grande).get(i).quantidade();
            recebidos[i] = dados.intervalo(chave + ".material." + i, 0, limite);
        }
        int ferroRecebido = recebidos[grande ? 2 : 0];
        ferroComumInvestido = dados.contem(chave + ".ferroComumInvestido")
                ? dados.intervalo(chave + ".ferroComumInvestido", 0, ferroRecebido) : ferroRecebido;
        if (receitaAntiga) {
            ferroComumLegado = ferroComumInvestido;
            ferroReforcadoLegado = ferroRecebido - ferroComumLegado;
            recebidos[0] = Math.min(1, ferroRecebido);
        } else if (!grande) {
            ferroReforcadoLegado = dados.intervalo(chave + ".ferroReforcadoLegado", 0, 5);
            ferroComumLegado = dados.intervalo(chave + ".ferroComumLegado", 0, 5 - ferroReforcadoLegado);
        }
        if (!grande) {
            ferroComumInvestido = 0;
            gravetosLegados = dados.contem(chave + ".gravetosLegados")
                    ? dados.intervalo(chave + ".gravetosLegados", 0, 50)
                    : dados.contem(chave + ".material.1") ? dados.intervalo(chave + ".material.1", 0, 50) : 0;
        }
        golpes = dados.intervalo(chave + ".golpes", 0, grande ? 0 : GOLPES_PEQUENO);
        caindo = dados.contem(chave + ".caindo") && dados.logico(chave + ".caindo");
        produtoTriturado = dados.contem(chave + ".ticksTriturando") ? dados.item(chave + ".produtoTriturado") : null;
        ticksTriturando = produtoTriturado == null ? 0
                : Math.min(DURACAO_TRITURACAO, dados.intervalo(chave + ".ticksTriturando", 0, 422));
        filaTrituracao.clear();
        if (dados.contem(chave + ".filaTrituracao")) {
            int total = dados.intervalo(chave + ".filaTrituracao", 0, LIMITE_FILA);
            for (int i = 0; i < total; i++) {
                ItemStack produto = dados.item(chave + ".filaTrituracao." + i);
                if (produto != null) filaTrituracao.addLast(produto);
            }
        }
        if (produtoTriturado == null && !filaTrituracao.isEmpty()) {
            produtoTriturado = filaTrituracao.removeFirst();
            ticksTriturando = DURACAO_TRITURACAO;
        }
        if (golpes > 0 && !temMateriais()) throw new IllegalArgumentException("Triturador sem materiais.");
    }
}
