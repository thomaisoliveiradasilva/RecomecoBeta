import inventario.*;
import items.TipoItem;
import java.lang.reflect.Field;
public class FullStackSwapCheck {
 static Object field(Object o,String n) throws Exception { Field f=o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(o); }
 static void check(boolean ok) { if(!ok) throw new AssertionError(); }
 public static void main(String[] args) throws Exception {
  InventoryMenu m=new InventoryMenu(); Inventory inv=(Inventory)field(m,"inventory"); BackpackGrid b=inv.getCursor().getMochila();
  ItemStack small=new ItemStack(TipoItem.PEDRA,12), full=new ItemStack(TipoItem.PEDRA,99);
  b.setItem(0,small); b.setItem(1,full);
  m.alternar(); m.direita(); m.confirmar(); m.direita(); m.confirmar();
  check(b.getItem(1)==small && field(m,"itemNaMao")==full);
  m.cima(); m.confirmar(); check(m.getHotbar().getItem(1)==full && field(m,"itemNaMao")==null);
  m.baixo(); m.pegarUmItem(); m.cima(); m.confirmar();
  check(m.getHotbar().getItem(1).getQuantidade()==1 && field(m,"itemNaMao")==full);
  m.baixo(); m.confirmar();
  check(b.getItem(1).getQuantidade()==99 && ((ItemStack)field(m,"itemNaMao")).getQuantidade()==11);
  m.confirmar(); check(b.getItem(1).getQuantidade()==11 && ((ItemStack)field(m,"itemNaMao")).getQuantidade()==99);
  System.out.println("OK: troca com destino cheio na mochila e hotbar, retirada unitaria e soma parcial.");
 }
}
