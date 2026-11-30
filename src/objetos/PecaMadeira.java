package objetos;

import inventario.ItemStack;
import items.TipoItem;
import main.Game;

/** Uma peça serrada física; a altura do sprite determina o espaço no ombro. */
public final class PecaMadeira extends Objeto {
    private final TipoItem tipo;
    private boolean apoiada;

    public static boolean aceita(TipoItem tipo) {
        return tipo == TipoItem.TABUA || tipo == TipoItem.LINHA || tipo == TipoItem.COLUNA;
    }

    public PecaMadeira(int x, int y, TipoItem tipo) {
        super(x, y, largura(tipo), altura(tipo), tipo.getSprite());
        this.tipo = tipo;
        configurarHitbox(0, 0, width, height);
    }

    private static int largura(TipoItem tipo) {
        // Saves da versão anterior ainda podem conter um barrote como objeto físico.
        if (!aceita(tipo) && tipo != TipoItem.BARROTE_GRANDE) throw new IllegalArgumentException("Tipo de peça inválido.");
        return (int) (tipo.getSprite().getWidth() * Game.WORLD_SCALE);
    }

    private static int altura(TipoItem tipo) {
        return (int) (tipo.getSprite().getHeight() * Game.WORLD_SCALE);
    }

    public TipoItem getTipo() { return tipo; }

    @Override public void tick() {
        super.tick();
        // A colisão com o piso confirma novamente o apoio a cada atualização.
        apoiada = false;
    }

    @Override public void confirmarPouso() {
        super.confirmarPouso();
        apoiada = true;
    }

    public boolean estaApoiada() { return apoiada; }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) { return false; }
    @Override public boolean receberGolpe(ItemStack ferramenta) { return false; }

    @Override public void salvarEstado(save.DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.texto(chave + ".tipoPeca", tipo.name());
    }

    @Override public void carregarEstado(save.DadosSave dados, String chave,
            world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        if (TipoItem.valueOf(dados.texto(chave + ".tipoPeca")) != tipo
                || width != largura(tipo) || height != altura(tipo)
                || hitboxWidth != width || hitboxHeight != height
                || hitboxOffsetX != 0 || hitboxOffsetY != 0) {
            throw new IllegalArgumentException("Dimensões da peça inválidas.");
        }
    }
}
