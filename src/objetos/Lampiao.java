package objetos;

import inventario.ItemStack;
import items.TipoItem;
import main.Game;

public final class Lampiao extends Objeto {
    public static final int TAMANHO = (int) (16 * Game.WORLD_SCALE);
    public static final int GRAVETOS = 4;
    public static final int MINERIOS_COBRE = 2;
    private boolean solto;
    private boolean destruido;
    private String apoio = "";
    private boolean recuperarApoio;

    public Lampiao(int x, int y) {
        super(x, y, TAMANHO, TAMANHO, TipoItem.LAMPIAO.getSprite());
    }

    public boolean estaSolto() { return solto; }
    public boolean estaNoChao() { return solto && vy == 0 && !destruido; }

    public void pendurarEm(construcao.MoverConstrucao estrutura) {
        apoio = estrutura == null ? "" : estrutura.getIdSave();
        recuperarApoio = false;
    }

    public boolean precisaRecuperarApoio() { return recuperarApoio && !solto; }

    public boolean estaPresoEm(construcao.MoverConstrucao estrutura) {
        return !solto && !apoio.isEmpty() && apoio.equals(estrutura.getIdSave());
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return (!solto || estaNoChao()) && ferramenta != null && ferramenta.getTipo().podeEquiparNaLateral()
                && ferramenta.getTipo() != TipoItem.LAMPIAO;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) return false;
        if (estaNoChao()) {
            destruido = true;
            return true;
        }
        solto = true;
        apoio = "";
        vy = 0.5;
        return true;
    }

    @Override public boolean estaDestruido() { return destruido; }

    @Override public void salvarEstado(save.DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.logico(chave + ".caindo", solto);
        dados.logico(chave + ".destruido", destruido);
        dados.texto(chave + ".apoio", apoio);
    }

    @Override public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        solto = dados.logico(chave + ".caindo");
        destruido = dados.contem(chave + ".destruido") && dados.logico(chave + ".destruido");
        recuperarApoio = !dados.contem(chave + ".apoio");
        apoio = recuperarApoio ? "" : dados.texto(chave + ".apoio");
    }
}
