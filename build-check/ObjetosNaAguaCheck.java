package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.*;
import main.Game;
import java.awt.Rectangle;
import java.util.List;

public class ObjetosNaAguaCheck {
    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Player player = new Player(100, 100, 32, 64, null);
        Hotbar hotbar = new Hotbar();
        Pier pier = new Pier(player, hotbar);
        if (!pier.objetoNaAgua(new Rectangle(800, 302, 10, 10))
                || pier.objetoNaAgua(new Rectangle(800, 280, 10, 10))
                || pier.objetoNaAgua(new Rectangle(220, 325, 10, 10)))
            throw new AssertionError("A água deve começar na superfície e respeitar a margem");
        var seco = new ItemColetavel(220, 330, TipoItem.PEDRA);
        var molhado = new ItemColetavel(800, 330, TipoItem.PEDRA);
        seco.iniciarLancamento(220, 330, 260, 390, 12, 2);
        molhado.iniciarLancamento(800, 330, 840, 390, 12, 2);
        var coletor = new ColetorItens();
        coletor.adicionar(seco);
        coletor.adicionar(molhado);
        for (int i = 0; i < 12; i++) coletor.tick(player, hotbar, List.of(), pier);
        if (seco.estaEmLancamento() || !molhado.estaEmLancamento() || molhado.getX() != 820)
            throw new AssertionError("O movimento deve desacelerar somente na água");
        for (int i = 0; i < 12; i++) coletor.tick(player, hotbar, List.of(), pier);
        if (molhado.estaEmLancamento() || molhado.getX() != 840 || molhado.getY() != 390)
            throw new AssertionError("O lançamento deve chegar ao destino");
        seco.vy = molhado.vy = 4;
        Gravity.apply(seco);
        Gravity.aplicarNaAgua(molhado);
        if (!(molhado.vy < seco.vy && molhado.vy > 0)) throw new AssertionError("Arrasto na queda");
        System.out.println("OK: margem, superfície, queda, desaceleração e destino.");
    }
}
