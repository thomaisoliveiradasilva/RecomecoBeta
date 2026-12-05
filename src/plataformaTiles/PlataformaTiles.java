package plataformaTiles;

import java.awt.*;
import java.awt.image.BufferedImage;
import construcao.MoverConstrucao;
import items.ColetorItens;
import items.TipoItem;
import objetos.PecaMadeira;

/** Base dos blocos de plataforma construídos no cenário. */
public abstract class PlataformaTiles extends MoverConstrucao {
    public static final int TAMANHO = (int)(16 * main.Game.WORLD_SCALE);
    private final TipoItem material;
    private final int custo;
    private int materiaisRecebidos;
    private final plataformas.PlataformaAndar colisao;
    private final int offsetColisaoX;
    private final int offsetColisaoY;

    protected PlataformaTiles(int x, int y, BufferedImage imagem, TipoItem material, int custo,
            world.Scene cena) {
        this(x, y, imagem, material, custo, cena, TAMANHO, TAMANHO, 0, TAMANHO);
    }

    protected PlataformaTiles(int x, int y, BufferedImage imagem, TipoItem material, int custo,
            world.Scene cena, int largura, int altura, int offsetColisaoY, int alturaColisao) {
        this(x, y, imagem, material, custo, cena, largura, altura, 0, offsetColisaoY, largura, alturaColisao);
    }

    protected PlataformaTiles(int x, int y, BufferedImage imagem, TipoItem material, int custo,
            world.Scene cena, int largura, int altura, int offsetColisaoX, int offsetColisaoY,
            int larguraColisao, int alturaColisao) {
        super(x, y, largura, altura, imagem);
        this.material = material;
        this.custo = custo;
        this.offsetColisaoX = offsetColisaoX;
        this.offsetColisaoY = offsetColisaoY;
        colisao = new plataformas.PlataformaAndar(x + offsetColisaoX, y + offsetColisaoY,
                larguraColisao, alturaColisao, cena);
    }

    public boolean estaPronta() { return materiaisRecebidos == custo; }
    public plataformas.PlataformaAndar getColisao() {
        colisao.atualizarPosicao(getX() + offsetColisaoX, getY() + offsetColisaoY);
        return colisao;
    }
    public TipoItem getMaterial() { return material; }
    public int getMateriaisInvestidos() { return materiaisRecebidos; }
    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        return tipo == material ? custo - materiaisRecebidos : -1;
    }
    public void receberMateriais(ColetorItens coletor) {
        if (estaPronta()) return;
        int recebidos = receberMaterialPrincipal(coletor);
        if (recebidos == 0) return;
        tocarEntrega();
    }
    protected final int receberMaterialPrincipal(ColetorItens coletor) {
        if (materiaisRecebidos >= custo) return 0;
        int recebidos = coletor.entregarMateriais(getHitbox(), material, custo - materiaisRecebidos);
        materiaisRecebidos += recebidos;
        return recebidos;
    }
    public final boolean receberPecaMadeira(PecaMadeira peca) {
        TipoItem tipo = peca.getTipo();
        if (!peca.estaApoiada() || estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
                || getQuantidadeFaltante(tipo) <= 0 || !getHitbox().intersects(peca.getHitbox())) return false;
        materiaisRecebidos++;
        tocarEntrega();
        inventario.Experiencia.conceder(1);
        return true;
    }
    protected final void tocarEntrega() {
        audios.Audio.tocarConfirmarMaterial();
        if (estaPronta()) audios.Audio.tocarConstrucaoConcluida();
    }
    @Override public void render(Graphics g) {
        Graphics2D desenho = (Graphics2D)g.create();
        try {
            desenho.translate(getDeslocamentoTremor(), 0);
            if (!estaPronta()) desenho.setComposite(AlphaComposite.SrcOver.derive(.35f));
            desenho.drawImage(sprite, getX(), getY(), getWidth(), getHeight(), null);
            if (!estaPronta()) {
                desenho.setComposite(AlphaComposite.SrcOver);
                desenho.setColor(new Color(230, 210, 150));
                desenho.drawRect(getX(), getY(), getWidth() - 1, getHeight() - 1);
            }
        } finally { desenho.dispose(); }
    }
    public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        desenharProgresso(g, material, materiaisRecebidos, custo, getX());
    }
    protected final void desenharProgresso(Graphics g, TipoItem tipo, int recebidos, int custo, int x) {
        desenharProgresso(g, tipo.getSprite(), 16, 16, recebidos, custo, x);
    }
    protected final void desenharProgresso(Graphics g, BufferedImage imagem, int largura, int altura,
            int recebidos, int custo, int x) {
        g.drawImage(imagem, x, getY() - 18 - altura / 2, largura, altura, null);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        String texto = recebidos + "/" + custo;
        g.setColor(Color.BLACK); g.drawString(texto, x + largura + 1, getY() - 13);
        g.setColor(Color.WHITE); g.drawString(texto, x + largura, getY() - 14);
    }
    @Override public void salvarEstado(save.DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".materiaisRecebidos", materiaisRecebidos);
        dados.texto(chave + ".materialConstrucao", material.name());
    }
    @Override public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena,
            save.ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        materiaisRecebidos = restaurarMaterialPrincipal(dados, chave);
    }
    protected int restaurarMaterialPrincipal(save.DadosSave dados, String chave) {
        if (!dados.contem(chave + ".materialConstrucao") && material == TipoItem.BARROTE_GRANDE) {
            // A receita anterior usava cinco galhos; mantém os blocos já concluídos.
            int antigos = dados.intervalo(chave + ".materiaisRecebidos", 0, 5);
            return antigos == 5 ? custo : 0;
        }
        return dados.intervalo(chave + ".materiaisRecebidos", 0, custo);
    }
}
