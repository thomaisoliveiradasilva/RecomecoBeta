package inventario;
import main.Game;
import java.awt.*;
import java.awt.image.BufferedImage;
public class SaldoCheck {
 public static void main(String[] args) throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var m=new InventoryMenu();
  var b=new BufferedImage(256,168,2);
  var g=b.createGraphics();
  g.setColor(new Color(0x65cdae));g.fillRect(0,0,256,168);
  g.scale(2,2);
  g.translate(128-Game.CANVASWIDTH,-world.CicloDiaNoite.baseRelogio());
  int anterior=0;
  for(int valor:new int[]{0,12580,Integer.MAX_VALUE}){
   m.getInventory().getEconomia().creditar(valor-anterior);
   anterior=valor;
   m.renderSaldo(g);
   g.translate(0,28);
  }
  g.dispose();
  javax.imageio.ImageIO.write(b,"png",new java.io.File("build-check/saldo.png"));
 }
}
