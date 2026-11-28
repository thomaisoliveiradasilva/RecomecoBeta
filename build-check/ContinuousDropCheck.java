import inventario.*;
import items.*;
import plataformas.Plataforma;
import java.util.List;
public class ContinuousDropCheck {
 static void check(boolean value,String message) { if(!value) throw new AssertionError(message); }
 public static void main(String[] args) throws Exception {
  DropCheck.TestPlayer p=new DropCheck.TestPlayer(); Hotbar h=new Hotbar(); ColetorItens c=new ColetorItens();
  List<Plataforma> ground=List.of(new Plataforma(0,295,800,16));
  h.setItem(0,new ItemStack(TipoItem.PEDRA,5));
  c.setDescarteContinuo(true); c.tick(p,h,ground);
  check(h.getItem(0).getQuantidade()==4,"first drop");
  for(int i=0;i<11;i++) c.tick(p,h,ground);
  check(h.getItem(0).getQuantidade()==4,"repeat delay");
  c.tick(p,h,ground); check(h.getItem(0).getQuantidade()==3,"repeat while held");
  c.setDescarteContinuo(false);
  for(int i=0;i<30;i++) c.tick(p,h,ground);
  check(h.getItem(0).getQuantidade()==3 && DropCheck.items(c).size()==2,"release stops");
  c.setDescarteContinuo(true);
  for(int i=0;i<60;i++) c.tick(p,h,ground);
  check(h.getItem(0)==null && DropCheck.items(c).size()==5,"last unit and empty slot");
  c.setDescarteContinuo(false); c.tick(p,h,ground);
  c.setDescarteContinuo(true);
  h.setItem(1,new ItemStack(TipoItem.MADEIRA,2)); h.selecionar(1);
  for(int i=0;i<12;i++) c.tick(p,h,ground);
  check(h.getItem(1).getQuantidade()==1,"follows selected slot");
  c.setDescarteContinuo(false); c.tick(p,h,ground);
  p.pegando=true; c.setDescarteContinuo(true);
  for(int i=0;i<24;i++) c.tick(p,h,ground);
  check(h.getItem(1).getQuantidade()==1,"busy preserves item");
  p.pegando=false;
  for(int i=0;i<24;i++) c.tick(p,h,List.of());
  check(h.getItem(1).getQuantidade()==1,"no floor preserves item");
  System.out.println("OK: continuous drop, interval, release, empty slot, selection, busy and no floor.");
 }
}
