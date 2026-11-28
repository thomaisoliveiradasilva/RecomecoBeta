import inventario.*;
import items.TipoItem;
import java.lang.reflect.Field;

public class LateralCheck {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void area(InventoryCursor cursor, InventoryArea area) throws Exception {
        Field f = InventoryCursor.class.getDeclaredField("area");
        f.setAccessible(true); f.set(cursor, area);
    }
    public static void main(String[] args) throws Exception {
        InventoryMenu menu = new InventoryMenu();
        Field f = InventoryMenu.class.getDeclaredField("inventory");
        f.setAccessible(true);
        Inventory inv = (Inventory) f.get(menu);
        InventoryCursor c = inv.getCursor();
        LGrid lateral = c.getLateral();
        menu.alternar();
        for (int i = 0; i < 10; i++) {
            c.getMochila().setLinha(0); c.getMochila().setColuna(0);
            c.getMochila().setItem(0, new ItemStack(TipoItem.MACHADO, 2));
            area(c, InventoryArea.MOCHILA); menu.confirmar();
            lateral.setLinha(i / 5); lateral.setColuna(i % 5);
            area(c, InventoryArea.LATERAL); menu.confirmar();
            check(lateral.getItem(i).getQuantidade() == 2);
            menu.pegarUmItem(); check(lateral.getItem(i).getQuantidade() == 1);
            menu.alternar(); check(lateral.getItem(i).getQuantidade() == 2);
            menu.alternar(); menu.confirmar();
            area(c, InventoryArea.MOCHILA); menu.confirmar();
            check(lateral.getItem(i) == null);
            check(c.getMochila().getItem(0).getQuantidade() == 2);
        }
        c.getMochila().setItem(0, new ItemStack(TipoItem.PEDRA, 4));
        menu.confirmar(); area(c, InventoryArea.LATERAL); menu.confirmar();
        check(lateral.getItem(9) == null);
        menu.alternar(); check(c.getMochila().getItem(0).getQuantidade() == 4);
        boolean rejected = false;
        try { lateral.setItem(0, new ItemStack(TipoItem.MADEIRA, 1)); }
        catch (IllegalArgumentException e) { rejected = true; }
        check(rejected);
        System.out.println("PASS: dez slots, transferencias, retirada unitaria, devolucao ao fechar e bloqueio de materiais.");
    }
}
