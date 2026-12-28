package world;
import main.Game;
import inventario.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class VilaCheck {
 public static void main(String[] args) throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var barra=new Hotbar();p.setHotbar(barra);
  var cenas=Game.sceneManager=new SceneManager(p,barra);
  cenas.trocarCenaAgora(SceneType.VILAREJO);
  var vila=(RegiaoExploravel)cenas.getCurrentScene();
  assert vila.objetos.size()==10;
  var d=new save.DadosSave();
  vila.salvarEstadoMundo(d,"v");
  var ctx=new save.ContextoMundo();
  vila.prepararEstadoMundo(d,"v",ctx).run();ctx.resolver();
  assert vila.objetos.size()==10;
  vila.tick();
  assert p.getHitbox().getMaxY()==300;
  var tela=new BufferedImage(640,360,2);
  var g=tela.createGraphics();vila.render(g);g.dispose();
  ImageIO.write(tela,"png",new File("build-check/verifyVila/praca.png"));
  var panorama=new BufferedImage(690,196,BufferedImage.TYPE_INT_RGB);
  var arte=panorama.createGraphics();
  arte.setColor(new java.awt.Color(0x2ec6ff));arte.fillRect(0,0,690,196);
  arte.drawImage(ArteVilarejo.criar(690,196,150),0,0,null);arte.dispose();
  ImageIO.write(panorama,"png",new File("build-check/verifyVila/vilarejo.png"));
  System.out.println("OK");
 }
}
