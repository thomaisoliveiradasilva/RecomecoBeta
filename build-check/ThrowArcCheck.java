import items.*;
import inventario.*;
import entidades.Player;
import plataformas.Plataforma;
import java.util.List;
public class ThrowArcCheck {
 static class ActualSizePlayer extends Player {
  ActualSizePlayer(){super(100,231,16,32,null);}
  public void animation(){}
  public void animationMap(){}
 }
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  ItemColetavel item=new ItemColetavel(0,0,TipoItem.PEDRA);
  item.iniciarLancamento(106,239,132,263);
  item.tick(); check(item.getY()<239,"initial upward motion");
  int lowestY=item.getY(); boolean descended=false;
  for(int i=1;i<28;i++){int oldY=item.getY();item.tick();lowestY=Math.min(lowestY,item.getY());if(item.getY()>oldY)descended=true;}
  check(lowestY<239 && descended,"rise and fall");
  check(!item.estaEmLancamento() && item.getX()==132 && item.getY()==263,"exact landing");
  for(int i=0;i<60;i++)item.tick();check(item.getY()==263,"rests on ground");
  ActualSizePlayer p=new ActualSizePlayer(); Hotbar h=new Hotbar();ColetorItens c=new ColetorItens();
  List<Plataforma> ground=List.of(new Plataforma(0,295,600,16));
  h.setItem(0,new ItemStack(TipoItem.PEDRA,3));
  c.solicitarDescarte(0);c.tick(p,h,ground);
  for(int i=0;i<28;i++)c.tick(p,h,ground);
  ItemColetavel right=DropCheck.items(c).get(0);check(right.getX()==132,"right uses visible width instead of logical width 16");
  p.direcaoAtual=p.esquerda;c.solicitarDescarte(0);c.tick(p,h,ground);
  for(int i=0;i<28;i++)c.tick(p,h,ground);
  ItemColetavel left=DropCheck.items(c).get(1);check(left.getX()==68,"left unchanged");
  check(right.getX()+16-116==116-(left.getX()+16),"symmetric distance from visual center");
  p.setX(0);c.solicitarDescarte(0);c.tick(p,h,ground);
  for(int i=0;i<28;i++)c.tick(p,h,ground);
  check(DropCheck.items(c).get(2).getX()==0,"screen edge clamp");
  System.out.println("OK: rising arc, fall, exact landing, rest, real player width, left unchanged and edge clamp.");
 }
}
