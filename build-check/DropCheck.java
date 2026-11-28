import entidades.Player;
import inventario.*;
import items.*;
import plataformas.Plataforma;
import java.util.*;
import java.lang.reflect.Field;
public class DropCheck {
 static class TestPlayer extends Player {
  TestPlayer() { super(100,231,32,64,null); }
  public void animation() {}
  public void animationMap() {}
 }
 static void check(boolean ok, String message) { if(!ok) throw new AssertionError(message); }
 @SuppressWarnings("unchecked")
 static List<ItemColetavel> items(ColetorItens c) throws Exception {
  Field f=ColetorItens.class.getDeclaredField("itens"); f.setAccessible(true);
  return (List<ItemColetavel>)f.get(c);
 }
 public static void main(String[] args) throws Exception {
  Hotbar h=new Hotbar(); TestPlayer p=new TestPlayer(); ColetorItens c=new ColetorItens();
  List<Plataforma> ground=List.of(new Plataforma(0,295,800,16));
  h.setItem(0,new ItemStack(TipoItem.PEDRA,2));
  c.solicitarDescarte(0); c.tick(p,h,ground);
  check(h.getItem(0).getQuantidade()==1 && items(c).size()==1,"one unit");
  ItemColetavel item=items(c).get(0);
  check(item.estaEmLancamento(),"starts airborne");
  c.solicitarColeta(); c.tick(p,h,ground); check(!p.pegandoItem,"cannot collect airborne item");
  for(int i=0;i<28;i++) c.tick(p,h,ground);
  check(item.getX()==132 && item.getY()+item.getHeight()==295,"position");
  c.tick(p,h,ground); check(items(c).size()==1,"no repeated drop");
  c.solicitarColeta(); c.tick(p,h,ground); check(p.pegandoItem,"can pick up");
  p.pegandoItem=false; for(int i=0;i<18;i++) c.tick(p,h,ground);
  check(items(c).isEmpty() && h.getItem(0).getQuantidade()==2,"pickup restores unit");
  h.setItem(0,new ItemStack(TipoItem.MADEIRA,1)); p.direcaoAtual=p.esquerda;
  c.solicitarDescarte(0); c.tick(p,h,ground);
  for(int i=0;i<28;i++) c.tick(p,h,ground);
  check(h.getItem(0)==null && items(c).get(0).getX()==68,"last unit and left");
  c.solicitarDescarte(0); c.tick(p,h,ground); check(items(c).size()==1,"empty slot");
  h.setItem(2,new ItemStack(TipoItem.CARVAO,3));
  c.solicitarDescarte(2); h.selecionar(1); c.tick(p,h,ground);
  check(h.getItem(2).getQuantidade()==2,"original selected slot");
  c.solicitarDescarte(2); c.tick(p,h,List.of()); check(h.getItem(2).getQuantidade()==2,"no floor no loss");
  p.pegando=true; c.solicitarDescarte(2); c.tick(p,h,ground);
  check(h.getItem(2).getQuantidade()==2,"busy no loss");
  check(items(new ColetorItens()).isEmpty(),"separate scenes");
  System.out.println("OK: drop, quantity, floor, direction, pickup, empty slot, busy state and scene isolation.");
 }
}
