import java.awt.Rectangle;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;

class ToolHeadCollisionCheck {
    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        for (TipoItem tipo : new TipoItem[]{TipoItem.MACHADO, TipoItem.PICARRETA, TipoItem.MARRETA}) {
            for (boolean esquerda : new boolean[]{false, true}) {
                Player p = new Player(100, 231, 16, 32, null);
                Hotbar h = new Hotbar();
                p.setHotbar(h);
                h.setItem(0, new ItemStack(tipo, 1));
                p.direcaoAtual = esquerda ? p.esquerda : p.direita;
                p.iniciarUsoFerramenta();
                for (int t = 0; t < 10; t++) p.tick();
                check(p.consumirImpactoFerramenta() != null, "Impacto ausente");
                check(p.consumirImpactoFerramenta() == null, "Impacto duplicado");
                int ajusteX = tipo == TipoItem.MACHADO ? 0 : -1;
                int ajusteY = tipo == TipoItem.MARRETA ? -1 : 0;
                // Pixel central do metal (40, 36) e do cabo (32, 38 ou 40).
                int metalX = -16 + ajusteX + 40;
                int caboX = -16 + ajusteX + 32;
                int metalY = -16 + ajusteY + 36;
                int caboY = -16 + ajusteY + (tipo == TipoItem.MARRETA ? 40 : 38);
                if (esquerda) {
                    metalX = 16 - metalX - 1;
                    caboX = 16 - caboX - 1;
                }
                check(p.cabecaFerramentaAtinge(new Rectangle(100 + metalX * 2, 231 + metalY * 2, 2, 2)),
                        tipo + " metal nao atingiu, esquerda=" + esquerda);
                check(!p.cabecaFerramentaAtinge(new Rectangle(100 + caboX * 2, 231 + caboY * 2, 2, 2)),
                        tipo + " cabo atingiu, esquerda=" + esquerda);
                check(!p.cabecaFerramentaAtinge(new Rectangle(110, 255, 2, 2)), "Corpo atingiu");
            }
        }
        System.out.println("PASS: metal acerta, cabo e corpo nao acertam; tres ferramentas nos dois sentidos.");
    }
}
