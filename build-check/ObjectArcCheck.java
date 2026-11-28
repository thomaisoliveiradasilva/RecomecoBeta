import entidades.Player;
import objetos.*;
import world.*;
import inventario.Hotbar;
import graficos.Spritsheet;
import main.Game;
public class ObjectArcCheck {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception {
  for(int direction=0;direction<=1;direction++)for(int kind=0;kind<2;kind++){
   DropCheck.TestPlayer p=new DropCheck.TestPlayer();p.direcaoAtual=direction;p.idleCarregandoIndex=2;
   Objeto o=kind==0?new Caixa(132,263,32,32,null):new Balde(68,263,32,32,null);
   p.objetoSegurando=o;p.pegando=true;p.iniciarAnimacaoPegar();
   int prevX=o.getX(),prevY=o.getY();
   for(int i=0;i<24;i++){p.tick();check(Math.abs(o.getX()-prevX)<=4 && Math.abs(o.getY()-prevY)<=4,"smooth pickup including last tick");prevX=o.getX();prevY=o.getY();}
   check(p.segurando && !p.pegando && o.getX()==p.getX()+(direction==1?22:-22) && o.getY()==p.getY()+10,"original held axis preserved");
   int startX=o.getX(),startY=o.getY();p.iniciarAnimacaoColocar();
   check(o.getX()==startX && o.getY()==startY,"no initial snap");
   int minY=startY;prevX=startX;prevY=startY;
   for(int i=0;i<24;i++){p.tick();check(o.getX()==startX,"fixed X throughout vertical descent");check(o.getY()==(int)Math.round(startY+(p.objetoColocarFinalY-startY)*(i+1)/24.0),"linear descent at every tick");minY=Math.min(minY,o.getY());check(Math.abs(o.getX()-prevX)<=4 && Math.abs(o.getY()-prevY)<=6,"smooth placement including last tick");prevX=o.getX();prevY=o.getY();}
   check(minY==startY,"linear placement never rises");
   check(!p.segurando && !p.colocando && p.objetoSegurando==null,"releases object");
   check(o.getHitbox().y+o.getHitbox().height==p.getHitbox().y+p.getHitbox().height,"lands at feet");
  }
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  DropCheck.TestPlayer p=new DropCheck.TestPlayer();ForestBambu scene=new ForestBambu(p,new Hotbar());
  Objeto o=scene.objetos.get(0);p.objetoSegurando=o;p.pegando=true;p.iniciarAnimacaoPegar();
  scene.tick();check(o.vy==0,"scene does not apply gravity during animation");
  p.pegando=false;p.segurando=true;p.atualizarPosicaoObjeto();scene.tick();check(o.vy==0,"no gravity while held");
  System.out.println("OK: box/bucket pickup arc and linear placement, both directions, original held axis, no final snap, floor alignment and scene gravity.");
 }
}
