import items.*;
import inventario.*;
public class PickupArcCheck {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  ItemColetavel item=new ItemColetavel(132,263,TipoItem.PEDRA);
  item.iniciarColeta(106,239,18);
  for(int i=0;i<9;i++)item.tick();
  check(item.getX()==119 && item.getY()==243,"small arc midpoint toward hand");
  item.atualizarDestinoColeta(110,239);
  for(int i=0;i<9;i++)item.tick();
  check(!item.estaEmLancamento() && item.getX()==110 && item.getY()==239,"lands in moving hand");
  item.devolverAoChao();check(item.getX()==132 && item.getY()==263,"restore original floor position");
  DropCheck.TestPlayer p=new DropCheck.TestPlayer();Hotbar h=new Hotbar();ColetorItens c=new ColetorItens();
  c.adicionar(item);c.solicitarColeta();c.tick(p,h);
  check(p.pegandoItem && item.estaEmLancamento() && h.getItem(0)==null,"starts both animations without granting item");
  ContinuousPickupCheck.advance(p,c,h,9);
  check(item.getY()<263 && h.getItem(0)==null,"visible flight before inventory");
  for(int i=0;i<Hotbar.TOTAL_SLOTS;i++)h.setItem(i,new ItemStack(TipoItem.PEDRA,99));
  ContinuousPickupCheck.advance(p,c,h,9);
  check(DropCheck.items(c).size()==1 && item.getY()==263 && item.getX()==132 && !item.estaEmLancamento(),"full hotbar restores item to floor");
  h.setItem(0,null);p.direcaoAtual=p.esquerda;item.setX(68);
  c.solicitarColeta();c.tick(p,h);ContinuousPickupCheck.advance(p,c,h,9);
  check(item.getX()>68 && item.getY()<263,"left pickup moves toward hand");
  ContinuousPickupCheck.advance(p,c,h,9);
  check(h.getItem(0).getQuantidade()==1 && DropCheck.items(c).isEmpty(),"one item granted on completion");
  System.out.println("OK: smaller pickup arc, moving target, both directions, delayed inventory and full hotbar fallback.");
 }
}
