import inventario.*;
import items.*;
import plataformas.Plataforma;
import java.util.List;
public class FastTransferCheck {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  DropCheck.TestPlayer p=new DropCheck.TestPlayer();Hotbar h=new Hotbar();ColetorItens c=new ColetorItens();
  List<Plataforma> floor=List.of(new Plataforma(0,295,600,16));h.setItem(0,new ItemStack(TipoItem.PEDRA,99));
  c.setDescarteContinuo(true);int ticks=0;
  while(h.getItem(0)!=null && ticks<1000){c.tick(p,h,floor);ticks++;}
  check(h.getItem(0)==null && DropCheck.items(c).size()==99,"99 dropped without loss");
  check(ticks>=589 && ticks<660,"drop speed capped at 10 per second");System.out.println("99 dropped: "+ticks+" ticks = "+ticks/60.0+" seconds");
  c.setDescarteContinuo(false);for(int i=0;i<28;i++)c.tick(p,h,floor);
  c.setColetaContinua(true);ticks=0;
  while(!DropCheck.items(c).isEmpty() && ticks<1000){if(p.pegandoItem)p.animacaoPegarItem();c.tick(p,h,floor);ticks++;}
  check(h.getItem(0).getQuantidade()==99 && DropCheck.items(c).isEmpty(),"99 collected without duplication");
  check(ticks>=687 && ticks<780,"pickup speed capped with animation");System.out.println("99 collected: "+ticks+" ticks = "+ticks/60.0+" seconds");
  c.setColetaContinua(false);c.setDescarteContinuo(true);c.tick(p,h,floor);c.setDescarteContinuo(false);
  for(int i=0;i<30;i++)c.tick(p,h,floor);
  check(h.getItem(0).getQuantidade()==98,"release stops dropping");
  c.setDescarteContinuo(true);c.tick(p,h,floor);
  for(int i=0;i<11;i++)c.tick(p,h,floor);
  check(h.getItem(0).getQuantidade()==97,"new press starts slowly");c.setDescarteContinuo(false);
  for(int i=0;i<28;i++)c.tick(p,h,floor);
  c.setColetaContinua(true);c.tick(p,h,floor);ContinuousPickupCheck.advance(p,c,h,3);
  check(h.getItem(0).getQuantidade()==97,"pickup starts slowly again");
  c.setColetaContinua(false);ContinuousPickupCheck.advance(p,c,h,40);
  check(h.getItem(0).getQuantidade()==98 && DropCheck.items(c).size()==1,"release finishes only in-flight pickup");
  System.out.println("OK: acceleration, conservation, release and restart.");
 }
}
