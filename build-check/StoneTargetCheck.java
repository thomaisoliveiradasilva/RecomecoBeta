import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import objetos.Pedra;
import world.ForestBambu;

class StoneTargetCheck {
    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        for (TipoItem tipo : new TipoItem[]{TipoItem.PICARRETA, TipoItem.MARRETA}) {
            for (boolean esquerda : new boolean[]{false, true}) {
                Player player = new Player(esquerda ? 120 : 50, 231, 16, 32, null);
                player.direcaoAtual = esquerda ? player.esquerda : player.direita;
                Hotbar hotbar = new Hotbar();
                player.setHotbar(hotbar);
                hotbar.setItem(0, new ItemStack(tipo, 1));
                ForestBambu cena = new ForestBambu(player, hotbar);
                Pedra pedra = ForestBambu.pedra;
                int golpes = tipo == TipoItem.MARRETA ? 3 : 5;
                for (int i = 0; i < golpes; i++) {
                    player.iniciarUsoFerramenta();
                    for (int t = 0; t < 20; t++) cena.tick();
                }
                if (!pedra.estaQuebrando())
                    throw new AssertionError(tipo + " lado esquerdo=" + esquerda
                            + " resistencia=" + pedra.getResistencia());
                for (int t = 0; t < 30; t++) cena.tick();
                if (cena.objetos.contains(pedra)) throw new AssertionError("Pedra nao removida");
            }
        }
        System.out.println("PASS: picareta e marreta destroem pedra pelos dois lados no cenario original.");
    }
}
