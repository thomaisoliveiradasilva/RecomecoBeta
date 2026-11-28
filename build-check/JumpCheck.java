import entidades.Player;
import graficos.Spritsheet;
import main.Game;
import world.*;
import plataformas.Plataforma;
public class JumpCheck {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static double jump(int release){
  Player p=new Player(100,100,32,64,null);
  Plataforma floor=new Plataforma(0,164,1000,32);
  Gravity.apply(p);Collision.plataforma(p,floor);
  p.setPuloPressionado(true);
  double min=100;
  for(int t=0;t<150;t++){
   if(t==release)p.setPuloPressionado(false);
   p.tick();Gravity.apply(p);Collision.plataforma(p,floor);
   min=Math.min(min,p.y);
   if(t==5){double v=p.vy;p.setPuloPressionado(true);p.tick();check(p.vy==v,"Pulo repetido no ar");}
  }
  check(p.getY()==100&&p.vy==0,"Nao aterrissou ou repetiu automaticamente");
  return 100-min;
 }
 public static void main(String[]args){
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  double curto=jump(2),longo=jump(999);
  check(longo>curto*1.5,"Altura nao varia");
  System.out.println("PASS: curto="+curto+", longo="+longo+"; aterrissagem e sem pulo repetido.");
 }
}