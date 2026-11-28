import javax.imageio.ImageIO;import java.awt.*;import java.awt.image.*;import java.io.*;
import entidades.Player;import inventario.*;import items.TipoItem;import main.Game;import graficos.Spritsheet;
class ToolAlignedPreview {public static void main(String[] args)throws Exception {
 Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");Player p=new Player(16,16,16,32,null);Hotbar h=new Hotbar();p.setHotbar(h);
 BufferedImage out=new BufferedImage(768,800,BufferedImage.TYPE_INT_RGB);var g=out.createGraphics();g.setColor(new Color(55,65,75));g.fillRect(0,0,768,800);
 TipoItem[] tipos={TipoItem.MACHADO,TipoItem.PICARRETA,TipoItem.MARRETA,TipoItem.ENXADA};
 for(int row=0;row<4;row++){h.setItem(0,new ItemStack(tipos[row],1));p.iniciarUsoFerramenta();for(int f=0;f<4;f++){
 var cell=(Graphics2D)g.create();cell.translate(f*192,row*200);cell.scale(2,2);p.render(cell);cell.dispose();for(int t=0;t<6;t++)p.tick();
 }}g.dispose();ImageIO.write(out,"png",new File("build-check/tool-alignment-after.png"));
}}
