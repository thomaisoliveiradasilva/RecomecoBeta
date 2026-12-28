import inventario.*;
import items.TipoItem;
import java.awt.image.BufferedImage;
public class AlinhamentoBauCheck {
 public static void main(String[] args) throws Exception {
  main.Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var menu=new InventoryMenu();
  var bau=construcao.Bau.criarProntoParaTeste(0,0);
  var campo=InventoryMenu.class.getDeclaredField("bauAberto");
  campo.setAccessible(true); campo.set(menu,bau);
  var mochila=menu.getInventory().getCursor().getMochila();
  for(int i=0;i<30;i++) {
   mochila.setItem(i,new ItemStack(TipoItem.values()[i],1));
   bau.getInventarioBau().guardarPilha(mochila,i);
   mochila.setItem(i,new ItemStack(new TipoItem[]{TipoItem.PO_DE_FERRO,TipoItem.PEDRA,TipoItem.BARRA_FERRO}[i%3],999));
   if(i>0 && i<10) menu.getHotbar().setItem(i,new ItemStack(TipoItem.PEDRA,999));
  }
  var img=new BufferedImage(640,360,2);
  var g=img.createGraphics();
  var m=InventoryMenu.class.getDeclaredMethod("renderMenuBau",java.awt.Graphics.class);
  m.setAccessible(true); m.invoke(menu,g); g.dispose();
  javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/AlinhamentoBau.png"));
 }
}
