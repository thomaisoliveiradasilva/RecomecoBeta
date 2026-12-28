package construcao;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import items.TipoItem;
import plataformaTiles.CoberturaMaquinas;

public final class Galpao extends CasaDeMadeiraRustica {
    public static final int RECEITA_CONSTRUTOR = 21;
    public static final int LINHAS = 2 * CoberturaMaquinas.LINHAS_NECESSARIAS;
    public static final int GOLPES = CoberturaMaquinas.GOLPES_NECESSARIOS;
    private static final BufferedImage ARTE = new graficos.Spritsheet("/res/COSTRUÇAO/CASAS/galpao.png").spritsheet;
    private static final world.PerfilTelhado TELHADO = new world.PerfilTelhado(ARTE, 1, 76);
    private int linhas;

    public Galpao(int x, int y) { super(x, y, ARTE); }
    public static BufferedImage getImagem() { return ARTE; }
    @Override public world.PerfilTelhado perfilTelhado() { return TELHADO; }
    @Override protected void configurarHitboxCasa() {
        configurarHitbox(escala(32), escala(70), escala(160), escala(74));
    }
    @Override public Rectangle getPorta() {
        return new Rectangle(getX() + escala(86), getY() + escala(87), escala(52), escala(57));
    }
    @Override protected world.CasaInterior criarInterior(entidades.Player jogador, inventario.Hotbar barra, world.Scene exterior) {
        return new world.GalpaoInterior(jogador, barra, exterior);
    }
    @Override protected int golpesNecessarios() { return GOLPES; }
    @Override protected boolean materiaisCompletos() { return linhas == LINHAS; }
    @Override public int getQuantidadeFaltante(TipoItem tipo) { return tipo == TipoItem.LINHA ? LINHAS - linhas : -1; }

    private boolean aceitaMaterial() {
        return !materiaisCompletos() && !estaDestruido() && !estaQuebrando() && !estaMarcadoParaDesmontar();
    }
    @Override public void receberMateriais(items.ColetorItens coletor) {
        if (!aceitaMaterial()) return;
        int entregues = coletor.entregarMateriais(getHitbox(), TipoItem.LINHA, LINHAS - linhas);
        linhas += entregues;
        if (entregues > 0) audios.Audio.tocarConfirmarMaterial();
    }
    public boolean receberPeca(objetos.PecaMadeira peca) {
        if (!aceitaMaterial() || peca.getTipo() != TipoItem.LINHA || !peca.estaApoiada()
                || !getHitbox().intersects(peca.getHitbox())) return false;
        linhas++;
        audios.Audio.tocarConfirmarMaterial();
        return true;
    }
    @Override public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        boolean bater = materiaisCompletos();
        renderIndicador(g, getX() + getWidth()/2 - 32, getY() - 35, bater ? TipoItem.MARRETA : TipoItem.LINHA,
                bater ? golpesRecebidos() : linhas, bater ? GOLPES : LINHAS);
    }
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);
        d.inteiro(c + ".linhas", linhas);
    }
    @Override protected void carregarMateriaisAdicionais(save.DadosSave d, String c) {
        linhas = d.intervalo(c + ".linhas", 0, LINHAS);
    }
}
