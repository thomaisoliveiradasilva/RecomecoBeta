import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class PederneiraVisual {
 public static void main(String[] args) throws Exception {
  BufferedImage corpo=ImageIO.read(new File("src/res/Spritesheetudo1.0.png"));
  BufferedImage armas=ImageIO.read(new File("src/res/animação das armas/aninFerramentas.png"));
  BufferedImage out=new BufferedImage(800,288,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=out.createGraphics();g.setColor(new Color(65,75,85));g.fillRect(0,0,800,288);
  for(int d=0;d<2;d++) for(int f=0;f<5;f++) {
   Graphics2D p=(Graphics2D)g.create();p.translate(35+f*160,8+d*144);p.scale(4,4);
   if(d==1) { p.translate(16,0);p.scale(-1,1); }
   p.drawImage(corpo.getSubimage(480+f*16,64,16,32),0,0,null);
   p.drawImage(armas.getSubimage(f*16,192,16,16),10,15,null);p.dispose();
  }
  g.dispose();ImageIO.write(out,"png",new File("build-check/pederneira-nova.png"));
 }
}
