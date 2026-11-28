import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.util.*;
import main.Game;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
public class MovimentoNitidoCheck {
 static BufferedImage recortar(BufferedImage b) {
  int x0=b.getWidth(),y0=b.getHeight(),x1=-1,y1=-1;
  for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if((b.getRGB(x,y)>>>24)!=0){x0=Math.min(x0,x);y0=Math.min(y0,y);x1=Math.max(x1,x);y1=Math.max(y1,y);}
  if(x1<0)throw new AssertionError("Sprite vazio");return b.getSubimage(x0,y0,x1-x0+1,y1-y0+1);
 }
 static String assinatura(BufferedImage b) {return b.getWidth()+"x"+b.getHeight()+":"+Arrays.hashCode(b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));}
 public static void main(String[] args)throws Exception {
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");Player p=new Player(50,50,16,32,null);p.setHotbar(new Hotbar());p.movimentacao=1;p.walkIndex=0;
  Field x=entidades.Entity.class.getDeclaredField("x");x.setAccessible(true);
  for(double escala:new double[]{1,1.5,2,2.5,3})for(boolean esquerda:new boolean[]{false,true})for(boolean seguindo:new boolean[]{false,true}) {
   p.direcaoAtual=esquerda?p.esquerda:p.direita;Set<String> formas=new HashSet<>();
   for(int fase=0;fase<80;fase++) {
    double pos=50+fase*.125;x.setDouble(p,pos);p.y=50.125;
    BufferedImage tela=new BufferedImage(350,350,BufferedImage.TYPE_INT_ARGB);Graphics2D g=tela.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    g.scale(escala,escala);if(seguindo)g.translate(-(pos-50),0);
    double antesX=p.getXPreciso(),antesY=p.getYPreciso();Rectangle hitbox=p.getHitbox();
    p.render(g);
    if(p.getXPreciso()!=antesX||p.getYPreciso()!=antesY||!p.getHitbox().equals(hitbox))
     throw new AssertionError("Render alterou movimento ou colisao");
    g.dispose();formas.add(assinatura(recortar(tela)));
   }
   if(formas.size()!=1)throw new AssertionError("Sprite mudou de forma com a posicao: "+escala);
   System.out.println("escala="+escala+" esquerda="+esquerda+" seguindo="+seguindo+" formas="+formas.size());
  }
 }
}
