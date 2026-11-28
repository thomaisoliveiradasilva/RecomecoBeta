import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
public class ToolAlignmentPreview {
 public static void main(String[] args) throws Exception {
  BufferedImage sheet=ImageIO.read(new File("src/res/animação das armas/aninFerramentas.png"));
  BufferedImage body=ImageIO.read(new File("src/res/Spritesheetudo1.0.png"));
  BufferedImage out=new BufferedImage(768,800,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=out.createGraphics();g.setColor(new Color(55,65,75));g.fillRect(0,0,768,800);
  for(int row=0;row<4;row++) for(int f=0;f<4;f++) {
   int x=f*192,y=row*200;
   g.setColor(Color.GRAY);g.drawRect(x,y,191,191);
   g.drawImage(body.getSubimage(464+f*16,0,16,32),x+64,y+64,64,128,null);
   g.drawImage(sheet.getSubimage(f*48,row*48,48,48),x,y,192,192,null);
  }
  g.dispose();ImageIO.write(out,"png",new File("build-check/tool-alignment-before.png"));
 }
}
