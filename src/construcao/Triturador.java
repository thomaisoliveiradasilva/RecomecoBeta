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
    private static final BufferedImage ARTE = criarArte();

    public record Material(TipoItem tipo, int quantidade) {}

    private static final List<Material> PEQUENO = List.of(
            new Material(TipoItem.BARRA_FERRO, 5), new Material(TipoItem.MADEIRA_FINA, 50));
    private static final List<Material> GRANDE = List.of(
            new Material(TipoItem.LINHA, 50), new Material(TipoItem.PEDRA, 50), new Material(TipoItem.BARRA_FERRO, 20));

    private final boolean grande;
    private final int[] recebidos;
    private int golpes;

    public Triturador(int x, int y, boolean grande) {
        super(x, y, grande ? ArvoreQuadrada.larguraDaArvore() : (int) (32 * Game.WORLD_SCALE),
                grande ? ArvoreQuadrada.alturaDaArvore() : (int) (32 * Game.WORLD_SCALE), ARTE);
        this.grande = grande;
        recebidos = new int[materiais(grande).size()];
        configurarHitbox(0, 0, getWidth(), getHeight());
    }

    public static List<Material> materiais(boolean grande) { return grande ? GRANDE : PEQUENO; }
    public static BufferedImage getArte() { return ARTE; }
    public boolean ehGrande() { return grande; }

    private boolean temMateriais() {
        var receita = materiais(grande);
        for (int i = 0; i < recebidos.length; i++)
            if (recebidos[i] != receita.get(i).quantidade()) return false;
        return true;
    }

    public boolean estaPronta() { return temMateriais() && (grande || golpes == GOLPES_PEQUENO); }

    private boolean emOperacao() {
        return estaPronta() && !estaDestruido() && !estaQuebrando() && !estaMarcadoParaDesmontar();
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
        inventario.Experiencia.conceder(1);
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
                || objeto instanceof objetos.Bambu || objeto instanceof objetos.Balde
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

    public ItemStack triturar(TipoItem tipo, int quantidade) {
        iniciarTremor();
        Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        TipoItem produto = switch (tipo) {
            case PEDRA, PO_DE_PEDRA -> TipoItem.PO_DE_PEDRA;
            case CARVAO, PO_DE_CARVAO -> TipoItem.PO_DE_CARVAO;
            case MINERIO_COBRE, PO_DE_COBRE -> TipoItem.PO_DE_COBRE;
            case RUBI, PO_DE_RUBI -> TipoItem.PO_DE_RUBI;
            case MADEIRA, MADEIRA_FINA, BAMBU, LENHA, TABUA, LINHA, COLUNA,
                    BARROTE_PEQUENO, BARROTE, BARROTE_GRANDE, SERRAGEM -> TipoItem.SERRAGEM;
            default -> TipoItem.RESIDUO_TRITURADO;
        };
        return new ItemStack(produto, quantidade);
    }

    public ItemStack triturar(Objeto objeto) {
        if (objeto instanceof Pedra) return triturar(TipoItem.PEDRA, 5);
        if (objeto instanceof ArvoreQuadrada arvore)
            return triturar(TipoItem.MADEIRA, arvore.estaInteiraCaida() ? 32 : 4);
        if (objeto instanceof PecaMadeira peca) return triturar(peca.getTipo(), 1);
        if (objeto instanceof objetos.Balde) return triturar(TipoItem.RESIDUO_TRITURADO, 1);
        return triturar(TipoItem.MADEIRA_FINA, 3);
    }

    @Override protected Rectangle getAreaVisualDesmontagem() { return getHitbox(); }

    @Override public void render(Graphics g) {
        Graphics2D desenho = (Graphics2D) g.create();
        try {
            if (!estaPronta()) desenho.setComposite(AlphaComposite.SrcOver.derive(.45f));
            graficos.SpritePixel.desenhar(desenho, ARTE, getX() + getDeslocamentoTremor(), getY(),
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
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        int largura = getWidth(), altura = getHeight();
        super.carregarEstado(dados, chave, cena, contexto);
        if (getWidth() != largura || getHeight() != altura || getHitbox().width != largura || getHitbox().height != altura)
            throw new IllegalArgumentException("Dimensões do triturador inválidas.");
        for (int i = 0; i < recebidos.length; i++)
            recebidos[i] = dados.intervalo(chave + ".material." + i, 0, materiais(grande).get(i).quantidade());
        golpes = dados.intervalo(chave + ".golpes", 0, grande ? 0 : GOLPES_PEQUENO);
        if (golpes > 0 && !temMateriais()) throw new IllegalArgumentException("Triturador sem materiais.");
    }

    private static BufferedImage criarArte() {
        var imagem = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        try {
            g.setColor(new Color(0x211d25));
            g.fillPolygon(new int[] {1, 31, 25, 22, 22, 30, 30, 4, 4, 10, 10, 6},
                    new int[] {1, 1, 12, 12, 18, 19, 32, 32, 26, 23, 12, 12}, 12);
            g.setColor(new Color(0x7c8994));
            g.fillPolygon(new int[] {3, 29, 24, 8}, new int[] {2, 2, 11, 11}, 4);
            g.setColor(new Color(0x303340));
            g.fillPolygon(new int[] {6, 26, 22, 10}, new int[] {3, 3, 8, 8}, 4);
            g.setColor(new Color(0x566574));
            g.fillRect(11, 12, 10, 15);
            g.fillRect(5, 27, 24, 4);
            g.setColor(new Color(0xaebbba));
            g.fillRect(12, 13, 2, 12);
            g.fillRect(6, 27, 20, 1);
            g.setColor(new Color(0xc78945));
            g.fillPolygon(new int[] {20, 28, 29, 24, 20}, new int[] {17, 18, 24, 24, 21}, 5);
            g.fillRect(15, 17, 4, 4);
        } finally {
            g.dispose();
        }
        return imagem;
    }
}
