import inventario.*;
import items.TipoItem;
import java.lang.reflect.Field;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import javax.imageio.ImageIO;
import java.io.File;
public class PickupCheck {
 static Object field(Object o,String n) throws Exception { Field f=o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(o); }
 static void check(boolean b) { if(!b) throw new AssertionError(); }
 static int hand(InventoryMenu m) throws Exception { ItemStack p=(ItemStack)field(m,"itemNaMao"); return p==null?0:p.getQuantidade(); }
 public static void main(String[] args) throws Exception {
  InventoryMenu m=new InventoryMenu(); Inventory inv=(Inventory)field(m,"inventory"); BackpackGrid b=inv.getCursor().getMochila();
  m.alternar(); m.direita(); m.pegarUmItem();
  check(b.getItem(0).getQuantidade()==43 && hand(m)==1);
  BufferedImage image=new BufferedImage(400,350,BufferedImage.TYPE_INT_ARGB); Graphics2D g=image.createGraphics(); m.render(g); g.dispose(); ImageIO.write(image,"png",new File("JogoDoCursoUdemy2/build-check/pickup-preview.png"));
  m.pegarUmItem(); check(b.getItem(0).getQuantidade()==42 && hand(m)==2);
  m.direita(); m.confirmar(); check(b.getItem(1).getQuantidade()==46 && hand(m)==0);
  m.pegarUmItem(); m.alternar(); check(b.getItem(1).getQuantidade()==46 && hand(m)==0);
  m.alternar(); m.confirmar(); m.esquerda(); m.confirmar(); check(b.getItem(0).getQuantidade()==88 && b.getItem(1)==null && hand(m)==0);
  b.setItem(0,new ItemStack(TipoItem.PEDRA,1)); m.pegarUmItem(); check(b.getItem(0)==null && hand(m)==1);
  m.cima(); m.confirmar(); check(m.getHotbar().getItem(0).getQuantidade()==1 && hand(m)==0);
  m.baixo(); b.setItem(0,new ItemStack(TipoItem.MADEIRA,50)); b.setItem(1,new ItemStack(TipoItem.MADEIRA,50));
  m.confirmar(); m.direita(); m.confirmar(); check(b.getItem(1).getQuantidade()==99 && hand(m)==1);
  m.alternar(); check(b.getItem(0).getQuantidade()==1 && hand(m)==0);
  System.out.println("OK: retirada unitaria, repeticao, soma, ultima unidade, hotbar, pilha inteira, limite e fechamento.");
 }
}
