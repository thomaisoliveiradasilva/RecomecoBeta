package inventario;
import main.Game;
public class HudCheck {
 public static void main(String[] args) throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  assert p.getVida()==20;
  var m=new InventoryMenu();
  m.getInventory().getExperiencia().acumular(487);
  var b=new java.awt.image.BufferedImage(512,420,2);
  var g=b.createGraphics();
  g.setColor(new java.awt.Color(0x65cdae));g.fillRect(0,0,512,420);
  g.scale(2,2);
  int anterior=0;
  for(int valor:new int[]{0,12580,100000,123456789,Integer.MAX_VALUE}){
   m.getInventory().getEconomia().creditar(valor-anterior);
   anterior=valor;
   m.renderIndicadores(g);
   var d=g.create();
   d.translate(256-Game.CANVASWIDTH,8-world.CicloDiaNoite.baseRelogio());
   m.renderSaldo(d); d.dispose();
   g.translate(0,42);
   p.setVida(p.getVida()-1);
  }
  g.dispose();
  javax.imageio.ImageIO.write(b,"png",new java.io.File("build-check/hud.png"));
 }
}
