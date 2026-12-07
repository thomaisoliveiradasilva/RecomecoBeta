package plataformaTiles;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.ItemColetavel;
import items.TipoItem;
import main.Game;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class ForjaRustica extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 18;
    public static final int LINHAS = 10;
    public static final int PEDRAS = 200;
    public static final int CARVOES = 500;
    private static final int LINGOTES_ANTIGOS = 8;
    public static final int MARTELADAS = 8;
    private static final Color BRASA = new Color(0xd44f30);
    private static final Color FOGO = new Color(0xffad58);
    private static final BufferedImage ARTE = new Spritsheet("/res/COSTRUÇAO/CASAS/forja-rustica.png").spritsheet;
    private int golpes;
    private int faseBrasa;
    private int pedras;
    private int carvoes;
    private int ferroAntigo;

    public ForjaRustica(int x, int y, Scene cena) {
        super(x, y, ARTE, TipoItem.LINHA, LINHAS, cena,
                (int) (224 * Game.WORLD_SCALE), (int) (112 * Game.WORLD_SCALE), 0, 1);
    }

    public static BufferedImage getPrevia() { return ARTE; }

    public Rectangle areaCoberta() {
        return new Rectangle(getX(), getY() + (int) (46 * Game.WORLD_SCALE),
                (int) (214 * Game.WORLD_SCALE), 1);
    }

    public Rectangle areaDeTrabalho() {
        return new Rectangle(getX() + (int) (12 * Game.WORLD_SCALE), getY() + (int) (65 * Game.WORLD_SCALE),
                (int) (196 * Game.WORLD_SCALE), (int) (47 * Game.WORLD_SCALE));
    }

    public Point centroDoFogo() {
        return new Point(getX() + (int) (107 * Game.WORLD_SCALE), getY() + (int) (84 * Game.WORLD_SCALE));
    }

    @Override public void tick() {
        super.tick();
        faseBrasa = (faseBrasa + 1) % 36;
    }

    @Override public void render(Graphics g) {
        super.render(g);
        if (!estaPronta() || estaDestruido() || estaQuebrando()) return;
        Point centro = centroDoFogo();
        int pixel = (int) Game.WORLD_SCALE;
        Graphics desenho = g.create();
        try {
            desenho.setColor(BRASA);
            desenho.fillRect(centro.x - 7 * pixel, centro.y, 14 * pixel, 2 * pixel);
            desenho.setColor(FOGO);
            for (int i = 0; i < 3; i++) {
                int altura = 1 + (faseBrasa / 4 + i * 2) % 3;
                desenho.fillRect(centro.x + (i - 1) * 4 * pixel, centro.y - altura * pixel, 2 * pixel, altura * pixel);
            }
        } finally {
            desenho.dispose();
        }
    }

    @Override public boolean estaPronta() { return golpes == MARTELADAS; }

    private boolean quitadaNaReceitaAnterior() {
        return ferroAntigo == LINGOTES_ANTIGOS;
    }

    private boolean temMateriais() {
        return quitadaNaReceitaAnterior() || (super.estaPronta() && pedras == PEDRAS && carvoes == CARVOES);
    }

    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        return switch (tipo) {
            case LINHA -> quitadaNaReceitaAnterior() ? 0 : super.getQuantidadeFaltante(tipo);
            case PEDRA -> quitadaNaReceitaAnterior() ? 0 : PEDRAS - pedras;
            case CARVAO -> quitadaNaReceitaAnterior() ? 0 : CARVOES - carvoes;
            default -> -1;
        };
    }

    public int getPedrasRecebidas() { return pedras; }
    public int getCarvoesRecebidos() { return carvoes; }
    public int getFerroAntigo() { return ferroAntigo; }

    @Override public void receberMateriais(ColetorItens coletor) {
        if (temMateriais() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()) return;
        if (ferroAntigo > 0) {
            var devolucao = new ItemColetavel(getX() + getWidth() / 2, getY() + getHeight() - 32,
                    new ItemStack(TipoItem.BARRA_FERRO, ferroAntigo));
            devolucao.bloquearEntregaAutomatica();
            coletor.adicionar(devolucao);
            ferroAntigo = 0;
        }
        int linhasRecebidas = receberMaterialPrincipal(coletor);
        int pedrasRecebidas = coletor.entregarMateriais(getHitbox(), TipoItem.PEDRA, PEDRAS - pedras);
        int carvoesRecebidos = coletor.entregarMateriais(getHitbox(), TipoItem.CARVAO, CARVOES - carvoes);
        pedras += pedrasRecebidas;
        carvoes += carvoesRecebidos;
        if (linhasRecebidas + pedrasRecebidas + carvoesRecebidos > 0) tocarEntrega();
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return temMateriais() && !estaPronta() && !estaDestruido() && !estaQuebrando()
                && !estaMarcadoParaDesmontar() && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) return false;
        golpes++;
        iniciarTremor();
        audios.Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        if (estaPronta()) audios.Audio.tocarConstrucaoConcluida();
        return true;
    }

    @Override public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        TipoItem tipo = TipoItem.MARRETA;
        int recebido = golpes;
        int total = MARTELADAS;
        if (!temMateriais()) {
            if (!super.estaPronta()) {
                tipo = TipoItem.LINHA;
                recebido = getMateriaisInvestidos();
                total = LINHAS;
            } else if (pedras < PEDRAS) {
                tipo = TipoItem.PEDRA;
                recebido = pedras;
                total = PEDRAS;
            } else {
                tipo = TipoItem.CARVAO;
                recebido = carvoes;
                total = CARVOES;
            }
        }
        Graphics desenho = g.create();
        try {
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            BufferedImage icone = tipo.getSprite();
            int largura = icone.getWidth() + desenho.getFontMetrics().stringWidth(recebido + "/" + total);
            desenharProgresso(desenho, icone, icone.getWidth(), icone.getHeight(),
                    recebido, total, getX() + (getWidth() - largura) / 2);
        } finally {
            desenho.dispose();
        }
    }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".golpes", golpes);
        dados.inteiro(chave + ".pedras", pedras);
        dados.inteiro(chave + ".carvoes", carvoes);
        dados.inteiro(chave + ".ferroAntigo", ferroAntigo);
    }

    @Override protected int restaurarMaterialPrincipal(DadosSave dados, String chave) {
        return TipoItem.BARRA_FERRO.name().equals(dados.texto(chave + ".materialConstrucao"))
                ? 0 : super.restaurarMaterialPrincipal(dados, chave);
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        if (TipoItem.BARRA_FERRO.name().equals(dados.texto(chave + ".materialConstrucao"))) {
            ferroAntigo = dados.intervalo(chave + ".materiaisRecebidos", 0, LINGOTES_ANTIGOS);
        } else {
            pedras = dados.intervalo(chave + ".pedras", 0, PEDRAS);
            carvoes = dados.intervalo(chave + ".carvoes", 0, CARVOES);
            ferroAntigo = dados.intervalo(chave + ".ferroAntigo", 0, LINGOTES_ANTIGOS);
        }
        golpes = dados.intervalo(chave + ".golpes", 0, temMateriais() ? MARTELADAS : 0);
    }
}
