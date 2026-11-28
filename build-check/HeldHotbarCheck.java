import entidades.Player;
import inventario.*;
import items.*;
import main.Game;
import graficos.Spritsheet;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class HeldHotbarCheck {
 static class InspectPlayer extends Player {
  BufferedImage lastSprite;
  InspectPlayer(){super(60,60,16,32,null);}
  public void desenharSprite(Graphics g,BufferedImage image){lastSprite=image;super.desenharSprite(g,image);}
 }
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static BufferedImage draw(InspectPlayer p){BufferedImage b=new BufferedImage(180,150,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();p.render(g);g.dispose();return b;}
 static boolean same(BufferedImage a,BufferedImage b){for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getRGB(x,y)!=b.getRGB(x,y))return false;return true;}
 public static void main(String[] args)throws Exception {
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  InspectPlayer p=new InspectPlayer();Hotbar h=new Hotbar();p.setHotbar(h);
  h.setItem(0,new ItemStack(TipoItem.PEDRA,3));
  for(int i=0;i<p.idleCarregandoMaxFrames;i++)p.tick();
  check(p.idleCarregandoIndex==1 && !p.segurando && p.objetoSegurando==null,"holding animation without physical object state");
  BufferedImage stone=draw(p);check(p.lastSprite==p.idleCarregandoRight[1],"right holding idle");
  h.setItem(1,new ItemStack(TipoItem.MADEIRA,2));h.selecionar(1);
  BufferedImage wood=draw(p);check(!same(stone,wood),"selected icon changes");
  p.idleCarregandoIndex=2;check(!same(wood,draw(p)),"animated frame and icon bob");
  p.direcaoAtual=p.esquerda;BufferedImage left=draw(p);check(p.lastSprite==p.idleCarregandoLeft[2],"left holding idle");
  p.setRight(true);double before=p.getX();p.tick();draw(p);
  check(p.getX()>before && p.lastSprite==p.carregandoRight[p.carregandoIndex],"walking while carrying selected item");
  p.setRight(false);h.selecionar(2);p.tick();draw(p);
  check(p.lastSprite==p.idleRight[p.idleIndex],"empty slot restores normal idle");
  h.selecionar(0);p.segurando=true;BufferedImage boxWithSelection=draw(p);h.selecionar(2);
  check(same(boxWithSelection,draw(p)),"physical object hides hotbar icon");p.segurando=false;
  h.selecionar(0);p.iniciarAnimacaoPegarItem();draw(p);check(p.lastSprite==p.pegarItemRight[0],"pickup animation has priority");p.pegandoItem=false;
  h.setItem(0,new ItemStack(TipoItem.PEDRA,1));h.removerUmaUnidade(0);p.tick();draw(p);
  check(p.lastSprite==p.idleRight[p.idleIndex],"last unit restores empty hands");
  BufferedImage preview=new BufferedImage(540,150,BufferedImage.TYPE_INT_RGB);Graphics2D g=preview.createGraphics();g.setColor(new Color(75,90,100));g.fillRect(0,0,540,150);g.drawImage(stone,0,0,null);g.drawImage(wood,180,0,null);g.drawImage(left,360,0,null);g.dispose();
  ImageIO.write(preview,"png",new File("JogoDoCursoUdemy2/build-check/held-hotbar-preview.png"));
  System.out.println("OK: selected item, idle, walking, both directions, empty slot, last unit and physical object priority.");
 }
}
