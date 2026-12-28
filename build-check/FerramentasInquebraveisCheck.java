package inventario;

import items.TipoItem;
import objetos.Objeto;
import save.DadosSave;

public class FerramentasInquebraveisCheck {
    public static void main(String[] args) {
        main.Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        var antigo = new DadosSave();
        antigo.item("f", new ItemStack(TipoItem.MACHADO, 1));
        antigo.inteiro("f.durabilidade", 0);
        antigo.inteiro("f.durabilidadeMaxima", 100);
        var machado = antigo.item("f");
        var madeira = new Objeto(0, 0, 16, 16, null);
        madeira.configurarDestruicao(Objeto.Material.MADEIRA, 10, 1, 0, 0);
        if (!madeira.podeReceberGolpe(machado) || !machado.amolar()) throw new AssertionError();
        for (int i = 0; i < 1000; i++) machado.baterMachadoNaPedra();
        if (machado.estaAfiado() || !madeira.podeReceberGolpe(machado)) throw new AssertionError();
        var novo = new DadosSave();
        novo.item("f", machado);
        if (novo.contem("f.durabilidade") || novo.contem("f.durabilidadeMaxima")
                || !madeira.podeReceberGolpe(novo.item("f"))) throw new AssertionError();
        System.out.println("OK - ferramentas inquebraveis");
    }
}
