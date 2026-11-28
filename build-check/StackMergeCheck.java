import inventario.*;
import items.TipoItem;
import java.lang.reflect.Field;

public class StackMergeCheck {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    static void scenario(int source, int target, int expected, int remainder) throws Exception {
        InventoryMenu menu = new InventoryMenu();
        Field field = InventoryMenu.class.getDeclaredField("inventory");
        field.setAccessible(true);
        Inventory inventory = (Inventory) field.get(menu);
        BackpackGrid bag = inventory.getCursor().getMochila();
        bag.setItem(0, new ItemStack(TipoItem.PEDRA, source));
        bag.setItem(1, new ItemStack(TipoItem.PEDRA, target));
        menu.alternar();
        menu.direita();
        menu.confirmar();
        menu.direita();
        menu.confirmar();
        check(bag.getItem(1).getQuantidade() == expected, "Destino incorreto");
        check(remainder == 0 ? bag.getItem(0) == null : bag.getItem(0).getQuantidade() == remainder, "Origem incorreta");
        if (remainder > 0) {
            menu.cima();
            menu.confirmar();
            check(menu.getHotbar().getItem(1).getQuantidade() == remainder, "Sobra nao foi para hotbar");
            check(bag.getItem(0) == null, "Origem nao esvaziou");
        }
    }
    public static void main(String[] args) throws Exception {
        scenario(44, 44, 88, 0);
        scenario(50, 50, 99, 1);
        scenario(27, 27, 54, 0);
        scenario(44, 55, 99, 0);
        scenario(44, 99, 99, 44);
        System.out.println("OK: soma total, limite, sobra, destino cheio e transferencia para hotbar.");
    }
}
