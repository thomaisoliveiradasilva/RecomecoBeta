package world;
import java.awt.image.BufferedImage;
public class VilaArte {
 public static void main(String[] args)throws Exception{
 var b=new BufferedImage(800,440,2);var g=b.createGraphics();
 var vila=ArteVilarejo.criar(690,196,150);
 g.drawImage(vila,0,0,552,356,395,61,533,150,null);
 var npc=new graficos.Spritsheet("/res/Npcs/npc velho lenhador.png").getSprite(14,7,16,41);
 g.drawImage(npc,560,0,96,246,null);
 var heroi=new graficos.Spritsheet("/res/Spritesheetudo1.0.png").getSprite(464,0,16,32);
 g.drawImage(heroi,672,0,96,192,null);
 g.dispose();javax.imageio.ImageIO.write(b,"png",new java.io.File("build-check/verifyLenhador/arte.png"));
 }
}
