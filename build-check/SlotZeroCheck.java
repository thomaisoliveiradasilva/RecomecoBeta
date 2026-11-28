import inventario.*;
import items.TipoItem;
import java.lang.reflect.Field;
public class SlotZeroCheck {
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    static void area(InventoryCursor c, InventoryArea a) throws Exception {
        Field f = InventoryCursor.class.getDeclaredField("area"); f.setAccessible(true); f.set(c,a);
    }
    public static void main(String[] args) throws Exception {
        Hotbar h = new Hotbar();
        for (TipoItem t : new TipoItem[]{TipoItem.PEDRA,TipoItem.MADEIRA,TipoItem.CARVAO}) {
            check(h.adicionar(t)); check(h.getItem(0) == null);
            boolean rejected = false;
            try { h.setItem(0,new ItemStack(t,1)); } catch (IllegalArgumentException e) { rejected = true; }
            check(rejected);
        }
        for (int i=1;i<10;i++) h.setItem(i,new ItemStack(TipoItem.PEDRA,99));
        check(!h.podeAdicionar(TipoItem.PEDRA)); check(!h.adicionar(TipoItem.PEDRA));
        check(h.adicionar(TipoItem.MACHADO)); check(h.getItem(0).getTipo()==TipoItem.MACHADO);
        h.setItem(0,null); h.setItem(0,new ItemStack(TipoItem.PICARRETA,1));
        InventoryMenu menu = new InventoryMenu();
        Field f=InventoryMenu.class.getDeclaredField("inventory"); f.setAccessible(true);
        Inventory inv=(Inventory)f.get(menu); InventoryCursor c=inv.getCursor();
        menu.alternar(); area(c,InventoryArea.MOCHILA); menu.confirmar();
        area(c,InventoryArea.HOTBAR); menu.selecionarHotbar(0); menu.confirmar();
        check(menu.getHotbar().getItem(0)==null);
        menu.alternar(); check(c.getMochila().getItem(0).getQuantidade()==44);
        menu.alternar(); c.getMochila().setItem(0,new ItemStack(TipoItem.MACHADO,1));
        area(c,InventoryArea.MOCHILA); menu.confirmar(); area(c,InventoryArea.HOTBAR); menu.confirmar();
        check(menu.getHotbar().getItem(0).getTipo()==TipoItem.MACHADO);
        c.getMochila().setItem(0,new ItemStack(TipoItem.PEDRA,4));
        area(c,InventoryArea.MOCHILA); menu.confirmar(); area(c,InventoryArea.HOTBAR); menu.confirmar();
        check(menu.getHotbar().getItem(0).getTipo()==TipoItem.MACHADO);
        menu.alternar(); check(c.getMochila().getItem(0).getQuantidade()==4);
        menu.alternar(); menu.pegarUmItem(); check(menu.getHotbar().getItem(0)==null);
        menu.alternar(); check(menu.getHotbar().getItem(0).getTipo()==TipoItem.MACHADO);
        System.out.println("PASS: coleta, capacidade, insercao direta, transferencias e devolucao do slot zero.");
    }
}
