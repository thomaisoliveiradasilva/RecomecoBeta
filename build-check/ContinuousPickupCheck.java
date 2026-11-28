import inventario.*;
import items.*;
public class ContinuousPickupCheck {
 static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
 static void advance(DropCheck.TestPlayer player, ColetorItens collector, Hotbar hotbar, int ticks) {
  for (int i=0; i<ticks; i++) {
   if (player.pegandoItem) player.animacaoPegarItem();
   collector.tick(player,hotbar);
  }
 }
 public static void main(String[] args) throws Exception {
  DropCheck.TestPlayer p=new DropCheck.TestPlayer(); Hotbar h=new Hotbar(); ColetorItens c=new ColetorItens();
  for(int i=0;i<5;i++) c.adicionar(new ItemColetavel(132,263,TipoItem.PEDRA));
  c.setColetaContinua(true); advance(p,c,h,40);
  check(h.getItem(0).getQuantidade()==2 && p.pegandoItem,"continuous collection without repeat key events");
  c.setColetaContinua(false); advance(p,c,h,80);
  check(h.getItem(0).getQuantidade()==3 && DropCheck.items(c).size()==2 && !p.pegandoItem,"release finishes only current item");
  c.setColetaContinua(true); advance(p,c,h,80);
  check(h.getItem(0).getQuantidade()==5 && DropCheck.items(c).isEmpty(),"resume and exhaust nearby items");
  c.adicionar(new ItemColetavel(132,263,TipoItem.PEDRA)); advance(p,c,h,25);
  check(h.getItem(0).getQuantidade()==6,"new nearby item while holding");
  for(int i=0;i<Hotbar.TOTAL_SLOTS;i++) h.setItem(i,new ItemStack(TipoItem.PEDRA,99));
  c.adicionar(new ItemColetavel(132,263,TipoItem.PEDRA)); advance(p,c,h,40);
  check(!p.pegandoItem && DropCheck.items(c).size()==1,"full inventory preserves ground item");
  h.setItem(0,null); advance(p,c,h,25);
  check(h.getItem(0).getQuantidade()==1 && DropCheck.items(c).isEmpty(),"resume after freeing space");
  System.out.println("OK: continuous pickup, release, resume, empty ground and full hotbar.");
 }
}
