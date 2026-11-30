package plataformaTiles;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.ItemColetavel;
import items.TipoItem;
import main.Game;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class CoberturaMaquinas extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 14;
    public static final int LINHAS_NECESSARIAS = 6;
    public static final int GOLPES_NECESSARIOS = 10;

    private static final BufferedImage IMAGEM = new Spritsheet("/res/COSTRUÇAO/CASAS/cuberta.png").spritsheet;
    public static final world.PerfilTelhado COLISAO_TELHADO = new world.PerfilTelhado(IMAGEM, 0, 87);
    private static final int[] PERFIL_TELHADO = lerPerfilTelhado();
    private static final int TOPO_APOIO = (int) (68 * Game.WORLD_SCALE);
    private static final int ALTURA_APOIO = (int) (8 * Game.WORLD_SCALE);
    private int golpesRecebidos;
    private int tabuasAntigas;
    private boolean concluidaNaReceitaAnterior;

    public CoberturaMaquinas(int x, int y, Scene cena) {
        super(x, y, IMAGEM, TipoItem.LINHA, LINHAS_NECESSARIAS, cena,
                (int) (IMAGEM.getWidth() * Game.WORLD_SCALE), (int) (IMAGEM.getHeight() * Game.WORLD_SCALE),
                TOPO_APOIO, ALTURA_APOIO);
    }

    public static BufferedImage getPrevia() {
        return IMAGEM;
    }

    public Rectangle areaTelhado(int x, int y) {
        return new Rectangle(x, y + TOPO_APOIO, getWidth(), ALTURA_APOIO);
    }

    public Rectangle areaTelhado() {
        return areaTelhado(getX(), getY());
    }

    public Rectangle colunaParaLampiao(Rectangle area) {
        int topo = (int) (72 * Game.WORLD_SCALE);
        for (int coluna : new int[] {32, 176}) {
            Rectangle poste = new Rectangle(getX() + (int) (coluna * Game.WORLD_SCALE),
                    getY() + topo, (int) (16 * Game.WORLD_SCALE), getHeight() - topo);
            if (poste.intersects(area)) return poste;
        }
        return null;
    }

    private static int[] lerPerfilTelhado() {
        int[] perfil = new int[IMAGEM.getWidth()];
        for (int x = 0; x < perfil.length; x++) {
            int y = 0;
            while (y < IMAGEM.getHeight() && (IMAGEM.getRGB(x, y) >>> 24) == 0) y++;
            perfil[x] = y;
        }
        return perfil;
    }

    public void adicionarSombraDaChuva(Path2D sombra, double fundo) {
        for (int inicio = 0; inicio < PERFIL_TELHADO.length;) {
            int topo = PERFIL_TELHADO[inicio];
            int fim = inicio + 1;
            while (fim < PERFIL_TELHADO.length && PERFIL_TELHADO[fim] == topo) fim++;
            double y = getY() + topo * Game.WORLD_SCALE;
            if (topo < IMAGEM.getHeight() && y < fundo) {
                sombra.append(new Rectangle2D.Double(getX() + inicio * Game.WORLD_SCALE, y,
                        (fim - inicio) * Game.WORLD_SCALE, fundo - y), false);
            }
            inicio = fim;
        }
    }

    @Override protected Rectangle getAreaVisualDesmontagem() {
        return getHitbox();
    }

    @Override public boolean estaPronta() {
        return concluidaNaReceitaAnterior || golpesRecebidos == GOLPES_NECESSARIOS;
    }

    private boolean temTodosMateriais() {
        return super.estaPronta();
    }

    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        return tipo == TipoItem.LINHA && estaPronta() ? 0 : super.getQuantidadeFaltante(tipo);
    }

    public int getTabuasAntigas() {
        return tabuasAntigas;
    }

    @Override public void receberMateriais(ColetorItens coletor) {
        if (estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()) return;
        if (tabuasAntigas > 0) {
            var devolucao = new ItemColetavel(getX() + getWidth() / 2, getY() + getHeight() - 12,
                    new ItemStack(TipoItem.TABUA, tabuasAntigas));
            devolucao.bloquearEntregaAutomatica();
            coletor.adicionar(devolucao);
            tabuasAntigas = 0;
        }
        super.receberMateriais(coletor);
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return !estaPronta() && temTodosMateriais() && !estaDestruido() && !estaQuebrando()
                && !estaMarcadoParaDesmontar() && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) return false;
        golpesRecebidos++;
        iniciarTremor();
        Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        if (estaPronta()) Audio.tocarConstrucaoConcluida();
        return true;
    }

    @Override public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        Graphics indicador = g.create();
        try {
            boolean martelando = temTodosMateriais();
            BufferedImage icone = (martelando ? TipoItem.MARRETA : TipoItem.LINHA).getSprite();
            int largura = martelando ? 16 : icone.getWidth();
            int altura = martelando ? 16 : icone.getHeight();
            int recebido = martelando ? golpesRecebidos : getMateriaisInvestidos();
            int total = martelando ? GOLPES_NECESSARIOS : LINHAS_NECESSARIAS;
            indicador.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            int larguraTexto = indicador.getFontMetrics().stringWidth(recebido + "/" + total);
            int x = getX() + (getWidth() - largura - larguraTexto) / 2;
            desenharProgresso(indicador, icone, largura, altura, recebido, total, x);
        } finally {
            indicador.dispose();
        }
    }

    @Override public TipoItem getFerramentaDesmontagem() {
        return TipoItem.MACHADO;
    }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".golpesRecebidos", golpesRecebidos);
        dados.inteiro(chave + ".tabuasAntigas", tabuasAntigas);
        dados.logico(chave + ".concluidaNaReceitaAnterior", concluidaNaReceitaAnterior);
    }

    @Override protected int restaurarMaterialPrincipal(DadosSave dados, String chave) {
        String material = dados.texto(chave + ".materialConstrucao");
        if (TipoItem.TABUA.name().equals(material)) {
            return dados.intervalo(chave + ".linhasRecebidas", 0, LINHAS_NECESSARIAS);
        }
        if (TipoItem.BARROTE_GRANDE.name().equals(material)) {
            int linhas = dados.intervalo(chave + ".linhasRecebidas", 0, 10);
            int barrotes = dados.intervalo(chave + ".materiaisRecebidos", 0, 6);
            return Math.min(LINHAS_NECESSARIAS, linhas + barrotes);
        }
        if (TipoItem.LINHA.name().equals(material)) {
            return Math.min(LINHAS_NECESSARIAS, dados.intervalo(chave + ".materiaisRecebidos", 0, 16));
        }
        return super.restaurarMaterialPrincipal(dados, chave);
    }

    private boolean receitaAnterior(DadosSave dados, String chave) {
        return TipoItem.TABUA.name().equals(dados.texto(chave + ".materialConstrucao"));
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        if (receitaAnterior(dados, chave)) {
            tabuasAntigas = dados.intervalo(chave + ".materiaisRecebidos", 0, 10);
            concluidaNaReceitaAnterior = tabuasAntigas == 10 && temTodosMateriais();
            return;
        }
        golpesRecebidos = dados.intervalo(chave + ".golpesRecebidos", 0, temTodosMateriais() ? GOLPES_NECESSARIOS : 0);
        tabuasAntigas = dados.intervalo(chave + ".tabuasAntigas", 0, 10);
        concluidaNaReceitaAnterior = dados.logico(chave + ".concluidaNaReceitaAnterior");
    }
}
