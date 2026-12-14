package plataformaTiles;

import java.awt.Graphics;
import java.awt.Rectangle;
import items.ColetorItens;
import items.TipoItem;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class ProjetoJangada extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 20;
    public static final int LARGURA = 76;
    public static final int ALTURA = 26;
    public static final int TABUAS = 8;
    public static final int GRAVETOS = 4;
    private int gravetosRecebidos;

    public ProjetoJangada(int x, int y, Scene cena) {
        super(x, y, graficos.ArteJangada.icone(), TipoItem.TABUA, TABUAS, cena, LARGURA, ALTURA, 0, 1);
    }

    @Override public boolean estaPronta() {
        return super.estaPronta() && gravetosRecebidos == GRAVETOS;
    }

    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        return tipo == TipoItem.MADEIRA_FINA ? GRAVETOS - gravetosRecebidos : super.getQuantidadeFaltante(tipo);
    }

    @Override public void receberMateriais(ColetorItens coletor) {
        if (estaPronta() || estaMarcadoParaDesmontar() || estaQuebrando() || estaDestruido()) return;
        int tabuas = receberMaterialPrincipal(coletor);
        int gravetos = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA_FINA, GRAVETOS - gravetosRecebidos);
        gravetosRecebidos += gravetos;
        if (tabuas + gravetos > 0) tocarEntrega();
    }

    @Override public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        desenharProgresso(g, TipoItem.TABUA, getMateriaisInvestidos(), TABUAS, getX());
        desenharProgresso(g, TipoItem.MADEIRA_FINA, gravetosRecebidos, GRAVETOS, getX() + LARGURA / 2);
    }

    @Override protected Rectangle getAreaVisualDesmontagem() { return getHitbox(); }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".gravetosRecebidos", gravetosRecebidos);
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        gravetosRecebidos = dados.intervalo(chave + ".gravetosRecebidos", 0, GRAVETOS);
    }
}
